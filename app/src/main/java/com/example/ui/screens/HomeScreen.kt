package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.island.data.PermissionHelper
import com.example.island.localization.LocalAppStrings
import com.example.island.model.IslandPresentationMode
import com.example.island.model.IslandUiState
import com.example.island.model.PermissionSnapshot
import com.example.island.ui.DynamicIslandView
import com.example.island.ui.IslandInteractionCallbacks
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    islandState: IslandUiState,
    permissions: PermissionSnapshot,
    callbacks: IslandInteractionCallbacks,
    onToggleOverlay: (Boolean) -> Boolean,
    onRefreshPermissions: () -> Unit,
    onOpenTestLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    val runtimePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshPermissions()
    }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                MasterHeroCard(
                    islandState = islandState,
                    permissions = permissions,
                    callbacks = callbacks,
                    onToggleOverlay = { enable ->
                        val started = onToggleOverlay(enable)
                        if (!started) {
                            context.startActivity(PermissionHelper.overlaySettingsIntent(context))
                        }
                    },
                    onOpenTestLab = onOpenTestLab
                )
            }

            item {
                PermissionReadinessHeader(
                    permissions = permissions,
                    onGrantRuntimeBatch = {
                        val toRequest = buildList {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                add(Manifest.permission.BLUETOOTH_CONNECT)
                            }
                            add(Manifest.permission.READ_PHONE_STATE)
                        }.toTypedArray()
                        runtimePermissionsLauncher.launch(toRequest)
                    }
                )
            }

            // 1. Accessibility Service (Lockscreen + System Overlay + Timers/UI)
            item {
                PermissionItemCard(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = strings.permAccessibilityTitle,
                    description = strings.permAccessibilityDesc,
                    isGranted = permissions.hasAccessibilityService,
                    isCritical = true,
                    testTag = "perm_accessibility_card",
                    onClick = {
                        context.startActivity(PermissionHelper.accessibilitySettingsIntent())
                    }
                )
            }

            // 2. Overlay Permission
            item {
                PermissionItemCard(
                    icon = Icons.Rounded.Layers,
                    title = strings.permOverlayTitle,
                    description = strings.permOverlayDesc,
                    isGranted = permissions.hasOverlayPermission,
                    isCritical = true,
                    testTag = "perm_overlay_card",
                    onClick = {
                        context.startActivity(PermissionHelper.overlaySettingsIntent(context))
                    }
                )
            }

            // 3. Notification Listener
            item {
                PermissionItemCard(
                    icon = Icons.Rounded.NotificationsNone,
                    title = strings.permNotifListenerTitle,
                    description = strings.permNotifListenerDesc,
                    isGranted = permissions.hasNotificationListener,
                    isCritical = true,
                    testTag = "perm_notification_listener_card",
                    onClick = {
                        context.startActivity(PermissionHelper.notificationListenerIntent())
                    }
                )
            }

            // 4. Post Notifications
            item {
                PermissionItemCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = strings.permPostNotifTitle,
                    description = strings.permPostNotifDesc,
                    isGranted = permissions.hasPostNotifications,
                    isCritical = true,
                    testTag = "perm_post_notifications_card",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !permissions.hasPostNotifications
                        ) {
                            singlePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(PermissionHelper.appNotificationSettingsIntent(context))
                        }
                    }
                )
            }

            // 5. Bluetooth Connect
            item {
                PermissionItemCard(
                    icon = Icons.Rounded.Bluetooth,
                    title = strings.permBluetoothTitle,
                    description = strings.permBluetoothDesc,
                    isGranted = permissions.hasBluetoothConnect,
                    isCritical = false,
                    testTag = "perm_bluetooth_card",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            singlePermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        }
                    }
                )
            }

            // 6. Phone State
            item {
                PermissionItemCard(
                    icon = Icons.Rounded.Call,
                    title = strings.permPhoneTitle,
                    description = strings.permPhoneDesc,
                    isGranted = permissions.hasPhoneState,
                    isCritical = false,
                    testTag = "perm_phone_card",
                    onClick = {
                        singlePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    }
                )
            }

            // 7. Battery Optimization
            item {
                PermissionItemCard(
                    icon = Icons.Rounded.BatterySaver,
                    title = strings.permBatteryTitle,
                    description = strings.permBatteryDesc,
                    isGranted = permissions.isBatteryOptimizationIgnored,
                    isCritical = false,
                    testTag = "perm_battery_card",
                    onClick = {
                        context.startActivity(PermissionHelper.ignoreBatteryOptimizationIntent(context))
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MasterHeroCard(
    islandState: IslandUiState,
    permissions: PermissionSnapshot,
    callbacks: IslandInteractionCallbacks,
    onToggleOverlay: (Boolean) -> Unit,
    onOpenTestLab: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isActive = (islandState.isOverlayRunning || islandState.isAccessibilityRunning) && islandState.settings.isEnabled
    val statusColor by animateColorAsState(
        targetValue = if (isActive) EmeraldGreen else TextMuted,
        label = "status_color"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(SurfaceCard, SurfaceElevated)
                )
            )
            .border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = when {
                            isActive && islandState.isAccessibilityRunning ->
                                strings.statusActiveLockscreen
                            isActive ->
                                strings.statusActiveOverlay
                            !permissions.hasOverlayPermission && !permissions.hasAccessibilityService ->
                                strings.statusOverlayPermissionNeeded
                            else -> strings.statusDisabled
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isActive) EmeraldGreen else TextSecondary
                    )
                }
            }

            Switch(
                checked = isActive,
                onCheckedChange = onToggleOverlay,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = EmeraldGreen,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SurfaceElevated
                ),
                modifier = Modifier.testTag("master_toggle_switch")
            )
        }

        // Interactive Live Preview Stage
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF17223B), Color(0xFF0A0B0F))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                .padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.interactivePreviewLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            DynamicIslandView(
                state = islandState.copy(
                    presentationMode = if (islandState.presentationMode == IslandPresentationMode.HIDDEN) {
                        IslandPresentationMode.IDLE
                    } else {
                        islandState.presentationMode
                    }
                ),
                callbacks = callbacks
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = strings.interactivePreviewHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        }

        Button(
            onClick = onOpenTestLab,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricBlueSoft,
                contentColor = ElectricBlue
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_test_lab_button")
        ) {
            Text(
                text = strings.openTestLabButton,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun PermissionReadinessHeader(
    permissions: PermissionSnapshot,
    onGrantRuntimeBatch: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SurfaceElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.permissionsHeader,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            Text(
                text = "${permissions.grantedCount}/${permissions.totalCount}",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = if (permissions.allCoreGranted && permissions.hasAccessibilityService) {
                    EmeraldGreen
                } else {
                    AmberGlow
                },
                style = MaterialTheme.typography.labelLarge
            )
        }

        LinearProgressIndicator(
            progress = { permissions.grantedCount.toFloat() / permissions.totalCount.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (permissions.allCoreGranted && permissions.hasAccessibilityService) {
                EmeraldGreen
            } else {
                ElectricBlue
            },
            trackColor = SurfaceCard
        )

        if (!permissions.hasPostNotifications || !permissions.hasBluetoothConnect || !permissions.hasPhoneState) {
            Button(
                onClick = onGrantRuntimeBatch,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("grant_runtime_permissions_button")
            ) {
                Text(
                    text = strings.grantRuntimeBatchButton,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    isCritical: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceCard)
            .border(
                width = 1.dp,
                color = if (isGranted) EmeraldGreen.copy(alpha = 0.25f) else GlassBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isGranted) EmeraldSoft else ElectricBlueSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isGranted) EmeraldGreen else ElectricBlue,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        if (isGranted) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldSoft)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = strings.permGrantedContentDesc,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = strings.permGrantedBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldGreen
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCritical) AmberSoft else SurfaceElevated)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = strings.permGrantAction,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCritical) AmberGlow else ElectricBlue
                )
            }
        }
    }
}
