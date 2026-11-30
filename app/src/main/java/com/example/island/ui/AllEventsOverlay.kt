package com.example.island.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.island.localization.AppStrings
import com.example.island.localization.LocalAppStrings
import com.example.island.model.CallStatus
import com.example.island.model.IslandActivity
import com.example.island.model.IslandUiState
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IslandDigitsFontFamily
import com.example.ui.theme.IslandRoundedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent

@Composable
fun AllEventsFullScreenOverlay(
    state: IslandUiState,
    callbacks: IslandInteractionCallbacks,
    modifier: Modifier = Modifier
) {
    val activities = state.activeActivities
    val strings = LocalAppStrings.current
    val dismissInteraction = remember { MutableInteractionSource() }

    val orderedActivities = remember(activities, state.primaryActivity?.id) {
        val primaryId = state.primaryActivity?.id
        if (primaryId == null) activities
        else {
            val primary = activities.firstOrNull { it.id == primaryId }
            if (primary == null) activities
            else listOf(primary) + activities.filter { it.id != primaryId }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .clickable(
                interactionSource = dismissInteraction,
                indication = null,
                onClick = callbacks::onCloseAllEvents
            )
            .testTag("all_events_fullscreen_overlay"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(
                    start = 18.dp,
                    end = 18.dp,
                    top = state.settings.offsetYdp.coerceAtLeast(10f).dp
                )
        ) {
            if (orderedActivities.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(SurfaceCard)
                            .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TimerOff,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.noActiveEventsBody,
                            color = TextSecondary,
                            fontSize = 14.sp,
                            fontFamily = ManropeFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(orderedActivities, key = { it.id }) { activity ->
                        val isPrimary = state.primaryActivity?.id == activity.id
                        val isSecondary = state.secondaryActivity?.id == activity.id
                        EventListCard(
                            activity = activity,
                            isPrimary = isPrimary,
                            isSecondary = isSecondary,
                            queueCount = if (activity is IslandActivity.Notification && state.notificationQueue.size > 1) {
                                state.notificationQueue.size
                            } else {
                                0
                            },
                            onSelect = { callbacks.onSelectActivityFromList(activity.id) },
                            onDismiss = { callbacks.onDismissActivityFromList(activity.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventListCard(
    activity: IslandActivity,
    isPrimary: Boolean,
    isSecondary: Boolean,
    queueCount: Int,
    onSelect: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val accent = activityAccentColor(activity)
    val (title, subtitle, badge) = describeActivityForList(activity, queueCount, strings)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(if (isPrimary) SurfaceCard else SurfaceElevated)
            .border(
                width = if (isPrimary) 1.5.dp else 1.dp,
                color = if (isPrimary) accent.copy(alpha = 0.72f) else GlassBorder,
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onSelect)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("all_events_card_${activity.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EventListLeadingIcon(activity = activity, accent = accent)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 15.5.sp,
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isPrimary || isSecondary || badge != null) {
                    val label = when {
                        isPrimary -> strings.badgeOnIsland
                        isSecondary -> strings.badgeInBubble
                        else -> badge.orEmpty()
                    }
                    val pillColor = when {
                        isPrimary -> accent
                        isSecondary -> VioletAccent
                        else -> ElectricBlue
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(pillColor.copy(alpha = 0.2f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = label,
                            color = pillColor,
                            fontSize = 10.5.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 13.sp,
                fontFamily = ManropeFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .testTag("all_events_dismiss_${activity.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = strings.dismissEventContentDesc,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EventListLeadingIcon(
    activity: IslandActivity,
    accent: Color
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        when (activity) {
            is IslandActivity.Media -> {
                val art = activity.albumArt
                val artBitmap = remember(art) { art?.asImageBitmap() }
                if (artBitmap != null) {
                    Image(
                        bitmap = artBitmap,
                        contentDescription = activity.trackTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accent)
                }
            }
            is IslandActivity.Notification -> {
                val appIcon = activity.appIcon
                val appIconBitmap = remember(appIcon) { appIcon?.asImageBitmap() }
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = activity.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accent)
                }
            }
            is IslandActivity.Navigation -> {
                Icon(
                    imageVector = maneuverVector(activity.direction),
                    contentDescription = activity.instruction,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            is IslandActivity.Call -> {
                Icon(Icons.Rounded.Call, contentDescription = null, tint = EmeraldGreen)
            }
            is IslandActivity.Timer -> {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = AmberGlow)
            }
            is IslandActivity.Stopwatch -> {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = AmberGlow)
            }
            is IslandActivity.Cast -> {
                Icon(Icons.Rounded.Cast, contentDescription = null, tint = VioletAccent)
            }
            is IslandActivity.DownloadProgress -> {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = accent)
            }
            is IslandActivity.Torch -> {
                Icon(Icons.Rounded.FlashlightOn, contentDescription = null, tint = AmberGlow)
            }
            is IslandActivity.ScreenRecording -> {
                Icon(Icons.Rounded.FiberManualRecord, contentDescription = null, tint = CoralRed)
            }
            is IslandActivity.VoiceMemo -> {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CoralRed)
            }
            is IslandActivity.SystemIndicator -> {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent)
            }
        }
    }
}

private fun describeActivityForList(
    activity: IslandActivity,
    queueCount: Int,
    strings: AppStrings
): Triple<String, String, String?> {
    return when (activity) {
        is IslandActivity.Media -> Triple(
            activity.trackTitle,
            "${activity.artist} • ${if (activity.isPlaying) strings.mediaPlaying else strings.mediaPaused}",
            null
        )
        is IslandActivity.Notification -> Triple(
            "${activity.appName}: ${activity.title}",
            activity.text.ifBlank { strings.newNotificationFallback },
            if (queueCount > 1) strings.stackBadge(queueCount) else null
        )
        is IslandActivity.Navigation -> Triple(
            "${activity.distanceText} • ${activity.appName}",
            activity.instruction,
            null
        )
        is IslandActivity.Call -> Triple(
            activity.callerName,
            when (activity.status) {
                CallStatus.INCOMING -> strings.incomingCall
                CallStatus.OUTGOING -> strings.outgoingCall
                CallStatus.ACTIVE -> strings.activeCallDuration(formatShortTimerMs(activity.durationSec * 1000L))
            },
            null
        )
        is IslandActivity.Timer -> Triple(
            activity.label,
            strings.timerRemaining(formatShortTimerMs(activity.remainingMs)),
            null
        )
        is IslandActivity.Stopwatch -> Triple(
            activity.label,
            "${formatStopwatchMs(activity.elapsedMs)} • ${if (activity.isRunning) strings.stopwatchRunning else strings.stopwatchPaused}",
            null
        )
        is IslandActivity.Cast -> Triple(
            activity.appName,
            strings.castTarget(activity.deviceName),
            null
        )
        is IslandActivity.DownloadProgress -> {
            val pct = if (activity.max > 0) ((activity.progress * 100) / activity.max).coerceIn(0, 100) else 0
            Triple(activity.title, "${activity.appName} • $pct%", null)
        }
        is IslandActivity.Torch -> Triple(
            strings.torchTitle,
            if (activity.maxStrengthLevel > 1) strings.torchBrightness(activity.strengthLevel, activity.maxStrengthLevel) else strings.torchOn,
            null
        )
        is IslandActivity.ScreenRecording -> Triple(
            strings.screenRecordingTitle,
            strings.recordingDuration(formatShortTimerMs(activity.durationSec * 1000L)),
            null
        )
        is IslandActivity.VoiceMemo -> Triple(
            activity.label,
            strings.voiceMemoDuration(formatDurationMs(activity.durationSec * 1000L)),
            null
        )
        is IslandActivity.SystemIndicator -> Triple(
            activity.title,
            activity.subtitle ?: strings.systemStatusFallback,
            null
        )
    }
}

fun formatStopwatchMs(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalSeconds = clamped / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (clamped % 1000L) / 100L
    return String.format("%02d:%02d.%d", minutes, seconds, tenths)
}
