package com.example.island.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import com.example.DynamicIslandApp
import com.example.island.data.BitmapUtils
import com.example.island.engine.IslandStateEngine
import com.example.island.engine.MediaControlDelegate
import com.example.island.engine.NotificationDelegate
import com.example.island.model.AppLanguage
import com.example.island.model.IslandActivity
import com.example.island.model.ManeuverDirection
import com.example.island.model.NotificationActionItem

class IslandNotificationListenerService : NotificationListenerService() {

    private var engine: IslandStateEngine? = null
    private var mediaSessionManager: MediaSessionManager? = null
    private var audioManager: AudioManager? = null
    private var activeController: MediaController? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private data class AppVisualMeta(
        val iconBitmap: Bitmap?,
        val accentColorArgb: Long
    )

    private val appLabelCache = LruCache<String, String>(64)
    private val appVisualCache = LruCache<String, AppVisualMeta>(48)
    private var lastArtSignature: String? = null
    private var lastArtAccent: Long = 0xFF0A84FF
    private var cachedOutputDeviceName: String = "Динамик"

    private fun isEnLang(stateEngine: IslandStateEngine? = engine): Boolean {
        val resolved = stateEngine ?: (applicationContext as? DynamicIslandApp)?.islandStateEngine
        return resolved?.uiState?.value?.settings?.appLanguage == AppLanguage.EN
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            cachedOutputDeviceName = queryOutputDeviceName()
            if (activeController != null) pushMediaState()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            cachedOutputDeviceName = queryOutputDeviceName()
            if (activeController != null) pushMediaState()
        }
    }

    private val navigationPackages = setOf(
        "com.google.android.apps.maps",
        "ru.yandex.yandexmaps",
        "ru.yandex.yandexnavi",
        "com.waze",
        "ru.dublgis.dgismobile"
    )

    private val voiceRecorderPackages = setOf(
        "com.sec.android.app.voicenote",
        "com.google.android.apps.recorder",
        "com.android.soundrecorder",
        "com.miui.soundrecorder",
        "com.oplus.soundrecorder",
        "com.coloros.soundrecorder",
        "com.oneplus.soundrecorder",
        "com.asus.soundrecorder",
        "com.sonyericsson.android.app.soundrecorder"
    )

    private val screenRecorderPackages = setOf(
        "com.samsung.android.app.smartcapture",
        "com.miui.screenrecorder",
        "com.oplus.screenrecorder",
        "com.coloros.screenrecorder",
        "com.oneplus.screenrecorder",
        "com.huawei.screenrecorder"
    )

    private val distanceRegex = Regex("""\b\d+([.,]\d+)?\s*(м|км|m|km|ft|mi)\b""", RegexOption.IGNORE_CASE)

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushMediaState()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushMediaState()
        }

        override fun onSessionDestroyed() {
            detachActiveController()
            refreshActiveSessions()
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateControllers(controllers.orEmpty())
        }

    private val mediaControlDelegate = object : MediaControlDelegate {
        override fun playPause() {
            val controller = activeController ?: return
            val state = controller.playbackState?.state
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }

        override fun skipNext() {
            activeController?.transportControls?.skipToNext()
        }

        override fun skipPrevious() {
            activeController?.transportControls?.skipToPrevious()
        }

        override fun seekTo(positionMs: Long) {
            activeController?.transportControls?.seekTo(positionMs)
        }
    }

    private val notificationDelegate = object : NotificationDelegate {
        override fun dismissNotification(key: String) {
            try {
                cancelNotification(key)
            } catch (_: Throwable) {
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val app = applicationContext as? DynamicIslandApp ?: return
        engine = app.islandStateEngine
        app.islandStateEngine.mediaControlDelegate = mediaControlDelegate
        app.islandStateEngine.notificationDelegate = notificationDelegate

        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        cachedOutputDeviceName = queryOutputDeviceName()
        try {
            audioManager?.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
        } catch (_: Throwable) {
        }
        try {
            val component = ComponentName(this, IslandNotificationListenerService::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
            refreshActiveSessions()
        } catch (_: SecurityException) {
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try {
            audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
        } catch (_: Throwable) {
        }
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Throwable) {
        }
        appLabelCache.evictAll()
        appVisualCache.evictAll()
        detachActiveController()
        engine?.mediaControlDelegate = null
        engine?.notificationDelegate = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBar = sbn ?: return
        val stateEngine = engine ?: (applicationContext as? DynamicIslandApp)?.islandStateEngine ?: return
        val pkg = statusBar.packageName
        if (pkg == packageName) return

        val notif = statusBar.notification ?: return
        if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        if (notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true) {
            refreshActiveSessions()
            return
        }

        val extras = notif.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val combinedLower = "$title $text $subText".lowercase()
        val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0

        // Check Quick Share / Nearby Share transfer notifications (including Samsung ShareLive)
        val isQuickSharePkg = pkg == "com.samsung.android.app.sharelive" ||
            pkg.contains("nearby") ||
            pkg.contains("quickshare") ||
            pkg.contains("gms")
        val isQuickShareText = combinedLower.contains("quick share") ||
            combinedLower.contains("быстрая отправка") ||
            combinedLower.contains("nearby share") ||
            combinedLower.contains("обмен с окружением")
        if (isQuickSharePkg && isQuickShareText) {
            val isEn = stateEngine.uiState.value.settings.appLanguage == AppLanguage.EN
            stateEngine.onQuickShareEvent(
                title = title.ifBlank { "Quick Share" },
                subtitle = text.ifBlank { if (isEn) "File transfer" else "Передача файла" }
            )
            return
        }

        // Check Screen Cast / Chromecast / Samsung Smart View ongoing notification
        val isCastNotif = isOngoing && (
            pkg == "com.samsung.android.smartmirroring" ||
                combinedLower.contains("трансляция экрана") ||
                combinedLower.contains("screen cast") ||
                combinedLower.contains("casting screen") ||
                combinedLower.contains("casting to") ||
                combinedLower.contains("smart view")
            )
        if (isCastNotif) {
            stateEngine.onCastStateChanged(
                active = true,
                deviceName = text.ifBlank { title }.ifBlank { "Smart TV" },
                appName = resolveAppLabel(pkg),
                id = statusBar.key,
                isSimulated = false
            )
            return
        }

        // Check Screen Recording active ongoing notification
        val isScreenRecNotif = (pkg in screenRecorderPackages || pkg == "com.android.systemui") &&
            (combinedLower.contains("запись экрана") ||
                combinedLower.contains("screen recording") ||
                combinedLower.contains("recording screen") ||
                combinedLower.contains("идёт запись экрана"))
        if (isScreenRecNotif && isOngoing) {
            val stopAction = notif.actions?.firstOrNull {
                val t = it.title?.toString()?.lowercase().orEmpty()
                t.contains("стоп") || t.contains("останов") || t.contains("stop")
            }
            val elapsedSec = if (notif.`when` > 0L && notif.`when` <= System.currentTimeMillis()) {
                ((System.currentTimeMillis() - notif.`when`) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
            stateEngine.onScreenRecordingUpdated(
                IslandActivity.ScreenRecording(
                    id = statusBar.key,
                    durationSec = elapsedSec,
                    stopIntent = stopAction?.actionIntent,
                    isSimulated = false
                )
            )
            return
        }

        // Check Voice Memo / Dictaphone ongoing notification
        val isVoiceMemoNotif = (pkg in voiceRecorderPackages && isOngoing) ||
            (isOngoing && (combinedLower.contains("диктофон") ||
                combinedLower.contains("запись голоса") ||
                combinedLower.contains("voice memo") ||
                combinedLower.contains("voice recorder")))
        if (isVoiceMemoNotif) {
            val stopAction = notif.actions?.firstOrNull {
                val t = it.title?.toString()?.lowercase().orEmpty()
                t.contains("стоп") || t.contains("останов") || t.contains("сохран") || t.contains("stop") || t.contains("save")
            }
            val elapsedSec = if (notif.`when` > 0L && notif.`when` <= System.currentTimeMillis()) {
                ((System.currentTimeMillis() - notif.`when`) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
            val isEn = stateEngine.uiState.value.settings.appLanguage == AppLanguage.EN
            stateEngine.onVoiceMemoUpdated(
                IslandActivity.VoiceMemo(
                    id = statusBar.key,
                    label = resolveAppLabel(pkg).ifBlank { if (isEn) "Voice Recorder" else "Диктофон" },
                    durationSec = elapsedSec,
                    isPaused = combinedLower.contains("пауз") || combinedLower.contains("paused"),
                    stopIntent = stopAction?.actionIntent,
                    isSimulated = false
                )
            )
            return
        }

        // Check Google Maps, Yandex Maps / Navigator, Waze, 2GIS turn-by-turn navigation notifications
        val isNavigationApp = pkg in navigationPackages ||
            notif.category == Notification.CATEGORY_NAVIGATION
        if (isNavigationApp && (isOngoing || notif.category == Notification.CATEGORY_NAVIGATION)) {
            val isEn = isEnLang(stateEngine)
            val combined = "$title $text $subText"
            val distanceMatch = distanceRegex.find(combined)?.value ?: if (isEn) "Route" else "Маршрут"
            val instruction = text.ifBlank { title }.ifBlank { if (isEn) "Follow route" else "Следуйте по маршруту" }
            val maneuverBitmap = try {
                val large = notif.getLargeIcon()?.loadDrawable(this)
                val small = notif.smallIcon?.loadDrawable(this)
                BitmapUtils.drawableToBitmap(large ?: small, maxSizePx = 96)
            } catch (_: Throwable) {
                null
            }
            val isYandex = pkg.contains("yandex")
            val navAccent = if (isYandex) 0xFFFF3B30 else 0xFF30D158

            stateEngine.onNavigationUpdated(
                IslandActivity.Navigation(
                    id = statusBar.key,
                    appName = resolveAppLabel(pkg),
                    packageName = pkg,
                    distanceText = distanceMatch,
                    instruction = instruction,
                    etaText = subText.ifBlank { title.takeIf { it != instruction }.orEmpty() },
                    direction = inferDirection(combined),
                    maneuverIcon = maneuverBitmap,
                    accentColorArgb = navAccent,
                    contentIntent = notif.contentIntent,
                    isSimulated = false
                )
            )
            return
        }

        // Check for real Download / File Progress notifications
        val progressMax = extras?.getInt(Notification.EXTRA_PROGRESS_MAX, 0) ?: 0
        val progressVal = extras?.getInt(Notification.EXTRA_PROGRESS, 0) ?: 0
        val isIndeterminate = extras?.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false) ?: false

        if (progressMax > 0 || isIndeterminate) {
            val appName = resolveAppLabel(pkg)
            if (progressMax > 0 && progressVal >= progressMax) {
                stateEngine.onDownloadCompleted(statusBar.key, title.ifEmpty { appName })
            } else {
                val isEn = stateEngine.uiState.value.settings.appLanguage == AppLanguage.EN
                val meta = resolveAppVisualMeta(pkg, notif)
                stateEngine.onDownloadProgressUpdated(
                    IslandActivity.DownloadProgress(
                        id = statusBar.key,
                        appName = appName,
                        title = title.ifEmpty { appName },
                        subtitle = text.ifEmpty { if (isEn) "Downloading..." else "Загрузка..." },
                        appIcon = meta.iconBitmap,
                        progress = progressVal,
                        max = progressMax.coerceAtLeast(100),
                        isIndeterminate = isIndeterminate,
                        accentColorArgb = meta.accentColorArgb,
                        contentIntent = notif.contentIntent,
                        isSimulated = false
                    )
                )
            }
            return
        }

        // Check for real Clock / Countdown Timer & Stopwatch notifications (Google + Samsung Clock)
        val isClockPackage = pkg == "com.sec.android.app.clockpackage" ||
            pkg.contains("deskclock") ||
            pkg.contains("clock") ||
            notif.category == Notification.CATEGORY_ALARM
        val usesChronometer = extras?.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) == true
        val chronometerCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            extras?.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false) == true
        } else {
            false
        }
        if (isClockPackage && usesChronometer && chronometerCountDown && notif.`when` > System.currentTimeMillis()) {
            val isEn = isEnLang(stateEngine)
            val remaining = (notif.`when` - System.currentTimeMillis()).coerceAtLeast(1000L)
            stateEngine.onRealTimerDetected(
                IslandActivity.Timer(
                    id = statusBar.key,
                    label = if (isEn) "Timer" else "Таймер",
                    remainingMs = remaining,
                    totalMs = remaining,
                    isPaused = false,
                    isSimulated = false
                )
            )
            return
        }

        if (isClockPackage && usesChronometer && !chronometerCountDown && isOngoing) {
            val elapsed = if (notif.`when` > 0L && notif.`when` <= System.currentTimeMillis()) {
                (System.currentTimeMillis() - notif.`when`).coerceAtLeast(0L)
            } else {
                0L
            }
            val isEn = stateEngine.uiState.value.settings.appLanguage == AppLanguage.EN
            stateEngine.onRealStopwatchDetected(
                IslandActivity.Stopwatch(
                    id = statusBar.key,
                    label = title.ifBlank { if (isEn) "Stopwatch" else "Секундомер" },
                    elapsedMs = elapsed,
                    isRunning = !(combinedLower.contains("пауза") || combinedLower.contains("paused")),
                    isSimulated = false
                ),
                showFlash = true
            )
            return
        }

        if (isOngoing && notif.category != Notification.CATEGORY_CALL) {
            return
        }

        stateEngine.recordObservedPackage(pkg)
        if (!stateEngine.uiState.value.settings.enableNotifications) return
        if (stateEngine.isPackageBlacklisted(pkg)) return
        if (title.isEmpty() && text.isEmpty()) return

        val appName = resolveAppLabel(pkg)
        val meta = resolveAppVisualMeta(pkg, notif)

        val actions = notif.actions?.take(3)?.mapNotNull { action ->
            val actionTitle = action.title?.toString()?.trim().orEmpty()
            if (actionTitle.isEmpty()) {
                null
            } else {
                NotificationActionItem(
                    title = actionTitle,
                    actionIntent = action.actionIntent,
                    remoteInput = action.remoteInputs?.firstOrNull(),
                    isSimulatedReply = false
                )
            }
        }.orEmpty()

        stateEngine.onNotificationPosted(
            IslandActivity.Notification(
                id = statusBar.key,
                packageName = pkg,
                appName = appName,
                appIcon = meta.iconBitmap,
                title = title.ifEmpty { appName },
                text = text,
                timestampMs = statusBar.postTime,
                accentColorArgb = meta.accentColorArgb,
                contentIntent = notif.contentIntent,
                actions = actions,
                isSimulated = false
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        val stateEngine = engine ?: (applicationContext as? DynamicIslandApp)?.islandStateEngine ?: return
        stateEngine.onNotificationRemoved(key)
        val removedPkg = sbn.packageName
        if ((activeController != null && removedPkg == activeController?.packageName) ||
            sbn.notification?.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
        ) {
            refreshActiveSessions()
        }
    }

    private fun resolveAppLabel(packageName: String): String {
        appLabelCache.get(packageName)?.let { return it }
        val resolved = try {
            val pm = packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }
        appLabelCache.put(packageName, resolved)
        return resolved
    }

    private fun resolveAppVisualMeta(packageName: String, notif: Notification): AppVisualMeta {
        appVisualCache.get(packageName)?.let { return it }
        val iconBitmap = try {
            val appIcon = packageManager.getApplicationIcon(packageName)
            BitmapUtils.drawableToBitmap(appIcon, maxSizePx = 96)
        } catch (_: Throwable) {
            try {
                BitmapUtils.drawableToBitmap(notif.smallIcon?.loadDrawable(this), maxSizePx = 96)
            } catch (_: Throwable) {
                null
            }
        }
        val accent = BitmapUtils.extractVibrantAccent(iconBitmap, fallbackArgb = 0xFF0A84FF)
        val meta = AppVisualMeta(iconBitmap = iconBitmap, accentColorArgb = accent)
        if (iconBitmap != null) {
            appVisualCache.put(packageName, meta)
        }
        return meta
    }

    private fun inferDirection(text: String): ManeuverDirection {
        val lower = text.lowercase()
        return when {
            lower.contains("круг") || lower.contains("кольц") || lower.contains("roundabout") ->
                ManeuverDirection.ROUNDABOUT
            lower.contains("развор") || lower.contains("u-turn") ->
                ManeuverDirection.U_TURN
            lower.contains("прибы") || lower.contains("финиш") || lower.contains("arrived") || lower.contains("destination") ->
                ManeuverDirection.ARRIVED
            lower.contains("левее") || lower.contains("slight left") || lower.contains("keep left") ->
                ManeuverDirection.SLIGHT_LEFT
            lower.contains("правее") || lower.contains("slight right") || lower.contains("keep right") ->
                ManeuverDirection.SLIGHT_RIGHT
            lower.contains("налево") || lower.contains("влево") || lower.contains("left") ->
                ManeuverDirection.LEFT
            lower.contains("направо") || lower.contains("вправо") || lower.contains("right") ->
                ManeuverDirection.RIGHT
            else -> ManeuverDirection.STRAIGHT
        }
    }

    private fun refreshActiveSessions() {
        val manager = mediaSessionManager ?: return
        try {
            val component = ComponentName(this, IslandNotificationListenerService::class.java)
            val controllers = manager.getActiveSessions(component)
            updateControllers(controllers)
        } catch (_: SecurityException) {
        }
    }

    private fun updateControllers(controllers: List<MediaController>) {
        val chosen = controllers.firstOrNull {
            val state = it.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PAUSED
        }

        if (chosen?.sessionToken != activeController?.sessionToken) {
            detachActiveController()
            activeController = chosen
            activeController?.registerCallback(controllerCallback)
        }
        pushMediaState()
    }

    private fun detachActiveController() {
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Throwable) {
        }
        activeController = null
    }

    private fun pushMediaState() {
        val stateEngine = engine ?: (applicationContext as? DynamicIslandApp)?.islandStateEngine ?: return
        val controller = activeController
        if (controller == null) {
            val current = stateEngine.uiState.value.primaryActivity
            if (current is IslandActivity.Media && !current.isSimulated) {
                stateEngine.onMediaUpdated(null)
            }
            return
        }

        val playbackState = controller.playbackState
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE
        if (stateCode == PlaybackState.STATE_NONE || stateCode == PlaybackState.STATE_STOPPED) {
            stateEngine.onMediaUpdated(null)
            return
        }

        val isEn = isEnLang(stateEngine)
        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: if (isEn) "Playing" else "Воспроизведение"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: if (isEn) "Audio" else "Аудио"
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0L } ?: 180_000L
        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val artSig = "$title|$artist|$duration|${art?.width}x${art?.height}|${art?.generationId}"
        val accent = if (artSig == lastArtSignature) {
            lastArtAccent
        } else {
            BitmapUtils.extractVibrantAccent(art, fallbackArgb = 0xFF0A84FF).also {
                lastArtSignature = artSig
                lastArtAccent = it
            }
        }
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING || stateCode == PlaybackState.STATE_BUFFERING
        val position = (playbackState?.position ?: 0L).coerceIn(0L, duration)

        stateEngine.onMediaUpdated(
            IslandActivity.Media(
                trackTitle = title,
                artist = artist,
                albumArt = art,
                accentColorArgb = accent,
                isPlaying = isPlaying,
                positionMs = position,
                durationMs = duration,
                audioDeviceName = cachedOutputDeviceName,
                isSimulated = false
            )
        )
    }

    private fun queryOutputDeviceName(): String {
        val isEn = isEnLang()
        val speakerFallback = if (isEn) "Speaker" else "Динамик"
        val headphonesFallback = if (isEn) "Headphones" else "Наушники"
        val am = audioManager ?: (getSystemService(Context.AUDIO_SERVICE) as? AudioManager) ?: return speakerFallback
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val btDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
        if (btDevice != null) {
            return btDevice.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth"
        }
        val wired = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        if (wired != null) return headphonesFallback
        return speakerFallback
    }
}
