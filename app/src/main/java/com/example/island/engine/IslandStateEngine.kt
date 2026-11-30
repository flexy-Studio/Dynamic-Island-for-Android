package com.example.island.engine

import android.app.ActivityOptions
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import com.example.island.data.SettingsRepository
import com.example.island.model.CallStatus
import com.example.island.model.IndicatorType
import com.example.island.model.IslandActivity
import com.example.island.model.IslandPresentationMode
import com.example.island.model.IslandSettings
import com.example.island.model.IslandUiState
import com.example.island.model.ManeuverDirection
import com.example.island.model.NotificationActionItem
import com.example.island.model.PrivacyStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

interface MediaControlDelegate {
    fun playPause()
    fun skipNext()
    fun skipPrevious()
    fun seekTo(positionMs: Long)
}

interface NotificationDelegate {
    fun dismissNotification(key: String)
}

interface TorchControlDelegate {
    fun setTorchEnabled(cameraId: String?, enabled: Boolean)
    fun setTorchStrength(cameraId: String?, level: Int)
}

interface CallControlDelegate {
    fun setMicrophoneMute(muted: Boolean)
}

class IslandStateEngine(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(IslandUiState())
    val uiState: StateFlow<IslandUiState> = _uiState.asStateFlow()

    var mediaControlDelegate: MediaControlDelegate? = null
    var notificationDelegate: NotificationDelegate? = null
    var torchControlDelegate: TorchControlDelegate? = null
    var callControlDelegate: CallControlDelegate? = null

    private var currentSettings = IslandSettings()
    private var isSettingsLoaded = false
    private var foregroundPackage: String? = null
    private var activeCall: IslandActivity.Call? = null
    private var activeToast: IslandActivity.SystemIndicator? = null
    private val notificationQueue = mutableListOf<IslandActivity.Notification>()
    private var currentNotificationIndex = 0
    private var notificationCycleDirection = 1
    private val activeNotification: IslandActivity.Notification?
        get() = notificationQueue.getOrNull(currentNotificationIndex)
    private var activeNavigation: IslandActivity.Navigation? = null
    private var activeDownload: IslandActivity.DownloadProgress? = null
    private var activeMedia: IslandActivity.Media? = null
    private var activeTimer: IslandActivity.Timer? = null
    private var activeStopwatch: IslandActivity.Stopwatch? = null
    private var activeCast: IslandActivity.Cast? = null
    private var activeTorch: IslandActivity.Torch? = null
    private var activeScreenRecording: IslandActivity.ScreenRecording? = null
    private var activeVoiceMemo: IslandActivity.VoiceMemo? = null

    private var activeReplyAction: NotificationActionItem? = null
    private var hiddenMediaSignature: String? = null
    private var hiddenNavKey: String? = null
    private var hiddenCallId: String? = null
    private var suppressedCallId: String? = null
    private var suppressedCallUntilRealtimeMs: Long = 0L
    private var torchHiddenBySwipe = false
    private val dismissedDownloadIds = mutableSetOf<String>()
    private val hiddenDownloadIds = mutableSetOf<String>()
    private val hiddenTimerIds = mutableSetOf<String>()
    private val hiddenStopwatchIds = mutableSetOf<String>()
    private val hiddenCastIds = mutableSetOf<String>()
    private val hiddenScreenRecIds = mutableSetOf<String>()
    private val hiddenVoiceMemoIds = mutableSetOf<String>()
    private val observedAppPackages = mutableSetOf<String>()
    private var observedPackagesSnapshot: Set<String> = emptySet()

    private var privacyStatus = PrivacyStatus()
    private val preferredOrderIds = mutableListOf<String>()
    private var isAllEventsOpen = false
    private var isExpanded = false
    private var isLandscape = false
    private var isFullscreenApp = false
    private var isDeviceLocked = false
    private var isScreenOff = false
    private var tickersPausedAtRealtimeMs = 0L
    private var stopwatchLastSyncRealtimeMs = 0L
    private var isOverlayRunning = false
    private var isAccessibilityRunning = false
    private var isTorchActive = false
    private var isHotspotActive = false
    private var isDndActive = false
    private var isAirplaneActive = false
    private var isVpnActive = false
    private var isWifiConnectedSim = false
    private var isBatterySaverActive = false

    private var toastJob: Job? = null
    private var notificationAutoHideJob: Job? = null
    private var expandAutoCollapseJob: Job? = null
    private var mediaTickerJob: Job? = null
    private var timerTickerJob: Job? = null
    private var stopwatchTickerJob: Job? = null
    private var callTickerJob: Job? = null
    private var navTestJob: Job? = null
    private var screenRecTickerJob: Job? = null
    private var voiceMemoTickerJob: Job? = null

    private var simulatedTrackIndex = 0
    private val simulatedTracks = listOf(
        Triple("Blinding Lights", "The Weeknd", 0xFFFF375F),
        Triple("Midnight City", "M83", 0xFF0A84FF),
        Triple("After Hours", "The Weeknd", 0xFFBF5AF2)
    )

    init {
        scope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                applySettings(settings)
            }
        }
    }

    internal fun applySettingsForTest(settings: IslandSettings) {
        applySettings(settings)
    }

    internal fun isNotificationAutoHideScheduledForTest(): Boolean {
        return notificationAutoHideJob?.isActive == true
    }

    internal fun hasActiveBackgroundTickersForTest(): Boolean {
        return listOf(
            mediaTickerJob,
            timerTickerJob,
            stopwatchTickerJob,
            callTickerJob,
            screenRecTickerJob,
            voiceMemoTickerJob
        ).any { it?.isActive == true }
    }

    internal fun isStopwatchTickerActiveForTest(): Boolean {
        return stopwatchTickerJob?.isActive == true
    }

    fun isPackageBlacklisted(packageName: String): Boolean {
        return packageName in currentSettings.blacklistedPackages
    }

    fun isPackagePriority(packageName: String): Boolean {
        return packageName in currentSettings.priorityPackages
    }

    fun recordObservedPackage(packageName: String) {
        if (packageName.isNotBlank() && packageName != context.packageName) {
            if (observedAppPackages.add(packageName)) {
                observedPackagesSnapshot = observedAppPackages.toSet()
            }
        }
    }

    fun onForegroundPackageChanged(packageName: String?) {
        val normalized = packageName?.takeIf { it.isNotBlank() }
        if (normalized == foregroundPackage) return
        foregroundPackage = normalized

        if (normalized != null) {
            val currentExpandedPrimary = if (isExpanded) _uiState.value.primaryActivity else null
            val expandedPkg = when (currentExpandedPrimary) {
                is IslandActivity.Media -> currentExpandedPrimary.packageName
                is IslandActivity.Navigation -> currentExpandedPrimary.packageName
                is IslandActivity.Timer -> currentExpandedPrimary.packageName
                is IslandActivity.Stopwatch -> currentExpandedPrimary.packageName
                is IslandActivity.Cast -> currentExpandedPrimary.packageName
                is IslandActivity.VoiceMemo -> currentExpandedPrimary.packageName
                is IslandActivity.DownloadProgress -> currentExpandedPrimary.packageName
                is IslandActivity.Call -> currentExpandedPrimary.packageName
                is IslandActivity.Notification -> currentExpandedPrimary.packageName
                else -> null
            }
            if (currentExpandedPrimary != null && !currentExpandedPrimary.isSimulated && expandedPkg == normalized) {
                isExpanded = false
                activeReplyAction = null
                expandAutoCollapseJob?.cancel()
            }
            if (activeMedia?.packageName == normalized) {
                hiddenMediaSignature = null
            }
            if (activeNavigation?.packageName == normalized) {
                hiddenNavKey = null
            }
            if (activeCall?.packageName == normalized) {
                hiddenCallId = null
            }
            activeTimer?.let { timer ->
                if (timer.packageName == normalized) hiddenTimerIds.remove(timer.id)
            }
            activeStopwatch?.let { sw ->
                if (sw.packageName == normalized) hiddenStopwatchIds.remove(sw.id)
            }
            activeCast?.let { cast ->
                if (cast.packageName == normalized) hiddenCastIds.remove(cast.id)
            }
            activeVoiceMemo?.let { memo ->
                if (memo.packageName == normalized) hiddenVoiceMemoIds.remove(memo.id)
            }
            activeDownload?.let { dl ->
                if (dl.packageName == normalized) {
                    hiddenDownloadIds.remove(dl.id)
                    dismissedDownloadIds.remove(dl.id)
                }
            }
        }
        recomputeState()
    }

    private fun applySettings(settings: IslandSettings) {
        val previous = currentSettings
        currentSettings = settings
        isSettingsLoaded = true
        if (settings.blacklistedPackages.isNotEmpty() && notificationQueue.isNotEmpty()) {
            notificationQueue.removeAll { !it.isSimulated && it.packageName in settings.blacklistedPackages }
            currentNotificationIndex = currentNotificationIndex.coerceIn(
                0,
                (notificationQueue.size - 1).coerceAtLeast(0)
            )
            if (notificationQueue.isEmpty()) {
                notificationAutoHideJob?.cancel()
                notificationAutoHideJob = null
                activeReplyAction = null
            }
        }
        if (!settings.autoHideNotifications) {
            notificationAutoHideJob?.cancel()
            notificationAutoHideJob = null
            if (isExpanded && _uiState.value.primaryActivity is IslandActivity.Notification) {
                expandAutoCollapseJob?.cancel()
                expandAutoCollapseJob = null
            }
        } else if (!previous.autoHideNotifications ||
            previous.notificationAutoHideSeconds != settings.notificationAutoHideSeconds
        ) {
            val currentNotif = activeNotification
            if (currentNotif != null && !isExpanded && activeReplyAction == null) {
                scheduleNotificationAutoHide(currentNotif.id)
            }
            if (isExpanded && _uiState.value.primaryActivity is IslandActivity.Notification) {
                scheduleAutoCollapse()
            }
        }
        recomputeState()
    }

    private fun scheduleNotificationAutoHide(notificationId: String) {
        notificationAutoHideJob?.cancel()
        if (!currentSettings.autoHideNotifications) {
            notificationAutoHideJob = null
            return
        }
        val delayMs = currentSettings.notificationAutoHideSeconds.coerceIn(2, 20) * 1000L
        notificationAutoHideJob = scope.launch {
            delay(delayMs)
            if (currentSettings.autoHideNotifications &&
                !isExpanded &&
                activeReplyAction == null &&
                activeNotification?.id == notificationId
            ) {
                removeNotificationFromQueue(notificationId)
                recomputeState()
            }
        }
    }

    fun setOverlayRunning(running: Boolean) {
        isOverlayRunning = running
        recomputeState()
    }

    fun setAccessibilityRunning(running: Boolean) {
        isAccessibilityRunning = running
        recomputeState()
    }

    fun updateEnvironment(
        landscape: Boolean? = null,
        locked: Boolean? = null,
        fullscreen: Boolean? = null,
        screenOff: Boolean? = null
    ) {
        var changed = false
        landscape?.let {
            if (isLandscape != it) {
                isLandscape = it
                changed = true
            }
        }
        locked?.let {
            if (isDeviceLocked != it) {
                isDeviceLocked = it
                changed = true
            }
        }
        fullscreen?.let {
            if (isFullscreenApp != it) {
                isFullscreenApp = it
                changed = true
            }
        }
        var screenStateChanged = false
        screenOff?.let {
            if (isScreenOff != it) {
                isScreenOff = it
                screenStateChanged = true
                if (it) {
                    onScreenTurnedOff()
                } else {
                    onScreenTurnedOn()
                }
            }
        }
        if (changed || screenStateChanged) {
            recomputeState()
        }
    }

    private fun onScreenTurnedOff() {
        syncRunningStopwatchFromWallClock()
        tickersPausedAtRealtimeMs = SystemClock.elapsedRealtime()
        mediaTickerJob?.cancel()
        mediaTickerJob = null
        timerTickerJob?.cancel()
        timerTickerJob = null
        callTickerJob?.cancel()
        callTickerJob = null
        screenRecTickerJob?.cancel()
        screenRecTickerJob = null
        voiceMemoTickerJob?.cancel()
        voiceMemoTickerJob = null
        stopwatchTickerJob?.cancel()
        stopwatchTickerJob = null
    }

    private fun onScreenTurnedOn() {
        val pausedAt = tickersPausedAtRealtimeMs
        tickersPausedAtRealtimeMs = 0L
        if (pausedAt > 0L) {
            val deltaMs = (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L)
            val deltaSec = deltaMs / 1000L
            if (deltaMs > 0L) {
                activeMedia?.let { media ->
                    if (media.isPlaying) {
                        val nextPos = (media.positionMs + deltaMs).coerceAtMost(media.durationMs)
                        activeMedia = media.copy(positionMs = nextPos)
                    }
                }
                activeTimer?.let { timer ->
                    if (!timer.isPaused) {
                        val nextRemaining = (timer.remainingMs - deltaMs).coerceAtLeast(0L)
                        if (nextRemaining == 0L) {
                            activeTimer = null
                            showSystemIndicator(
                                IslandActivity.SystemIndicator(
                                    type = IndicatorType.SILENT,
                                    title = "Timer Done",
                                    subtitle = "00:00",
                                    accentColorArgb = 0xFFFF9F0A
                                ),
                                durationMs = 3500L
                            )
                        } else {
                            activeTimer = timer.copy(remainingMs = nextRemaining)
                        }
                    }
                }
                if (deltaSec > 0L) {
                    activeCall?.let { call ->
                        if (call.status == CallStatus.ACTIVE) {
                            activeCall = call.copy(durationSec = call.durationSec + deltaSec)
                        }
                    }
                    activeScreenRecording?.let { rec ->
                        activeScreenRecording = rec.copy(durationSec = rec.durationSec + deltaSec)
                    }
                    activeVoiceMemo?.let { memo ->
                        if (!memo.isPaused) {
                            activeVoiceMemo = memo.copy(durationSec = memo.durationSec + deltaSec)
                        }
                    }
                }
                activeStopwatch?.let { sw ->
                    if (sw.isRunning) {
                        activeStopwatch = sw.copy(elapsedMs = sw.elapsedMs + deltaMs)
                        stopwatchLastSyncRealtimeMs = SystemClock.elapsedRealtime()
                    }
                }
            }
        }
        ensureMediaTicker()
        ensureTimerTicker()
        ensureCallTicker()
        ensureScreenRecTicker()
        ensureVoiceMemoTicker()
        ensureStopwatchTicker()
    }

    fun onMediaUpdated(media: IslandActivity.Media?) {
        if (!currentSettings.enableMediaPlayer && media != null && !media.isSimulated) return
        val wasPlaying = activeMedia?.isPlaying == true
        if (media != null) {
            val sig = "${media.trackTitle}|${media.artist}"
            if (hiddenMediaSignature != null) {
                when {
                    !wasPlaying && media.isPlaying -> hiddenMediaSignature = null
                    hiddenMediaSignature != sig && media.isPlaying -> hiddenMediaSignature = null
                    hiddenMediaSignature != sig && !media.isPlaying -> hiddenMediaSignature = sig
                }
            }
        } else {
            hiddenMediaSignature = null
        }
        activeMedia = media
        ensureMediaTicker()
        recomputeState()
    }

    fun onNotificationPosted(notification: IslandActivity.Notification) {
        if (!notification.isSimulated) {
            recordObservedPackage(notification.packageName)
        }
        if (!currentSettings.enableNotifications && !notification.isSimulated) return
        if (!notification.isSimulated && isPackageBlacklisted(notification.packageName)) return

        val existingIdx = notificationQueue.indexOfFirst { it.id == notification.id }
        if (existingIdx >= 0) {
            notificationQueue[existingIdx] = notification
            if (existingIdx == currentNotificationIndex) {
                scheduleNotificationAutoHide(notification.id)
            }
            recomputeState()
            return
        }

        val incomingIsPriority = isPackagePriority(notification.packageName)
        val focusedIsPriority = activeNotification?.let { isPackagePriority(it.packageName) } == true

        if (incomingIsPriority) {
            notificationQueue.add(0, notification)
            currentNotificationIndex = 0
            notificationCycleDirection = 1
            activeReplyAction = null
            scheduleNotificationAutoHide(notification.id)
        } else {
            val insertIdx = notificationQueue
                .indexOfFirst { !isPackagePriority(it.packageName) }
                .let { if (it < 0) notificationQueue.size else it }
            notificationQueue.add(insertIdx, notification)
            if (!focusedIsPriority) {
                currentNotificationIndex = insertIdx
                notificationCycleDirection = 1
                activeReplyAction = null
                scheduleNotificationAutoHide(notification.id)
            }
        }
        recomputeState()
    }

    fun nextNotificationInStack() {
        if (notificationQueue.size <= 1) return
        currentNotificationIndex = (currentNotificationIndex + 1) % notificationQueue.size
        notificationCycleDirection = 1
        activeReplyAction = null
        activeNotification?.let {
            if (isExpanded) scheduleAutoCollapse() else scheduleNotificationAutoHide(it.id)
        }
        recomputeState()
    }

    fun previousNotificationInStack() {
        if (notificationQueue.size <= 1) return
        currentNotificationIndex = (currentNotificationIndex - 1 + notificationQueue.size) % notificationQueue.size
        notificationCycleDirection = -1
        activeReplyAction = null
        activeNotification?.let {
            if (isExpanded) scheduleAutoCollapse() else scheduleNotificationAutoHide(it.id)
        }
        recomputeState()
    }

    private fun removeNotificationFromQueue(id: String) {
        val idx = notificationQueue.indexOfFirst { it.id == id }
        if (idx < 0) return
        val wasFocused = idx == currentNotificationIndex
        notificationQueue.removeAt(idx)
        if (notificationQueue.isEmpty()) {
            currentNotificationIndex = 0
            notificationAutoHideJob?.cancel()
            notificationAutoHideJob = null
            activeReplyAction = null
            if (isExpanded && _uiState.value.primaryActivity is IslandActivity.Notification) {
                isExpanded = false
            }
        } else {
            currentNotificationIndex = when {
                idx < currentNotificationIndex -> currentNotificationIndex - 1
                currentNotificationIndex >= notificationQueue.size -> notificationQueue.size - 1
                else -> currentNotificationIndex
            }
            if (wasFocused) {
                activeReplyAction = null
                activeNotification?.let {
                    if (isExpanded) scheduleAutoCollapse() else scheduleNotificationAutoHide(it.id)
                }
            }
        }
    }

    fun onNotificationRemoved(key: String) {
        if (notificationQueue.any { it.id == key }) {
            removeNotificationFromQueue(key)
            recomputeState()
        }
        if (activeNavigation?.id == key) {
            activeNavigation = null
            hiddenNavKey = null
            if (isExpanded && _uiState.value.primaryActivity is IslandActivity.Navigation) {
                isExpanded = false
            }
            recomputeState()
        }
        if (activeDownload?.id == key) {
            hiddenDownloadIds.remove(key)
            dismissedDownloadIds.remove(key)
            activeDownload = null
            recomputeState()
        }
        if (activeTimer?.id == key) {
            hiddenTimerIds.remove(key)
            activeTimer = null
            timerTickerJob?.cancel()
            recomputeState()
        }
        if (activeStopwatch?.id == key) {
            hiddenStopwatchIds.remove(key)
            activeStopwatch = null
            stopwatchTickerJob?.cancel()
            recomputeState()
        }
        if (activeCast?.id == key) {
            hiddenCastIds.remove(key)
            activeCast = null
            recomputeState()
        }
        if (activeScreenRecording?.id == key) {
            hiddenScreenRecIds.remove(key)
            onScreenRecordingUpdated(null)
        }
        if (activeVoiceMemo?.id == key) {
            hiddenVoiceMemoIds.remove(key)
            onVoiceMemoUpdated(null, showSavedToast = true)
        }
    }

    fun onNavigationUpdated(nav: IslandActivity.Navigation) {
        if (!nav.isSimulated) {
            navTestJob?.cancel()
        }
        val key = nav.packageName.ifBlank { nav.id }
        if (activeNavigation?.id != nav.id && hiddenNavKey != null && hiddenNavKey != key) {
            hiddenNavKey = null
        }
        activeNavigation = nav
        recomputeState()
    }

    fun onDownloadProgressUpdated(download: IslandActivity.DownloadProgress) {
        if (!currentSettings.enableNotifications && !download.isSimulated) return
        if (dismissedDownloadIds.contains(download.id)) return
        activeDownload = download
        recomputeState()
    }

    fun onDownloadCompleted(id: String, title: String) {
        dismissedDownloadIds.remove(id)
        hiddenDownloadIds.remove(id)
        if (activeDownload?.id == id) {
            activeDownload = null
        }
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.ACTION_CONFIRMED,
                title = "Downloaded",
                subtitle = title,
                accentColorArgb = 0xFF30D158
            ),
            durationMs = 2400L
        )
        recomputeState()
    }

    fun onRealTimerDetected(timer: IslandActivity.Timer) {
        val existing = activeTimer
        var snapped = false
        activeTimer = if (existing != null && existing.id == timer.id && !existing.isSimulated) {
            val preservedTotal = maxOf(existing.totalMs, timer.totalMs, timer.remainingMs)
            val diffBig = kotlin.math.abs(existing.remainingMs - timer.remainingMs) >= 1500L
            val resolvedRemaining = if (timer.isPaused ||
                existing.isPaused != timer.isPaused ||
                diffBig
            ) {
                if (diffBig) snapped = true
                timer.remainingMs
            } else {
                existing.remainingMs
            }
            timer.copy(
                remainingMs = resolvedRemaining,
                totalMs = preservedTotal
            )
        } else {
            snapped = true
            timer
        }
        if (snapped || timer.isPaused || existing?.isPaused != timer.isPaused || timerTickerJob?.isActive != true) {
            ensureTimerTicker()
        }
        recomputeState()
    }

    fun onCallStateChanged(call: IslandActivity.Call?) {
        if (!currentSettings.enableCalls && call != null && !call.isSimulated) return
        val isNewCall = activeCall == null && call != null
        if (call == null || isNewCall || call.id != activeCall?.id || call.status == CallStatus.INCOMING) {
            hiddenCallId = null
        }
        activeCall = call
        if (isNewCall) {
            preferredOrderIds.clear()
        }
        if (call?.status == CallStatus.INCOMING) {
            isExpanded = true
        }
        ensureCallTicker()
        recomputeState()
    }

    fun onCallNotificationUpdated(call: IslandActivity.Call) {
        if (!currentSettings.enableCalls && !call.isSimulated) return
        val nowRealtime = SystemClock.elapsedRealtime()
        if (suppressedCallId == call.id && nowRealtime < suppressedCallUntilRealtimeMs) {
            return
        }
        val existing = activeCall
        val isSameOrUpgradeFromTelephony = existing != null && !existing.isSimulated && (
            existing.id == call.id ||
                existing.id == "telephony_call" ||
                (existing.packageName.isNotBlank() && existing.packageName == call.packageName)
            )
        val merged = if (isSameOrUpgradeFromTelephony && existing != null) {
            val isSameStatus = existing.status == call.status
            val mergedStatus = if (existing.status == CallStatus.ACTIVE && call.status == CallStatus.OUTGOING && existing.id == call.id && call.durationSec > 0L) {
                CallStatus.ACTIVE
            } else {
                call.status
            }
            val mergedName = if (isGenericCallName(call.callerName) && !isGenericCallName(existing.callerName)) {
                existing.callerName
            } else {
                call.callerName
            }
            val mergedDuration = if (mergedStatus == CallStatus.ACTIVE) {
                maxOf(if (existing.status == CallStatus.ACTIVE) existing.durationSec else 0L, call.durationSec)
            } else {
                0L
            }
            call.copy(
                callerName = mergedName,
                status = mergedStatus,
                startedAtMs = if (mergedStatus == CallStatus.ACTIVE && isSameStatus) existing.startedAtMs else call.startedAtMs,
                durationSec = mergedDuration,
                isMicMuted = existing.isMicMuted,
                contentIntent = call.contentIntent ?: existing.contentIntent,
                answerIntent = if (mergedStatus == CallStatus.INCOMING) call.answerIntent ?: existing.answerIntent else null,
                declineIntent = call.declineIntent ?: existing.declineIntent,
                hangUpIntent = call.hangUpIntent ?: existing.hangUpIntent,
                muteIntent = call.muteIntent ?: existing.muteIntent
            )
        } else {
            call
        }

        val isNewCall = existing == null || (existing.id != merged.id && existing.id != "telephony_call")
        if (isNewCall || merged.status == CallStatus.INCOMING) {
            hiddenCallId = null
        }
        if (isNewCall) {
            preferredOrderIds.clear()
        }
        val becameIncoming = existing?.status != CallStatus.INCOMING && merged.status == CallStatus.INCOMING
        activeCall = merged
        if (becameIncoming) {
            isExpanded = true
        }
        ensureCallTicker()
        recomputeState()
    }

    fun onCallNotificationRemoved(key: String) {
        if (suppressedCallId == key) {
            suppressedCallId = null
        }
        if (hiddenCallId == key) {
            hiddenCallId = null
        }
        val existing = activeCall ?: return
        if (!existing.isSimulated && existing.id == key) {
            activeCall = null
            callTickerJob?.cancel()
            callTickerJob = null
            if (isExpanded && _uiState.value.primaryActivity is IslandActivity.Call) {
                isExpanded = false
            }
            recomputeState()
        }
    }

    fun onTelephonyPhoneStateChanged(state: String, number: String?, isMicMuted: Boolean) {
        if (!currentSettings.enableCalls) return
        when (state) {
            android.telephony.TelephonyManager.EXTRA_STATE_RINGING -> {
                val existing = activeCall
                if (existing != null && !existing.isSimulated && existing.id != "telephony_call") {
                    val updatedName = if (isGenericCallName(existing.callerName) && !number.isNullOrBlank()) {
                        number
                    } else {
                        existing.callerName
                    }
                    activeCall = existing.copy(
                        callerName = updatedName,
                        status = CallStatus.INCOMING,
                        durationSec = 0L,
                        isMicMuted = isMicMuted
                    )
                    hiddenCallId = null
                    isExpanded = true
                    ensureCallTicker()
                    recomputeState()
                } else {
                    onCallStateChanged(
                        IslandActivity.Call(
                            id = "telephony_call",
                            callerName = number?.takeIf { it.isNotBlank() } ?: "Incoming Call",
                            callerSubtitle = "mobile",
                            status = CallStatus.INCOMING,
                            isMicMuted = isMicMuted,
                            isSimulated = false
                        )
                    )
                }
            }
            android.telephony.TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                val existing = activeCall
                if (existing == null) {
                    onCallStateChanged(
                        IslandActivity.Call(
                            id = "telephony_call",
                            callerName = number?.takeIf { it.isNotBlank() } ?: "Call",
                            callerSubtitle = "mobile",
                            status = CallStatus.OUTGOING,
                            startedAtMs = System.currentTimeMillis(),
                            durationSec = 0L,
                            isMicMuted = isMicMuted,
                            isSimulated = false
                        )
                    )
                } else if (!existing.isSimulated) {
                    val nextStatus = when (existing.status) {
                        CallStatus.INCOMING -> CallStatus.ACTIVE
                        CallStatus.OUTGOING -> CallStatus.OUTGOING
                        CallStatus.ACTIVE -> CallStatus.ACTIVE
                    }
                    val updatedName = if (isGenericCallName(existing.callerName) && !number.isNullOrBlank()) {
                        number
                    } else {
                        existing.callerName
                    }
                    activeCall = existing.copy(
                        callerName = updatedName,
                        status = nextStatus,
                        startedAtMs = if (nextStatus == CallStatus.ACTIVE && existing.status != CallStatus.ACTIVE) {
                            System.currentTimeMillis()
                        } else {
                            existing.startedAtMs
                        },
                        durationSec = if (nextStatus == CallStatus.ACTIVE) existing.durationSec else 0L,
                        isMicMuted = isMicMuted
                    )
                    ensureCallTicker()
                    recomputeState()
                }
            }
            android.telephony.TelephonyManager.EXTRA_STATE_IDLE -> {
                suppressedCallId = null
                hiddenCallId = null
                val existing = activeCall
                if (existing != null && !existing.isSimulated && !existing.isVoipCall) {
                    activeCall = null
                    callTickerJob?.cancel()
                    callTickerJob = null
                    if (isExpanded && _uiState.value.primaryActivity is IslandActivity.Call) {
                        isExpanded = false
                    }
                    recomputeState()
                }
            }
        }
    }

    private fun isGenericCallName(name: String): Boolean {
        val lower = name.trim().lowercase()
        return lower.isEmpty() ||
            lower == "incoming call" ||
            lower == "active call" ||
            lower == "calling" ||
            lower == "call" ||
            lower == "телефон" ||
            lower == "вызов" ||
            lower == "звонок"
    }

    fun onTorchStateChanged(
        cameraId: String?,
        enabled: Boolean,
        strengthLevel: Int = 1,
        maxStrengthLevel: Int = 1
    ) {
        isTorchActive = enabled
        if (enabled) {
            torchHiddenBySwipe = false
            val existingMax = activeTorch?.maxStrengthLevel ?: 1
            val resolvedMax = maxOf(maxStrengthLevel, existingMax, 1)
            activeTorch = IslandActivity.Torch(
                cameraId = cameraId,
                isOn = true,
                strengthLevel = strengthLevel.coerceIn(1, resolvedMax),
                maxStrengthLevel = resolvedMax,
                isSimulated = false
            )
            showSystemIndicator(
                IslandActivity.SystemIndicator(
                    type = IndicatorType.TORCH_ON,
                    title = "On",
                    accentColorArgb = 0xFFFF9F0A
                ),
                durationMs = 1600L
            )
        } else {
            activeTorch = null
            torchHiddenBySwipe = false
            if (isExpanded && _uiState.value.primaryActivity is IslandActivity.Torch) {
                isExpanded = false
            }
        }
        recomputeState()
    }

    fun onTorchStrengthChanged(cameraId: String?, strengthLevel: Int, maxStrengthLevel: Int) {
        val current = activeTorch ?: return
        if (!current.isSimulated) {
            val maxLvl = maxOf(maxStrengthLevel, current.maxStrengthLevel, 1)
            activeTorch = current.copy(
                cameraId = cameraId ?: current.cameraId,
                strengthLevel = strengthLevel.coerceIn(1, maxLvl),
                maxStrengthLevel = maxLvl
            )
            recomputeState()
        }
    }

    fun onHotspotStateChanged(enabled: Boolean) {
        if (isHotspotActive == enabled) return
        isHotspotActive = enabled
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = if (enabled) IndicatorType.HOTSPOT_ON else IndicatorType.HOTSPOT_OFF,
                title = if (enabled) "Hotspot" else "Hotspot Off",
                accentColorArgb = if (enabled) 0xFF0284C7 else 0xFF8E8E93
            ),
            durationMs = 2600L
        )
    }

    fun onDndStateChanged(enabled: Boolean) {
        if (isDndActive == enabled) return
        isDndActive = enabled
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = if (enabled) IndicatorType.DND_ON else IndicatorType.DND_OFF,
                title = "Do Not Disturb",
                subtitle = if (enabled) "On" else "Off",
                accentColorArgb = if (enabled) 0xFF5E5CE6 else 0xFF8E8E93
            ),
            durationMs = 2600L
        )
    }

    fun onBluetoothPowerChanged(enabled: Boolean) {
        if (!currentSettings.enableSystemIndicators) return
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = if (enabled) IndicatorType.BLUETOOTH_ON else IndicatorType.BLUETOOTH_OFF,
                title = "Bluetooth",
                subtitle = if (enabled) "On" else "Off",
                accentColorArgb = if (enabled) 0xFF0A84FF else 0xFF8E8E93
            ),
            durationMs = 2400L
        )
    }

    fun onAirplaneModeChanged(enabled: Boolean) {
        isAirplaneActive = enabled
        if (!currentSettings.enableSystemIndicators) return
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = if (enabled) IndicatorType.AIRPLANE_ON else IndicatorType.AIRPLANE_OFF,
                title = "Airplane",
                subtitle = if (enabled) "On" else "Off",
                accentColorArgb = if (enabled) 0xFFFF9F0A else 0xFF8E8E93
            ),
            durationMs = 2600L
        )
    }

    fun onAlarmSet(formattedTime: String) {
        if (!currentSettings.enableSystemIndicators) return
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.ALARM_SET,
                title = "Alarm",
                subtitle = formattedTime,
                accentColorArgb = 0xFF5E5CE6
            ),
            durationMs = 2000L
        )
    }

    fun onRealStopwatchDetected(stopwatch: IslandActivity.Stopwatch, showFlash: Boolean = true) {
        val existing = activeStopwatch
        val isNew = existing == null
        val merged = if (existing != null && existing.id == stopwatch.id && !existing.isSimulated) {
            val shouldSnap = !stopwatch.isRunning ||
                existing.isRunning != stopwatch.isRunning ||
                kotlin.math.abs(existing.elapsedMs - stopwatch.elapsedMs) >= 1500L
            stopwatch.copy(
                elapsedMs = if (shouldSnap) stopwatch.elapsedMs else existing.elapsedMs
            )
        } else {
            stopwatch
        }
        activeStopwatch = merged
        if (isNew || existing?.isRunning != merged.isRunning || existing?.elapsedMs != merged.elapsedMs) {
            stopwatchLastSyncRealtimeMs = if (merged.isRunning) SystemClock.elapsedRealtime() else 0L
        }
        if (isNew && showFlash && currentSettings.enableSystemIndicators) {
            showSystemIndicator(
                IslandActivity.SystemIndicator(
                    type = IndicatorType.STOPWATCH_START,
                    title = "Stopwatch",
                    subtitle = "Running",
                    accentColorArgb = 0xFFFF9F0A
                ),
                durationMs = 2500L
            )
        } else {
            recomputeState()
        }
        ensureStopwatchTicker()
    }

    fun onVpnStateChanged(active: Boolean) {
        if (isVpnActive == active) return
        isVpnActive = active
        if (!currentSettings.enableSystemIndicators) return
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = if (active) IndicatorType.VPN_ON else IndicatorType.VPN_OFF,
                title = "VPN",
                subtitle = if (active) "Active" else "Off",
                accentColorArgb = if (active) 0xFF30D158 else 0xFF8E8E93
            ),
            durationMs = 2500L
        )
    }

    fun onWifiStateChanged(connected: Boolean, ssid: String? = null) {
        isWifiConnectedSim = connected
        if (!currentSettings.enableSystemIndicators) return
        if (connected) {
            showSystemIndicator(
                IslandActivity.SystemIndicator(
                    type = IndicatorType.WIFI_CONNECTED,
                    title = "Wi-Fi",
                    subtitle = ssid?.takeIf { it.isNotBlank() } ?: "Connected",
                    accentColorArgb = 0xFF0A84FF
                ),
                durationMs = 2500L
            )
        } else {
            onNetworkLost()
        }
    }

    fun onNetworkLost() {
        isWifiConnectedSim = false
        if (!currentSettings.enableSystemIndicators) return
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.WIFI_LOST,
                title = "No Network",
                subtitle = "Offline",
                accentColorArgb = 0xFFFF453A
            ),
            durationMs = 2600L
        )
    }

    fun onBatterySaverChanged(enabled: Boolean) {
        if (isBatterySaverActive == enabled) return
        isBatterySaverActive = enabled
        if (!currentSettings.enableSystemIndicators) return
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = if (enabled) IndicatorType.BATTERY_SAVER_ON else IndicatorType.BATTERY_SAVER_OFF,
                title = "Battery Saver",
                subtitle = if (enabled) "On" else "Off",
                accentColorArgb = if (enabled) 0xFF30D158 else 0xFF8E8E93
            ),
            durationMs = 2500L
        )
    }

    fun onCastStateChanged(
        active: Boolean,
        deviceName: String = "Living Room TV",
        appName: String = "Screen Cast",
        isMiracast: Boolean = false,
        id: String = "cast",
        packageName: String? = null,
        contentIntent: PendingIntent? = null,
        isSimulated: Boolean = false
    ) {
        if (active) {
            val isNew = activeCast == null
            activeCast = IslandActivity.Cast(
                id = id,
                deviceName = deviceName,
                appName = appName,
                packageName = packageName.orEmpty(),
                contentIntent = contentIntent,
                isMiracast = isMiracast,
                isSimulated = isSimulated
            )
            if (isNew && currentSettings.enableSystemIndicators) {
                showSystemIndicator(
                    IslandActivity.SystemIndicator(
                        type = IndicatorType.CAST_STARTED,
                        title = "Cast",
                        subtitle = deviceName,
                        accentColorArgb = 0xFFBF5AF2
                    ),
                    durationMs = 2500L
                )
            } else {
                recomputeState()
            }
        } else {
            if (activeCast == null) return
            hiddenCastIds.remove(activeCast?.id)
            activeCast = null
            if (isExpanded && _uiState.value.primaryActivity is IslandActivity.Cast) {
                isExpanded = false
            }
            if (currentSettings.enableSystemIndicators) {
                showSystemIndicator(
                    IslandActivity.SystemIndicator(
                        type = IndicatorType.CAST_STOPPED,
                        title = "Cast Off",
                        subtitle = deviceName,
                        accentColorArgb = 0xFF8E8E93
                    ),
                    durationMs = 2400L
                )
            } else {
                recomputeState()
            }
        }
    }

    fun onQuickShareEvent(
        title: String = "Quick Share",
        subtitle: String = "File received"
    ) {
        if (!currentSettings.enableSystemIndicators) return
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.QUICK_SHARE,
                title = title,
                subtitle = subtitle,
                accentColorArgb = 0xFF0A84FF
            ),
            durationMs = 2800L
        )
    }

    fun onScreenRecordingUpdated(recording: IslandActivity.ScreenRecording?) {
        if (recording == null) {
            hiddenScreenRecIds.clear()
            activeScreenRecording = null
            screenRecTickerJob?.cancel()
            screenRecTickerJob = null
            if (isExpanded && _uiState.value.primaryActivity is IslandActivity.ScreenRecording) {
                isExpanded = false
            }
        } else {
            val existing = activeScreenRecording
            val sameId = existing != null && existing.id == recording.id
            activeScreenRecording = if (sameId) {
                recording.copy(durationSec = maxOf(existing!!.durationSec, recording.durationSec))
            } else {
                recording
            }
            if (!sameId || screenRecTickerJob?.isActive != true) {
                ensureScreenRecTicker()
            }
        }
        recomputeState()
    }

    fun onVoiceMemoUpdated(memo: IslandActivity.VoiceMemo?, showSavedToast: Boolean = false) {
        if (memo == null) {
            val prevDuration = activeVoiceMemo?.durationSec ?: 0L
            hiddenVoiceMemoIds.clear()
            activeVoiceMemo = null
            voiceMemoTickerJob?.cancel()
            voiceMemoTickerJob = null
            if (isExpanded && _uiState.value.primaryActivity is IslandActivity.VoiceMemo) {
                isExpanded = false
            }
            if (showSavedToast && prevDuration >= 1L) {
                val mins = prevDuration / 60
                val secs = prevDuration % 60
                val formatted = "$mins:${secs.toString().padStart(2, '0')}"
                showSystemIndicator(
                    IslandActivity.SystemIndicator(
                        type = IndicatorType.RECORDING_SAVED,
                        title = "Recording saved",
                        subtitle = formatted,
                        accentColorArgb = 0xFFFF453A
                    ),
                    durationMs = 2400L
                )
            }
        } else {
            val existing = activeVoiceMemo
            val sameId = existing != null && existing.id == memo.id
            activeVoiceMemo = if (sameId) {
                memo.copy(durationSec = maxOf(existing!!.durationSec, memo.durationSec))
            } else {
                memo
            }
            if (!sameId || existing?.isPaused != memo.isPaused || memo.isPaused || voiceMemoTickerJob?.isActive != true) {
                ensureVoiceMemoTicker()
            }
        }
        recomputeState()
    }

    fun showSystemIndicator(indicator: IslandActivity.SystemIndicator, durationMs: Long = 2800L) {
        if (!currentSettings.enableSystemIndicators) return
        activeToast = indicator
        toastJob?.cancel()
        toastJob = scope.launch {
            delay(durationMs)
            if (activeToast?.timestampMs == indicator.timestampMs) {
                activeToast = null
                recomputeState()
            }
        }
        recomputeState()
    }

    fun updatePrivacyStatus(micActive: Boolean? = null, cameraActive: Boolean? = null) {
        val nextMic = micActive ?: privacyStatus.isMicActive
        val nextCam = cameraActive ?: privacyStatus.isCameraActive
        val turnedOnMic = !privacyStatus.isMicActive && nextMic
        val turnedOnCam = !privacyStatus.isCameraActive && nextCam
        privacyStatus = PrivacyStatus(isMicActive = nextMic, isCameraActive = nextCam)

        if (currentSettings.enablePrivacyIndicators) {
            if (turnedOnCam) {
                showSystemIndicator(
                    IslandActivity.SystemIndicator(
                        type = IndicatorType.PRIVACY_CAMERA,
                        title = "Camera",
                        accentColorArgb = 0xFF30D158
                    ),
                    durationMs = 2000L
                )
            } else if (turnedOnMic) {
                showSystemIndicator(
                    IslandActivity.SystemIndicator(
                        type = IndicatorType.PRIVACY_MIC,
                        title = "Microphone",
                        accentColorArgb = 0xFFFF9F0A
                    ),
                    durationMs = 2000L
                )
            }
        }
        recomputeState()
    }

    fun onPrimaryTap() {
        if (currentSettings.swapTapAndLongPress) {
            toggleExpand()
        } else {
            val primary = _uiState.value.primaryActivity
            when (primary) {
                is IslandActivity.Notification -> {
                    if (!isExpanded) {
                        expand()
                    } else if (activeReplyAction == null) {
                        openNotification(primary)
                    }
                }
                is IslandActivity.Call,
                is IslandActivity.Media,
                is IslandActivity.Navigation,
                is IslandActivity.Timer,
                is IslandActivity.Stopwatch,
                is IslandActivity.Cast,
                is IslandActivity.DownloadProgress,
                is IslandActivity.ScreenRecording,
                is IslandActivity.VoiceMemo,
                is IslandActivity.Torch -> toggleExpand()
                is IslandActivity.SystemIndicator -> {
                    activeToast = null
                    recomputeState()
                }
                null -> Unit
            }
        }
    }

    fun onPrimaryLongPress() {
        if (currentSettings.swapTapAndLongPress) {
            val primary = _uiState.value.primaryActivity
            when (primary) {
                is IslandActivity.Notification -> openNotification(primary)
                is IslandActivity.Navigation -> openNavigation(primary)
                else -> toggleExpand()
            }
        } else {
            toggleExpand()
        }
    }

    fun onSecondaryBubbleTap() {
        if (_uiState.value.secondaryActivity == null) return
        isExpanded = true
        scheduleAutoCollapse()
        recomputeState()
    }

    fun onSecondarySwipeLeft() {
        val currentPrimary = _uiState.value.primaryActivity ?: return
        val currentSecondary = _uiState.value.secondaryActivity ?: return
        val currentIds = _uiState.value.activeActivities
            .filter { it !is IslandActivity.SystemIndicator && it !is IslandActivity.Notification }
            .map { it.id }
            .toMutableList()
        if (!currentIds.contains(currentPrimary.id)) currentIds.add(0, currentPrimary.id)
        if (!currentIds.contains(currentSecondary.id)) currentIds.add(1, currentSecondary.id)
        val pIdx = currentIds.indexOf(currentPrimary.id)
        val sIdx = currentIds.indexOf(currentSecondary.id)
        if (pIdx >= 0 && sIdx >= 0) {
            currentIds[pIdx] = currentSecondary.id
            currentIds[sIdx] = currentPrimary.id
            preferredOrderIds.clear()
            preferredOrderIds.addAll(currentIds)
            recomputeState()
        }
    }

    fun openAllEventsList() {
        if (_uiState.value.activeActivities.isEmpty()) return
        isAllEventsOpen = true
        isExpanded = false
        expandAutoCollapseJob?.cancel()
        recomputeState()
    }

    fun closeAllEventsList() {
        if (!isAllEventsOpen) return
        isAllEventsOpen = false
        recomputeState()
    }

    fun selectActivityFromList(activityId: String) {
        isAllEventsOpen = false
        val queuedNotifIdx = notificationQueue.indexOfFirst { it.id == activityId }
        if (queuedNotifIdx >= 0) {
            currentNotificationIndex = queuedNotifIdx
            activeToast = null
            isExpanded = true
            scheduleAutoCollapse()
            recomputeState()
            return
        }
        if (activityId == activeToast?.id) {
            isExpanded = false
            recomputeState()
            return
        }
        // Clear transient toast so user's chosen ongoing event surfaces cleanly
        toastJob?.cancel()
        activeToast = null
        if (notificationQueue.isNotEmpty()) {
            notificationAutoHideJob?.cancel()
            notificationAutoHideJob = null
            notificationQueue.clear()
            currentNotificationIndex = 0
            activeReplyAction = null
        }

        if (activityId == activeCall?.id) {
            hiddenCallId = null
        }
        val currentIds = _uiState.value.activeActivities
            .filter { it !is IslandActivity.SystemIndicator && it !is IslandActivity.Notification }
            .map { it.id }
            .toMutableList()
        currentIds.remove(activityId)
        currentIds.add(0, activityId)
        preferredOrderIds.clear()
        preferredOrderIds.addAll(currentIds)
        isExpanded = false
        recomputeState()
    }

    fun dismissActivityById(activityId: String) {
        dismissActivityInternal(activityId)
        preferredOrderIds.remove(activityId)
        recomputeState()
        if (_uiState.value.activeActivities.isEmpty()) {
            isAllEventsOpen = false
            recomputeState()
        }
    }

    fun onSwipeDismiss() {
        val primary = _uiState.value.primaryActivity ?: return
        expandAutoCollapseJob?.cancel()
        activeReplyAction = null
        isExpanded = false
        dismissActivityInternal(primary.id)
        preferredOrderIds.remove(primary.id)
        recomputeState()
    }

    private fun dismissActivityInternal(activityId: String) {
        val queuedNotif = notificationQueue.firstOrNull { it.id == activityId }
        when {
            queuedNotif != null -> {
                if (!queuedNotif.isSimulated) {
                    notificationDelegate?.dismissNotification(queuedNotif.id)
                }
                removeNotificationFromQueue(queuedNotif.id)
            }
            activeNavigation?.id == activityId -> {
                val nav = activeNavigation!!
                if (nav.isSimulated) {
                    navTestJob?.cancel()
                    activeNavigation = null
                } else {
                    hiddenNavKey = nav.packageName.ifBlank { nav.id }
                }
            }
            activeDownload?.id == activityId -> {
                val dl = activeDownload!!
                if (dl.isSimulated) {
                    dismissedDownloadIds.add(activityId)
                    activeDownload = null
                } else {
                    hiddenDownloadIds.add(activityId)
                }
            }
            activeTimer?.id == activityId -> {
                val timer = activeTimer!!
                if (timer.isSimulated) {
                    timerTickerJob?.cancel()
                    activeTimer = null
                } else {
                    hiddenTimerIds.add(timer.id)
                }
            }
            activeStopwatch?.id == activityId -> {
                val sw = activeStopwatch!!
                if (sw.isSimulated) {
                    stopwatchTickerJob?.cancel()
                    activeStopwatch = null
                } else {
                    hiddenStopwatchIds.add(sw.id)
                }
            }
            activeCast?.id == activityId -> {
                val cast = activeCast!!
                if (cast.isSimulated) {
                    activeCast = null
                } else {
                    hiddenCastIds.add(cast.id)
                }
            }
            activeTorch?.id == activityId -> {
                torchHiddenBySwipe = true
            }
            activeScreenRecording?.id == activityId -> {
                val rec = activeScreenRecording!!
                if (rec.isSimulated) {
                    screenRecTickerJob?.cancel()
                    activeScreenRecording = null
                } else {
                    hiddenScreenRecIds.add(rec.id)
                }
            }
            activeVoiceMemo?.id == activityId -> {
                val memo = activeVoiceMemo!!
                if (memo.isSimulated) {
                    voiceMemoTickerJob?.cancel()
                    activeVoiceMemo = null
                } else {
                    hiddenVoiceMemoIds.add(memo.id)
                }
            }
            activeToast?.id == activityId -> {
                toastJob?.cancel()
                activeToast = null
            }
            activeCall?.id == activityId -> {
                val call = activeCall!!
                if (call.isSimulated) {
                    callTickerJob?.cancel()
                    activeCall = null
                } else {
                    hiddenCallId = call.id
                }
            }
            activeMedia?.id == activityId -> {
                val media = activeMedia!!
                hiddenMediaSignature = "${media.trackTitle}|${media.artist}"
            }
        }
    }

    fun expand() {
        if (_uiState.value.primaryActivity == null) return
        isExpanded = true
        scheduleAutoCollapse()
        recomputeState()
    }

    fun collapse() {
        isExpanded = false
        activeReplyAction = null
        expandAutoCollapseJob?.cancel()
        activeNotification?.let { scheduleNotificationAutoHide(it.id) }
        recomputeState()
    }

    private fun toggleExpand() {
        if (_uiState.value.primaryActivity == null) return
        isExpanded = !isExpanded
        if (isExpanded) {
            scheduleAutoCollapse()
        } else {
            activeReplyAction = null
            expandAutoCollapseJob?.cancel()
            activeNotification?.let { scheduleNotificationAutoHide(it.id) }
        }
        recomputeState()
    }

    private fun scheduleAutoCollapse() {
        expandAutoCollapseJob?.cancel()
        if (activeReplyAction != null) return
        val primary = _uiState.value.primaryActivity
        if (primary is IslandActivity.Call && primary.status == CallStatus.INCOMING) return
        if (primary is IslandActivity.Notification && !currentSettings.autoHideNotifications) {
            expandAutoCollapseJob = null
            return
        }
        val collapseDelayMs = if (primary is IslandActivity.Notification) {
            maxOf(currentSettings.notificationAutoHideSeconds.coerceIn(2, 20) * 1000L, 6000L)
        } else {
            9000L
        }
        expandAutoCollapseJob = scope.launch {
            delay(collapseDelayMs)
            if (activeReplyAction == null) {
                isExpanded = false
                activeNotification?.let { scheduleNotificationAutoHide(it.id) }
                recomputeState()
            }
        }
    }

    // --- Interactive Controls ---

    fun mediaPlayPause() {
        scheduleAutoCollapse()
        val media = activeMedia ?: return
        hiddenMediaSignature = null
        if (media.isSimulated) {
            activeMedia = media.copy(isPlaying = !media.isPlaying)
            ensureMediaTicker()
            recomputeState()
        } else {
            mediaControlDelegate?.playPause()
        }
    }

    fun mediaNext() {
        scheduleAutoCollapse()
        val media = activeMedia ?: return
        hiddenMediaSignature = null
        if (media.isSimulated) {
            simulatedTrackIndex = (simulatedTrackIndex + 1) % simulatedTracks.size
            val (title, artist, color) = simulatedTracks[simulatedTrackIndex]
            activeMedia = media.copy(
                trackTitle = title,
                artist = artist,
                accentColorArgb = color,
                albumArt = createSimulatedArt(color),
                positionMs = 0L,
                isPlaying = true
            )
            ensureMediaTicker()
            recomputeState()
        } else {
            mediaControlDelegate?.skipNext()
        }
    }

    fun mediaPrevious() {
        scheduleAutoCollapse()
        val media = activeMedia ?: return
        hiddenMediaSignature = null
        if (media.isSimulated) {
            simulatedTrackIndex = (simulatedTrackIndex - 1 + simulatedTracks.size) % simulatedTracks.size
            val (title, artist, color) = simulatedTracks[simulatedTrackIndex]
            activeMedia = media.copy(
                trackTitle = title,
                artist = artist,
                accentColorArgb = color,
                albumArt = createSimulatedArt(color),
                positionMs = 0L,
                isPlaying = true
            )
            ensureMediaTicker()
            recomputeState()
        } else {
            mediaControlDelegate?.skipPrevious()
        }
    }

    fun mediaSeekTo(positionMs: Long) {
        scheduleAutoCollapse()
        val media = activeMedia ?: return
        if (media.isSimulated) {
            activeMedia = media.copy(positionMs = positionMs.coerceIn(0L, media.durationMs))
            recomputeState()
        } else {
            mediaControlDelegate?.seekTo(positionMs)
            activeMedia = media.copy(positionMs = positionMs.coerceIn(0L, media.durationMs))
            recomputeState()
        }
    }

    private fun sendPendingIntentWithBal(
        pendingIntent: PendingIntent?,
        fillInIntent: Intent? = null
    ): Boolean {
        if (pendingIntent == null) return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                    .toBundle()
                pendingIntent.send(context, 0, fillInIntent, null, null, null, options)
            } else if (fillInIntent != null) {
                pendingIntent.send(context, 0, fillInIntent)
            } else {
                pendingIntent.send()
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun launchPackage(packageName: String?): Boolean {
        val pkg = packageName?.takeIf { it.isNotBlank() && it != context.packageName } ?: return false
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(pkg) ?: run {
            val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(pkg)
            }
            pm.queryIntentActivities(mainIntent, 0).firstOrNull()?.activityInfo?.let { info ->
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setClassName(info.packageName, info.name)
                }
            }
        }
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            return runCatching {
                context.startActivity(launchIntent)
                true
            }.getOrDefault(false)
        }
        return false
    }

    private fun launchActivityTarget(contentIntent: PendingIntent?, packageName: String?): Boolean {
        val isActivityPendingIntent = contentIntent != null &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || contentIntent.isActivity)
        if (isActivityPendingIntent && sendPendingIntentWithBal(contentIntent)) return true
        return launchPackage(packageName)
    }

    fun openNotification(notification: IslandActivity.Notification) {
        launchActivityTarget(notification.contentIntent, notification.packageName)
        removeNotificationFromQueue(notification.id)
        isExpanded = false
        recomputeState()
    }

    fun openNavigation(nav: IslandActivity.Navigation) {
        launchActivityTarget(nav.contentIntent, nav.packageName)
        isExpanded = false
        recomputeState()
    }

    fun openMedia(media: IslandActivity.Media) {
        launchActivityTarget(media.contentIntent, media.packageName)
        isExpanded = false
        recomputeState()
    }

    fun openDownload(dl: IslandActivity.DownloadProgress) {
        launchActivityTarget(dl.contentIntent, dl.packageName)
        isExpanded = false
        recomputeState()
    }

    fun openCall(call: IslandActivity.Call) {
        launchActivityTarget(call.contentIntent, call.packageName)
        isExpanded = false
        recomputeState()
    }

    fun dismissNotification() {
        val current = activeNotification ?: return
        if (!current.isSimulated) {
            notificationDelegate?.dismissNotification(current.id)
        }
        removeNotificationFromQueue(current.id)
        if (notificationQueue.isEmpty()) {
            isExpanded = false
        }
        recomputeState()
    }

    fun onNotificationActionClick(action: NotificationActionItem) {
        if (action.isReplyAction) {
            activeReplyAction = action
            notificationAutoHideJob?.cancel()
            expandAutoCollapseJob?.cancel()
            isExpanded = true
            recomputeState()
        } else {
            sendPendingIntentWithBal(action.actionIntent)
            activeNotification?.let { removeNotificationFromQueue(it.id) }
            if (notificationQueue.isEmpty()) {
                isExpanded = false
            }
            recomputeState()
        }
    }

    fun cancelInlineReply() {
        activeReplyAction = null
        scheduleAutoCollapse()
        recomputeState()
    }

    fun submitInlineReply(text: String) {
        val trimmed = text.trim()
        val action = activeReplyAction ?: return
        if (trimmed.isEmpty()) return

        if (action.remoteInput != null && action.actionIntent != null) {
            try {
                val replyIntent = Intent()
                val bundle = Bundle().apply {
                    putCharSequence(action.remoteInput.resultKey, trimmed)
                }
                RemoteInput.addResultsToIntent(arrayOf(action.remoteInput), replyIntent, bundle)
                sendPendingIntentWithBal(action.actionIntent, replyIntent)
            } catch (_: Throwable) {
            }
        }

        activeReplyAction = null
        activeNotification?.let { removeNotificationFromQueue(it.id) }
        isExpanded = false
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.ACTION_CONFIRMED,
                title = "Sent",
                subtitle = trimmed,
                accentColorArgb = 0xFF30D158
            ),
            durationMs = 2000L
        )
        recomputeState()
    }

    fun acceptCall() {
        val call = activeCall ?: return
        if (!call.isSimulated) {
            val answered = sendPendingIntentWithBal(call.answerIntent)
            if (!answered) {
                launchActivityTarget(call.contentIntent, call.packageName)
            }
        }
        activeCall = call.copy(
            status = CallStatus.ACTIVE,
            startedAtMs = System.currentTimeMillis(),
            durationSec = 0L,
            answerIntent = null
        )
        isExpanded = false
        ensureCallTicker()
        recomputeState()
    }

    fun toggleCallMute() {
        scheduleAutoCollapse()
        val call = activeCall ?: return
        val nextMuted = !call.isMicMuted
        activeCall = call.copy(isMicMuted = nextMuted)
        if (!call.isSimulated) {
            if (call.muteIntent != null) {
                sendPendingIntentWithBal(call.muteIntent)
            }
            callControlDelegate?.setMicrophoneMute(nextMuted)
        }
        recomputeState()
    }

    fun endOrDeclineCall() {
        val call = activeCall
        if (call != null && !call.isSimulated) {
            val targetIntent = if (call.status == CallStatus.INCOMING) {
                call.declineIntent ?: call.hangUpIntent
            } else {
                call.hangUpIntent ?: call.declineIntent
            }
            val sent = sendPendingIntentWithBal(targetIntent)
            if (!sent) {
                if (call.id != "telephony_call") {
                    notificationDelegate?.dismissNotification(call.id)
                }
                launchActivityTarget(call.contentIntent, call.packageName)
            }
            if (call.id != "telephony_call") {
                suppressedCallId = call.id
                suppressedCallUntilRealtimeMs = SystemClock.elapsedRealtime() + 2500L
            }
        }
        hiddenCallId = null
        activeCall = null
        isExpanded = false
        callTickerJob?.cancel()
        callTickerJob = null
        recomputeState()
    }

    fun toggleTimerPause() {
        scheduleAutoCollapse()
        val timer = activeTimer ?: return
        activeTimer = timer.copy(isPaused = !timer.isPaused)
        ensureTimerTicker()
        recomputeState()
    }

    fun cancelTimer() {
        activeTimer = null
        isExpanded = false
        timerTickerJob?.cancel()
        recomputeState()
    }

    fun toggleStopwatchPause() {
        scheduleAutoCollapse()
        syncRunningStopwatchFromWallClock()
        val sw = activeStopwatch ?: return
        val nextRunning = !sw.isRunning
        activeStopwatch = sw.copy(isRunning = nextRunning)
        stopwatchLastSyncRealtimeMs = if (nextRunning) SystemClock.elapsedRealtime() else 0L
        recomputeState()
        ensureStopwatchTicker()
    }

    fun lapStopwatch() {
        scheduleAutoCollapse()
        syncRunningStopwatchFromWallClock()
        val sw = activeStopwatch ?: return
        val updatedLaps = (listOf(sw.elapsedMs) + sw.laps).take(4)
        activeStopwatch = sw.copy(laps = updatedLaps)
        recomputeState()
    }

    fun resetStopwatch() {
        activeStopwatch = null
        stopwatchLastSyncRealtimeMs = 0L
        stopwatchTickerJob?.cancel()
        stopwatchTickerJob = null
        if (isExpanded && _uiState.value.primaryActivity is IslandActivity.Stopwatch) {
            isExpanded = false
        }
        recomputeState()
    }

    fun disconnectCast() {
        val cast = activeCast ?: return
        onCastStateChanged(
            active = false,
            deviceName = cast.deviceName,
            appName = cast.appName,
            isMiracast = cast.isMiracast,
            id = cast.id,
            isSimulated = cast.isSimulated
        )
    }

    fun setTorchStrength(level: Int) {
        scheduleAutoCollapse()
        val torch = activeTorch ?: return
        val clamped = level.coerceIn(1, torch.maxStrengthLevel.coerceAtLeast(1))
        activeTorch = torch.copy(strengthLevel = clamped)
        if (!torch.isSimulated) {
            torchControlDelegate?.setTorchStrength(torch.cameraId, clamped)
        }
        recomputeState()
    }

    fun turnOffTorch() {
        val torch = activeTorch ?: return
        if (torch.isSimulated) {
            isTorchActive = false
            activeTorch = null
            isExpanded = false
            recomputeState()
        } else {
            torchControlDelegate?.setTorchEnabled(torch.cameraId, false)
        }
    }

    fun stopScreenRecording() {
        val rec = activeScreenRecording ?: return
        sendPendingIntentWithBal(rec.stopIntent)
        if (!rec.isSimulated && rec.id != "screen_rec") {
            notificationDelegate?.dismissNotification(rec.id)
        }
        onScreenRecordingUpdated(null)
    }

    fun stopVoiceMemo() {
        val memo = activeVoiceMemo ?: return
        sendPendingIntentWithBal(memo.stopIntent)
        if (!memo.isSimulated && memo.id != "voice_memo") {
            notificationDelegate?.dismissNotification(memo.id)
        }
        onVoiceMemoUpdated(null, showSavedToast = true)
    }

    fun clearAllTestActivities() {
        toastJob?.cancel()
        notificationAutoHideJob?.cancel()
        expandAutoCollapseJob?.cancel()
        navTestJob?.cancel()
        screenRecTickerJob?.cancel()
        voiceMemoTickerJob?.cancel()
        stopwatchTickerJob?.cancel()
        activeToast = null
        activeReplyAction = null
        isAllEventsOpen = false
        preferredOrderIds.clear()
        isExpanded = false
        hiddenMediaSignature = null
        hiddenNavKey = null
        hiddenCallId = null
        hiddenDownloadIds.clear()
        hiddenTimerIds.clear()
        hiddenStopwatchIds.clear()
        hiddenCastIds.clear()
        hiddenScreenRecIds.clear()
        hiddenVoiceMemoIds.clear()
        torchHiddenBySwipe = false
        if (activeCall?.isSimulated == true) activeCall = null
        notificationQueue.removeAll { it.isSimulated }
        currentNotificationIndex = currentNotificationIndex.coerceIn(0, (notificationQueue.size - 1).coerceAtLeast(0))
        if (activeNavigation?.isSimulated == true) activeNavigation = null
        if (activeDownload?.isSimulated == true) activeDownload = null
        if (activeMedia?.isSimulated == true) activeMedia = null
        if (activeTimer?.isSimulated == true) activeTimer = null
        if (activeStopwatch?.isSimulated == true) activeStopwatch = null
        if (activeCast?.isSimulated == true) activeCast = null
        if (activeScreenRecording?.isSimulated == true) activeScreenRecording = null
        if (activeVoiceMemo?.isSimulated == true) activeVoiceMemo = null
        if (activeTorch?.isSimulated == true) {
            activeTorch = null
            isTorchActive = false
        }
        privacyStatus = PrivacyStatus(isMicActive = false, isCameraActive = false)
        ensureMediaTicker()
        ensureTimerTicker()
        ensureStopwatchTicker()
        ensureCallTicker()
        recomputeState()
    }

    // --- Test Lab Triggers ---

    fun triggerTestMedia() {
        hiddenMediaSignature = null
        val (title, artist, color) = simulatedTracks[simulatedTrackIndex]
        activeMedia = IslandActivity.Media(
            trackTitle = title,
            artist = artist,
            albumArt = createSimulatedArt(color),
            accentColorArgb = color,
            isPlaying = true,
            positionMs = 42_000L,
            durationMs = 200_000L,
            audioDeviceName = "AirPods Pro",
            isSimulated = true
        )
        isExpanded = false
        ensureMediaTicker()
        recomputeState()
    }

    fun triggerTestNavigation() {
        hiddenNavKey = null
        navTestJob?.cancel()
        val steps = listOf(
            IslandActivity.Navigation(
                id = "sim_nav",
                appName = "Yandex Maps",
                packageName = "ru.yandex.yandexmaps",
                distanceText = "350 m",
                instruction = "Turn right onto Tverskaya St",
                etaText = "12 min • 4.8 km",
                direction = ManeuverDirection.RIGHT,
                accentColorArgb = 0xFF30D158,
                isSimulated = true
            ),
            IslandActivity.Navigation(
                id = "sim_nav",
                appName = "Google Maps",
                packageName = "com.google.android.apps.maps",
                distanceText = "120 m",
                instruction = "Keep left onto Garden Ring",
                etaText = "10 min • 4.4 km",
                direction = ManeuverDirection.SLIGHT_LEFT,
                accentColorArgb = 0xFF0A84FF,
                isSimulated = true
            ),
            IslandActivity.Navigation(
                id = "sim_nav",
                appName = "Yandex Maps",
                packageName = "ru.yandex.yandexmaps",
                distanceText = "80 m",
                instruction = "Take 2nd exit at roundabout",
                etaText = "9 min • 4.2 km",
                direction = ManeuverDirection.ROUNDABOUT,
                accentColorArgb = 0xFF30D158,
                isSimulated = true
            )
        )
        activeNavigation = steps.first()
        isExpanded = false
        recomputeState()

        navTestJob = scope.launch {
            for (step in steps.drop(1)) {
                delay(3800L)
                if (activeNavigation?.isSimulated != true) break
                activeNavigation = step
                recomputeState()
            }
        }
    }

    fun triggerTestIncomingCall() {
        preferredOrderIds.clear()
        activeCall = IslandActivity.Call(
            callerName = "Tania Castillo",
            callerSubtitle = "mobile",
            status = CallStatus.INCOMING,
            isSimulated = true
        )
        isExpanded = true
        ensureCallTicker()
        recomputeState()
    }

    fun triggerTestNotification() {
        onNotificationPosted(
            IslandActivity.Notification(
                id = "sim_notif_${System.currentTimeMillis()}",
                packageName = context.packageName,
                appName = "Telegram",
                appIcon = createSimulatedBadgeArt(0xFF2AABEE, "TG"),
                title = "Alina Morozova",
                text = "Hey! Check out the new Dynamic Island — swipe sideways to dismiss, and Reply works right inside 🔥",
                accentColorArgb = 0xFF2AABEE,
                actions = listOf(
                    NotificationActionItem(
                        title = "Reply",
                        isSimulatedReply = true
                    ),
                    NotificationActionItem(
                        title = "Mark Read",
                        isSimulatedReply = false
                    )
                ),
                isSimulated = true
            )
        )
    }

    fun triggerTestDownloadProgress() {
        val downloadId = "sim_dl"
        dismissedDownloadIds.remove(downloadId)
        hiddenDownloadIds.remove(downloadId)
        scope.launch {
            for (pct in listOf(18, 42, 68, 89, 100)) {
                if (dismissedDownloadIds.contains(downloadId)) break
                if (pct == 100) {
                    onDownloadCompleted(downloadId, "Update_iOS_Pack.zip")
                } else {
                    onDownloadProgressUpdated(
                        IslandActivity.DownloadProgress(
                            id = downloadId,
                            appName = "Chrome",
                            title = "Update_iOS_Pack.zip",
                            subtitle = "142 MB",
                            appIcon = createSimulatedBadgeArt(0xFF0A84FF, "DL"),
                            progress = pct,
                            max = 100,
                            accentColorArgb = 0xFF0A84FF,
                            isSimulated = true
                        )
                    )
                    delay(1200L)
                }
            }
        }
    }

    fun triggerTestTorch() {
        val next = !(activeTorch?.isOn == true)
        if (next) {
            isTorchActive = true
            torchHiddenBySwipe = false
            activeTorch = IslandActivity.Torch(
                isOn = true,
                strengthLevel = 3,
                maxStrengthLevel = 5,
                isSimulated = true
            )
            isExpanded = true
            scheduleAutoCollapse()
        } else {
            isTorchActive = false
            activeTorch = null
            isExpanded = false
        }
        recomputeState()
    }

    fun triggerTestHotspot() {
        onHotspotStateChanged(!isHotspotActive)
    }

    fun triggerTestDnd() {
        onDndStateChanged(!isDndActive)
    }

    fun triggerTestHeadphones() {
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.BLUETOOTH_CONNECTED,
                title = "AirPods Pro",
                subtitle = "Connected",
                batteryPercent = 94,
                accentColorArgb = 0xFF0A84FF
            ),
            durationMs = 3400L
        )
    }

    fun triggerTestCharging() {
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.CHARGING,
                title = "Charging",
                batteryPercent = 82,
                progress = 0.82f,
                accentColorArgb = 0xFF30D158
            ),
            durationMs = 3200L
        )
    }

    fun triggerTestLowBattery() {
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.LOW_BATTERY,
                title = "Low Battery",
                batteryPercent = 15,
                progress = 0.15f,
                accentColorArgb = 0xFFFF453A
            ),
            durationMs = 3400L
        )
    }

    fun triggerTestSilentMode(silent: Boolean) {
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = if (silent) IndicatorType.SILENT else IndicatorType.RINGER_NORMAL,
                title = if (silent) "Silent" else "Ring",
                accentColorArgb = if (silent) 0xFFFF453A else 0xFF30D158
            ),
            durationMs = 2600L
        )
    }

    fun triggerTestBluetoothOn() {
        onBluetoothPowerChanged(true)
    }

    fun triggerTestAirplaneMode() {
        onAirplaneModeChanged(!isAirplaneActive)
    }

    fun triggerTestTimer(seconds: Int = 90) {
        activeTimer = IslandActivity.Timer(
            label = "Timer",
            remainingMs = seconds * 1000L,
            totalMs = seconds * 1000L,
            isPaused = false,
            isSimulated = true
        )
        ensureTimerTicker()
        recomputeState()
    }

    fun triggerTestFaceUnlock() {
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.FACE_UNLOCK,
                title = "Face ID",
                accentColorArgb = 0xFF30D158
            ),
            durationMs = 2200L
        )
    }

    fun triggerTestPrivacyDots() {
        val next = !(privacyStatus.isMicActive || privacyStatus.isCameraActive)
        updatePrivacyStatus(micActive = next, cameraActive = next)
    }

    fun triggerTestScreenRecording() {
        if (activeScreenRecording != null) {
            stopScreenRecording()
        } else {
            onScreenRecordingUpdated(
                IslandActivity.ScreenRecording(
                    id = "sim_screen_rec",
                    durationSec = 1L,
                    isSimulated = true
                )
            )
            isExpanded = false
            recomputeState()
        }
    }

    fun triggerTestVoiceMemo() {
        if (activeVoiceMemo != null) {
            stopVoiceMemo()
        } else {
            onVoiceMemoUpdated(
                IslandActivity.VoiceMemo(
                    id = "sim_voice_memo",
                    label = "Voice Memo",
                    durationSec = 4L,
                    isSimulated = true
                )
            )
            isExpanded = false
            recomputeState()
        }
    }

    fun triggerTestAlarmSet() {
        onAlarmSet("07:30")
    }

    fun triggerTestFindMy() {
        showSystemIndicator(
            IslandActivity.SystemIndicator(
                type = IndicatorType.FIND_MY,
                title = "Find My",
                accentColorArgb = 0xFF30D158
            ),
            durationMs = 3000L
        )
    }

    fun triggerTestSplitDualMode() {
        preferredOrderIds.clear()
        triggerTestMedia()
        triggerTestTimer(125)
        isExpanded = false
        recomputeState()
    }

    fun triggerTestStopwatch() {
        if (activeStopwatch != null) {
            resetStopwatch()
        } else {
            onRealStopwatchDetected(
                IslandActivity.Stopwatch(
                    id = "sim_stopwatch",
                    label = "Stopwatch",
                    elapsedMs = 0L,
                    isRunning = true,
                    isSimulated = true
                ),
                showFlash = true
            )
        }
    }

    fun triggerTestVpn() {
        onVpnStateChanged(!isVpnActive)
    }

    fun triggerTestWifi() {
        onWifiStateChanged(!isWifiConnectedSim, ssid = "Home 5G")
    }

    fun triggerTestBatterySaver() {
        onBatterySaverChanged(!isBatterySaverActive)
    }

    fun triggerTestCast() {
        val next = activeCast == null
        onCastStateChanged(
            active = next,
            deviceName = "Living Room TV",
            appName = "Screen Cast",
            id = "sim_cast",
            isSimulated = true
        )
    }

    fun triggerTestQuickShare() {
        onQuickShareEvent(
            title = "Quick Share",
            subtitle = "IMG_2049.jpg"
        )
    }

    fun triggerTestNotificationStack() {
        val now = System.currentTimeMillis()
        onNotificationPosted(
            IslandActivity.Notification(
                id = "sim_stack_1_$now",
                packageName = "org.telegram.messenger",
                appName = "Telegram",
                appIcon = createSimulatedBadgeArt(0xFF2AABEE, "TG"),
                title = "Maxim",
                text = "Sent the new island mockups — try swiping through the notification stack!",
                accentColorArgb = 0xFF2AABEE,
                actions = listOf(
                    NotificationActionItem(
                        title = "Reply",
                        isSimulatedReply = true
                    )
                ),
                isSimulated = true
            )
        )
        onNotificationPosted(
            IslandActivity.Notification(
                id = "sim_stack_2_$now",
                packageName = "com.google.android.gm",
                appName = "Gmail",
                appIcon = createSimulatedBadgeArt(0xFFEA4335, "GM"),
                title = "GitHub Build",
                text = "Release workflow succeeded for Dynamic Island v2.4",
                accentColorArgb = 0xFFEA4335,
                isSimulated = true
            )
        )
        onNotificationPosted(
            IslandActivity.Notification(
                id = "sim_stack_3_$now",
                packageName = "com.spotify.music",
                appName = "Spotify",
                appIcon = createSimulatedBadgeArt(0xFF1DB954, "SP"),
                title = "Release Radar",
                text = "Your updated Friday new-music mix is ready",
                accentColorArgb = 0xFF1DB954,
                isSimulated = true
            )
        )
    }

    // --- Tickers & State Computation ---

    private fun syncRunningStopwatchFromWallClock() {
        val sw = activeStopwatch ?: return
        if (!sw.isRunning) return
        val now = SystemClock.elapsedRealtime()
        val prev = stopwatchLastSyncRealtimeMs
        if (prev > 0L && now > prev) {
            activeStopwatch = sw.copy(elapsedMs = sw.elapsedMs + (now - prev))
        }
        stopwatchLastSyncRealtimeMs = now
    }

    private fun ensureMediaTicker() {
        mediaTickerJob?.cancel()
        mediaTickerJob = null
        if (isScreenOff) return
        val media = activeMedia ?: return
        if (!media.isPlaying) return
        mediaTickerJob = scope.launch {
            while (true) {
                delay(500L)
                if (isScreenOff) break
                val current = activeMedia ?: break
                if (!current.isPlaying) break
                val nextPos = current.positionMs + 500L
                if (nextPos >= current.durationMs && current.isSimulated) {
                    mediaNext()
                } else {
                    activeMedia = current.copy(positionMs = nextPos.coerceAtMost(current.durationMs))
                    recomputeState()
                }
            }
        }
    }

    private fun ensureTimerTicker() {
        timerTickerJob?.cancel()
        timerTickerJob = null
        if (isScreenOff) return
        val timer = activeTimer ?: return
        if (timer.isPaused) return
        timerTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                if (isScreenOff) break
                val current = activeTimer ?: break
                if (current.isPaused) break
                val nextRemaining = (current.remainingMs - 1000L).coerceAtLeast(0L)
                if (nextRemaining == 0L) {
                    activeTimer = null
                    showSystemIndicator(
                        IslandActivity.SystemIndicator(
                            type = IndicatorType.SILENT,
                            title = "Timer Done",
                            subtitle = "00:00",
                            accentColorArgb = 0xFFFF9F0A
                        ),
                        durationMs = 3500L
                    )
                    break
                } else {
                    activeTimer = current.copy(remainingMs = nextRemaining)
                    recomputeState()
                }
            }
        }
    }

    private fun ensureCallTicker() {
        callTickerJob?.cancel()
        callTickerJob = null
        if (isScreenOff) return
        val call = activeCall ?: return
        if (call.status != CallStatus.ACTIVE) return
        callTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                if (isScreenOff) break
                val current = activeCall ?: break
                if (current.status != CallStatus.ACTIVE) break
                activeCall = current.copy(durationSec = current.durationSec + 1L)
                recomputeState()
            }
        }
    }

    private fun ensureScreenRecTicker() {
        screenRecTickerJob?.cancel()
        screenRecTickerJob = null
        if (isScreenOff) return
        if (activeScreenRecording == null) return
        screenRecTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                if (isScreenOff) break
                val current = activeScreenRecording ?: break
                activeScreenRecording = current.copy(durationSec = current.durationSec + 1L)
                recomputeState()
            }
        }
    }

    private fun ensureVoiceMemoTicker() {
        voiceMemoTickerJob?.cancel()
        voiceMemoTickerJob = null
        if (isScreenOff) return
        val memo = activeVoiceMemo ?: return
        if (memo.isPaused) return
        voiceMemoTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                if (isScreenOff) break
                val current = activeVoiceMemo ?: break
                if (current.isPaused) break
                activeVoiceMemo = current.copy(durationSec = current.durationSec + 1L)
                recomputeState()
            }
        }
    }

    private fun ensureStopwatchTicker() {
        val sw = activeStopwatch
        val ui = _uiState.value
        val isStopwatchVisible = !isScreenOff &&
            ui.presentationMode != IslandPresentationMode.HIDDEN &&
            (isAllEventsOpen ||
                ui.primaryActivity is IslandActivity.Stopwatch ||
                ui.secondaryActivity is IslandActivity.Stopwatch)
        if (sw == null || !sw.isRunning || !isStopwatchVisible) {
            stopwatchTickerJob?.cancel()
            stopwatchTickerJob = null
            return
        }
        if (stopwatchTickerJob?.isActive == true) return
        stopwatchLastSyncRealtimeMs = SystemClock.elapsedRealtime()
        stopwatchTickerJob = scope.launch {
            while (true) {
                delay(100L)
                if (isScreenOff) break
                val current = activeStopwatch ?: break
                if (!current.isRunning) break
                val now = SystemClock.elapsedRealtime()
                val delta = if (stopwatchLastSyncRealtimeMs > 0L) {
                    (now - stopwatchLastSyncRealtimeMs).coerceIn(1L, 1000L)
                } else {
                    100L
                }
                stopwatchLastSyncRealtimeMs = now
                activeStopwatch = current.copy(elapsedMs = current.elapsedMs + delta)
                recomputeState()
            }
        }
    }

    private fun recomputeState() {
        val hiddenByPolicy = (currentSettings.hideInLandscape && isLandscape) ||
            (currentSettings.hideInFullscreenApps && isFullscreenApp) ||
            (!currentSettings.showOnLockScreen && isDeviceLocked)

        if (hiddenByPolicy) {
            isAllEventsOpen = false
            stopwatchTickerJob?.cancel()
            stopwatchTickerJob = null
            _uiState.update {
                it.copy(
                    presentationMode = IslandPresentationMode.HIDDEN,
                    primaryActivity = null,
                    secondaryActivity = null,
                    privacyStatus = privacyStatus,
                    settings = currentSettings,
                    isSettingsLoaded = isSettingsLoaded,
                    isOverlayRunning = isOverlayRunning,
                    isAccessibilityRunning = isAccessibilityRunning,
                    isLandscape = isLandscape,
                    isFullscreenApp = isFullscreenApp,
                    isDeviceLocked = isDeviceLocked,
                    isTorchActive = isTorchActive,
                    isHotspotActive = isHotspotActive,
                    isDndActive = isDndActive,
                    activeReplyAction = activeReplyAction,
                    activeActivities = emptyList(),
                    isAllEventsOpen = false,
                    notificationQueue = emptyList(),
                    currentNotificationIndex = 0,
                    notificationCycleDirection = 1,
                    isCurrentNotificationPriority = false,
                    observedAppPackages = observedPackagesSnapshot
                )
            }
            return
        }

        val fgPkg = foregroundPackage
        fun <T : IslandActivity> T?.visibleForApp(pkgOf: (T) -> String?): T? {
            val item = this ?: return null
            if (!item.isSimulated && fgPkg != null && pkgOf(item) == fgPkg) return null
            return item
        }

        val visibleNotifQueue = notificationQueue.filter {
            it.isSimulated || fgPkg == null || it.packageName != fgPkg
        }
        val call = activeCall
            ?.takeUnless { it.id == hiddenCallId }
            .visibleForApp { it.packageName }
        val toast = activeToast
        val notif = activeNotification?.takeIf { it in visibleNotifQueue } ?: visibleNotifQueue.firstOrNull()
        val nav = activeNavigation
            ?.takeUnless { it.packageName.ifBlank { it.id } == hiddenNavKey }
            .visibleForApp { it.packageName }
        val screenRec = activeScreenRecording?.takeUnless { it.id in hiddenScreenRecIds }
        val voiceMemo = activeVoiceMemo
            ?.takeUnless { it.id in hiddenVoiceMemoIds }
            .visibleForApp { it.packageName }
        val download = activeDownload
            ?.takeUnless { it.id in hiddenDownloadIds }
            .visibleForApp { it.packageName }
        val media = activeMedia
            ?.takeUnless { "${it.trackTitle}|${it.artist}" == hiddenMediaSignature }
            .visibleForApp { it.packageName }
        val timer = activeTimer
            ?.takeUnless { it.id in hiddenTimerIds }
            .visibleForApp { it.packageName }
        val stopwatch = activeStopwatch
            ?.takeUnless { it.id in hiddenStopwatchIds }
            .visibleForApp { it.packageName }
        val cast = activeCast
            ?.takeUnless { it.id in hiddenCastIds }
            .visibleForApp { it.packageName }
        val torch = activeTorch?.takeUnless { torchHiddenBySwipe }

        val defaultOngoing = ArrayList<IslandActivity>(8).apply {
            call?.let { add(it) }
            nav?.let { add(it) }
            screenRec?.let { add(it) }
            voiceMemo?.let { add(it) }
            media?.let { add(it) }
            timer?.let { add(it) }
            stopwatch?.let { add(it) }
            cast?.let { add(it) }
            download?.let { add(it) }
            torch?.let { add(it) }
        }

        val orderedOngoing: List<IslandActivity>
        if (preferredOrderIds.isEmpty()) {
            orderedOngoing = defaultOngoing
        } else {
            preferredOrderIds.retainAll { prefId -> defaultOngoing.any { it.id == prefId } }
            val prioritizedFromPrefs = preferredOrderIds.mapNotNull { prefId ->
                defaultOngoing.firstOrNull { it.id == prefId }
            }
            val remainingOngoing = defaultOngoing.filter { it.id !in preferredOrderIds }
            orderedOngoing = prioritizedFromPrefs + remainingOngoing
        }

        val allEvents = ArrayList<IslandActivity>(visibleNotifQueue.size + orderedOngoing.size + 1).apply {
            addAll(visibleNotifQueue)
            toast?.let { add(it) }
            addAll(orderedOngoing)
        }

        if (allEvents.isEmpty()) {
            isAllEventsOpen = false
        }

        val primary: IslandActivity?
        val secondary: IslandActivity?
        val mode: IslandPresentationMode

        when {
            call != null && call.status == CallStatus.INCOMING -> {
                primary = call
                secondary = if (!isExpanded) orderedOngoing.firstOrNull { it.id != call.id } else null
                mode = when {
                    isExpanded -> IslandPresentationMode.EXPANDED
                    secondary != null -> IslandPresentationMode.SPLIT
                    else -> IslandPresentationMode.COMPACT
                }
            }
            toast != null && !isExpanded -> {
                primary = toast
                secondary = null
                mode = IslandPresentationMode.TOAST
            }
            notif != null -> {
                primary = notif
                secondary = null
                mode = if (isExpanded) IslandPresentationMode.EXPANDED else IslandPresentationMode.TOAST
            }
            orderedOngoing.isNotEmpty() -> {
                primary = orderedOngoing[0]
                secondary = if (!isExpanded) orderedOngoing.getOrNull(1) else null
                mode = when {
                    isExpanded -> IslandPresentationMode.EXPANDED
                    secondary != null -> IslandPresentationMode.SPLIT
                    else -> IslandPresentationMode.COMPACT
                }
            }
            else -> {
                primary = null
                secondary = null
                val hasPrivacyDot = currentSettings.enablePrivacyIndicators &&
                    (privacyStatus.isMicActive || privacyStatus.isCameraActive)
                mode = if (currentSettings.hideWhenIdle && !hasPrivacyDot) {
                    IslandPresentationMode.HIDDEN
                } else {
                    IslandPresentationMode.IDLE
                }
            }
        }

        val prevPrimary = _uiState.value.primaryActivity
        val prevSecondary = _uiState.value.secondaryActivity
        val stopwatchBecameVisible = stopwatch != null &&
            stopwatch.isRunning &&
            (isAllEventsOpen || primary is IslandActivity.Stopwatch || secondary is IslandActivity.Stopwatch) &&
            !(prevPrimary is IslandActivity.Stopwatch || prevSecondary is IslandActivity.Stopwatch)
        if (stopwatchBecameVisible) {
            syncRunningStopwatchFromWallClock()
        }

        val resolvedPrimary = if (primary is IslandActivity.Stopwatch) activeStopwatch else primary
        val resolvedSecondary = if (secondary is IslandActivity.Stopwatch) activeStopwatch else secondary
        val resolvedEvents = if (stopwatchBecameVisible && activeStopwatch != null) {
            allEvents.map { if (it is IslandActivity.Stopwatch) activeStopwatch!! else it }
        } else {
            allEvents
        }

        val resolvedNotifIndex = if (notif != null) {
            visibleNotifQueue.indexOfFirst { it.id == notif.id }.coerceAtLeast(0)
        } else {
            0
        }

        _uiState.update {
            it.copy(
                presentationMode = mode,
                primaryActivity = resolvedPrimary,
                secondaryActivity = resolvedSecondary,
                privacyStatus = privacyStatus,
                settings = currentSettings,
                isSettingsLoaded = isSettingsLoaded,
                isOverlayRunning = isOverlayRunning,
                isAccessibilityRunning = isAccessibilityRunning,
                isLandscape = isLandscape,
                isFullscreenApp = isFullscreenApp,
                isDeviceLocked = isDeviceLocked,
                isTorchActive = isTorchActive,
                isHotspotActive = isHotspotActive,
                isDndActive = isDndActive,
                activeReplyAction = activeReplyAction,
                activeActivities = resolvedEvents,
                isAllEventsOpen = isAllEventsOpen,
                notificationQueue = visibleNotifQueue,
                currentNotificationIndex = resolvedNotifIndex,
                notificationCycleDirection = notificationCycleDirection,
                isCurrentNotificationPriority = notif?.let { n -> isPackagePriority(n.packageName) } == true,
                observedAppPackages = observedPackagesSnapshot
            )
        }
        ensureStopwatchTicker()
    }

    private fun createSimulatedArt(accentColor: Long): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f,
            0f,
            size.toFloat(),
            size.toFloat(),
            accentColor.toInt(),
            0xFF141418.toInt(),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        return bmp
    }

    private fun createSimulatedBadgeArt(color: Long, initials: String): Bitmap {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toInt() }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.WHITE
            textSize = 36f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val yPos = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(initials, size / 2f, yPos, textPaint)
        return bmp
    }
}
