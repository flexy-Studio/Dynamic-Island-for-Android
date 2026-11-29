package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.island.localization.LocalAppStrings
import com.example.island.model.IslandUiState
import com.example.island.ui.DynamicIslandView
import com.example.island.ui.IslandInteractionCallbacks
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.MainViewModel

private data class TestScenarioItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun TestLabScreen(
    islandState: IslandUiState,
    callbacks: IslandInteractionCallbacks,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var silentToggle by remember { mutableStateOf(true) }

    val scenarios = remember(silentToggle, strings) {
        listOf(
            TestScenarioItem(
                id = "test_media",
                title = strings.testMediaTitle,
                subtitle = strings.testMediaSubtitle,
                icon = Icons.Rounded.MusicNote,
                accent = ElectricBlue,
                onClick = viewModel::triggerTestMedia
            ),
            TestScenarioItem(
                id = "test_notif",
                title = strings.testNotifTitle,
                subtitle = strings.testNotifSubtitle,
                icon = Icons.Rounded.Notifications,
                accent = Color(0xFF2AABEE),
                onClick = viewModel::triggerTestNotification
            ),
            TestScenarioItem(
                id = "test_call",
                title = strings.testCallTitle,
                subtitle = strings.testCallSubtitle,
                icon = Icons.Rounded.Call,
                accent = EmeraldGreen,
                onClick = viewModel::triggerTestIncomingCall
            ),
            TestScenarioItem(
                id = "test_split",
                title = strings.testSplitTitle,
                subtitle = strings.testSplitSubtitle,
                icon = Icons.Rounded.Splitscreen,
                accent = VioletAccent,
                onClick = viewModel::triggerTestSplitDualMode
            ),
            TestScenarioItem(
                id = "test_navigation",
                title = strings.testNavTitle,
                subtitle = strings.testNavSubtitle,
                icon = Icons.Rounded.Navigation,
                accent = EmeraldGreen,
                onClick = viewModel::triggerTestNavigation
            ),
            TestScenarioItem(
                id = "test_torch",
                title = strings.testTorchTitle,
                subtitle = strings.testTorchSubtitle,
                icon = Icons.Rounded.FlashlightOn,
                accent = AmberGlow,
                onClick = viewModel::triggerTestTorch
            ),
            TestScenarioItem(
                id = "test_hotspot",
                title = strings.testHotspotTitle,
                subtitle = strings.testHotspotSubtitle,
                icon = Icons.Rounded.WifiTethering,
                accent = EmeraldGreen,
                onClick = viewModel::triggerTestHotspot
            ),
            TestScenarioItem(
                id = "test_dnd",
                title = strings.testDndTitle,
                subtitle = strings.testDndSubtitle,
                icon = Icons.Rounded.Bedtime,
                accent = VioletAccent,
                onClick = viewModel::triggerTestDnd
            ),
            TestScenarioItem(
                id = "test_download",
                title = strings.testDownloadTitle,
                subtitle = strings.testDownloadSubtitle,
                icon = Icons.Rounded.CloudDownload,
                accent = ElectricBlue,
                onClick = viewModel::triggerTestDownloadProgress
            ),
            TestScenarioItem(
                id = "test_headphones",
                title = strings.testHeadphonesTitle,
                subtitle = strings.testHeadphonesSubtitle,
                icon = Icons.Rounded.Headphones,
                accent = ElectricBlue,
                onClick = viewModel::triggerTestHeadphones
            ),
            TestScenarioItem(
                id = "test_timer",
                title = strings.testTimerTitle,
                subtitle = strings.testTimerSubtitle,
                icon = Icons.Rounded.Timer,
                accent = AmberGlow,
                onClick = viewModel::triggerTestTimer
            ),
            TestScenarioItem(
                id = "test_charging",
                title = strings.testChargingTitle,
                subtitle = strings.testChargingSubtitle,
                icon = Icons.Rounded.BatteryChargingFull,
                accent = EmeraldGreen,
                onClick = viewModel::triggerTestCharging
            ),
            TestScenarioItem(
                id = "test_screen_recording",
                title = strings.testScreenRecTitle,
                subtitle = strings.testScreenRecSubtitle,
                icon = Icons.Rounded.FiberManualRecord,
                accent = CoralRed,
                onClick = viewModel::triggerTestScreenRecording
            ),
            TestScenarioItem(
                id = "test_voice_memo",
                title = strings.testVoiceMemoTitle,
                subtitle = strings.testVoiceMemoSubtitle,
                icon = Icons.Rounded.GraphicEq,
                accent = CoralRed,
                onClick = viewModel::triggerTestVoiceMemo
            ),
            TestScenarioItem(
                id = "test_bluetooth_on",
                title = strings.testBtOnTitle,
                subtitle = strings.testBtOnSubtitle,
                icon = Icons.Rounded.Bluetooth,
                accent = ElectricBlue,
                onClick = viewModel::triggerTestBluetoothOn
            ),
            TestScenarioItem(
                id = "test_alarm",
                title = strings.testAlarmTitle,
                subtitle = strings.testAlarmSubtitle,
                icon = Icons.Rounded.Alarm,
                accent = AmberGlow,
                onClick = viewModel::triggerTestAlarmSet
            ),
            TestScenarioItem(
                id = "test_find_my",
                title = strings.testFindMyTitle,
                subtitle = strings.testFindMySubtitle,
                icon = Icons.Rounded.MyLocation,
                accent = EmeraldGreen,
                onClick = viewModel::triggerTestFindMy
            ),
            TestScenarioItem(
                id = "test_low_battery",
                title = strings.testLowBatteryTitle,
                subtitle = strings.testLowBatterySubtitle,
                icon = Icons.Rounded.BatteryAlert,
                accent = CoralRed,
                onClick = viewModel::triggerTestLowBattery
            ),
            TestScenarioItem(
                id = "test_silent",
                title = if (silentToggle) strings.testSilentTitleSilent else strings.testSilentTitleRing,
                subtitle = strings.testSilentSubtitle,
                icon = Icons.Rounded.NotificationsOff,
                accent = if (silentToggle) CoralRed else EmeraldGreen,
                onClick = {
                    viewModel.triggerTestSilentMode(silentToggle)
                    silentToggle = !silentToggle
                }
            ),
            TestScenarioItem(
                id = "test_airplane_mode",
                title = strings.testAirplaneTitle,
                subtitle = strings.testAirplaneSubtitle,
                icon = Icons.Rounded.AirplanemodeActive,
                accent = AmberGlow,
                onClick = viewModel::triggerTestAirplaneMode
            ),
            TestScenarioItem(
                id = "test_privacy",
                title = strings.testPrivacyTitle,
                subtitle = strings.testPrivacySubtitle,
                icon = Icons.Rounded.Mic,
                accent = AmberGlow,
                onClick = viewModel::triggerTestPrivacyDots
            ),
            TestScenarioItem(
                id = "test_faceid",
                title = strings.testFaceIdTitle,
                subtitle = strings.testFaceIdSubtitle,
                icon = Icons.Rounded.LockOpen,
                accent = EmeraldGreen,
                onClick = viewModel::triggerTestFaceUnlock
            ),
            TestScenarioItem(
                id = "test_notif_stack",
                title = strings.testNotifStackTitle,
                subtitle = strings.testNotifStackSubtitle,
                icon = Icons.Rounded.DynamicFeed,
                accent = Color(0xFF2AABEE),
                onClick = viewModel::triggerTestNotificationStack
            ),
            TestScenarioItem(
                id = "test_stopwatch",
                title = strings.testStopwatchTitle,
                subtitle = strings.testStopwatchSubtitle,
                icon = Icons.Rounded.Timer,
                accent = AmberGlow,
                onClick = viewModel::triggerTestStopwatch
            ),
            TestScenarioItem(
                id = "test_vpn",
                title = strings.testVpnTitle,
                subtitle = strings.testVpnSubtitle,
                icon = Icons.Rounded.VpnKey,
                accent = EmeraldGreen,
                onClick = viewModel::triggerTestVpn
            ),
            TestScenarioItem(
                id = "test_wifi",
                title = strings.testWifiTitle,
                subtitle = strings.testWifiSubtitle,
                icon = Icons.Rounded.Wifi,
                accent = ElectricBlue,
                onClick = viewModel::triggerTestWifi
            ),
            TestScenarioItem(
                id = "test_battery_saver",
                title = strings.testBatterySaverTitle,
                subtitle = strings.testBatterySaverSubtitle,
                icon = Icons.Rounded.BatterySaver,
                accent = EmeraldGreen,
                onClick = viewModel::triggerTestBatterySaver
            ),
            TestScenarioItem(
                id = "test_cast",
                title = strings.testCastTitle,
                subtitle = strings.testCastSubtitle,
                icon = Icons.Rounded.Cast,
                accent = VioletAccent,
                onClick = viewModel::triggerTestCast
            ),
            TestScenarioItem(
                id = "test_quick_share",
                title = strings.testQuickShareTitle,
                subtitle = strings.testQuickShareSubtitle,
                icon = Icons.Rounded.Share,
                accent = ElectricBlue,
                onClick = viewModel::triggerTestQuickShare
            )
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.testLabTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = strings.testLabSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = viewModel::clearTests,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SurfaceCard,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("clear_tests_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.resetContentDesc,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(strings.resetButton, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF06070A))
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DynamicIslandView(
                            state = islandState,
                            callbacks = callbacks
                        )
                    }
                }
            }

            items(scenarios, key = { it.id }) { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(SurfaceCard)
                        .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                        .clickable(onClick = item.onClick)
                        .minimumInteractiveComponentSize()
                        .padding(16.dp)
                        .testTag(item.id),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(item.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = item.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
