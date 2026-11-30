package com.example.island.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioAttributes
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
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import com.example.DynamicIslandApp
import com.example.island.data.BitmapUtils
import com.example.island.engine.IslandStateEngine
import com.example.island.engine.MediaControlDelegate
import com.example.island.engine.NotificationDelegate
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
    private var cachedOutputDeviceName: String = "Speaker"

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

    private val clockPackages = setOf(
        "com.sec.android.app.clockpackage",
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.oneplus.deskclock",
        "com.miui.clock"
    )

    private val callAndTelecomPackages = setOf(
        "com.android.server.telecom",
        "com.android.phone",
        "com.android.incallui",
        "com.samsung.android.incallui",
        "com.samsung.android.dialer",
        "com.samsung.android.app.telephonyui",
        "com.google.android.dialer",
        "com.android.dialer",
        "com.miui.incallui",
        "com.oplus.incallui",
        "com.oneplus.dialer"
    )

    private val messengerVoipPackages = setOf(
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "com.viber.voip",
        "com.discord",
        "com.facebook.orca",
        "com.skype.raider",
        "us.zoom.videomeetings",
        "com.google.android.apps.meetings",
        "com.microsoft.teams",
        "org.thoughtcrime.securesms"
    )

    private val nonMusicMediaPackages = callAndTelecomPackages +
        voiceRecorderPackages +
        screenRecorderPackages +
        clockPackages +
        navigationPackages +
        setOf(
            "android",
            "com.android.systemui",
            "com.google.android.googlequicksearchbox",
            "com.samsung.android.bixby.agent"
        )

    private val nonMusicTitleKeywords = setOf(
        "playing", "audio", "sound", "unknown", "unknown title", "untitled",
        "voice message", "voice note", "audio message", "voice recording", "recording",
        "incoming call", "outgoing call", "active call", "voice call", "call",
        "голосовое сообщение", "аудиосообщение", "аудио", "звук", "запись",
        "диктофон", "звонок", "вызов", "входящий вызов", "исходящий вызов", "без названия"
    )

    private var audioModeListenerRegistered = false
    private val audioModeChangedListener =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AudioManager.OnModeChangedListener {
                refreshActiveSessions()
            }
        } else {
            null
        }

    private val distanceRegex = Regex("""\b\d+([.,]\d+)?\s*(м|км|m|km|ft|mi|yd)\b""", RegexOption.IGNORE_CASE)
    private val clockDurationRegex = Regex("""\b(\d{1,2}):(\d{2})(?::(\d{2}))?(?:[.,](\d{1,2}))?\b""")
    private val navManeuverOrEtaRegex = Regex(
        """(через|поверн|направо|налево|прямо|развор|съезд|кругов|прибыт|маршрут|остал|мин|час|turn|left|right|straight|exit|roundabout|arrive|eta|min|hr|head|continue|keep|merge)""",
        RegexOption.IGNORE_CASE
    )
    private val navExcludedKeywords = listOf(
        "офлайн", "offline", "загруз", "download", "обновл", "update",
        "поиск", "search", "выбор маршрута", "route overview", "сохран", "saved",
        "история", "history", "предпросмотр", "preview"
    )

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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && audioModeChangedListener != null) {
            try {
                audioManager?.addOnModeChangedListener(mainExecutor, audioModeChangedListener)
                audioModeListenerRegistered = true
            } catch (_: Throwable) {
            }
        }
        try {
            val component = ComponentName(this, IslandNotificationListenerService::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
            refreshActiveSessions()
        } catch (_: SecurityException) {
        }
        // Pick up already-active ongoing notifications (e.g., Samsung Clock timer/stopwatch)
        try {
            activeNotifications?.forEach { sbn ->
                val n = sbn?.notification ?: return@forEach
                if ((n.flags and Notification.FLAG_ONGOING_EVENT) != 0) {
                    onNotificationPosted(sbn)
                }
            }
        } catch (_: Throwable) {
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try {
            audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
        } catch (_: Throwable) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            audioModeListenerRegistered &&
            audioModeChangedListener != null
        ) {
            try {
                audioManager?.removeOnModeChangedListener(audioModeChangedListener)
            } catch (_: Throwable) {
            }
            audioModeListenerRegistered = false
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

        val isSpecialNonMusicMedia = pkg in nonMusicMediaPackages ||
            notif.category == Notification.CATEGORY_CALL ||
            notif.category == "stopwatch"
        if (notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true && !isSpecialNonMusicMedia) {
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
            stateEngine.onQuickShareEvent(
                title = title.ifBlank { "Quick Share" },
                subtitle = text.ifBlank { "File transfer" }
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
                packageName = pkg,
                contentIntent = notif.contentIntent,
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
                    packageName = pkg,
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
            stateEngine.onVoiceMemoUpdated(
                IslandActivity.VoiceMemo(
                    id = statusBar.key,
                    label = resolveAppLabel(pkg).ifBlank { "Voice Recorder" },
                    packageName = pkg,
                    durationSec = elapsedSec,
                    isPaused = combinedLower.contains("пауз") || combinedLower.contains("paused"),
                    stopIntent = stopAction?.actionIntent,
                    contentIntent = notif.contentIntent,
                    isSimulated = false
                )
            )
            return
        }

        val progressMax = extras?.getInt(Notification.EXTRA_PROGRESS_MAX, 0) ?: 0
        val progressVal = extras?.getInt(Notification.EXTRA_PROGRESS, 0) ?: 0
        val isIndeterminate = extras?.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false) ?: false
        val hasProgress = progressMax > 0 || isIndeterminate

        // Check Google Maps, Yandex Maps / Navigator, Waze, 2GIS turn-by-turn navigation notifications
        val isNavigationApp = pkg in navigationPackages ||
            notif.category == Notification.CATEGORY_NAVIGATION
        if (isNavigationApp) {
            val combined = "$title $text $subText"
            val hasExcludedKeyword = navExcludedKeywords.any { combinedLower.contains(it) }
            val hasDistance = distanceRegex.containsMatchIn(combined)
            val isActiveTurnByTurn = isOngoing &&
                !hasExcludedKeyword &&
                !hasProgress &&
                (hasDistance || (notif.category == Notification.CATEGORY_NAVIGATION &&
                    navManeuverOrEtaRegex.containsMatchIn(combined)))
            if (!isActiveTurnByTurn) {
                stateEngine.onNotificationRemoved(statusBar.key)
                if (isOngoing && !hasProgress) {
                    return
                }
            } else {
                val distanceMatch = distanceRegex.find(combined)?.value ?: "Route"
                val instruction = text.ifBlank { title }.ifBlank { "Follow route" }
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
        }

        // Check for real Download / File Progress notifications
        if (hasProgress) {
            val appName = resolveAppLabel(pkg)
            if (progressMax > 0 && progressVal >= progressMax) {
                stateEngine.onDownloadCompleted(statusBar.key, title.ifEmpty { appName })
            } else {
                val meta = resolveAppVisualMeta(pkg, notif)
                stateEngine.onDownloadProgressUpdated(
                    IslandActivity.DownloadProgress(
                        id = statusBar.key,
                        appName = appName,
                        packageName = pkg,
                        title = title.ifEmpty { appName },
                        subtitle = text.ifEmpty { "Downloading..." },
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

        // Check for real Clock / Countdown Timer & Stopwatch notifications (Google + Samsung One UI Clock)
        val isClockPackage = pkg in clockPackages ||
            pkg.contains("deskclock") ||
            pkg.contains("clockpackage") ||
            pkg.contains(".clock") ||
            notif.category == "stopwatch" ||
            (notif.category == Notification.CATEGORY_ALARM &&
                extras?.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) == true)
        val usesChronometer = extras?.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) == true
        val chronometerCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            extras?.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false) == true
        } else {
            false
        }
        if (isClockPackage) {
            val handledClock = handleClockNotification(
                statusBar = statusBar,
                notif = notif,
                pkg = pkg,
                title = title,
                text = text,
                subText = subText,
                isOngoing = isOngoing,
                usesChronometer = usesChronometer,
                chronometerCountDown = chronometerCountDown,
                stateEngine = stateEngine
            )
            if (handledClock) return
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

    private data class RemoteClockSnapshot(
        val texts: List<String>,
        val chronometerBaseMs: Long?,
        val chronometerCountDown: Boolean?
    )

    private fun extractRemoteClockSnapshot(pkg: String, notif: Notification): RemoteClockSnapshot {
        val remoteCandidates = listOfNotNull(
            notif.bigContentView,
            notif.contentView,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) notif.headsUpContentView else null
        )
        if (remoteCandidates.isEmpty()) {
            return RemoteClockSnapshot(emptyList(), null, null)
        }
        val texts = mutableListOf<String>()
        var baseMs: Long? = null
        var isCountDown: Boolean? = null

        val pkgCtx = runCatching {
            createPackageContext(pkg, Context.CONTEXT_IGNORE_SECURITY)
        }.getOrNull() ?: return RemoteClockSnapshot(emptyList(), null, null)

        for (rv: RemoteViews in remoteCandidates) {
            try {
                val root = rv.apply(pkgCtx, FrameLayout(pkgCtx))
                val stack = ArrayDeque<View>()
                stack.addLast(root)
                while (stack.isNotEmpty()) {
                    val v = stack.removeLast()
                    when (v) {
                        is Chronometer -> {
                            if (baseMs == null) {
                                baseMs = v.base
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    isCountDown = v.isCountDown
                                }
                            }
                            v.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(texts::add)
                        }
                        is TextView -> {
                            v.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(texts::add)
                        }
                    }
                    if (v is ViewGroup) {
                        for (i in 0 until v.childCount) {
                            stack.addLast(v.getChildAt(i))
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
        return RemoteClockSnapshot(
            texts = texts.distinct(),
            chronometerBaseMs = baseMs,
            chronometerCountDown = isCountDown
        )
    }

    private fun parseClockDurationMs(candidates: List<String>): Long? {
        for (raw in candidates) {
            val lower = raw.lowercase()
            if (lower.contains("am") || lower.contains("pm")) continue
            val match = clockDurationRegex.find(raw) ?: continue
            val g1 = match.groupValues[1].toLongOrNull() ?: continue
            val g2 = match.groupValues[2].toLongOrNull() ?: continue
            val g3 = match.groupValues[3].toLongOrNull()
            val millis = if (g3 != null) {
                (g1 * 3600L + g2 * 60L + g3) * 1000L
            } else {
                (g1 * 60L + g2) * 1000L
            }
            return millis
        }
        return null
    }

    private fun handleClockNotification(
        statusBar: StatusBarNotification,
        notif: Notification,
        pkg: String,
        title: String,
        text: String,
        subText: String,
        isOngoing: Boolean,
        usesChronometer: Boolean,
        chronometerCountDown: Boolean,
        stateEngine: IslandStateEngine
    ): Boolean {
        val remoteSnapshot = extractRemoteClockSnapshot(pkg, notif)
        val channelLower = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notif.channelId.orEmpty().lowercase()
        } else {
            ""
        }
        val tickerText = notif.tickerText?.toString()?.trim().orEmpty()
        val textCandidates = (remoteSnapshot.texts + listOf(text, title, subText, tickerText))
            .filter { it.isNotBlank() }
        val statusTextLower = textCandidates.joinToString(" ").lowercase()
        val actionsLower = notif.actions
            ?.mapNotNull { it.title?.toString()?.trim()?.lowercase()?.takeIf { t -> t.isNotEmpty() } }
            .orEmpty()

        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val remoteBase = remoteSnapshot.chronometerBaseMs

        val isTimerHint = (usesChronometer && chronometerCountDown) ||
            remoteSnapshot.chronometerCountDown == true ||
            channelLower.contains("timer") ||
            statusTextLower.contains("таймер") ||
            statusTextLower.contains("timer") ||
            actionsLower.any {
                it.contains("+1") || it.contains("+ 1") || it.contains("перезапуск") || it.contains("restart")
            } ||
            (remoteBase != null && remoteBase > nowElapsed + 500L)

        val isStopwatchHint = !isTimerHint && (
            notif.category == "stopwatch" ||
                channelLower.contains("stopwatch") ||
                statusTextLower.contains("секундомер") ||
                statusTextLower.contains("stopwatch") ||
                actionsLower.any { it.contains("круг") || it.contains("lap") || it.contains("сброс") || it.contains("reset") } ||
                (usesChronometer && !chronometerCountDown && isOngoing && !channelLower.contains("alarm")) ||
                (remoteSnapshot.chronometerCountDown == false && remoteBase != null && remoteBase <= nowElapsed)
            )

        if (!isTimerHint && !isStopwatchHint) {
            return false
        }
        if (channelLower.contains("alarm") && !isTimerHint && !isStopwatchHint) {
            return false
        }

        val hasResumeAction = actionsLower.any {
            it.contains("продолж") || it.contains("возобнов") ||
                it.contains("resume") || it.contains("continue") ||
                it.contains("старт") || it.contains("start")
        }
        val hasPauseAction = actionsLower.any {
            it.contains("пауза") || it.contains("pause")
        }
        val textSaysPaused = statusTextLower.contains("пауза") ||
            statusTextLower.contains("paused") ||
            statusTextLower.contains("приостанов")

        if (isTimerHint) {
            val isRingingOrExpired = statusTextLower.contains("время вышло") ||
                statusTextLower.contains("time's up") ||
                statusTextLower.contains("times up") ||
                actionsLower.any { it == "откл." || it == "отклонить" || it == "dismiss" }
            if (isRingingOrExpired) {
                stateEngine.onNotificationRemoved(statusBar.key)
                return isOngoing
            }
            if (!isOngoing && !usesChronometer && remoteBase == null && !hasResumeAction) {
                return false
            }

            val isPaused = when {
                hasResumeAction && !hasPauseAction -> true
                hasPauseAction -> false
                else -> textSaysPaused
            }

            val remainingMs: Long? = when {
                !isPaused && usesChronometer && chronometerCountDown && notif.`when` > nowWall ->
                    (notif.`when` - nowWall).coerceAtLeast(1000L)
                !isPaused && remoteBase != null && remoteBase > nowElapsed ->
                    (remoteBase - nowElapsed).coerceAtLeast(1000L)
                else -> parseClockDurationMs(textCandidates)
            }

            if (remainingMs == null || (!isPaused && remainingMs <= 0L)) {
                return false
            }

            stateEngine.onRealTimerDetected(
                IslandActivity.Timer(
                    id = statusBar.key,
                    label = "Timer",
                    packageName = pkg,
                    remainingMs = if (isPaused) remainingMs.coerceAtLeast(0L) else remainingMs.coerceAtLeast(1000L),
                    totalMs = remainingMs.coerceAtLeast(1000L),
                    isPaused = isPaused,
                    contentIntent = notif.contentIntent,
                    isSimulated = false
                )
            )
            return true
        }

        if (!isOngoing) return false

        val isRunning = when {
            hasResumeAction && !hasPauseAction -> false
            hasPauseAction -> true
            else -> !textSaysPaused
        }

        val elapsedMs: Long = when {
            isRunning && usesChronometer && !chronometerCountDown && notif.`when` in 1L..nowWall ->
                (nowWall - notif.`when`).coerceAtLeast(0L)
            isRunning && remoteBase != null && remoteBase <= nowElapsed ->
                (nowElapsed - remoteBase).coerceAtLeast(0L)
            else -> parseClockDurationMs(textCandidates) ?: 0L
        }

        stateEngine.onRealStopwatchDetected(
            IslandActivity.Stopwatch(
                id = statusBar.key,
                label = "Stopwatch",
                packageName = pkg,
                elapsedMs = elapsedMs,
                isRunning = isRunning,
                contentIntent = notif.contentIntent,
                isSimulated = false
            ),
            showFlash = true
        )
        return true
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

    private fun isNonMusicPackage(pkg: String): Boolean {
        if (pkg in nonMusicMediaPackages) return true
        val lower = pkg.lowercase()
        return lower.contains("incallui") ||
            lower.contains("telecom") ||
            lower.contains("dialer") ||
            lower.contains("telephony") ||
            lower.contains("voicenote") ||
            lower.contains("soundrecorder") ||
            lower.contains("voicerecorder") ||
            lower.contains("clockpackage") ||
            lower.contains("deskclock") ||
            lower.contains("ringtone")
    }

    private fun isCallAudioModeActive(): Boolean {
        val mode = runCatching { audioManager?.mode }.getOrNull()
        if (mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
        ) {
            return true
        }
        val stateEngine = engine ?: (applicationContext as? DynamicIslandApp)?.islandStateEngine
        return stateEngine?.uiState?.value?.activeActivities?.any {
            it is IslandActivity.Call && !it.isSimulated
        } == true
    }

    private fun isEligibleMusicController(controller: MediaController): Boolean {
        val stateCode = controller.playbackState?.state ?: PlaybackState.STATE_NONE
        if (stateCode == PlaybackState.STATE_NONE || stateCode == PlaybackState.STATE_STOPPED) {
            return false
        }

        val pkg = controller.packageName
        if (isNonMusicPackage(pkg)) return false

        val usage = controller.playbackInfo?.audioAttributes?.usage
        if (usage == AudioAttributes.USAGE_VOICE_COMMUNICATION ||
            usage == AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING ||
            usage == AudioAttributes.USAGE_NOTIFICATION_RINGTONE ||
            usage == AudioAttributes.USAGE_ALARM ||
            usage == AudioAttributes.USAGE_NOTIFICATION ||
            usage == AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_REQUEST ||
            usage == AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT ||
            usage == AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_DELAYED ||
            usage == AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE ||
            usage == AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY ||
            usage == AudioAttributes.USAGE_ASSISTANT
        ) {
            return false
        }

        val metadata = controller.metadata ?: return false
        val rawTitle = (metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE))
            ?.trim().orEmpty()
        if (rawTitle.isBlank()) return false

        val rawArtist = (metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE))
            ?.trim().orEmpty()
        val rawAlbum = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM)?.trim().orEmpty()
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)
        val hasArt = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) != null ||
            metadata.getBitmap(MediaMetadata.METADATA_KEY_ART) != null ||
            metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON) != null

        val titleLower = rawTitle.lowercase()
        val artistLower = rawArtist.lowercase()

        if (titleLower in nonMusicTitleKeywords) return false
        if (artistLower.contains("voice message") ||
            artistLower.contains("audio message") ||
            artistLower.contains("голосовое сообщение") ||
            artistLower.contains("аудиосообщение") ||
            artistLower.contains("incoming call") ||
            artistLower.contains("входящий вызов")
        ) {
            return false
        }

        // During a phone/VoIP call, ignore messenger/VoIP sessions and unverified non-music audio
        if (isCallAudioModeActive()) {
            if (pkg in messengerVoipPackages) return false
            if (rawArtist.isBlank() && rawAlbum.isBlank() && !hasArt) return false
        }

        // Ignore generic app-name or short non-music sound effects without track metadata
        val appLabel = resolveAppLabel(pkg)
        if (rawTitle.equals(appLabel, ignoreCase = true) && rawArtist.isBlank() && duration <= 0L) {
            return false
        }
        if (rawArtist.isBlank() && rawAlbum.isBlank() && !hasArt && duration < 5_000L) {
            return false
        }

        return true
    }

    private fun updateControllers(controllers: List<MediaController>) {
        val eligible = controllers.filter(::isEligibleMusicController)
        val chosen = eligible.firstOrNull {
            val state = it.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        } ?: eligible.firstOrNull {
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
        if (controller == null || !isEligibleMusicController(controller)) {
            if (controller != null) {
                detachActiveController()
            }
            val current = stateEngine.uiState.value.primaryActivity
            val anyRealMedia = stateEngine.uiState.value.activeActivities.any {
                it is IslandActivity.Media && !it.isSimulated
            }
            if ((current is IslandActivity.Media && !current.isSimulated) || anyRealMedia) {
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

        val metadata = controller.metadata ?: return
        val title = (metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE))
            ?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val appLabel = resolveAppLabel(controller.packageName)
        val artist = (metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM))
            ?.trim()?.takeIf { it.isNotEmpty() } ?: appLabel
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).takeIf { it > 0L } ?: 180_000L
        val art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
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
                packageName = controller.packageName,
                contentIntent = controller.sessionActivity,
                isSimulated = false
            )
        )
    }

    private fun queryOutputDeviceName(): String {
        val speakerFallback = "Speaker"
        val headphonesFallback = "Headphones"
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
