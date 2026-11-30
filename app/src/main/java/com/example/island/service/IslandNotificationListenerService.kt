package com.example.island.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import android.view.ContextThemeWrapper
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
import com.example.island.model.CallStatus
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

    private data class VerifiedMediaSession(
        val packageName: String,
        val lastAudibleAtRealtimeMs: Long
    )

    private val appLabelCache = LruCache<String, String>(64)
    private val appVisualCache = LruCache<String, AppVisualMeta>(48)
    private val launchablePackageCache = LruCache<String, Boolean>(64)
    private val verifiedPlayingSessions = LinkedHashMap<MediaSession.Token, VerifiedMediaSession>()
    private val pendingAudioVerifyRunnable = Runnable { refreshActiveSessions() }
    private var activeScreenRecPkg: String? = null
    private var activeVoiceMemoPkg: String? = null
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
        "com.samsung.android.app.voicenote",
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
        "com.sec.android.app.screenrecorder",
        "com.samsung.android.app.screenrecorder",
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
            "com.android.bluetooth",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.google.android.googlequicksearchbox",
            "com.google.android.projection.gearhead",
            "com.samsung.android.bixby.agent",
            "com.samsung.android.bixby.service",
            "com.samsung.android.mdx",
            "com.samsung.android.mdx.quickboard",
            "com.samsung.android.mdx.kit",
            "com.samsung.android.smartmirroring",
            "com.samsung.android.audiomirroring",
            "com.samsung.android.oneconnect",
            "com.samsung.android.app.routines",
            "com.samsung.android.app.aodservice",
            "com.samsung.android.soundassistant",
            "com.sec.android.app.soundalive",
            "com.samsung.android.app.soundpicker",
            "com.samsung.android.app.watchmanager",
            "com.samsung.accessory",
            "com.android.providers.media",
            "com.android.providers.media.module",
            "com.google.android.providers.media.module",
            "com.google.android.apps.chromecast.app",
            "com.google.android.as",
            "com.google.android.tts",
            "com.samsung.SMT"
        )

    private val nonMusicTitleKeywords = setOf(
        "playing", "audio", "sound", "music", "media", "soundtrack",
        "unknown", "unknown title", "unknown artist", "<unknown>", "untitled", "no title", "none", "null",
        "voice message", "voice note", "audio message", "voice recording", "recording",
        "incoming call", "outgoing call", "active call", "voice call", "call",
        "notification", "ringtone",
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

    private var audioPlaybackCallbackRegistered = false
    private val audioPlaybackCallback =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                    mainHandler.removeCallbacks(pendingAudioVerifyRunnable)
                    mainHandler.post { refreshActiveSessions() }
                }
            }
        } else {
            null
        }

    private data class NavCandidate(
        val key: String,
        val nav: IslandActivity.Navigation,
        val score: Int
    )

    private val activeNavCandidates = LinkedHashMap<String, NavCandidate>()
    private var activeNavKey: String? = null

    private val distanceRegex = Regex("""\b\d+([.,]\d+)?\s*(м|км|m|km|ft|mi|yd)\b""", RegexOption.IGNORE_CASE)
    private val etaLineRegex = Regex(
        """(\b\d+\s*(мин|ч|час|сек|min|hr|hrs|h|sec)\b|\b\d{1,2}:\d{2}\b|прибыт|arrive|eta)""",
        RegexOption.IGNORE_CASE
    )
    private val hazardLineRegex = Regex(
        """(камера|радар|дтп|авар|пробк|огранич|превыш|парков|заправ|азс|camera|radar|speed|accident|traffic|parking|fuel)""",
        RegexOption.IGNORE_CASE
    )
    private val clockDurationRegex = Regex("""\b(\d{1,2}):(\d{2})(?::(\d{2}))?(?:[.,](\d{1,2}))?\b""")
    private val wallClockPhraseRegex = Regex("""\b(?:в|at|до|until)\s+\d{1,2}:\d{2}\b""", RegexOption.IGNORE_CASE)
    private val hoursWordRegex = Regex("""(\d+)\s*(?:ч|час\p{L}*|h|hr|hrs|hour\p{L}*)\b""", RegexOption.IGNORE_CASE)
    private val minsWordRegex = Regex("""(\d+)\s*(?:м|мин\p{L}*|m|min|mins|minute\p{L}*)\b""", RegexOption.IGNORE_CASE)
    private val secsWordRegex = Regex("""(\d+)\s*(?:с|сек\p{L}*|s|sec|secs|second\p{L}*)\b""", RegexOption.IGNORE_CASE)
    private val navManeuverOrEtaRegex = Regex(
        """(через|поверн|направо|налево|прямо|развор|съезд|кругов|держитесь|turn|left|right|straight|exit|roundabout|head|continue|keep|merge|ramp|fork)""",
        RegexOption.IGNORE_CASE
    )
    private val navExcludedKeywords = listOf(
        "офлайн", "offline", "загруз", "download", "обновл", "update",
        "поиск", "search", "выбор маршрута", "route overview", "сохран", "saved",
        "история", "history", "предпросмотр", "preview", "местоположен", "location",
        "спутник", "gps", "поделиться", "share", "камера", "радар", "дтп",
        "парков", "parking", "азс", "заправ", "fuel", "пробк", "traffic",
        "более быстр", "faster route", "альтернатив", "режим вождения", "driving mode",
        "карта загруж", "оценка", "отзыв", "review"
    )
    private val navExcludedChannels = listOf(
        "location", "background", "offline", "promo", "traffic", "alert",
        "weather", "parking", "update", "download", "social", "feedback"
    )
    private val navEndedKeywords = listOf(
        "вы прибыли", "вы достигли", "пункт назначения", "arrived at", "you have arrived",
        "navigation ended", "маршрут заверш"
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioPlaybackCallback != null) {
            try {
                audioManager?.registerAudioPlaybackCallback(audioPlaybackCallback, mainHandler)
                audioPlaybackCallbackRegistered = true
            } catch (_: Throwable) {
            }
        }
        try {
            val component = ComponentName(this, IslandNotificationListenerService::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
            refreshActiveSessions()
        } catch (_: SecurityException) {
        }
        // Pick up already-active ongoing/foreground-service/clock/recorder notifications
        try {
            activeNotifications?.forEach { sbn ->
                val n = sbn?.notification ?: return@forEach
                val pkg = sbn.packageName
                val isOngoingOrService = (n.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE)) != 0
                if (isOngoingOrService ||
                    n.category == Notification.CATEGORY_CALL ||
                    pkg in callAndTelecomPackages ||
                    isClockPackageName(pkg) ||
                    isScreenRecorderPackage(pkg) ||
                    isVoiceRecorderPackage(pkg) ||
                    pkg in navigationPackages ||
                    n.category == Notification.CATEGORY_NAVIGATION ||
                    n.category == "stopwatch" ||
                    n.category == "timer"
                ) {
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            audioPlaybackCallbackRegistered &&
            audioPlaybackCallback != null
        ) {
            try {
                audioManager?.unregisterAudioPlaybackCallback(audioPlaybackCallback)
            } catch (_: Throwable) {
            }
            audioPlaybackCallbackRegistered = false
        }
        mainHandler.removeCallbacks(pendingAudioVerifyRunnable)
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Throwable) {
        }
        appLabelCache.evictAll()
        appVisualCache.evictAll()
        launchablePackageCache.evictAll()
        verifiedPlayingSessions.clear()
        activeScreenRecPkg = null
        activeVoiceMemoPkg = null
        activeNavCandidates.clear()
        activeNavKey = null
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

        val isSpecialNonMusicMedia = isNonMusicPackage(pkg) ||
            notif.category == Notification.CATEGORY_CALL ||
            notif.category == "stopwatch" ||
            notif.category == "timer"
        if (notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true && !isSpecialNonMusicMedia) {
            refreshActiveSessions()
            return
        }

        val extras = notif.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigTitle = extras?.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim().orEmpty()
        val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val infoText = extras?.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()?.trim().orEmpty()
        val summaryText = extras?.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim().orEmpty()
        val textLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .orEmpty()
        val tickerText = notif.tickerText?.toString()?.trim().orEmpty()
        val channelLower = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notif.channelId.orEmpty().lowercase()
        } else {
            ""
        }
        val actionsLower = notif.actions
            ?.mapNotNull { it.title?.toString()?.trim()?.lowercase()?.takeIf { t -> t.isNotEmpty() } }
            .orEmpty()
        val combinedLower = (listOf(title, bigTitle, text, subText, infoText, summaryText, tickerText) + textLines)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .lowercase()
        val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val isServiceOrOngoing = isOngoing || (notif.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        val usesChronometer = extras?.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) == true
        val chronometerCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            extras?.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false) == true ||
                extras?.getBoolean("android.chronometerCountDown", false) == true
        } else {
            false
        }

        // Intercept real Telecom/Dialer & VoIP calls before generic notification handling
        val extractedCall = extractCallActivityIfCallNotification(
            statusBar = statusBar,
            notif = notif,
            pkg = pkg,
            title = title,
            bigTitle = bigTitle,
            text = text,
            subText = subText,
            infoText = infoText,
            summaryText = summaryText,
            textLines = textLines,
            tickerText = tickerText,
            channelLower = channelLower,
            actionsLower = actionsLower,
            combinedLower = combinedLower,
            isServiceOrOngoing = isServiceOrOngoing,
            usesChronometer = usesChronometer,
            chronometerCountDown = chronometerCountDown
        )
        if (extractedCall != null) {
            stateEngine.onCallNotificationUpdated(extractedCall)
            return
        }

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

        // Check Screen Recording active ongoing/foreground-service notification (including Samsung SmartCapture / One UI)
        val isScreenRecPkg = isScreenRecorderPackage(pkg)
        if (isScreenRecPkg || pkg == "com.android.systemui") {
            val remoteSnap = extractRemoteClockSnapshot(pkg, notif)
            val allScreenRecTexts = (listOf(title, bigTitle, text, subText, infoText, summaryText, tickerText) +
                textLines + remoteSnap.texts + collectExtraStrings(extras))
                .filter { it.isNotBlank() }
                .distinct()
            val fullScreenRecLower = allScreenRecTexts.joinToString(" ").lowercase()
            val isSavedOrScreenshot = fullScreenRecLower.contains("скриншот") ||
                fullScreenRecLower.contains("screenshot") ||
                fullScreenRecLower.contains("снимок экрана сохран") ||
                fullScreenRecLower.contains("снимок сохран") ||
                fullScreenRecLower.contains("запись сохранен") ||
                fullScreenRecLower.contains("запись экрана сохранен") ||
                fullScreenRecLower.contains("recording saved") ||
                fullScreenRecLower.contains("нажмите для просмотра") ||
                fullScreenRecLower.contains("tap to view")
            val hasScreenRecSignal = fullScreenRecLower.contains("запись экрана") ||
                fullScreenRecLower.contains("запись видео с экрана") ||
                fullScreenRecLower.contains("идет запись") ||
                fullScreenRecLower.contains("идёт запись") ||
                fullScreenRecLower.contains("screen recording") ||
                fullScreenRecLower.contains("recording screen") ||
                fullScreenRecLower.contains("screen recorder") ||
                channelLower.contains("screen_record") ||
                channelLower.contains("screenrecord") ||
                channelLower.contains("screen_rec") ||
                (isScreenRecPkg && (channelLower.contains("record") ||
                    actionsLower.any {
                        it.contains("стоп") || it.contains("останов") || it.contains("stop") ||
                            it.contains("пауза") || it.contains("pause")
                    } ||
                    remoteSnap.chronometerBaseMs != null ||
                    usesChronometer ||
                    isServiceOrOngoing))
            val isActiveScreenRec = !isSavedOrScreenshot &&
                hasScreenRecSignal &&
                (isServiceOrOngoing || remoteSnap.chronometerBaseMs != null || usesChronometer)

            if (isActiveScreenRec) {
                val stopAction = notif.actions?.firstOrNull {
                    val t = it.title?.toString()?.lowercase().orEmpty()
                    t.contains("стоп") || t.contains("останов") || t.contains("stop")
                }
                val elapsedSec = resolveElapsedSeconds(
                    notif = notif,
                    remoteBase = remoteSnap.chronometerBaseMs,
                    textCandidates = allScreenRecTexts
                )
                activeScreenRecPkg = pkg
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
            } else if (isScreenRecPkg && activeScreenRecPkg == pkg && isSavedOrScreenshot) {
                activeScreenRecPkg = null
                stateEngine.onScreenRecordingUpdated(null)
            }
        }

        // Check Voice Memo / Dictaphone ongoing/foreground-service notification (including Samsung Voice Recorder)
        val isVoiceRecPkg = isVoiceRecorderPackage(pkg)
        val voiceRecHeuristic = isServiceOrOngoing && (
            combinedLower.contains("диктофон") ||
                combinedLower.contains("запись голоса") ||
                combinedLower.contains("voice memo") ||
                combinedLower.contains("voice recorder")
            )
        if (isVoiceRecPkg || voiceRecHeuristic) {
            val remoteSnap = extractRemoteClockSnapshot(pkg, notif)
            val allVoiceTexts = (listOf(title, bigTitle, text, subText, infoText, summaryText, tickerText) +
                textLines + remoteSnap.texts + collectExtraStrings(extras))
                .filter { it.isNotBlank() }
                .distinct()
            val fullVoiceLower = allVoiceTexts.joinToString(" ").lowercase()
            val isSavedOrFinished = fullVoiceLower.contains("сохранен") ||
                fullVoiceLower.contains("saved") ||
                fullVoiceLower.contains("запись завершена") ||
                fullVoiceLower.contains("recording completed")
            val isPlaybackOnly = !fullVoiceLower.contains("запис") &&
                !fullVoiceLower.contains("record") &&
                (fullVoiceLower.contains("воспроизвед") ||
                    fullVoiceLower.contains("playing") ||
                    extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true)
            val hasVoiceRecSignal = !isSavedOrFinished && !isPlaybackOnly && (
                fullVoiceLower.contains("запис") ||
                    fullVoiceLower.contains("record") ||
                    fullVoiceLower.contains("диктофон") ||
                    fullVoiceLower.contains("voice") ||
                    fullVoiceLower.contains("пауз") ||
                    fullVoiceLower.contains("pause") ||
                    fullVoiceLower.contains("приостанов") ||
                    channelLower.contains("record") ||
                    channelLower.contains("voice") ||
                    channelLower.contains("memo") ||
                    channelLower.contains("ongoing") ||
                    actionsLower.any {
                        it.contains("стоп") || it.contains("останов") || it.contains("сохран") ||
                            it.contains("пауз") || it.contains("возобнов") || it.contains("продолж") ||
                            it.contains("stop") || it.contains("save") || it.contains("pause") || it.contains("resume")
                    } ||
                    remoteSnap.chronometerBaseMs != null ||
                    usesChronometer ||
                    isServiceOrOngoing
                )

            if (hasVoiceRecSignal && (isServiceOrOngoing || remoteSnap.chronometerBaseMs != null || usesChronometer)) {
                val stopAction = notif.actions?.firstOrNull {
                    val t = it.title?.toString()?.lowercase().orEmpty()
                    t.contains("стоп") || t.contains("останов") || t.contains("сохран") || t.contains("stop") || t.contains("save")
                }
                val hasResume = actionsLower.any {
                    it.contains("возобнов") || it.contains("продолж") || it.contains("resume") || it.contains("continue")
                }
                val hasPause = actionsLower.any { it.contains("пауз") || it.contains("pause") }
                val isPaused = (hasResume && !hasPause) ||
                    fullVoiceLower.contains("пауз") ||
                    fullVoiceLower.contains("paused") ||
                    fullVoiceLower.contains("приостанов")
                val elapsedSec = resolveElapsedSeconds(
                    notif = notif,
                    remoteBase = remoteSnap.chronometerBaseMs,
                    textCandidates = allVoiceTexts
                )
                activeVoiceMemoPkg = pkg
                stateEngine.onVoiceMemoUpdated(
                    IslandActivity.VoiceMemo(
                        id = statusBar.key,
                        label = resolveAppLabel(pkg).ifBlank { "Voice Recorder" },
                        packageName = pkg,
                        durationSec = elapsedSec,
                        isPaused = isPaused,
                        stopIntent = stopAction?.actionIntent,
                        contentIntent = notif.contentIntent,
                        isSimulated = false
                    )
                )
                return
            } else if (isVoiceRecPkg && activeVoiceMemoPkg == pkg && isSavedOrFinished) {
                activeVoiceMemoPkg = null
                stateEngine.onVoiceMemoUpdated(null, showSavedToast = true)
            }
        }

        val progressMax = extras?.getInt(Notification.EXTRA_PROGRESS_MAX, 0) ?: 0
        val progressVal = extras?.getInt(Notification.EXTRA_PROGRESS, 0) ?: 0
        val isIndeterminate = extras?.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false) ?: false
        val hasProgress = progressMax > 0 || isIndeterminate

        // Check Google Maps, Yandex Maps / Navigator, Waze, 2GIS turn-by-turn navigation notifications
        val isNavigationApp = pkg in navigationPackages ||
            notif.category == Notification.CATEGORY_NAVIGATION
        if (isNavigationApp) {
            val handledNav = handleNavigationNotification(
                statusBar = statusBar,
                notif = notif,
                pkg = pkg,
                title = title,
                text = text,
                subText = subText,
                isOngoing = isOngoing,
                hasProgress = hasProgress,
                stateEngine = stateEngine
            )
            if (handledNav) return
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
        val isClockPackage = isClockPackageName(pkg) ||
            notif.category == "stopwatch" ||
            notif.category == "timer" ||
            (notif.category == Notification.CATEGORY_ALARM && usesChronometer)
        if (isClockPackage) {
            val handledClock = handleClockNotification(
                statusBar = statusBar,
                notif = notif,
                pkg = pkg,
                title = title,
                bigTitle = bigTitle,
                text = text,
                subText = subText,
                infoText = infoText,
                summaryText = summaryText,
                textLines = textLines,
                isOngoing = isOngoing,
                isServiceOrOngoing = isServiceOrOngoing,
                usesChronometer = usesChronometer,
                chronometerCountDown = chronometerCountDown,
                stateEngine = stateEngine
            )
            if (handledClock) return
        }

        if (isServiceOrOngoing || notif.category == Notification.CATEGORY_CALL) {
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
        if (activeNavCandidates.remove(key) != null) {
            publishBestNavigationCandidate(stateEngine, removedKey = key)
        }
        stateEngine.onCallNotificationRemoved(key)
        stateEngine.onNotificationRemoved(key)
        val removedPkg = sbn.packageName
        if (removedPkg == activeScreenRecPkg) activeScreenRecPkg = null
        if (removedPkg == activeVoiceMemoPkg) activeVoiceMemoPkg = null
        val (activeMediaTokens, activeMediaPkgs) = getActiveMediaNotificationInfo()
        if (removedPkg !in activeMediaPkgs) {
            verifiedPlayingSessions.entries.removeAll { it.value.packageName == removedPkg }
        } else {
            verifiedPlayingSessions.entries.removeAll { (token, meta) ->
                meta.packageName == removedPkg &&
                    token !in activeMediaTokens &&
                    activeController?.sessionToken != token
            }
        }
        if ((activeController != null && removedPkg == activeController?.packageName) ||
            sbn.notification?.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
        ) {
            refreshActiveSessions()
        }
    }

    private fun handleNavigationNotification(
        statusBar: StatusBarNotification,
        notif: Notification,
        pkg: String,
        title: String,
        text: String,
        subText: String,
        isOngoing: Boolean,
        hasProgress: Boolean,
        stateEngine: IslandStateEngine
    ): Boolean {
        val channelLower = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notif.channelId.orEmpty().lowercase()
        } else {
            ""
        }
        val remoteTexts = extractRemoteClockSnapshot(pkg, notif).texts
        val orderedFields = (listOf(title, text) + remoteTexts + listOf(subText))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val combinedText = orderedFields.joinToString(" ")
        val combinedLower = combinedText.lowercase()
        val actionsLower = notif.actions
            ?.mapNotNull { it.title?.toString()?.trim()?.lowercase()?.takeIf { t -> t.isNotEmpty() } }
            .orEmpty()

        val hasEnded = navEndedKeywords.any { combinedLower.contains(it) }
        val hasExcludedChannel = navExcludedChannels.any { channelLower.contains(it) }
        val hasExcludedKeyword = navExcludedKeywords.any { combinedLower.contains(it) }
        val hasExitAction = actionsLower.any {
            it.contains("выход") || it.contains("заверш") || it.contains("останов") ||
                it.contains("стоп") || it.contains("exit") || it.contains("stop") || it.contains("end")
        }
        val isNavCategory = notif.category == Notification.CATEGORY_NAVIGATION
        val isNavChannel = channelLower.contains("nav") ||
            channelLower.contains("маршрут") ||
            channelLower.contains("навигац")

        val turnDistance = extractTurnDistance(title, text, subText, remoteTexts)
        val hasManeuverWord = navManeuverOrEtaRegex.containsMatchIn(combinedText)

        val isActiveTurnByTurn = isOngoing &&
            !hasProgress &&
            !hasEnded &&
            !hasExcludedChannel &&
            !hasExcludedKeyword &&
            (isNavCategory || hasExitAction || isNavChannel || (turnDistance != null && hasManeuverWord))

        if (!isActiveTurnByTurn) {
            val wasCandidate = activeNavCandidates.remove(statusBar.key) != null
            if (wasCandidate) {
                publishBestNavigationCandidate(stateEngine, removedKey = statusBar.key)
            } else {
                stateEngine.onNotificationRemoved(statusBar.key)
            }
            // Prevent ongoing GPS/tile/preview notifications from Maps from leaking into Downloads or toast spam
            return isOngoing || hasProgress || hasExcludedChannel || hasEnded
        }

        val etaText = orderedFields.firstOrNull { etaLineRegex.containsMatchIn(it) }
            ?: subText.takeIf { it.isNotBlank() && it != turnDistance }.orEmpty()

        val instruction = orderedFields.firstOrNull { line ->
            line != turnDistance &&
                line != etaText &&
                !hazardLineRegex.containsMatchIn(line)
        } ?: text.ifBlank { title }.ifBlank { "Follow route" }

        val resolvedDistance = turnDistance ?: "On route"

        // Never fall back to smallIcon (which is the generic Maps pin/logo).
        // Only use largeIcon for Google Maps / Waze when it carries a genuine turn arrow bitmap.
        val supportsLargeTurnBitmap = pkg == "com.google.android.apps.maps" || pkg == "com.waze"
        val maneuverBitmap = if (supportsLargeTurnBitmap && isNavCategory) {
            try {
                notif.getLargeIcon()?.loadDrawable(this)?.let { drawable ->
                    BitmapUtils.drawableToBitmap(drawable, maxSizePx = 96)
                        ?.let(BitmapUtils::ensureVisibleOnDark)
                }
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }

        val isYandex = pkg.contains("yandex")
        val navAccent = if (isYandex) 0xFFFF3B30 else 0xFF30D158

        val directionSource = if (navManeuverOrEtaRegex.containsMatchIn(instruction)) {
            instruction
        } else {
            orderedFields.filterNot { it == etaText || hazardLineRegex.containsMatchIn(it) }.joinToString(" ")
        }

        val nav = IslandActivity.Navigation(
            id = statusBar.key,
            appName = resolveAppLabel(pkg),
            packageName = pkg,
            distanceText = resolvedDistance,
            instruction = instruction,
            etaText = etaText,
            direction = inferDirection(directionSource),
            maneuverIcon = maneuverBitmap,
            accentColorArgb = navAccent,
            contentIntent = notif.contentIntent,
            isSimulated = false
        )

        var score = 0
        if (isNavCategory) score += 10
        if (hasExitAction) score += 8
        if (isNavChannel) score += 5
        if (maneuverBitmap != null) score += 4
        if (turnDistance != null) score += 4
        if (hasManeuverWord) score += 2

        activeNavCandidates[statusBar.key] = NavCandidate(
            key = statusBar.key,
            nav = nav,
            score = score
        )
        publishBestNavigationCandidate(stateEngine, removedKey = null)
        return true
    }

    private fun extractTurnDistance(
        title: String,
        text: String,
        subText: String,
        remoteTexts: List<String>
    ): String? {
        val prioritized = (listOf(title, text) + remoteTexts + listOf(subText))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        // First pass: look in non-ETA, non-hazard fields (next maneuver distance)
        for (line in prioritized) {
            if (etaLineRegex.containsMatchIn(line) || hazardLineRegex.containsMatchIn(line)) continue
            distanceRegex.find(line)?.value?.let { return it }
        }

        // Second pass: if title/text merges distance with ETA (excluding subText total-route summary), extract first distance
        for (line in listOf(title, text) + remoteTexts) {
            if (line.isBlank() || hazardLineRegex.containsMatchIn(line)) continue
            distanceRegex.find(line)?.value?.let { return it }
        }
        return null
    }

    private fun publishBestNavigationCandidate(
        stateEngine: IslandStateEngine,
        removedKey: String?
    ) {
        if (activeNavCandidates.isEmpty()) {
            val prevKey = activeNavKey
            activeNavKey = null
            if (removedKey != null) stateEngine.onNotificationRemoved(removedKey)
            if (prevKey != null && prevKey != removedKey) stateEngine.onNotificationRemoved(prevKey)
            return
        }

        val currentBest = activeNavKey?.let { activeNavCandidates[it] }
        val best = activeNavCandidates.values.maxByOrNull { it.score }!!
        // Keep current active key on ties so secondary notifications never flip-flop distances
        val chosen = if (currentBest != null && currentBest.score >= best.score) currentBest else best
        activeNavKey = chosen.key
        stateEngine.onNavigationUpdated(chosen.nav)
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

    private fun isClockPackageName(pkg: String): Boolean {
        if (pkg in clockPackages) return true
        val lower = pkg.lowercase()
        return lower.contains("deskclock") || lower.contains("clockpackage") || lower.contains(".clock")
    }

    private fun isScreenRecorderPackage(pkg: String): Boolean {
        if (pkg in screenRecorderPackages) return true
        val lower = pkg.lowercase()
        return lower.contains("screenrec") || lower.contains("smartcapture") || lower.contains("screen.recorder")
    }

    private inline fun <reified T : android.os.Parcelable> getParcelableExtraCompat(
        extras: Bundle?,
        key: String
    ): T? {
        if (extras == null) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelable(key, T::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelable(key)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractCallActivityIfCallNotification(
        statusBar: StatusBarNotification,
        notif: Notification,
        pkg: String,
        title: String,
        bigTitle: String,
        text: String,
        subText: String,
        infoText: String,
        summaryText: String,
        textLines: List<String>,
        tickerText: String,
        channelLower: String,
        actionsLower: List<String>,
        combinedLower: String,
        isServiceOrOngoing: Boolean,
        usesChronometer: Boolean,
        chronometerCountDown: Boolean
    ): IslandActivity.Call? {
        val extras = notif.extras
        val isTelecomPkg = pkg in callAndTelecomPackages ||
            pkg.contains("incallui", ignoreCase = true) ||
            pkg.contains("dialer", ignoreCase = true) ||
            pkg.contains("telecom", ignoreCase = true)
        val isVoipPkg = pkg in messengerVoipPackages

        val extraAnswerIntent = getParcelableExtraCompat<PendingIntent>(extras, "android.answerIntent")
        val extraDeclineIntent = getParcelableExtraCompat<PendingIntent>(extras, "android.declineIntent")
        val extraHangUpIntent = getParcelableExtraCompat<PendingIntent>(extras, "android.hangUpIntent")
        val callType = extras?.getInt("android.callType", -1) ?: -1
        val personName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getParcelableExtraCompat<Person>(extras, "android.callPerson")?.name?.toString()?.trim().orEmpty()
        } else {
            ""
        }
        val convTitle = extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim().orEmpty()

        val hasCallStyleMeta = callType in 1..4 ||
            extraAnswerIntent != null ||
            extraDeclineIntent != null ||
            extraHangUpIntent != null ||
            personName.isNotEmpty() ||
            extras?.getString("android.template")?.contains("CallStyle", ignoreCase = true) == true

        val isMissedOrVoicemail = combinedLower.contains("пропущен") ||
            combinedLower.contains("missed call") ||
            combinedLower.contains("missed") ||
            combinedLower.contains("голосовая почта") ||
            combinedLower.contains("voicemail") ||
            channelLower.contains("missed")
        if (isMissedOrVoicemail) return null

        val hasCallActionWords = actionsLower.any { act ->
            act.contains("ответить") || act.contains("принять") ||
                act.contains("сброс") || act.contains("отклон") ||
                act.contains("заверш") || act.contains("отбой") ||
                act.contains("answer") || act.contains("accept") ||
                act.contains("decline") || act.contains("reject") ||
                act.contains("hang up") || act.contains("hangup") ||
                act.contains("end call") || act == "end" ||
                act.contains("микрофон") || act.contains("mute")
        }

        val hasCallStatusWords = combinedLower.contains("входящ") ||
            combinedLower.contains("исходящ") ||
            combinedLower.contains("набор") ||
            combinedLower.contains("текущий вызов") ||
            combinedLower.contains("активный вызов") ||
            combinedLower.contains("голосовой вызов") ||
            combinedLower.contains("видеовызов") ||
            combinedLower.contains("incoming call") ||
            combinedLower.contains("outgoing call") ||
            combinedLower.contains("ongoing call") ||
            combinedLower.contains("active call") ||
            combinedLower.contains("voice call") ||
            combinedLower.contains("video call") ||
            combinedLower.contains("dialing") ||
            combinedLower.contains("ringing")

        val isCallNotification = when {
            notif.category == Notification.CATEGORY_CALL -> true
            hasCallStyleMeta -> true
            isTelecomPkg && (isServiceOrOngoing || hasCallActionWords || hasCallStatusWords) -> true
            isVoipPkg && isServiceOrOngoing && (hasCallActionWords || hasCallStatusWords) -> true
            else -> false
        }
        if (!isCallNotification) return null

        var actionAnswer: PendingIntent? = extraAnswerIntent
        var actionDecline: PendingIntent? = extraDeclineIntent
        var actionHangUp: PendingIntent? = extraHangUpIntent
        var actionMute: PendingIntent? = null

        notif.actions?.forEach { action ->
            val intent = action.actionIntent ?: return@forEach
            val t = action.title?.toString()?.trim()?.lowercase().orEmpty()
            if (t.isEmpty()) return@forEach
            when {
                t.contains("микрофон") || t.contains("заглуш") || t.contains("без звука") || t.contains("mute") || t == "mic" -> {
                    if (actionMute == null) actionMute = intent
                }
                t.contains("ответить") || t.contains("принять") || t.contains("поднять") ||
                    t.contains("answer") || t.contains("accept") || t.contains("pick up") ||
                    t == "join" || t.contains("присоединит") -> {
                    if (actionAnswer == null) actionAnswer = intent
                }
                t.contains("отклон") || t.contains("сброс") || t.contains("игнор") ||
                    t.contains("decline") || t.contains("reject") || t.contains("ignore") -> {
                    if (actionDecline == null) actionDecline = intent
                }
                t.contains("заверш") || t.contains("отбой") || t.contains("полож") ||
                    t.contains("hang up") || t.contains("hangup") || t.contains("end call") ||
                    t == "end" || t == "leave" || t.contains("выйти") || t.contains("disconnect") -> {
                    if (actionHangUp == null) actionHangUp = intent
                }
            }
        }

        val remoteSnap = extractRemoteClockSnapshot(pkg, notif)
        val extraStrings = collectExtraStrings(extras)
        val allCallTexts = (listOf(personName, convTitle, bigTitle, title, text, subText, infoText, summaryText, tickerText) +
            textLines + remoteSnap.texts + extraStrings)
            .filter { it.isNotBlank() }
            .distinct()
        val fullCallLower = allCallTexts.joinToString(" ").lowercase()

        val hasIncomingWords = fullCallLower.contains("входящ") ||
            fullCallLower.contains("incoming") ||
            fullCallLower.contains("звонит вам") ||
            fullCallLower.contains("is calling")

        val hasDialingWords = fullCallLower.contains("набор") ||
            fullCallLower.contains("дозвон") ||
            fullCallLower.contains("гудк") ||
            fullCallLower.contains("соединен") ||
            fullCallLower.contains("исходящ") ||
            fullCallLower.contains("ожидан") ||
            fullCallLower.contains("звоним") ||
            fullCallLower.contains("вызов...") ||
            fullCallLower.contains("dialing") ||
            fullCallLower.contains("dialling") ||
            fullCallLower.contains("ringing") ||
            fullCallLower.contains("connecting") ||
            fullCallLower.contains("reconnecting") ||
            fullCallLower.contains("calling...") ||
            fullCallLower.contains("calling") && !fullCallLower.contains("ongoing") ||
            fullCallLower.contains("outgoing") ||
            fullCallLower.contains("waiting")

        val parsedClockMs = parseClockDurationMs(allCallTexts)
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val hasValidChrono = (usesChronometer && !chronometerCountDown && notif.`when` in 1L..nowWall) ||
            (remoteSnap.chronometerBaseMs != null && remoteSnap.chronometerCountDown != true &&
                (remoteSnap.chronometerBaseMs > 1_000_000_000_000L && remoteSnap.chronometerBaseMs <= nowWall ||
                    remoteSnap.chronometerBaseMs in 1L..nowElapsed)) ||
            parsedClockMs != null

        val status = when {
            callType == 1 || extraAnswerIntent != null || (actionAnswer != null && !hasValidChrono) || hasIncomingWords -> {
                CallStatus.INCOMING
            }
            hasDialingWords || !hasValidChrono -> {
                CallStatus.OUTGOING
            }
            else -> {
                CallStatus.ACTIVE
            }
        }

        val appLabel = resolveAppLabel(pkg)
        val resolvedCallerName = resolveCallerNameCandidate(
            orderedCandidates = listOf(personName, convTitle, bigTitle, title) + remoteSnap.texts + listOf(text, subText),
            appLabel = appLabel
        ) ?: title.ifBlank { bigTitle }.ifBlank { appLabel }.ifBlank { "Call" }

        val subtitle = resolveCallerSubtitle(
            candidates = listOf(subText, text, infoText) + remoteSnap.texts,
            callerName = resolvedCallerName,
            appLabel = appLabel,
            isVoip = isVoipPkg || !isTelecomPkg
        )

        val elapsedSec = if (status == CallStatus.ACTIVE) {
            resolveElapsedSeconds(
                notif = notif,
                remoteBase = remoteSnap.chronometerBaseMs,
                textCandidates = allCallTexts
            )
        } else {
            0L
        }

        return IslandActivity.Call(
            id = statusBar.key,
            callerName = resolvedCallerName,
            callerSubtitle = subtitle,
            status = status,
            startedAtMs = if (status == CallStatus.ACTIVE) nowWall - elapsedSec * 1000L else nowWall,
            durationSec = elapsedSec,
            packageName = pkg,
            contentIntent = notif.contentIntent,
            answerIntent = if (status == CallStatus.INCOMING) actionAnswer else null,
            declineIntent = actionDecline ?: actionHangUp,
            hangUpIntent = actionHangUp ?: actionDecline,
            muteIntent = actionMute,
            isVoipCall = isVoipPkg || !isTelecomPkg,
            isSimulated = false
        )
    }

    private fun resolveCallerNameCandidate(
        orderedCandidates: List<String>,
        appLabel: String
    ): String? {
        val genericExact = setOf(
            "телефон", "phone", "вызов", "звонок", "call", "вызовы", "calls",
            "входящий вызов", "исходящий вызов", "текущий вызов", "активный вызов",
            "голосовой вызов", "видеовызов", "аудиовызов", "набор номера",
            "incoming call", "outgoing call", "ongoing call", "active call",
            "voice call", "video call", "calling", "calling...", "dialing", "dialing...",
            "ringing", "connecting", "mobile", "сотовый", "sim 1", "sim 2",
            "нажмите, чтобы вернуться к вызову", "tap to return to call"
        )
        val timerOnlyRegex = Regex("""^\d{1,2}:\d{2}(:\d{2})?$""")
        val appLabelLower = appLabel.trim().lowercase()

        for (raw in orderedCandidates) {
            val candidate = raw.trim()
            if (candidate.isEmpty() || candidate.length > 80) continue
            val lower = candidate.lowercase()
            if (lower == appLabelLower || lower in genericExact) continue
            if (timerOnlyRegex.matches(candidate)) continue
            if (lower.startsWith("вызов:") || lower.startsWith("call:") ||
                lower.contains("нажмите, чтобы") || lower.contains("tap to return") ||
                lower.contains("входящий") || lower.contains("исходящ") ||
                lower.contains("текущий вызов") || lower.contains("ongoing call") ||
                lower.contains("incoming call") || lower.contains("outgoing call") ||
                lower.contains("набор номера") || lower.contains("dialing") ||
                lower.contains("ringing") || lower.contains("connecting")
            ) {
                continue
            }
            return candidate
        }
        return null
    }

    private fun resolveCallerSubtitle(
        candidates: List<String>,
        callerName: String,
        appLabel: String,
        isVoip: Boolean
    ): String {
        val timerOnlyRegex = Regex("""^\d{1,2}:\d{2}(:\d{2})?$""")
        for (raw in candidates) {
            val s = raw.trim()
            if (s.isEmpty() || s.equals(callerName, ignoreCase = true)) continue
            if (timerOnlyRegex.matches(s)) continue
            val lower = s.lowercase()
            if (lower.contains("нажмите") || lower.contains("tap to return")) continue
            if (s.length <= 40) return s
        }
        return if (isVoip && appLabel.isNotBlank()) appLabel else "mobile"
    }

    private fun isVoiceRecorderPackage(pkg: String): Boolean {
        if (pkg in voiceRecorderPackages) return true
        val lower = pkg.lowercase()
        return lower.contains("voicenote") || lower.contains("voicerecorder") || lower.contains("soundrecorder")
    }

    private fun collectExtraStrings(extras: Bundle?): List<String> {
        if (extras == null) return emptyList()
        val out = mutableListOf<String>()
        try {
            for (key in extras.keySet()) {
                val value = @Suppress("DEPRECATION") extras.get(key)
                when (value) {
                    is CharSequence -> {
                        val s = value.toString().trim()
                        if (s.isNotEmpty() && s.length <= 160) out.add(s)
                    }
                    is Array<*> -> {
                        value.forEach { item ->
                            if (item is CharSequence) {
                                val s = item.toString().trim()
                                if (s.isNotEmpty() && s.length <= 160) out.add(s)
                            }
                        }
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return out.distinct()
    }

    private fun resolveElapsedSeconds(
        notif: Notification,
        remoteBase: Long?,
        textCandidates: List<String>
    ): Long {
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        if (remoteBase != null) {
            if (remoteBase > 1_000_000_000_000L && remoteBase in 1L..nowWall) {
                return ((nowWall - remoteBase) / 1000L).coerceAtLeast(0L)
            }
            if (remoteBase in 1L..nowElapsed) {
                return ((nowElapsed - remoteBase) / 1000L).coerceAtLeast(0L)
            }
        }
        if (notif.`when` in 1L..nowWall) {
            return ((nowWall - notif.`when`) / 1000L).coerceAtLeast(0L)
        }
        return (parseClockDurationMs(textCandidates)?.div(1000L) ?: 0L).coerceAtLeast(0L)
    }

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
        }.getOrNull()
        val contextCandidates = listOfNotNull(
            pkgCtx?.let { ContextThemeWrapper(it, android.R.style.Theme_DeviceDefault_DayNight) },
            pkgCtx,
            ContextThemeWrapper(this, android.R.style.Theme_DeviceDefault_DayNight)
        )

        for (rv: RemoteViews in remoteCandidates) {
            var inflated = false
            for (ctx in contextCandidates) {
                try {
                    val root = rv.apply(ctx, FrameLayout(ctx))
                    inflated = true
                    val stack = ArrayDeque<View>()
                    stack.addLast(root)
                    while (stack.isNotEmpty()) {
                        val v = stack.removeLast()
                        when (v) {
                            is Chronometer -> {
                                if (baseMs == null) {
                                    baseMs = v.base
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isCountDown == null) {
                                    isCountDown = v.isCountDown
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
                    break
                } catch (_: Throwable) {
                }
            }
            if (!inflated || baseMs == null || texts.isEmpty()) {
                extractRemoteActionsFallback(rv, texts)?.let { (fallbackBase, fallbackCountDown) ->
                    if (baseMs == null) baseMs = fallbackBase
                    if (isCountDown == null) isCountDown = fallbackCountDown
                }
            }
        }
        return RemoteClockSnapshot(
            texts = texts.distinct(),
            chronometerBaseMs = baseMs,
            chronometerCountDown = isCountDown
        )
    }

    private fun extractRemoteActionsFallback(
        rv: RemoteViews,
        textsOut: MutableList<String>
    ): Pair<Long?, Boolean?>? {
        return try {
            val actionsField = RemoteViews::class.java.getDeclaredField("mActions")
            actionsField.isAccessible = true
            val actions = actionsField.get(rv) as? List<*> ?: return null
            var baseMs: Long? = null
            var countDown: Boolean? = null
            for (action in actions) {
                if (action == null) continue
                val methodName = readObjectField(action, "methodName") as? String ?: continue
                val value = readObjectField(action, "value")
                when (methodName) {
                    "setText", "setTextAsync" -> {
                        (value as? CharSequence)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(textsOut::add)
                    }
                    "setBase" -> {
                        val b = (value as? Number)?.toLong()
                        if (b != null && b > 0L && baseMs == null) baseMs = b
                    }
                    "setCountDown" -> {
                        val cd = value as? Boolean
                        if (cd != null && countDown == null) countDown = cd
                    }
                }
            }
            baseMs to countDown
        } catch (_: Throwable) {
            null
        }
    }

    private fun readObjectField(target: Any, fieldName: String): Any? {
        var cls: Class<*>? = target.javaClass
        while (cls != null) {
            try {
                val field = cls.getDeclaredField(fieldName)
                field.isAccessible = true
                return field.get(target)
            } catch (_: NoSuchFieldException) {
                cls = cls.superclass
            } catch (_: Throwable) {
                return null
            }
        }
        return null
    }

    private fun parseClockDurationMs(candidates: List<String>): Long? {
        for (raw in candidates) {
            val lower = raw.lowercase()
            if (lower.contains("am") || lower.contains("pm")) continue
            if (lower.contains("заверш") ||
                lower.contains("оконч") ||
                lower.contains("finish") ||
                lower.contains("ends at") ||
                wallClockPhraseRegex.containsMatchIn(raw)
            ) {
                continue
            }
            val match = clockDurationRegex.find(raw)
            if (match != null) {
                val g1 = match.groupValues[1].toLongOrNull() ?: continue
                val g2 = match.groupValues[2].toLongOrNull() ?: continue
                val g3 = match.groupValues[3].toLongOrNull()
                return if (g3 != null) {
                    (g1 * 3600L + g2 * 60L + g3) * 1000L
                } else {
                    (g1 * 60L + g2) * 1000L
                }
            }
        }
        for (raw in candidates) {
            val lower = raw.lowercase()
            if (lower.contains("заверш") || lower.contains("оконч") || lower.contains("finish")) continue
            val h = hoursWordRegex.find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val m = minsWordRegex.find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val s = secsWordRegex.find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val totalSec = h * 3600L + m * 60L + s
            if (totalSec > 0L) {
                return totalSec * 1000L
            }
        }
        return null
    }

    private fun remainingFromFutureTimestamp(base: Long?, nowWall: Long, nowElapsed: Long): Long? {
        if (base == null || base <= 0L) return null
        return if (base > 1_000_000_000_000L) {
            if (base > nowWall + 500L) (base - nowWall).coerceAtLeast(1000L) else null
        } else {
            if (base > nowElapsed + 500L) (base - nowElapsed).coerceAtLeast(1000L) else null
        }
    }

    private fun handleClockNotification(
        statusBar: StatusBarNotification,
        notif: Notification,
        pkg: String,
        title: String,
        bigTitle: String,
        text: String,
        subText: String,
        infoText: String,
        summaryText: String,
        textLines: List<String>,
        isOngoing: Boolean,
        isServiceOrOngoing: Boolean,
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
        val extraStrings = collectExtraStrings(notif.extras)
        val textCandidates = (remoteSnapshot.texts +
            listOf(text, title, bigTitle, infoText, summaryText, tickerText) +
            textLines +
            extraStrings +
            listOf(subText))
            .filter { it.isNotBlank() }
            .distinct()
        val statusTextLower = textCandidates.joinToString(" ").lowercase()
        val actionsLower = notif.actions
            ?.mapNotNull { it.title?.toString()?.trim()?.lowercase()?.takeIf { t -> t.isNotEmpty() } }
            .orEmpty()

        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val remoteBase = remoteSnapshot.chronometerBaseMs
        val remoteRemaining = remainingFromFutureTimestamp(remoteBase, nowWall, nowElapsed)
        val whenRemaining = if (notif.`when` > nowWall + 500L && !channelLower.contains("alarm")) {
            (notif.`when` - nowWall).coerceAtLeast(1000L)
        } else {
            null
        }
        val hasLapOrReset = actionsLower.any { it.contains("круг") || it.contains("lap") }
        val hasCancelAction = actionsLower.any { it.contains("отмен") || it.contains("cancel") || it.contains("удал") }
        val isAlarmContext = channelLower.contains("alarm") ||
            notif.category == Notification.CATEGORY_ALARM ||
            statusTextLower.contains("будильник") ||
            statusTextLower.contains("alarm")

        val isTimerHint = (usesChronometer && chronometerCountDown) ||
            remoteSnapshot.chronometerCountDown == true ||
            notif.category == "timer" ||
            channelLower.contains("timer") ||
            statusTextLower.contains("таймер") ||
            statusTextLower.contains("timer") ||
            (!isAlarmContext && (
                statusTextLower.contains("осталось") ||
                    statusTextLower.contains("remaining") ||
                    actionsLower.any {
                        it.contains("+1") || it.contains("+ 1") || it.contains("перезапуск") || it.contains("restart")
                    } ||
                    (hasCancelAction && !hasLapOrReset) ||
                    remoteRemaining != null ||
                    whenRemaining != null
                ))

        val isStopwatchHint = !isTimerHint && !isAlarmContext && (
            notif.category == "stopwatch" ||
                channelLower.contains("stopwatch") ||
                statusTextLower.contains("секундомер") ||
                statusTextLower.contains("stopwatch") ||
                actionsLower.any { it.contains("круг") || it.contains("lap") || it.contains("сброс") || it.contains("reset") } ||
                (usesChronometer && !chronometerCountDown && isServiceOrOngoing) ||
                (remoteSnapshot.chronometerCountDown == false && remoteBase != null && remoteBase <= nowElapsed)
            )

        if (!isTimerHint && !isStopwatchHint) {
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
                return isServiceOrOngoing
            }
            val parsedDuration = parseClockDurationMs(textCandidates)
            if (!isServiceOrOngoing &&
                !usesChronometer &&
                remoteBase == null &&
                whenRemaining == null &&
                !hasResumeAction &&
                !hasPauseAction &&
                parsedDuration == null
            ) {
                return false
            }

            val isPaused = when {
                hasResumeAction && !hasPauseAction -> true
                hasPauseAction -> false
                else -> textSaysPaused
            }

            val remainingMs: Long? = when {
                !isPaused && remoteRemaining != null -> remoteRemaining
                !isPaused && whenRemaining != null -> whenRemaining
                else -> parsedDuration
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

        if (!isServiceOrOngoing) return false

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
            lower.contains("smartcapture") ||
            lower.contains("screenrec") ||
            lower.contains("clockpackage") ||
            lower.contains("deskclock") ||
            lower.contains("ringtone") ||
            lower.contains(".mdx") ||
            lower.contains("smartmirroring") ||
            lower.contains("audiomirroring") ||
            lower.contains("bixby") ||
            lower.contains("gearhead") ||
            lower.contains("wearable") ||
            lower.contains("soundalive") ||
            lower.contains("soundpicker") ||
            lower.contains("soundassistant") ||
            lower.contains("oneconnect") ||
            lower.contains("watchmanager") ||
            lower.contains("accessory") ||
            lower.contains("aodservice") ||
            lower.contains("providers.media") ||
            lower == "com.android.bluetooth" ||
            lower == "com.google.android.gms"
    }

    private fun hasLaunchableActivity(pkg: String): Boolean {
        launchablePackageCache.get(pkg)?.let { return it }
        val hasLauncher = runCatching {
            packageManager.getLaunchIntentForPackage(pkg) != null
        }.getOrDefault(false)
        launchablePackageCache.put(pkg, hasLauncher)
        return hasLauncher
    }

    private fun scheduleDelayedAudioVerification() {
        mainHandler.removeCallbacks(pendingAudioVerifyRunnable)
        mainHandler.postDelayed(pendingAudioVerifyRunnable, 450L)
    }

    private fun isRealMediaAudioPlaying(): Boolean {
        val am = audioManager ?: return false
        if (runCatching { am.isMusicActive }.getOrDefault(false)) {
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val configs = runCatching { am.activePlaybackConfigurations }.getOrNull().orEmpty()
            val hasMediaUsage = configs.any { cfg ->
                val usage = cfg.audioAttributes?.usage ?: AudioAttributes.USAGE_UNKNOWN
                usage == AudioAttributes.USAGE_MEDIA || usage == AudioAttributes.USAGE_GAME
            }
            if (hasMediaUsage) return true
        }
        return false
    }

    private fun getActiveMediaNotificationInfo(): Pair<Set<MediaSession.Token>, Set<String>> {
        val tokens = HashSet<MediaSession.Token>()
        val pkgs = HashSet<String>()
        val sbns = runCatching { activeNotifications }.getOrNull() ?: return tokens to pkgs
        for (sbn in sbns) {
            val n = sbn?.notification ?: continue
            val extras = n.extras ?: continue
            if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
                pkgs.add(sbn.packageName)
                val token = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
                }
                if (token != null) tokens.add(token)
            }
        }
        return tokens to pkgs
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

    private fun isEligibleMusicController(
        controller: MediaController,
        activeTokens: Set<MediaSession.Token>
    ): Boolean {
        val stateCode = controller.playbackState?.state ?: PlaybackState.STATE_NONE
        if (stateCode != PlaybackState.STATE_PLAYING &&
            stateCode != PlaybackState.STATE_BUFFERING &&
            stateCode != PlaybackState.STATE_PAUSED
        ) {
            verifiedPlayingSessions.remove(controller.sessionToken)
            return false
        }

        val pkg = controller.packageName
        if (pkg.isBlank() || pkg == packageName || isNonMusicPackage(pkg)) return false

        // Reject remote Cast / SmartThings / network-discovered sessions (e.g., TVs on Wi-Fi)
        val playbackInfo = controller.playbackInfo
        if (playbackInfo != null && playbackInfo.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE) {
            return false
        }

        // Reject phantom/background sessions that have no launchable user-facing app
        if (!hasLaunchableActivity(pkg)) {
            return false
        }

        val usage = playbackInfo?.audioAttributes?.usage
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

        val now = SystemClock.elapsedRealtime()
        val hasExactMediaNotif = controller.sessionToken in activeTokens
        val existingVerified = verifiedPlayingSessions[controller.sessionToken]
        val audioPlayingNow = isRealMediaAudioPlaying()

        when (stateCode) {
            PlaybackState.STATE_PLAYING -> {
                val recentlyAudible = existingVerified != null &&
                    (now - existingVerified.lastAudibleAtRealtimeMs) <= 3_000L
                if (audioPlayingNow) {
                    verifiedPlayingSessions[controller.sessionToken] = VerifiedMediaSession(pkg, now)
                } else if (!recentlyAudible) {
                    scheduleDelayedAudioVerification()
                    return false
                }
            }
            PlaybackState.STATE_BUFFERING -> {
                val recentlyAudible = existingVerified != null &&
                    (now - existingVerified.lastAudibleAtRealtimeMs) <= 8_000L
                if (!audioPlayingNow && !recentlyAudible) {
                    if (hasExactMediaNotif) {
                        scheduleDelayedAudioVerification()
                    }
                    return false
                }
            }
            PlaybackState.STATE_PAUSED -> {
                // Never show dormant/resumption PAUSED sessions that were never heard playing real audio
                if (existingVerified == null) {
                    return false
                }
                val pausedAgeMs = now - existingVerified.lastAudibleAtRealtimeMs
                val recentlyPlaying = pausedAgeMs <= 20_000L
                if (!hasExactMediaNotif && !recentlyPlaying) {
                    verifiedPlayingSessions.remove(controller.sessionToken)
                    return false
                }
                if (pausedAgeMs > 10 * 60_000L) {
                    verifiedPlayingSessions.remove(controller.sessionToken)
                    return false
                }
            }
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

        // Ignore generic app-name or short/unattributed sound effects without track metadata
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
        val (activeTokens, _) = getActiveMediaNotificationInfo()
        val activeTokenSet = controllers.mapTo(HashSet()) { it.sessionToken }
        verifiedPlayingSessions.keys.retainAll(activeTokenSet)

        val eligible = controllers.filter { isEligibleMusicController(it, activeTokens) }
        val chosen = eligible.firstOrNull {
            val state = it.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        } ?: eligible.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PAUSED
        }

        if (chosen?.sessionToken != activeController?.sessionToken) {
            detachActiveController()
            activeController = chosen
            activeController?.registerCallback(controllerCallback, mainHandler)
        }
        pushMediaState(activeTokens)
    }

    private fun detachActiveController() {
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Throwable) {
        }
        activeController = null
    }

    private fun pushMediaState(
        preloadedTokens: Set<MediaSession.Token>? = null
    ) {
        val stateEngine = engine ?: (applicationContext as? DynamicIslandApp)?.islandStateEngine ?: return
        val controller = activeController
        val activeTokens = preloadedTokens ?: getActiveMediaNotificationInfo().first
        if (controller == null || !isEligibleMusicController(controller, activeTokens)) {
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
