package com.example.island.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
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
import com.example.island.model.IslandPresentationMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DynamicIslandOverlayService :
    Service(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    companion object {
        private const val LEGACY_NOTIFICATION_ID = 1001

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, DynamicIslandOverlayService::class.java)
            try {
                context.startService(intent)
            } catch (_: Throwable) {
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, DynamicIslandOverlayService::class.java))
            } catch (_: Throwable) {
            }
        }
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var overlayHost: IslandOverlayWindowHost? = null
    private var settingsJob: Job? = null

    private lateinit var engine: IslandStateEngine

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

        // Ensure any leftover foreground notification from previous versions is cleared
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(LEGACY_NOTIFICATION_ID)
        }

        val app = applicationContext as DynamicIslandApp
        engine = app.islandStateEngine

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        engine.updateEnvironment(landscape = isLandscape)
        engine.setOverlayRunning(true)

        overlayHost = IslandOverlayWindowHost(
            context = this,
            windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            engine = engine,
            lifecycleOwner = this,
            viewModelStoreOwner = this,
            savedStateRegistryOwner = this
        )

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        settingsJob = serviceScope.launch {
            engine.uiState
                .map {
                    OverlayWindowConfig(
                        isEnabled = it.settings.isEnabled,
                        isAccessibilityRunning = it.isAccessibilityRunning,
                        offsetXdp = it.settings.offsetXdp,
                        offsetYdp = it.settings.offsetYdp,
                        mode = it.presentationMode,
                        needsKeyboardFocus = it.activeReplyAction != null,
                        isAllEventsOpen = it.isAllEventsOpen
                    )
                }
                .distinctUntilChanged()
                .collect { cfg ->
                    app.setSystemMonitorActive("overlay_service", cfg.isEnabled)
                    val host = overlayHost ?: return@collect
                    // Yield window rendering to AccessibilityService when active so lockscreen works with zero duplication
                    if (cfg.isEnabled && !cfg.isAccessibilityRunning) {
                        if (!host.isAttached) host.attach()
                        host.updateLayout(
                            offsetXdp = cfg.offsetXdp,
                            offsetYdp = cfg.offsetYdp,
                            mode = cfg.mode,
                            needsKeyboardFocus = cfg.needsKeyboardFocus,
                            isAllEventsOpen = cfg.isAllEventsOpen
                        )
                    } else {
                        if (host.isAttached) host.detach()
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        engine.updateEnvironment(landscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE)
    }

    override fun onDestroy() {
        settingsJob?.cancel()
        serviceScope.cancel()
        (applicationContext as? DynamicIslandApp)?.setSystemMonitorActive("overlay_service", false)
        engine.setOverlayRunning(false)

        overlayHost?.detach()
        overlayHost = null

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private data class OverlayWindowConfig(
        val isEnabled: Boolean,
        val isAccessibilityRunning: Boolean,
        val offsetXdp: Float,
        val offsetYdp: Float,
        val mode: IslandPresentationMode,
        val needsKeyboardFocus: Boolean,
        val isAllEventsOpen: Boolean
    )
}
