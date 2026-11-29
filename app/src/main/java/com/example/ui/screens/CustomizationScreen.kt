package com.example.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.island.data.InstalledAppEntry
import com.example.island.data.InstalledAppsHelper
import com.example.island.localization.LocalAppStrings
import com.example.island.model.AppLanguage
import com.example.island.model.IslandEventWidthKey
import com.example.island.model.IslandSettings
import com.example.island.service.IslandQuickSettingsTileService
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IslandInnerRim
import com.example.ui.theme.IslandPureBlack
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun CustomizationScreen(
    settings: IslandSettings,
    observedAppPackages: Set<String> = emptySet(),
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onResetGeometry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var showAppFilterDialog by remember { mutableStateOf(false) }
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
            // App Language Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceCard)
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(20.dp)
                        .testTag("language_settings_card"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.languageCardTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = strings.languageCardSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterModeChip(
                            label = strings.languageRussian,
                            selected = settings.appLanguage == AppLanguage.RU,
                            accent = ElectricBlue,
                            testTag = "language_switch_ru",
                            onClick = {
                                onUpdateSettings {
                                    it.copy(appLanguage = AppLanguage.RU, hasSelectedLanguage = true)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterModeChip(
                            label = strings.languageEnglish,
                            selected = settings.appLanguage == AppLanguage.EN,
                            accent = ElectricBlue,
                            testTag = "language_switch_en",
                            onClick = {
                                onUpdateSettings {
                                    it.copy(appLanguage = AppLanguage.EN, hasSelectedLanguage = true)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Geometry Calibration Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceCard)
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.geometryTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = strings.geometrySubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = onResetGeometry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlueSoft,
                                contentColor = ElectricBlue
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("reset_geometry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = strings.geometryResetCenterContentDesc
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.geometryCenterButton, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // Mini Visual Geometry Stage
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF06070A))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = (settings.offsetXdp * 0.6f).dp,
                                    y = settings.offsetYdp.coerceIn(2f, 44f).dp
                                )
                                .width(settings.pillWidthDp.dp)
                                .height(settings.pillHeightDp.dp)
                                .clip(RoundedCornerShape(settings.cornerRadiusDp.dp))
                                .background(IslandPureBlack)
                                .then(
                                    if (settings.enableEventOutline) {
                                        val previewOutlineColor = if (settings.outlineUseEventColor) {
                                            ElectricBlue
                                        } else {
                                            Color(settings.outlineCustomColorArgb)
                                        }
                                        Modifier.border(
                                            settings.eventOutlineWidthDp.coerceIn(0.5f, 4.0f).dp,
                                            previewOutlineColor.copy(alpha = 0.85f),
                                            RoundedCornerShape(settings.cornerRadiusDp.dp)
                                        )
                                    } else {
                                        Modifier.border(
                                            0.75.dp,
                                            IslandInnerRim,
                                            RoundedCornerShape(settings.cornerRadiusDp.dp)
                                        )
                                    }
                                )
                        )
                    }

                    GeometrySlider(
                        label = strings.sliderOffsetX,
                        value = settings.offsetXdp,
                        valueRange = -140f..140f,
                        unitSuffix = strings.unitDp,
                        testTag = "slider_offset_x",
                        onValueChange = { x -> onUpdateSettings { it.copy(offsetXdp = x) } }
                    )

                    GeometrySlider(
                        label = strings.sliderOffsetY,
                        value = settings.offsetYdp,
                        valueRange = -8f..80f,
                        unitSuffix = strings.unitDp,
                        testTag = "slider_offset_y",
                        onValueChange = { y -> onUpdateSettings { it.copy(offsetYdp = y) } }
                    )

                    GeometrySlider(
                        label = strings.sliderWidth,
                        value = settings.pillWidthDp,
                        valueRange = 96f..220f,
                        unitSuffix = strings.unitDp,
                        testTag = "slider_width",
                        onValueChange = { w -> onUpdateSettings { it.copy(pillWidthDp = w) } }
                    )

                    GeometrySlider(
                        label = strings.sliderHeight,
                        value = settings.pillHeightDp,
                        valueRange = 28f..48f,
                        unitSuffix = strings.unitDp,
                        testTag = "slider_height",
                        onValueChange = { h -> onUpdateSettings { it.copy(pillHeightDp = h) } }
                    )

                    GeometrySlider(
                        label = strings.sliderCorner,
                        value = settings.cornerRadiusDp,
                        valueRange = 14f..30f,
                        unitSuffix = strings.unitDp,
                        testTag = "slider_corner",
                        onValueChange = { c -> onUpdateSettings { it.copy(cornerRadiusDp = c) } }
                    )

                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchEventOutlineTitle,
                        subtitle = strings.switchEventOutlineSubtitle,
                        checked = settings.enableEventOutline,
                        testTag = "switch_event_outline",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(enableEventOutline = v) } }
                    )

                    AnimatedVisibility(visible = settings.enableEventOutline) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DecimalStepSlider(
                                label = strings.sliderOutlineWidth,
                                value = settings.eventOutlineWidthDp,
                                valueRange = 0.5f..4.0f,
                                step = 0.5f,
                                unitSuffix = strings.unitDp,
                                testTag = "slider_event_outline_width",
                                onValueChange = { w -> onUpdateSettings { it.copy(eventOutlineWidthDp = w) } }
                            )

                            SettingSwitchRow(
                                title = strings.switchOutlineEventColorTitle,
                                subtitle = strings.switchOutlineEventColorSubtitle,
                                checked = settings.outlineUseEventColor,
                                testTag = "switch_outline_event_color",
                                onCheckedChange = { useEvent ->
                                    onUpdateSettings { it.copy(outlineUseEventColor = useEvent) }
                                }
                            )

                            AnimatedVisibility(visible = !settings.outlineUseEventColor) {
                                val swatches = remember {
                                    listOf(
                                        0xFF0A84FFL,
                                        0xFF0284C7L,
                                        0xFF30D158L,
                                        0xFF5E5CE6L,
                                        0xFFBF5AF2L,
                                        0xFFFF9F0AL,
                                        0xFFFF453AL,
                                        0xFFFFFFFFL
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = strings.customOutlineColorLabel,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextPrimary
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        swatches.forEachIndexed { idx, argb ->
                                            val isSelected = settings.outlineCustomColorArgb == argb
                                            val swatchColor = Color(argb)
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        onUpdateSettings { it.copy(outlineCustomColorArgb = argb) }
                                                    }
                                                    .testTag("outline_color_swatch_$idx"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (isSelected) 34.dp else 30.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchColor)
                                                        .border(
                                                            width = if (isSelected) 2.dp else 1.dp,
                                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.22f),
                                                            shape = CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = strings.selectedContentDesc,
                                                            tint = if (argb == 0xFFFFFFFFL) Color.Black else Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Behavior & Gestures Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceCard)
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.behaviorTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    SettingSwitchRow(
                        title = strings.switchHideIdleTitle,
                        subtitle = strings.switchHideIdleSubtitle,
                        checked = settings.hideWhenIdle,
                        testTag = "switch_hide_idle",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hideWhenIdle = v) } }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchHideLandscapeTitle,
                        subtitle = strings.switchHideLandscapeSubtitle,
                        checked = settings.hideInLandscape,
                        testTag = "switch_hide_landscape",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hideInLandscape = v) } }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchHideFullscreenTitle,
                        subtitle = strings.switchHideFullscreenSubtitle,
                        checked = settings.hideInFullscreenApps,
                        testTag = "switch_hide_fullscreen_apps",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hideInFullscreenApps = v) } }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchLockScreenTitle,
                        subtitle = strings.switchLockScreenSubtitle,
                        checked = settings.showOnLockScreen,
                        testTag = "switch_lock_screen",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showOnLockScreen = v) } }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchSwapGesturesTitle,
                        subtitle = strings.switchSwapGesturesSubtitle,
                        checked = settings.swapTapAndLongPress,
                        testTag = "switch_swap_gestures",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(swapTapAndLongPress = v) } }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    GeometrySlider(
                        label = strings.sliderSpringiness,
                        value = (settings.islandSpringiness * 100f).roundToInt().toFloat(),
                        valueRange = 0f..100f,
                        unitSuffix = strings.unitPercent,
                        testTag = "slider_springiness",
                        onValueChange = { pct ->
                            onUpdateSettings {
                                it.copy(islandSpringiness = (pct / 100f).coerceIn(0f, 1f))
                            }
                        }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchHapticsTitle,
                        subtitle = strings.switchHapticsSubtitle,
                        checked = settings.enableHaptics,
                        testTag = "switch_haptics",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(enableHaptics = v) } }
                    )
                }
            }

            // Event Categories Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceCard)
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.trackedEventsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    SettingSwitchRow(
                        title = strings.switchNotifTitle,
                        subtitle = strings.switchNotifSubtitle,
                        checked = settings.enableNotifications,
                        testTag = "switch_notifications",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(enableNotifications = v) } }
                    )

                    AnimatedVisibility(visible = settings.enableNotifications) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            HorizontalDivider(color = SubtleDivider)
                            SettingSwitchRow(
                                title = strings.switchNotifAutoHideTitle,
                                subtitle = strings.switchNotifAutoHideSubtitle,
                                checked = settings.autoHideNotifications,
                                testTag = "switch_notif_auto_hide",
                                onCheckedChange = { v ->
                                    onUpdateSettings { it.copy(autoHideNotifications = v) }
                                }
                            )

                            AnimatedVisibility(visible = settings.autoHideNotifications) {
                                GeometrySlider(
                                    label = strings.sliderNotifAutoHideDelay,
                                    value = settings.notificationAutoHideSeconds.toFloat(),
                                    valueRange = 2f..15f,
                                    unitSuffix = strings.unitSeconds,
                                    testTag = "slider_notif_auto_hide_seconds",
                                    onValueChange = { sec ->
                                        onUpdateSettings {
                                            it.copy(notificationAutoHideSeconds = sec.roundToInt().coerceIn(2, 15))
                                        }
                                    }
                                )
                            }

                            HorizontalDivider(color = SubtleDivider)
                            SettingSwitchRow(
                                title = strings.switchNotifFullContentTitle,
                                subtitle = strings.switchNotifFullContentSubtitle,
                                checked = settings.notificationShowFullContent,
                                testTag = "switch_notif_full_content",
                                onCheckedChange = { v ->
                                    onUpdateSettings { it.copy(notificationShowFullContent = v) }
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchMediaTitle,
                        subtitle = strings.switchMediaSubtitle,
                        checked = settings.enableMediaPlayer,
                        testTag = "switch_media",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(enableMediaPlayer = v) } }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchCallsTitle,
                        subtitle = strings.switchCallsSubtitle,
                        checked = settings.enableCalls,
                        testTag = "switch_calls",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(enableCalls = v) } }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchSystemIndicatorsTitle,
                        subtitle = strings.switchSystemIndicatorsSubtitle,
                        checked = settings.enableSystemIndicators,
                        testTag = "switch_system_indicators",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(enableSystemIndicators = v) } }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchPrivacyIndicatorsTitle,
                        subtitle = strings.switchPrivacyIndicatorsSubtitle,
                        checked = settings.enablePrivacyIndicators,
                        testTag = "switch_privacy_indicators",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(enablePrivacyIndicators = v) } }
                    )
                    HorizontalDivider(color = SubtleDivider)

                    SettingSwitchRow(
                        title = strings.switchUnlockAnimationTitle,
                        subtitle = strings.switchUnlockAnimationSubtitle,
                        checked = settings.enableUnlockAnimation,
                        testTag = "switch_unlock_animation",
                        onCheckedChange = { v -> onUpdateSettings { it.copy(enableUnlockAnimation = v) } }
                    )
                }
            }

            // Per-Event Horizontal Widths Card
            item {
                var isEventWidthsExpanded by remember { mutableStateOf(true) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceCard)
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isEventWidthsExpanded = !isEventWidthsExpanded }
                            .testTag("toggle_event_widths_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = strings.eventWidthsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = strings.eventWidthsSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(eventWidthsDp = IslandEventWidthKey.defaultWidths)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricBlueSoft,
                                    contentColor = ElectricBlue
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("reset_event_widths_button")
                            ) {
                                Text(strings.resetButton, style = MaterialTheme.typography.labelLarge)
                            }
                            Icon(
                                imageVector = if (isEventWidthsExpanded) {
                                    Icons.Rounded.KeyboardArrowUp
                                } else {
                                    Icons.Rounded.KeyboardArrowDown
                                },
                                contentDescription = if (isEventWidthsExpanded) strings.collapseContentDesc else strings.expandContentDesc,
                                tint = TextSecondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = isEventWidthsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = SubtleDivider)
                            IslandEventWidthKey.entries.forEachIndexed { idx, eventKey ->
                                val widthValue = settings.widthFor(eventKey)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(
                                                text = eventKey.title(settings.appLanguage),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = eventKey.subtitle(settings.appLanguage),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Text(
                                            text = "${widthValue.roundToInt()} ${strings.unitDp}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ElectricBlue
                                        )
                                    }
                                    Slider(
                                        value = widthValue,
                                        onValueChange = { raw ->
                                            val snapped = raw.roundToInt().toFloat()
                                            onUpdateSettings { it.withEventWidth(eventKey, snapped) }
                                        },
                                        valueRange = eventKey.minWidthDp..eventKey.maxWidthDp,
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color.White,
                                            activeTrackColor = ElectricBlue,
                                            inactiveTrackColor = SurfaceElevated
                                        ),
                                        modifier = Modifier.testTag("slider_event_width_${eventKey.storageKey}")
                                    )
                                }
                                if (idx < IslandEventWidthKey.entries.lastIndex) {
                                    HorizontalDivider(color = SubtleDivider)
                                }
                            }
                        }
                    }
                }
            }

            // App Blacklist, Priority & Quick Settings Tile Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceCard)
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(20.dp)
                        .testTag("app_filter_card"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.filtersAndQsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.blacklistAndPriorityTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = strings.filterSummaryTemplate(
                                    settings.priorityPackages.size,
                                    settings.blacklistedPackages.size
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = { showAppFilterDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlueSoft,
                                contentColor = ElectricBlue
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_app_filter_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = strings.chooseAppsContentDesc,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.configureButton, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    HorizontalDivider(color = SubtleDivider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.qsTileTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = strings.qsTileSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val sbm = context.getSystemService(StatusBarManager::class.java)
                                    sbm?.requestAddTileService(
                                        ComponentName(context, IslandQuickSettingsTileService::class.java),
                                        context.getString(R.string.qs_tile_label),
                                        Icon.createWithResource(context, R.drawable.ic_qs_island),
                                        ContextCompat.getMainExecutor(context)
                                    ) { resultCode ->
                                        val msg = if (resultCode == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                                            resultCode == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                                        ) {
                                            strings.qsTileToastAdded
                                        } else {
                                            strings.qsTileToastPrompt
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    Toast.makeText(
                                        context,
                                        strings.qsTileToastLegacy,
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SurfaceElevated,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("qs_tile_add_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DashboardCustomize,
                                contentDescription = strings.qsTileAddContentDesc,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.qsTileAddButton, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAppFilterDialog) {
        AppFilterDialog(
            settings = settings,
            observedPackages = observedAppPackages,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showAppFilterDialog = false }
        )
    }
}

@Composable
private fun AppFilterDialog(
    settings: IslandSettings,
    observedPackages: Set<String>,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var apps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    val extraPackages = remember(observedPackages, settings.blacklistedPackages, settings.priorityPackages) {
        observedPackages + settings.blacklistedPackages + settings.priorityPackages
    }

    LaunchedEffect(extraPackages) {
        isLoading = true
        apps = InstalledAppsHelper.loadFilterableApps(context, extraPackages)
        isLoading = false
    }

    val filtered = remember(apps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 580.dp)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(SurfaceCard)
                .border(1.dp, GlassBorder, RoundedCornerShape(26.dp))
                .padding(18.dp)
                .testTag("app_filter_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appFilterDialogTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = strings.appFilterDialogSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_app_filter_dialog")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeContentDesc,
                        tint = TextPrimary
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text(strings.appFilterSearchPlaceholder, color = TextMuted) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_filter_search_input")
            )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ElectricBlue)
                }
            } else if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noAppsFound,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val isPriority = app.packageName in settings.priorityPackages
                        val isBlacklisted = app.packageName in settings.blacklistedPackages

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(SurfaceElevated)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val bmp = app.icon
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = app.appName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ElectricBlueSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Apps,
                                            contentDescription = app.appName,
                                            tint = ElectricBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterModeChip(
                                    label = strings.filterModeNormal,
                                    selected = !isPriority && !isBlacklisted,
                                    accent = ElectricBlue,
                                    testTag = "app_mode_normal_${app.packageName}",
                                    onClick = {
                                        onUpdateSettings { s ->
                                            s.copy(
                                                priorityPackages = s.priorityPackages - app.packageName,
                                                blacklistedPackages = s.blacklistedPackages - app.packageName
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterModeChip(
                                    label = strings.filterModePriority,
                                    icon = Icons.Rounded.Star,
                                    selected = isPriority,
                                    accent = AmberGlow,
                                    testTag = "app_mode_priority_${app.packageName}",
                                    onClick = {
                                        onUpdateSettings { s ->
                                            s.copy(
                                                priorityPackages = s.priorityPackages + app.packageName,
                                                blacklistedPackages = s.blacklistedPackages - app.packageName
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterModeChip(
                                    label = strings.filterModeHide,
                                    icon = Icons.Rounded.Block,
                                    selected = isBlacklisted,
                                    accent = CoralRed,
                                    testTag = "app_mode_block_${app.packageName}",
                                    onClick = {
                                        onUpdateSettings { s ->
                                            s.copy(
                                                blacklistedPackages = s.blacklistedPackages + app.packageName,
                                                priorityPackages = s.priorityPackages - app.packageName
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterModeChip(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else SurfaceCard)
            .border(
                width = 1.dp,
                color = if (selected) accent else GlassBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else TextSecondary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DecimalStepSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    unitSuffix: String,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    val snappedValue = ((value / step).roundToInt() * step).coerceIn(valueRange.start, valueRange.endInclusive)
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            Text(
                text = String.format(java.util.Locale.US, "%.1f %s", snappedValue, unitSuffix),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = ElectricBlue
            )
        }
        Slider(
            value = snappedValue,
            onValueChange = { raw ->
                val next = ((raw / step).roundToInt() * step).coerceIn(valueRange.start, valueRange.endInclusive)
                onValueChange(next)
            },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = SurfaceElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun GeometrySlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    unitSuffix: String,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            Text(
                text = "${value.roundToInt()} $unitSuffix",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = ElectricBlue
            )
        }
        Slider(
            value = value,
            onValueChange = { onValueChange(it.roundToInt().toFloat()) },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = SurfaceElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = EmeraldGreen,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
