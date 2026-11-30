package com.example.island.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.PowerManager
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import com.example.DynamicIslandApp
import com.example.island.engine.IslandStateEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class IslandAccessibilityService :
    AccessibilityService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var engine: IslandStateEngine? = null
    private var overlayHost: IslandOverlayWindowHost? = null
    private var observerJob: Job? = null
    private var fullscreenDebounceJob: Job? = null
    private var keyguardManager: KeyguardManager? = null
    private var windowManager: WindowManager? = null
    private var powerManager: PowerManager? = null
    private val tmpRect = Rect()
    private val tmpScreenRect = Rect()

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = applicationContext as? DynamicIslandApp ?: return
        val stateEngine = app.islandStateEngine
        engine = stateEngine

        overlayHost = IslandOverlayWindowHost(
            context = this,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            engine = stateEngine,
            lifecycleOwner = this,
            viewModelStoreOwner = this,
            savedStateRegistryOwner = this
        )

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        stateEngine.setAccessibilityRunning(true)
        stateEngine.updateEnvironment(
            landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
            locked = keyguardManager?.isKeyguardLocked == true
        )

        observerJob?.cancel()
        observerJob = serviceScope.launch {
            stateEngine.uiState
                .map {
                    Quad(
                        it.settings.isEnabled,
                        it.settings.offsetXdp,
                        it.settings.offsetYdp,
                        Triple(it.presentationMode, it.activeReplyAction != null, it.isAllEventsOpen)
                    )
                }
                .distinctUntilChanged()
                .collect { (enabled, x, y, modeReplyList) ->
                    app.setSystemMonitorActive("accessibility_service", enabled)
                    val host = overlayHost ?: return@collect
                    if (enabled) {
                        if (!host.isAttached) host.attach()
                        host.updateLayout(
                            offsetXdp = x,
                            offsetYdp = y,
                            mode = modeReplyList.first,
                            needsKeyboardFocus = modeReplyList.second,
                            isAllEventsOpen = modeReplyList.third
                        )
                    } else {
                        if (host.isAttached) host.detach()
                    }
                }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val stateEngine = engine ?: return
        val currentState = stateEngine.uiState.value
        if (!currentState.settings.isEnabled) return
        if (powerManager?.isInteractive == false) return

        detectActiveApplicationPackage(event)?.let { activePkg ->
            stateEngine.onForegroundPackageChanged(activePkg)
        }

        val locked = keyguardManager?.isKeyguardLocked == true
        if (!currentState.settings.hideInFullscreenApps) {
            if (currentState.isDeviceLocked != locked || currentState.isFullscreenApp) {
                stateEngine.updateEnvironment(locked = locked, fullscreen = false)
            }
            return
        }

        if (currentState.isDeviceLocked != locked) {
            stateEngine.updateEnvironment(locked = locked)
        }

        fullscreenDebounceJob?.cancel()
        fullscreenDebounceJob = serviceScope.launch {
            delay(85L)
            val stateNow = stateEngine.uiState.value
            if (!stateNow.settings.isEnabled || !stateNow.settings.hideInFullscreenApps) return@launch
            if (powerManager?.isInteractive == false) return@launch
            val lockNow = keyguardManager?.isKeyguardLocked == true
            val fullscreen = detectFullscreenForegroundApp()
            if (stateNow.isDeviceLocked != lockNow || stateNow.isFullscreenApp != fullscreen) {
                stateEngine.updateEnvironment(locked = lockNow, fullscreen = fullscreen)
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val stateEngine = engine ?: return
        val landscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        val fullscreen = if (stateEngine.uiState.value.settings.hideInFullscreenApps &&
            powerManager?.isInteractive != false
        ) {
            detectFullscreenForegroundApp()
        } else {
            false
        }
        stateEngine.updateEnvironment(landscape = landscape, fullscreen = fullscreen)
    }

    private fun detectActiveApplicationPackage(event: AccessibilityEvent?): String? {
        val windowList = runCatching { windows }.getOrNull().orEmpty()
        var fallbackAppPkg: String? = null
        for (i in windowList.indices) {
            val win = windowList[i]
            if (win.type != AccessibilityWindowInfo.TYPE_APPLICATION) continue
            val rootNode = runCatching { win.root }.getOrNull()
            val pkg = rootNode?.packageName?.toString()
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                rootNode?.recycle()
            }
            if (!pkg.isNullOrBlank() && pkg != "com.android.systemui" && pkg != packageName) {
                if (win.isActive) return pkg
                if (fallbackAppPkg == null) fallbackAppPkg = pkg
            }
        }
        if (fallbackAppPkg != null) return fallbackAppPkg

        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val eventPkg = event.packageName?.toString()
            if (!eventPkg.isNullOrBlank() && eventPkg != "com.android.systemui" && eventPkg != packageName) {
                return eventPkg
            }
        }
        return null
    }

    private fun detectFullscreenForegroundApp(): Boolean {
        val wm = windowManager ?: return false
        val screenBounds = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            wm.currentWindowMetrics.bounds
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            tmpScreenRect.set(0, 0, metrics.widthPixels, metrics.heightPixels)
            tmpScreenRect
        }
        val screenW = screenBounds.width().coerceAtLeast(1)
        val screenH = screenBounds.height().coerceAtLeast(1)

        val windowList = runCatching { windows }.getOrNull() ?: return false
        if (windowList.isEmpty()) return false

        val minBarWidth = (screenW * 0.7f).toInt()
        val maxBarHeight = screenH / 6
        for (i in 0 until windowList.size) {
            val win = windowList[i]
            if (win.type == AccessibilityWindowInfo.TYPE_SYSTEM) {
                win.getBoundsInScreen(tmpRect)
                if (tmpRect.top == 0 && tmpRect.height() in 12..maxBarHeight && tmpRect.width() >= minBarWidth) {
                    return false
                }
            }
        }

        var activeAppWin: AccessibilityWindowInfo? = null
        for (i in 0 until windowList.size) {
            val win = windowList[i]
            if (win.type == AccessibilityWindowInfo.TYPE_APPLICATION && win.isActive) {
                activeAppWin = win
                break
            }
        }
        val appWin = activeAppWin ?: return false

        val rootNode = runCatching { appWin.root }.getOrNull()
        val rootPkg = rootNode?.packageName?.toString()
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            rootNode?.recycle()
        }
        if (rootPkg == packageName || rootPkg == "com.android.systemui") return false

        appWin.getBoundsInScreen(tmpRect)
        return tmpRect.top <= 4 &&
            tmpRect.left <= 4 &&
            tmpRect.width() >= screenW - 8 &&
            tmpRect.height() >= screenH - 8
    }

    override fun onDestroy() {
        fullscreenDebounceJob?.cancel()
        observerJob?.cancel()
        serviceScope.cancel()
        (applicationContext as? DynamicIslandApp)?.setSystemMonitorActive("accessibility_service", false)
        overlayHost?.detach()
        overlayHost = null
        engine?.setAccessibilityRunning(false)

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
