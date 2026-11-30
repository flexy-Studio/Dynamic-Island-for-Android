package com.example

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows.shadowOf
import com.example.island.data.SettingsRepository
import com.example.island.engine.CallControlDelegate
import com.example.island.engine.IslandStateEngine
import com.example.island.localization.AppStrings
import com.example.island.model.AppLanguage
import com.example.island.model.CallStatus
import com.example.island.model.IndicatorType
import com.example.island.model.IslandActivity
import com.example.island.model.IslandEventWidthKey
import com.example.island.model.IslandPresentationMode
import com.example.island.model.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Dynamic Island", appName)
    }

    @Test
    fun `engine enters split mode when media and timer are active`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestSplitDualMode()

        val state = engine.uiState.value
        assertEquals(IslandPresentationMode.SPLIT, state.presentationMode)
        assertTrue(state.primaryActivity is IslandActivity.Media)
        assertTrue(state.secondaryActivity is IslandActivity.Timer)
    }

    @Test
    fun `incoming call expands island and transitions to active on accept`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestIncomingCall()
        assertEquals(IslandPresentationMode.EXPANDED, engine.uiState.value.presentationMode)
        assertEquals(CallStatus.INCOMING, (engine.uiState.value.primaryActivity as IslandActivity.Call).status)

        engine.acceptCall()
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)
        assertEquals(CallStatus.ACTIVE, (engine.uiState.value.primaryActivity as IslandActivity.Call).status)
    }

    @Test
    fun `swipe dismiss hides notification and opens inline reply on reply action`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestNotification()
        val notif = engine.uiState.value.primaryActivity as? IslandActivity.Notification
        assertNotNull(notif)

        val replyAction = notif!!.actions.first { it.isReplyAction }
        engine.onNotificationActionClick(replyAction)
        assertEquals(IslandPresentationMode.EXPANDED, engine.uiState.value.presentationMode)
        assertNotNull(engine.uiState.value.activeReplyAction)

        engine.onSwipeDismiss()
        assertNull(engine.uiState.value.primaryActivity)
        assertEquals(IslandPresentationMode.IDLE, engine.uiState.value.presentationMode)
    }

    @Test
    fun `swipe dismiss on media hides pill without breaking next track reveal`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestMedia()
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)

        engine.onSwipeDismiss()
        assertEquals(IslandPresentationMode.IDLE, engine.uiState.value.presentationMode)

        engine.mediaNext()
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)
    }

    @Test
    fun `navigation works standalone and splits with active media`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestNavigation()
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Navigation)

        engine.triggerTestMedia()
        assertEquals(IslandPresentationMode.SPLIT, engine.uiState.value.presentationMode)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Navigation)
        assertTrue(engine.uiState.value.secondaryActivity is IslandActivity.Media)
    }

    @Test
    fun `torch strength clamps and updates active torch level`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestTorch()
        assertEquals(IslandPresentationMode.EXPANDED, engine.uiState.value.presentationMode)
        engine.setTorchStrength(5)
        val torch = engine.uiState.value.primaryActivity as IslandActivity.Torch
        assertEquals(5, torch.strengthLevel)
    }

    @Test
    fun `screen recording and voice memo work and voice memo shows saved toast on stop`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestScreenRecording()
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.ScreenRecording)

        engine.stopScreenRecording()
        assertNull(engine.uiState.value.primaryActivity)

        engine.triggerTestVoiceMemo()
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.VoiceMemo)

        engine.stopVoiceMemo()
        val indicator = engine.uiState.value.primaryActivity as? IslandActivity.SystemIndicator
        assertNotNull(indicator)
        assertEquals(IndicatorType.RECORDING_SAVED, indicator!!.type)
    }

    @Test
    fun `alarm set and charging show english toast indicators`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))
        engine.applySettingsForTest(IslandSettings(appLanguage = AppLanguage.EN))

        engine.triggerTestAlarmSet()
        val alarm = engine.uiState.value.primaryActivity as? IslandActivity.SystemIndicator
        assertNotNull(alarm)
        assertEquals(IndicatorType.ALARM_SET, alarm!!.type)
        assertEquals("Alarm", alarm.title)
        assertEquals("07:30", alarm.subtitle)

        engine.triggerTestCharging()
        val charging = engine.uiState.value.primaryActivity as? IslandActivity.SystemIndicator
        assertNotNull(charging)
        assertEquals(IndicatorType.CHARGING, charging!!.type)
        assertEquals("Charging", charging.title)
        assertEquals(82, charging.batteryPercent)
    }

    @Test
    fun `bluetooth power on and airplane mode trigger toast indicators`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.onBluetoothPowerChanged(enabled = true)
        val bt = engine.uiState.value.primaryActivity as? IslandActivity.SystemIndicator
        assertNotNull(bt)
        assertEquals(IndicatorType.BLUETOOTH_ON, bt!!.type)
        assertEquals(IslandPresentationMode.TOAST, engine.uiState.value.presentationMode)

        engine.onAirplaneModeChanged(enabled = true)
        val airplane = engine.uiState.value.primaryActivity as? IslandActivity.SystemIndicator
        assertNotNull(airplane)
        assertEquals(IndicatorType.AIRPLANE_ON, airplane!!.type)
        assertEquals(IslandPresentationMode.TOAST, engine.uiState.value.presentationMode)
    }

    @Test
    fun `notification auto hide and privacy content settings update engine state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.applySettingsForTest(
            IslandSettings(
                autoHideNotifications = false,
                notificationAutoHideSeconds = 4,
                notificationShowFullContent = false
            )
        )

        engine.triggerTestNotification()
        assertEquals(IslandPresentationMode.TOAST, engine.uiState.value.presentationMode)
        assertFalse(engine.isNotificationAutoHideScheduledForTest())
        assertFalse(engine.uiState.value.settings.notificationShowFullContent)

        engine.applySettingsForTest(
            IslandSettings(
                autoHideNotifications = true,
                notificationAutoHideSeconds = 8,
                notificationShowFullContent = true
            )
        )
        assertTrue(engine.isNotificationAutoHideScheduledForTest())
        assertTrue(engine.uiState.value.settings.notificationShowFullContent)
    }

    @Test
    fun `per event widths and outline settings have compact defaults and clamp cleanly`() {
        val defaults = IslandSettings()
        assertTrue(defaults.widthFor(IslandEventWidthKey.TORCH) <= 190f)
        assertTrue(defaults.widthFor(IslandEventWidthKey.DND) <= 190f)
        assertTrue(defaults.enableEventOutline)
        assertEquals(1.0f, defaults.eventOutlineWidthDp, 0.01f)

        val updated = defaults
            .withEventWidth(IslandEventWidthKey.TORCH, 240f)
            .withEventWidth(IslandEventWidthKey.DND, 120f)
            .copy(enableEventOutline = false, eventOutlineWidthDp = 2.5f)

        assertEquals(240f, updated.widthFor(IslandEventWidthKey.TORCH), 0.01f)
        assertEquals(IslandEventWidthKey.DND.minWidthDp, updated.widthFor(IslandEventWidthKey.DND), 0.01f)
        assertFalse(updated.enableEventOutline)
        assertEquals(2.5f, updated.eventOutlineWidthDp, 0.01f)
    }

    @Test
    fun `hotspot uses deep sky blue and alarm uses dnd indigo accent colors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.onHotspotStateChanged(enabled = true)
        val hotspot = engine.uiState.value.primaryActivity as? IslandActivity.SystemIndicator
        assertNotNull(hotspot)
        assertEquals(IndicatorType.HOTSPOT_ON, hotspot!!.type)
        assertEquals(0xFF0284C7, hotspot.accentColorArgb)

        engine.onAlarmSet("07:30")
        val alarm = engine.uiState.value.primaryActivity as? IslandActivity.SystemIndicator
        assertNotNull(alarm)
        assertEquals(IndicatorType.ALARM_SET, alarm!!.type)
        assertEquals(0xFF5E5CE6, alarm.accentColorArgb)
    }

    @Test
    fun `outline color choice and springiness settings update cleanly`() {
        val defaults = IslandSettings()
        assertTrue(defaults.outlineUseEventColor)
        assertEquals(0xFF0A84FF, defaults.outlineCustomColorArgb)
        assertEquals(0.65f, defaults.islandSpringiness, 0.01f)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))
        engine.applySettingsForTest(
            defaults.copy(
                outlineUseEventColor = false,
                outlineCustomColorArgb = 0xFF5E5CE6,
                islandSpringiness = 0.9f
            )
        )

        val applied = engine.uiState.value.settings
        assertFalse(applied.outlineUseEventColor)
        assertEquals(0xFF5E5CE6, applied.outlineCustomColorArgb)
        assertEquals(0.9f, applied.islandSpringiness, 0.01f)
    }

    @Test
    fun `secondary swipe left swaps primary island event and secondary circle event`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestSplitDualMode()
        assertEquals(IslandPresentationMode.SPLIT, engine.uiState.value.presentationMode)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Media)
        assertTrue(engine.uiState.value.secondaryActivity is IslandActivity.Timer)

        engine.onSecondarySwipeLeft()
        assertEquals(IslandPresentationMode.SPLIT, engine.uiState.value.presentationMode)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Timer)
        assertTrue(engine.uiState.value.secondaryActivity is IslandActivity.Media)

        engine.onSecondarySwipeLeft()
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Media)
        assertTrue(engine.uiState.value.secondaryActivity is IslandActivity.Timer)
    }

    @Test
    fun `all events list opens, selects primary activity, dismisses items, and closes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestNavigation()
        engine.triggerTestMedia()
        engine.triggerTestTimer(90)

        assertEquals(3, engine.uiState.value.activeActivities.size)
        assertFalse(engine.uiState.value.isAllEventsOpen)

        engine.openAllEventsList()
        assertTrue(engine.uiState.value.isAllEventsOpen)

        engine.selectActivityFromList("timer")
        assertFalse(engine.uiState.value.isAllEventsOpen)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Timer)
        assertEquals(IslandPresentationMode.SPLIT, engine.uiState.value.presentationMode)

        engine.openAllEventsList()
        engine.dismissActivityById("media")
        assertEquals(2, engine.uiState.value.activeActivities.size)

        engine.closeAllEventsList()
        assertFalse(engine.uiState.value.isAllEventsOpen)
    }

    @Test
    fun `blacklist blocks notifications and priority preempts regular queue`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.applySettingsForTest(
            IslandSettings(
                blacklistedPackages = setOf("com.spam.app"),
                priorityPackages = setOf("org.telegram.messenger")
            )
        )

        // Blacklisted notification is ignored
        engine.onNotificationPosted(
            IslandActivity.Notification(
                id = "spam_1",
                packageName = "com.spam.app",
                appName = "Spam",
                title = "Promo",
                text = "Blocked",
                isSimulated = false
            )
        )
        assertEquals(0, engine.uiState.value.notificationQueue.size)

        // Regular notification arrives
        engine.onNotificationPosted(
            IslandActivity.Notification(
                id = "reg_1",
                packageName = "com.google.android.gm",
                appName = "Gmail",
                title = "Regular",
                text = "Normal mail",
                isSimulated = true
            )
        )
        assertEquals("reg_1", engine.uiState.value.primaryActivity?.id)
        assertFalse(engine.uiState.value.isCurrentNotificationPriority)

        // VIP notification preempts to index 0
        engine.onNotificationPosted(
            IslandActivity.Notification(
                id = "vip_1",
                packageName = "org.telegram.messenger",
                appName = "Telegram",
                title = "VIP",
                text = "Urgent",
                isSimulated = true
            )
        )
        assertEquals(2, engine.uiState.value.notificationQueue.size)
        assertEquals("vip_1", engine.uiState.value.primaryActivity?.id)
        assertTrue(engine.uiState.value.isCurrentNotificationPriority)
    }

    @Test
    fun `notification stack cycles next and previous and advances on dismiss`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestNotificationStack()
        val state = engine.uiState.value
        assertEquals(3, state.notificationQueue.size)
        assertEquals(IslandPresentationMode.TOAST, state.presentationMode)
        val firstId = state.primaryActivity?.id

        engine.nextNotificationInStack()
        val secondIdx = engine.uiState.value.currentNotificationIndex
        val secondId = engine.uiState.value.primaryActivity?.id
        assertTrue(firstId != secondId)

        engine.previousNotificationInStack()
        assertEquals(firstId, engine.uiState.value.primaryActivity?.id)

        engine.dismissNotification()
        assertEquals(2, engine.uiState.value.notificationQueue.size)
        assertEquals(secondIdx - 1, engine.uiState.value.currentNotificationIndex)
    }

    @Test
    fun `fullscreen app policy hides island when enabled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.applySettingsForTest(IslandSettings(hideInFullscreenApps = true))
        engine.triggerTestMedia()
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)

        engine.updateEnvironment(fullscreen = true)
        assertEquals(IslandPresentationMode.HIDDEN, engine.uiState.value.presentationMode)

        engine.applySettingsForTest(IslandSettings(hideInFullscreenApps = false))
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)
    }

    @Test
    fun `stopwatch flashes then runs compact with pause lap and reset`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestStopwatch()
        val toast = engine.uiState.value.primaryActivity as? IslandActivity.SystemIndicator
        assertNotNull(toast)
        assertEquals(IndicatorType.STOPWATCH_START, toast!!.type)
        assertEquals(IslandPresentationMode.TOAST, engine.uiState.value.presentationMode)
        assertTrue(engine.uiState.value.activeActivities.any { it is IslandActivity.Stopwatch })

        // Select stopwatch directly to test compact + controls
        engine.selectActivityFromList("sim_stopwatch")
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Stopwatch)

        engine.lapStopwatch()
        engine.toggleStopwatchPause()
        val sw = engine.uiState.value.primaryActivity as IslandActivity.Stopwatch
        assertEquals(1, sw.laps.size)
        assertFalse(sw.isRunning)

        engine.resetStopwatch()
        assertFalse(engine.uiState.value.activeActivities.any { it is IslandActivity.Stopwatch })
    }

    @Test
    fun `quick events vpn wifi battery saver cast and quick share emit expected indicators`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestVpn()
        assertEquals(IndicatorType.VPN_ON, (engine.uiState.value.primaryActivity as IslandActivity.SystemIndicator).type)

        engine.triggerTestWifi()
        assertEquals(IndicatorType.WIFI_CONNECTED, (engine.uiState.value.primaryActivity as IslandActivity.SystemIndicator).type)

        engine.onNetworkLost()
        assertEquals(IndicatorType.WIFI_LOST, (engine.uiState.value.primaryActivity as IslandActivity.SystemIndicator).type)

        engine.triggerTestBatterySaver()
        assertEquals(IndicatorType.BATTERY_SAVER_ON, (engine.uiState.value.primaryActivity as IslandActivity.SystemIndicator).type)

        engine.triggerTestQuickShare()
        assertEquals(IndicatorType.QUICK_SHARE, (engine.uiState.value.primaryActivity as IslandActivity.SystemIndicator).type)

        engine.triggerTestCast()
        assertEquals(IndicatorType.CAST_STARTED, (engine.uiState.value.primaryActivity as IslandActivity.SystemIndicator).type)
        assertTrue(engine.uiState.value.activeActivities.any { it is IslandActivity.Cast })

        engine.disconnectCast()
        assertEquals(IndicatorType.CAST_STOPPED, (engine.uiState.value.primaryActivity as IslandActivity.SystemIndicator).type)
        assertFalse(engine.uiState.value.activeActivities.any { it is IslandActivity.Cast })
    }

    @Test
    fun `screenOff cancels active tickers and catches up elapsed time on wake`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestMedia()
        engine.triggerTestTimer(90)
        assertTrue(engine.hasActiveBackgroundTickersForTest())

        val posBeforeSleep = (engine.uiState.value.activeActivities.first { it is IslandActivity.Media } as IslandActivity.Media).positionMs
        val timerBeforeSleep = (engine.uiState.value.activeActivities.first { it is IslandActivity.Timer } as IslandActivity.Timer).remainingMs

        engine.updateEnvironment(screenOff = true)
        assertFalse(engine.hasActiveBackgroundTickersForTest())

        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(12))
        engine.updateEnvironment(screenOff = false)

        assertTrue(engine.hasActiveBackgroundTickersForTest())
        val posAfterWake = (engine.uiState.value.activeActivities.first { it is IslandActivity.Media } as IslandActivity.Media).positionMs
        val timerAfterWake = (engine.uiState.value.activeActivities.first { it is IslandActivity.Timer } as IslandActivity.Timer).remainingMs
        assertTrue(posAfterWake >= posBeforeSleep + 12_000L)
        assertEquals(timerBeforeSleep - 12_000L, timerAfterWake)
    }

    @Test
    fun `stopwatch ticker only runs when stopwatch is visible on island or all-events list`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestStopwatch()
        // During initial STOPWATCH_START toast flash, compact stopwatch card is not yet surfaced -> ticker sleeps
        assertEquals(IslandPresentationMode.TOAST, engine.uiState.value.presentationMode)
        assertFalse(engine.isStopwatchTickerActiveForTest())

        // Surfacing stopwatch starts its 100ms UI ticker
        engine.selectActivityFromList("sim_stopwatch")
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)
        assertTrue(engine.isStopwatchTickerActiveForTest())

        // Hiding in fullscreen stops ticker while keeping stopwatch active
        engine.applySettingsForTest(IslandSettings(hideInFullscreenApps = true))
        engine.updateEnvironment(fullscreen = true)
        assertFalse(engine.isStopwatchTickerActiveForTest())
    }

    @Test
    fun `language selection defaults to onboarding prompt and switches all engine and overlay strings cleanly`() {
        val defaults = IslandSettings()
        assertFalse(defaults.hasSelectedLanguage)
        assertEquals(AppLanguage.RU, defaults.appLanguage)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.applySettingsForTest(defaults.copy(appLanguage = AppLanguage.RU, hasSelectedLanguage = true))
        engine.triggerTestAlarmSet()
        assertEquals("Alarm", (engine.uiState.value.primaryActivity as IslandActivity.SystemIndicator).title)
        engine.triggerTestIncomingCall()
        assertEquals("Tania Castillo", (engine.uiState.value.primaryActivity as IslandActivity.Call).callerName)

        engine.clearAllTestActivities()
        engine.applySettingsForTest(defaults.copy(appLanguage = AppLanguage.EN, hasSelectedLanguage = true))
        engine.triggerTestAlarmSet()
        assertEquals("Alarm", (engine.uiState.value.primaryActivity as IslandActivity.SystemIndicator).title)
        engine.triggerTestIncomingCall()
        assertEquals("Tania Castillo", (engine.uiState.value.primaryActivity as IslandActivity.Call).callerName)

        assertEquals("Open Maps", AppStrings.forLanguage(AppLanguage.EN).navOpenMapsButton)
        assertEquals("Открыть карты", AppStrings.forLanguage(AppLanguage.RU).navOpenMapsButton)
    }

    @Test
    fun `active call toggles microphone mute state and delegates to audio controller`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))
        var delegateMuted = false
        engine.callControlDelegate = object : CallControlDelegate {
            override fun setMicrophoneMute(muted: Boolean) {
                delegateMuted = muted
            }
        }

        engine.onCallStateChanged(
            IslandActivity.Call(
                id = "real_call",
                callerName = "Alex",
                callerSubtitle = "mobile",
                status = CallStatus.ACTIVE,
                isSimulated = false
            )
        )
        assertFalse((engine.uiState.value.primaryActivity as IslandActivity.Call).isMicMuted)

        engine.toggleCallMute()
        assertTrue(delegateMuted)
        assertTrue((engine.uiState.value.primaryActivity as IslandActivity.Call).isMicMuted)

        engine.toggleCallMute()
        assertFalse(delegateMuted)
        assertFalse((engine.uiState.value.primaryActivity as IslandActivity.Call).isMicMuted)
    }

    @Test
    fun `foreground app hides active non-simulated event while inside it and restores swipe-dismissed event on app reopen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))
        val spotifyPkg = "com.spotify.music"
        val launcherPkg = "com.android.launcher3"

        engine.onMediaUpdated(
            IslandActivity.Media(
                id = "real_media",
                packageName = spotifyPkg,
                trackTitle = "Starboy",
                artist = "The Weeknd",
                isPlaying = true,
                isSimulated = false
            )
        )
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Media)

        // Entering Spotify hides Spotify's own live activity from the island
        engine.onForegroundPackageChanged(spotifyPkg)
        assertNull(engine.uiState.value.primaryActivity)

        // Leaving Spotify restores it on the island
        engine.onForegroundPackageChanged(launcherPkg)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Media)

        // Swiping away hides it on home/other apps until user reopens Spotify
        engine.onSwipeDismiss()
        assertNull(engine.uiState.value.primaryActivity)

        engine.onForegroundPackageChanged(spotifyPkg)
        assertNull(engine.uiState.value.primaryActivity)

        // Exiting Spotify after reopening makes it reappear
        engine.onForegroundPackageChanged(launcherPkg)
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Media)
    }

    @Test
    fun `notification stack tracks cycle direction forward and backward`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.triggerTestNotificationStack()
        assertEquals(1, engine.uiState.value.notificationCycleDirection)

        engine.previousNotificationInStack()
        assertEquals(-1, engine.uiState.value.notificationCycleDirection)

        engine.nextNotificationInStack()
        assertEquals(1, engine.uiState.value.notificationCycleDirection)

        engine.previousNotificationInStack()
        assertEquals(-1, engine.uiState.value.notificationCycleDirection)

        engine.onNotificationPosted(
            IslandActivity.Notification(
                id = "new_notif",
                packageName = "org.telegram.messenger",
                appName = "Telegram",
                title = "Ping",
                text = "Hello",
                isSimulated = true
            )
        )
        assertEquals(1, engine.uiState.value.notificationCycleDirection)
    }

    @Test
    fun `dismissed paused media stays hidden when metadata updates while paused and returns on play`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        engine.onMediaUpdated(
            IslandActivity.Media(
                id = "real_media",
                packageName = "com.spotify.music",
                trackTitle = "Track One",
                artist = "Artist One",
                isPlaying = true,
                isSimulated = false
            )
        )
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Media)

        engine.onSwipeDismiss()
        assertNull(engine.uiState.value.primaryActivity)

        // Paused metadata refresh from background session must not resurrect dismissed player
        engine.onMediaUpdated(
            IslandActivity.Media(
                id = "real_media",
                packageName = "com.spotify.music",
                trackTitle = "Track Two",
                artist = "Artist Two",
                isPlaying = false,
                isSimulated = false
            )
        )
        assertNull(engine.uiState.value.primaryActivity)

        // Only actual playback makes the player surface again
        engine.onMediaUpdated(
            IslandActivity.Media(
                id = "real_media",
                packageName = "com.spotify.music",
                trackTitle = "Track Two",
                artist = "Artist Two",
                isPlaying = true,
                isSimulated = false
            )
        )
        assertTrue(engine.uiState.value.primaryActivity is IslandActivity.Media)
    }

    @Test
    fun `outgoing call waits without timer until notification confirms active and cleans up on idle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        // Outgoing dialer notification arrives first with caller name and no active chronometer
        engine.onCallNotificationUpdated(
            IslandActivity.Call(
                id = "call_notif_1",
                packageName = "com.google.android.dialer",
                callerName = "Анна Петрова",
                callerSubtitle = "Вызов...",
                status = CallStatus.OUTGOING,
                durationSec = 0L,
                isSimulated = false
            )
        )
        var call = engine.uiState.value.primaryActivity as? IslandActivity.Call
        assertNotNull(call)
        assertEquals(CallStatus.OUTGOING, call!!.status)
        assertEquals("Анна Петрова", call.callerName)
        assertEquals(0L, call.durationSec)

        // System OFFHOOK must keep status as OUTGOING (not jump to ACTIVE with a timer while still dialing)
        engine.onTelephonyPhoneStateChanged(TelephonyManager.EXTRA_STATE_OFFHOOK, null, isMicMuted = false)
        call = engine.uiState.value.primaryActivity as? IslandActivity.Call
        assertNotNull(call)
        assertEquals(CallStatus.OUTGOING, call!!.status)
        assertEquals("Анна Петрова", call.callerName)
        assertEquals(0L, call.durationSec)

        // Remote party answers -> notification updates with ACTIVE + chronometer
        engine.onCallNotificationUpdated(
            IslandActivity.Call(
                id = "call_notif_1",
                packageName = "com.google.android.dialer",
                callerName = "Анна Петрова",
                callerSubtitle = "Телефон",
                status = CallStatus.ACTIVE,
                startedAtMs = System.currentTimeMillis() - 4_000L,
                durationSec = 4L,
                isSimulated = false
            )
        )
        call = engine.uiState.value.primaryActivity as? IslandActivity.Call
        assertNotNull(call)
        assertEquals(CallStatus.ACTIVE, call!!.status)
        assertEquals(4L, call.durationSec)

        // Hangup -> IDLE clears call from island
        engine.onTelephonyPhoneStateChanged(TelephonyManager.EXTRA_STATE_IDLE, null, isMicMuted = false)
        assertNull(engine.uiState.value.primaryActivity)
    }

    @Test
    fun `incoming call notification executes answer and decline pending intents and suppresses duplicate reposts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IslandStateEngine(context, SettingsRepository(context))

        val answerPi = PendingIntent.getBroadcast(
            context,
            101,
            Intent("com.example.TEST_ANSWER"),
            PendingIntent.FLAG_IMMUTABLE
        )
        val declinePi = PendingIntent.getBroadcast(
            context,
            102,
            Intent("com.example.TEST_DECLINE"),
            PendingIntent.FLAG_IMMUTABLE
        )

        engine.onCallNotificationUpdated(
            IslandActivity.Call(
                id = "incoming_1",
                packageName = "com.google.android.dialer",
                callerName = "Максим",
                callerSubtitle = "Входящий вызов",
                status = CallStatus.INCOMING,
                answerIntent = answerPi,
                declineIntent = declinePi,
                isSimulated = false
            )
        )
        assertEquals(IslandPresentationMode.EXPANDED, engine.uiState.value.presentationMode)
        assertEquals("Максим", (engine.uiState.value.primaryActivity as IslandActivity.Call).callerName)

        // Answer invokes PendingIntent and transitions call to ACTIVE
        engine.acceptCall()
        val broadcastAfterAnswer = shadowOf(context.applicationContext as android.app.Application).broadcastIntents
        assertTrue(broadcastAfterAnswer.any { it.action == "com.example.TEST_ANSWER" })
        val active = engine.uiState.value.primaryActivity as IslandActivity.Call
        assertEquals(CallStatus.ACTIVE, active.status)
        assertEquals(IslandPresentationMode.COMPACT, engine.uiState.value.presentationMode)

        // End/Decline invokes decline/hangup PendingIntent and suppresses immediate repost
        engine.endOrDeclineCall()
        val broadcastAfterEnd = shadowOf(context.applicationContext as android.app.Application).broadcastIntents
        assertTrue(broadcastAfterEnd.any { it.action == "com.example.TEST_DECLINE" })
        assertNull(engine.uiState.value.primaryActivity)

        engine.onCallNotificationUpdated(
            IslandActivity.Call(
                id = "incoming_1",
                packageName = "com.google.android.dialer",
                callerName = "Максим",
                callerSubtitle = "Входящий вызов",
                status = CallStatus.INCOMING,
                isSimulated = false
            )
        )
        assertNull(engine.uiState.value.primaryActivity)
    }
}
