package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DynamicIslandApp
import com.example.island.data.PermissionHelper
import com.example.island.model.AppLanguage
import com.example.island.model.IslandActivity
import com.example.island.model.IslandSettings
import com.example.island.model.IslandUiState
import com.example.island.model.NotificationActionItem
import com.example.island.model.PermissionSnapshot
import com.example.island.service.DynamicIslandOverlayService
import com.example.island.service.IslandQuickSettingsTileService
import com.example.island.ui.IslandInteractionCallbacks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DynamicIslandApp
    private val engine = app.islandStateEngine
    private val repository = app.settingsRepository

    val islandState: StateFlow<IslandUiState> = engine.uiState

    private val _permissions = MutableStateFlow(PermissionHelper.snapshot(application))
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    val islandCallbacks: IslandInteractionCallbacks = object : IslandInteractionCallbacks {
        override fun onPrimaryTap() = engine.onPrimaryTap()
        override fun onPrimaryLongPress() = engine.onPrimaryLongPress()
        override fun onSecondaryTap() = engine.onSecondaryBubbleTap()
        override fun onSecondarySwipeLeft() = engine.onSecondarySwipeLeft()
        override fun onSecondarySwipeDown() = engine.openAllEventsList()
        override fun onCloseAllEvents() = engine.closeAllEventsList()
        override fun onSelectActivityFromList(activityId: String) =
            engine.selectActivityFromList(activityId)
        override fun onDismissActivityFromList(activityId: String) =
            engine.dismissActivityById(activityId)
        override fun onCollapse() = engine.collapse()
        override fun onExpand() = engine.expand()
        override fun onSwipeDismiss() = engine.onSwipeDismiss()
        override fun onMediaPlayPause() = engine.mediaPlayPause()
        override fun onMediaNext() = engine.mediaNext()
        override fun onMediaPrevious() = engine.mediaPrevious()
        override fun onMediaSeek(positionMs: Long) = engine.mediaSeekTo(positionMs)
        override fun onOpenMedia(media: IslandActivity.Media) = engine.openMedia(media)
        override fun onOpenNotification(notification: IslandActivity.Notification) =
            engine.openNotification(notification)
        override fun onDismissNotification() = engine.dismissNotification()
        override fun onNotificationAction(action: NotificationActionItem) =
            engine.onNotificationActionClick(action)
        override fun onSubmitInlineReply(text: String) = engine.submitInlineReply(text)
        override fun onCancelInlineReply() = engine.cancelInlineReply()
        override fun onNextNotificationInStack() = engine.nextNotificationInStack()
        override fun onPreviousNotificationInStack() = engine.previousNotificationInStack()
        override fun onOpenNavigation(nav: IslandActivity.Navigation) = engine.openNavigation(nav)
        override fun onOpenDownload(download: IslandActivity.DownloadProgress) =
            engine.openDownload(download)
        override fun onOpenCall(call: IslandActivity.Call) = engine.openCall(call)
        override fun onAcceptCall() = engine.acceptCall()
        override fun onEndCall() = engine.endOrDeclineCall()
        override fun onToggleCallMute() = engine.toggleCallMute()
        override fun onToggleTimerPause() = engine.toggleTimerPause()
        override fun onCancelTimer() = engine.cancelTimer()
        override fun onToggleStopwatchPause() = engine.toggleStopwatchPause()
        override fun onLapStopwatch() = engine.lapStopwatch()
        override fun onResetStopwatch() = engine.resetStopwatch()
        override fun onDisconnectCast() = engine.disconnectCast()
        override fun onSetTorchStrength(level: Int) = engine.setTorchStrength(level)
        override fun onTurnOffTorch() = engine.turnOffTorch()
        override fun onStopScreenRecording() = engine.stopScreenRecording()
        override fun onStopVoiceMemo() = engine.stopVoiceMemo()
    }

    init {
        refreshPermissions()
    }

    fun refreshPermissions() {
        val snap = PermissionHelper.snapshot(app)
        _permissions.value = snap
        val current = islandState.value
        if (current.settings.isEnabled && !snap.hasAccessibilityService && snap.hasOverlayPermission && !current.isOverlayRunning) {
            DynamicIslandOverlayService.start(app)
        } else if (snap.hasAccessibilityService || !current.settings.isEnabled) {
            DynamicIslandOverlayService.stop(app)
        }
    }

    fun toggleMasterOverlay(enable: Boolean): Boolean {
        val snap = PermissionHelper.snapshot(app)
        _permissions.value = snap
        if (enable && !snap.hasOverlayPermission && !snap.hasAccessibilityService) {
            return false
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(isEnabled = enable) }
        }
        if (enable && !snap.hasAccessibilityService && snap.hasOverlayPermission) {
            DynamicIslandOverlayService.start(app)
        } else {
            DynamicIslandOverlayService.stop(app)
        }
        IslandQuickSettingsTileService.requestTileSync(app)
        return true
    }

    fun selectAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    appLanguage = language,
                    hasSelectedLanguage = true
                )
            }
            IslandQuickSettingsTileService.requestTileSync(app)
        }
    }

    fun updateSettings(transform: (IslandSettings) -> IslandSettings) {
        viewModelScope.launch {
            val prevLang = islandState.value.settings.appLanguage
            repository.updateSettings(transform)
            if (transform(islandState.value.settings).appLanguage != prevLang) {
                IslandQuickSettingsTileService.requestTileSync(app)
            }
        }
    }

    fun resetGeometry() {
        viewModelScope.launch {
            repository.resetGeometry()
        }
    }

    // Test Playground Actions
    fun triggerTestMedia() = engine.triggerTestMedia()
    fun triggerTestNavigation() = engine.triggerTestNavigation()
    fun triggerTestIncomingCall() = engine.triggerTestIncomingCall()
    fun triggerTestNotification() = engine.triggerTestNotification()
    fun triggerTestDownloadProgress() = engine.triggerTestDownloadProgress()
    fun triggerTestTorch() = engine.triggerTestTorch()
    fun triggerTestHotspot() = engine.triggerTestHotspot()
    fun triggerTestDnd() = engine.triggerTestDnd()
    fun triggerTestHeadphones() = engine.triggerTestHeadphones()
    fun triggerTestCharging() = engine.triggerTestCharging()
    fun triggerTestLowBattery() = engine.triggerTestLowBattery()
    fun triggerTestSilentMode(silent: Boolean) = engine.triggerTestSilentMode(silent)
    fun triggerTestBluetoothOn() = engine.triggerTestBluetoothOn()
    fun triggerTestAirplaneMode() = engine.triggerTestAirplaneMode()
    fun triggerTestTimer() = engine.triggerTestTimer(90)
    fun triggerTestFaceUnlock() = engine.triggerTestFaceUnlock()
    fun triggerTestPrivacyDots() = engine.triggerTestPrivacyDots()
    fun triggerTestScreenRecording() = engine.triggerTestScreenRecording()
    fun triggerTestVoiceMemo() = engine.triggerTestVoiceMemo()
    fun triggerTestAlarmSet() = engine.triggerTestAlarmSet()
    fun triggerTestFindMy() = engine.triggerTestFindMy()
    fun triggerTestSplitDualMode() = engine.triggerTestSplitDualMode()
    fun triggerTestStopwatch() = engine.triggerTestStopwatch()
    fun triggerTestVpn() = engine.triggerTestVpn()
    fun triggerTestWifi() = engine.triggerTestWifi()
    fun triggerTestBatterySaver() = engine.triggerTestBatterySaver()
    fun triggerTestCast() = engine.triggerTestCast()
    fun triggerTestQuickShare() = engine.triggerTestQuickShare()
    fun triggerTestNotificationStack() = engine.triggerTestNotificationStack()
    fun clearTests() = engine.clearAllTestActivities()
}
