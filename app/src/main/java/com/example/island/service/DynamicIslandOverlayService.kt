package com.example.island.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import com.example.DynamicIslandApp
import com.example.MainActivity
import com.example.R
import com.example.island.engine.IslandStateEngine
import com.example.island.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Locale

class DynamicIslandOverlayService :
    Service(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    companion object {
        private const val CHANNEL_ID = "dynamic_island_overlay_channel"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, DynamicIslandOverlayService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DynamicIslandOverlayService::class.java))
        }
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var overlayHost: IslandOverlayWindowHost? = null
    private var settingsJob: Job? = null
    private var languageJob: Job? = null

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

        val app = applicationContext as DynamicIslandApp
        engine = app.islandStateEngine

        val initialLanguage = engine.uiState.value.settings.appLanguage
        createNotificationChannel(initialLanguage)
        val notification = buildForegroundNotification(initialLanguage)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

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
        languageJob = serviceScope.launch {
            engine.uiState
                .map { it.settings.appLanguage }
                .distinctUntilChanged()
                .collect { lang ->
                    createNotificationChannel(lang)
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, buildForegroundNotification(lang))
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
        languageJob?.cancel()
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

    private fun localizedContext(language: AppLanguage): Context {
        val locale = Locale.forLanguageTag(language.code)
        val config = Configuration(resources.configuration).apply {
            setLocale(locale)
        }
        return createConfigurationContext(config)
    }

    private fun createNotificationChannel(language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val lctx = localizedContext(language)
            val channel = NotificationChannel(
                CHANNEL_ID,
                lctx.getString(R.string.fgs_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = lctx.getString(R.string.fgs_channel_description)
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(language: AppLanguage): Notification {
        val lctx = localizedContext(language)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(lctx.getString(R.string.fgs_notification_title))
            .setContentText(lctx.getString(R.string.fgs_notification_text))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private data class OverlayWindowConfig(
        val isEnabled: Boolean,
        val isAccessibilityRunning: Boolean,
        val offsetXdp: Float,
        val offsetYdp: Float,
        val mode: com.example.island.model.IslandPresentationMode,
        val needsKeyboardFocus: Boolean,
        val isAllEventsOpen: Boolean
    )
}
