package com.example.island.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.island.localization.LocalAppStrings
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.zIndex
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.island.model.CallStatus
import com.example.island.model.IndicatorType
import com.example.island.model.IslandActivity
import com.example.island.model.IslandEventWidthKey
import com.example.island.model.IslandPresentationMode
import com.example.island.model.IslandSettings
import com.example.island.model.IslandUiState
import com.example.island.model.ManeuverDirection
import com.example.island.model.NotificationActionItem
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepSkyBlue
import com.example.ui.theme.DndIndigo
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.IslandDigitsFontFamily
import com.example.ui.theme.IslandInnerRim
import com.example.ui.theme.IslandPureBlack
import com.example.ui.theme.IslandRoundedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sign

val LocalIslandBoundsReporter = compositionLocalOf<((Rect?) -> Unit)?> { null }

interface IslandInteractionCallbacks {
    fun onPrimaryTap()
    fun onPrimaryLongPress()
    fun onSecondaryTap()
    fun onSecondarySwipeLeft()
    fun onSecondarySwipeDown()
    fun onCloseAllEvents()
    fun onSelectActivityFromList(activityId: String)
    fun onDismissActivityFromList(activityId: String)
    fun onCollapse()
    fun onExpand()
    fun onSwipeDismiss()
    fun onMediaPlayPause()
    fun onMediaNext()
    fun onMediaPrevious()
    fun onMediaSeek(positionMs: Long)
    fun onOpenMedia(media: IslandActivity.Media)
    fun onOpenNotification(notification: IslandActivity.Notification)
    fun onDismissNotification()
    fun onNotificationAction(action: NotificationActionItem)
    fun onSubmitInlineReply(text: String)
    fun onCancelInlineReply()
    fun onNextNotificationInStack()
    fun onPreviousNotificationInStack()
    fun onOpenNavigation(nav: IslandActivity.Navigation)
    fun onOpenDownload(download: IslandActivity.DownloadProgress)
    fun onOpenCall(call: IslandActivity.Call)
    fun onAcceptCall()
    fun onEndCall()
    fun onToggleCallMute()
    fun onToggleTimerPause()
    fun onCancelTimer()
    fun onToggleStopwatchPause()
    fun onLapStopwatch()
    fun onResetStopwatch()
    fun onDisconnectCast()
    fun onSetTorchStrength(level: Int)
    fun onTurnOffTorch()
    fun onStopScreenRecording()
    fun onStopVoiceMemo()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandView(
    state: IslandUiState,
    callbacks: IslandInteractionCallbacks,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val settings = state.settings
    val targetMode = state.presentationMode
    val targetPrimary = state.primaryActivity
    val targetSecondary = state.secondaryActivity
    val targetReplyAction = state.activeReplyAction

    var morphMode by remember { mutableStateOf(targetMode) }
    var morphPrimary by remember { mutableStateOf(targetPrimary) }
    var morphReplyAction by remember { mutableStateOf(targetReplyAction) }

    var renderedMode by remember { mutableStateOf(targetMode) }
    var renderedPrimary by remember { mutableStateOf(targetPrimary) }
    var renderedSecondary by remember { mutableStateOf(targetSecondary) }
    var renderedReplyAction by remember { mutableStateOf(targetReplyAction) }

    // Keep live ticks (timer, media scrubber, recording seconds) and notification stack cards flowing when IDs match or stack cycles
    val isSameMorphNotifStack = morphMode == targetMode &&
        morphPrimary is IslandActivity.Notification &&
        targetPrimary is IslandActivity.Notification
    val isSameRenderedNotifStack = renderedMode == targetMode &&
        renderedPrimary is IslandActivity.Notification &&
        targetPrimary is IslandActivity.Notification
    val liveMorphPrimary = if (morphMode == targetMode && (morphPrimary?.id == targetPrimary?.id || isSameMorphNotifStack)) {
        targetPrimary
    } else {
        morphPrimary
    }
    val liveRenderedPrimary = if (renderedMode == targetMode && (renderedPrimary?.id == targetPrimary?.id || isSameRenderedNotifStack)) {
        targetPrimary
    } else {
        renderedPrimary
    }
    val liveRenderedSecondary = if (renderedMode == targetMode && renderedSecondary?.id == targetSecondary?.id) {
        targetSecondary
    } else {
        renderedSecondary
    }
    val liveRenderedReplyAction = if (renderedMode == targetMode) targetReplyAction else renderedReplyAction

    val springiness = settings.islandSpringiness.coerceIn(0f, 1f)

    val (targetWidth, targetHeight, targetCorner) = resolveIslandDimensions(
        mode = morphMode,
        primary = liveMorphPrimary,
        hasReplyField = (if (morphMode == targetMode) targetReplyAction else morphReplyAction) != null,
        notificationQueueSize = state.notificationQueue.size,
        settings = settings,
        baseWidth = settings.pillWidthDp.dp,
        baseHeight = settings.pillHeightDp.dp,
        baseCorner = settings.cornerRadiusDp.dp
    )

    val isExpanding = morphMode == IslandPresentationMode.EXPANDED || morphMode == IslandPresentationMode.TOAST
    val widthSpring = remember(isExpanding, springiness) {
        if (isExpanding) {
            spring<Dp>(
                dampingRatio = (0.82f - springiness * 0.06f).coerceIn(0.72f, 0.88f),
                stiffness = 680f + springiness * 220f
            )
        } else {
            spring<Dp>(
                dampingRatio = (0.88f - springiness * 0.04f).coerceIn(0.80f, 0.92f),
                stiffness = 490f + springiness * 160f
            )
        }
    }
    val heightSpring = remember(isExpanding, springiness) {
        if (isExpanding) {
            spring<Dp>(
                dampingRatio = (0.85f - springiness * 0.05f).coerceIn(0.76f, 0.90f),
                stiffness = 430f + springiness * 150f
            )
        } else {
            spring<Dp>(
                dampingRatio = (0.86f - springiness * 0.04f).coerceIn(0.80f, 0.92f),
                stiffness = 660f + springiness * 200f
            )
        }
    }
    val cornerSpring = remember(isExpanding, springiness) {
        if (isExpanding) {
            spring<Dp>(dampingRatio = 0.85f, stiffness = 480f + springiness * 150f)
        } else {
            spring<Dp>(dampingRatio = 0.88f, stiffness = 580f + springiness * 160f)
        }
    }

    val animatedWidth by animateDpAsState(targetValue = targetWidth, animationSpec = widthSpring, label = "island_w")
    val animatedHeight by animateDpAsState(targetValue = targetHeight, animationSpec = heightSpring, label = "island_h")
    val animatedCorner by animateDpAsState(targetValue = targetCorner, animationSpec = cornerSpring, label = "island_c")

    val accentGlow = activityAccentColor(liveMorphPrimary ?: liveRenderedPrimary)
    val effectiveOutlineColor = if (settings.outlineUseEventColor) {
        accentGlow
    } else {
        Color(settings.outlineCustomColorArgb)
    }

    val dragOffsetX = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    val openScaleBounce = remember { Animatable(1f) }
    val contentRevealAlpha = remember { Animatable(1f) }
    val contentRevealScale = remember { Animatable(1f) }
    val contentRevealOffsetPx = remember { Animatable(0f) }
    var hapticCrossedThreshold by remember { mutableStateOf(false) }
    var isDismissedOffscreen by remember { mutableStateOf(false) }

    val emergeEasing = remember { CubicBezierEasing(0.18f, 0.90f, 0.25f, 1.0f) }
    val floatOffsetStartPx = with(density) { 3.dp.toPx() }
    val boundsReporter = LocalIslandBoundsReporter.current

    DisposableEffect(boundsReporter) {
        onDispose { boundsReporter?.invoke(null) }
    }

    val eventPrimaryKey = if (targetPrimary is IslandActivity.Notification) {
        "notif_stack_${targetMode.name}"
    } else {
        targetPrimary?.id
    }

    val eventTransitionKey = remember(
        targetMode,
        eventPrimaryKey,
        (targetPrimary as? IslandActivity.Call)?.status,
        (targetPrimary as? IslandActivity.SystemIndicator)?.type,
        (targetPrimary as? IslandActivity.SystemIndicator)?.timestampMs,
        settings.notificationShowFullContent
    ) {
        listOf(
            targetMode,
            eventPrimaryKey,
            (targetPrimary as? IslandActivity.Call)?.status,
            (targetPrimary as? IslandActivity.SystemIndicator)?.let { it.type to it.timestampMs },
            settings.notificationShowFullContent
        )
    }

    LaunchedEffect(targetPrimary?.id, targetMode, targetReplyAction) {
        if (renderedMode == targetMode &&
            renderedPrimary is IslandActivity.Notification &&
            targetPrimary is IslandActivity.Notification
        ) {
            morphPrimary = targetPrimary
            renderedPrimary = targetPrimary
            morphReplyAction = targetReplyAction
            renderedReplyAction = targetReplyAction
        }
    }

    val collapseDamping = (0.82f - springiness * 0.16f).coerceIn(0.64f, 0.88f)

    // Synchronized iOS liquid choreography: capsule morph and GPU scale/alpha impulse start together on frame 0
    LaunchedEffect(eventTransitionKey) {
        val prevMode = renderedMode
        val prevPrimaryId = renderedPrimary?.id
        val wasActiveEvent = prevMode != IslandPresentationMode.IDLE &&
            prevMode != IslandPresentationMode.HIDDEN
        val isTargetActiveEvent = targetMode != IslandPresentationMode.IDLE &&
            targetMode != IslandPresentationMode.HIDDEN

        val justSwipedAway = isDismissedOffscreen && !isTargetActiveEvent
        if (!justSwipedAway) {
            dragOffsetX.snapTo(0f)
            dragOffsetY.snapTo(0f)
        }
        isDismissedOffscreen = false
        hapticCrossedThreshold = false

        val bounceDamping = (0.76f - springiness * 0.14f).coerceIn(0.58f, 0.82f)
        val bounceStiffness = 500f + springiness * 140f
        val openInitialScale = 1f - (0.05f + springiness * 0.05f)
        val closeBounceScale = 1f - (0.025f + springiness * 0.03f)

        when {
            justSwipedAway -> {
                morphMode = targetMode
                morphPrimary = targetPrimary
                morphReplyAction = targetReplyAction
                renderedMode = targetMode
                renderedPrimary = targetPrimary
                renderedSecondary = targetSecondary
                renderedReplyAction = targetReplyAction
                dragOffsetX.snapTo(0f)
                dragOffsetY.snapTo(0f)
                contentRevealAlpha.snapTo(1f)
                contentRevealScale.snapTo(1f)
                contentRevealOffsetPx.snapTo(0f)
                if (targetMode == IslandPresentationMode.IDLE) {
                    openScaleBounce.snapTo(closeBounceScale)
                    openScaleBounce.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = bounceDamping, stiffness = bounceStiffness + 60f)
                    )
                } else {
                    openScaleBounce.snapTo(1f)
                }
            }

            !isTargetActiveEvent && wasActiveEvent -> {
                // Start shrinking capsule immediately on frame 0 while inner content dissolves cleanly
                morphMode = targetMode
                morphPrimary = targetPrimary
                morphReplyAction = targetReplyAction
                coroutineScope {
                    launch {
                        contentRevealAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing)
                        )
                    }
                    launch {
                        contentRevealScale.animateTo(
                            targetValue = 0.88f,
                            animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing)
                        )
                    }
                }
                renderedMode = targetMode
                renderedPrimary = targetPrimary
                renderedSecondary = targetSecondary
                renderedReplyAction = targetReplyAction
                contentRevealAlpha.snapTo(1f)
                contentRevealScale.snapTo(1f)
                contentRevealOffsetPx.snapTo(0f)
                if (targetMode == IslandPresentationMode.IDLE) {
                    openScaleBounce.snapTo(closeBounceScale)
                    openScaleBounce.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = bounceDamping,
                            stiffness = bounceStiffness + 60f
                        )
                    )
                }
            }

            isTargetActiveEvent -> {
                val isAlreadyVisibleTransition = wasActiveEvent
                val isExpandingToCard = targetMode == IslandPresentationMode.EXPANDED &&
                    prevMode != IslandPresentationMode.EXPANDED
                val isCollapsingFromCard = prevMode == IslandPresentationMode.EXPANDED &&
                    targetMode != IslandPresentationMode.EXPANDED
                val isActivitySwitch = prevPrimaryId != targetPrimary?.id

                morphMode = targetMode
                morphPrimary = targetPrimary
                morphReplyAction = targetReplyAction
                renderedMode = targetMode
                renderedPrimary = targetPrimary
                renderedSecondary = targetSecondary
                renderedReplyAction = targetReplyAction

                if (isAlreadyVisibleTransition) {
                    contentRevealAlpha.snapTo(1f)
                    contentRevealScale.snapTo(1f)
                    contentRevealOffsetPx.snapTo(0f)
                    when {
                        isExpandingToCard -> {
                            openScaleBounce.snapTo(0.968f)
                            openScaleBounce.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = bounceDamping, stiffness = bounceStiffness)
                            )
                        }
                        isCollapsingFromCard -> {
                            openScaleBounce.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = bounceDamping, stiffness = bounceStiffness + 40f)
                            )
                        }
                        isActivitySwitch -> {
                            openScaleBounce.snapTo(0.965f)
                            openScaleBounce.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = bounceDamping, stiffness = bounceStiffness)
                            )
                        }
                        else -> openScaleBounce.snapTo(1f)
                    }
                } else {
                    contentRevealAlpha.snapTo(0f)
                    contentRevealScale.snapTo(0.88f)
                    contentRevealOffsetPx.snapTo(floatOffsetStartPx)
                    openScaleBounce.snapTo(openInitialScale)

                    coroutineScope {
                        launch {
                            openScaleBounce.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = bounceDamping,
                                    stiffness = bounceStiffness
                                )
                            )
                        }
                        launch {
                            contentRevealAlpha.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 150, easing = emergeEasing)
                            )
                        }
                        launch {
                            contentRevealScale.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 165, easing = emergeEasing)
                            )
                        }
                        launch {
                            contentRevealOffsetPx.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 155, easing = emergeEasing)
                            )
                        }
                    }
                }
            }

            else -> {
                morphMode = targetMode
                morphPrimary = targetPrimary
                morphReplyAction = targetReplyAction
                renderedMode = targetMode
                renderedPrimary = targetPrimary
                renderedSecondary = targetSecondary
                renderedReplyAction = targetReplyAction
                openScaleBounce.snapTo(1f)
                contentRevealAlpha.snapTo(1f)
                contentRevealScale.snapTo(1f)
                contentRevealOffsetPx.snapTo(0f)
            }
        }
    }

    val dismissThresholdPx = with(density) { 78.dp.toPx() }
    val cycleThresholdPx = with(density) { 42.dp.toPx() }
    val collapseThresholdPx = with(density) { 42.dp.toPx() }
    val directionSlopPx = with(density) { 6.dp.toPx() }
    val maxCyclePullPx = with(density) { 32.dp.toPx() }

    val visibilityDamping = (0.78f - springiness * 0.16f).coerceIn(0.58f, 0.84f)
    val isSplitTarget = morphMode == IslandPresentationMode.SPLIT && liveRenderedSecondary != null
    var activeSplitBubble by remember { mutableStateOf(if (isSplitTarget) liveRenderedSecondary else null) }
    var prevSplitPrimaryId by remember { mutableStateOf(if (isSplitTarget) liveMorphPrimary?.id else null) }
    var prevSplitSecondaryId by remember { mutableStateOf(if (isSplitTarget) liveRenderedSecondary?.id else null) }
    val splitSeparation = remember { Animatable(if (isSplitTarget) 1f else 0f) }
    val bridgePath = remember { Path() }

    LaunchedEffect(isSplitTarget, liveMorphPrimary?.id, liveRenderedSecondary?.id) {
        val curPrimaryId = liveMorphPrimary?.id
        val curSecondary = liveRenderedSecondary
        val curSecondaryId = curSecondary?.id
        val wasSplit = activeSplitBubble != null
        val isSwap = wasSplit && isSplitTarget &&
            prevSplitPrimaryId != null && prevSplitSecondaryId != null &&
            prevSplitPrimaryId == curSecondaryId && prevSplitSecondaryId == curPrimaryId

        when {
            isSwap && curSecondary != null -> {
                activeSplitBubble = curSecondary
                prevSplitPrimaryId = curPrimaryId
                prevSplitSecondaryId = curSecondaryId
                splitSeparation.animateTo(
                    targetValue = 0.14f,
                    animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing)
                )
                splitSeparation.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = (0.72f - springiness * 0.20f).coerceIn(0.46f, 0.78f),
                        stiffness = 480f + springiness * 120f
                    )
                )
            }
            isSplitTarget && curSecondary != null -> {
                activeSplitBubble = curSecondary
                prevSplitPrimaryId = curPrimaryId
                prevSplitSecondaryId = curSecondaryId
                if (splitSeparation.value < 0.99f) {
                    splitSeparation.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = (0.74f - springiness * 0.20f).coerceIn(0.48f, 0.78f),
                            stiffness = 460f + springiness * 120f
                        )
                    )
                }
            }
            wasSplit && !isSplitTarget -> {
                prevSplitPrimaryId = null
                prevSplitSecondaryId = null
                splitSeparation.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 125, easing = FastOutSlowInEasing)
                )
                activeSplitBubble = null
            }
        }
    }

    val displayedSplitBubble = if (isSplitTarget && liveRenderedSecondary != null) liveRenderedSecondary else activeSplitBubble
    val splitGapDp = 8.dp
    val bubbleWidthDp = if (displayedSplitBubble is IslandActivity.DownloadProgress) 54.dp else settings.pillHeightDp.dp
    val splitProgress = splitSeparation.value.coerceAtLeast(0f)
    val trailingSlotWidthDp = (splitGapDp + bubbleWidthDp) * splitProgress

    AnimatedVisibility(
        visible = morphMode != IslandPresentationMode.HIDDEN,
        enter = fadeIn(tween(140)) + scaleIn(
            initialScale = 0.84f,
            transformOrigin = TransformOrigin(0.5f, 0f),
            animationSpec = spring(dampingRatio = visibilityDamping, stiffness = 500f)
        ),
        exit = fadeOut(tween(120)) + scaleOut(
            targetScale = 0.84f,
            transformOrigin = TransformOrigin(0.5f, 0f),
            animationSpec = spring(dampingRatio = collapseDamping, stiffness = 540f)
        ),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
                if (displayedSplitBubble != null && splitProgress in 0.04f..0.82f) {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .zIndex(0f)
                    ) {
                        if (abs(dragOffsetX.value) < 2f && abs(dragOffsetY.value) < 2f) {
                            val mainW = animatedWidth.toPx()
                            val pillH = settings.pillHeightDp.dp.toPx()
                            val bubbleW = bubbleWidthDp.toPx()
                            val trailingW = trailingSlotWidthDp.toPx()
                            val leftX = (mainW - pillH * 0.44f).coerceAtLeast(0f)
                            val rightX = (mainW + trailingW - bubbleW * 0.56f).coerceAtLeast(leftX + 2f)
                            val midX = (leftX + rightX) * 0.5f
                            val pinch = ((splitProgress - 0.10f) / 0.72f).coerceIn(0f, 1f)
                            val waistIndent = pillH * (0.04f + 0.39f * pinch * pinch)
                            val bridgeAlpha = (1f - ((splitProgress - 0.68f) / 0.14f).coerceIn(0f, 1f))
                            bridgePath.reset()
                            bridgePath.moveTo(leftX, 0f)
                            bridgePath.cubicTo(
                                (leftX + midX) * 0.5f, 0f,
                                midX, waistIndent,
                                midX, waistIndent
                            )
                            bridgePath.cubicTo(
                                midX, waistIndent,
                                (midX + rightX) * 0.5f, 0f,
                                rightX, 0f
                            )
                            bridgePath.lineTo(rightX, pillH)
                            bridgePath.cubicTo(
                                (midX + rightX) * 0.5f, pillH,
                                midX, pillH - waistIndent,
                                midX, pillH - waistIndent
                            )
                            bridgePath.cubicTo(
                                midX, pillH - waistIndent,
                                (leftX + midX) * 0.5f, pillH,
                                leftX, pillH
                            )
                            bridgePath.close()
                            drawPath(bridgePath, color = IslandPureBlack.copy(alpha = bridgeAlpha))
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.Top
                ) {
                    val pillShape = RoundedCornerShape(animatedCorner)
                    val isMultiNotifTarget = targetPrimary is IslandActivity.Notification &&
                        state.notificationQueue.size > 1
                    Box(
                        modifier = Modifier
                            .zIndex(2f)
                            .onGloballyPositioned { coords ->
                                boundsReporter?.invoke(coords.boundsInWindow())
                            }
                            .graphicsLayer {
                                val dx = dragOffsetX.value
                                val dy = dragOffsetY.value
                                val isStackCyclePull = isMultiNotifTarget && dx < 0f
                                val swipeAlpha = when {
                                    isDismissedOffscreen -> 0f
                                    isStackCyclePull -> 1f
                                    else -> (1f - (abs(dx) / (dismissThresholdPx * 2.0f))).coerceIn(0f, 1f)
                                }
                                val dragScale = if (isStackCyclePull) {
                                    1f
                                } else {
                                    (1f - (abs(dx) / (dismissThresholdPx * 6f))).coerceIn(0.86f, 1f)
                                }
                                val totalScale = dragScale * openScaleBounce.value
                                translationX = dx
                                translationY = dy
                                alpha = swipeAlpha
                                scaleX = totalScale
                                scaleY = totalScale
                                transformOrigin = TransformOrigin(0.5f, 0f)
                            }
                            .width(animatedWidth)
                            .height(animatedHeight)
                            .shadow(
                                elevation = if (morphMode == IslandPresentationMode.EXPANDED) 2.dp else 1.dp,
                                shape = pillShape,
                                ambientColor = Color.Black.copy(alpha = 0.14f),
                                spotColor = Color.Black.copy(alpha = 0.18f)
                            )
                            .clip(pillShape)
                            .background(IslandPureBlack)
                        .then(
                            when {
                                settings.enableEventOutline &&
                                    liveMorphPrimary != null &&
                                    morphMode != IslandPresentationMode.IDLE &&
                                    morphMode != IslandPresentationMode.HIDDEN -> {
                                    Modifier.border(
                                        width = settings.eventOutlineWidthDp.coerceIn(0.5f, 4.0f).dp,
                                        color = effectiveOutlineColor.copy(alpha = 0.82f),
                                        shape = pillShape
                                    )
                                }
                                morphMode == IslandPresentationMode.IDLE -> {
                                    Modifier.border(
                                        width = 0.6.dp,
                                        color = Color.White.copy(alpha = 0.10f),
                                        shape = pillShape
                                    )
                                }
                                else -> Modifier
                            }
                        )
                        .pointerInput(targetMode, targetPrimary?.id, state.notificationQueue.size) {
                            if (targetMode == IslandPresentationMode.IDLE) return@pointerInput
                            val isMultiNotifStack = targetPrimary is IslandActivity.Notification &&
                                state.notificationQueue.size > 1
                            var lockAxis = 0
                            var accumX = 0f
                            var accumY = 0f
                            var rawDragX = 0f
                            var rawDragY = 0f
                            detectDragGestures(
                                onDragStart = {
                                    lockAxis = 0
                                    accumX = 0f
                                    accumY = 0f
                                    rawDragX = 0f
                                    rawDragY = 0f
                                    hapticCrossedThreshold = false
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (lockAxis == 0) {
                                        accumX += dragAmount.x
                                        accumY += dragAmount.y
                                        if (hypot(accumX, accumY) >= directionSlopPx) {
                                            lockAxis = if (abs(accumX) >= abs(accumY)) 1 else 2
                                            rawDragX = accumX
                                            rawDragY = accumY
                                        }
                                    } else if (lockAxis == 1) {
                                        rawDragX += dragAmount.x
                                    } else if (lockAxis == 2) {
                                        rawDragY += dragAmount.y
                                    }
                                    if (lockAxis == 0) return@detectDragGestures
                                    scope.launch {
                                        if (lockAxis == 1) {
                                            if (isMultiNotifStack && rawDragX < 0f) {
                                                // Notification stack: swipe left = elastic pull to flip to next notification
                                                val visualPullX = (rawDragX * 0.42f).coerceIn(-maxCyclePullPx, 0f)
                                                dragOffsetX.snapTo(visualPullX)
                                                if (!hapticCrossedThreshold && rawDragX <= -cycleThresholdPx) {
                                                    hapticCrossedThreshold = true
                                                    if (settings.enableHaptics) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            } else {
                                                // Notification stack swipe right (dismiss) or standard event swipe (left/right dismiss)
                                                val nextX = if (isMultiNotifStack) rawDragX.coerceAtLeast(0f) else rawDragX
                                                dragOffsetX.snapTo(nextX)
                                                if (!hapticCrossedThreshold &&
                                                    ((isMultiNotifStack && nextX >= dismissThresholdPx) ||
                                                        (!isMultiNotifStack && abs(nextX) >= dismissThresholdPx))
                                                ) {
                                                    hapticCrossedThreshold = true
                                                    if (settings.enableHaptics) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                }
                                            }
                                        } else {
                                            val maxDown = if (isMultiNotifStack) 86f else 16f
                                            val nextY = rawDragY.coerceIn(-90f, maxDown)
                                            dragOffsetY.snapTo(nextY)
                                            if (isMultiNotifStack && !hapticCrossedThreshold && abs(nextY) >= collapseThresholdPx) {
                                                hapticCrossedThreshold = true
                                                if (settings.enableHaptics) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    scope.launch {
                                        if (lockAxis == 1 && isMultiNotifStack && rawDragX <= -cycleThresholdPx) {
                                            callbacks.onNextNotificationInStack()
                                            dragOffsetX.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.72f, stiffness = 520f)
                                            )
                                        } else if (lockAxis == 1 &&
                                            ((isMultiNotifStack && rawDragX >= dismissThresholdPx) ||
                                                (!isMultiNotifStack && abs(rawDragX) >= dismissThresholdPx))
                                        ) {
                                            val exitDir = if (isMultiNotifStack) 1f else sign(rawDragX)
                                            dragOffsetX.animateTo(
                                                targetValue = exitDir * 560f,
                                                animationSpec = tween(170, easing = emergeEasing)
                                            )
                                            isDismissedOffscreen = true
                                            callbacks.onSwipeDismiss()
                                            if (isMultiNotifStack) {
                                                dragOffsetX.snapTo(0f)
                                                dragOffsetY.snapTo(0f)
                                                isDismissedOffscreen = false
                                                contentRevealAlpha.snapTo(0f)
                                                contentRevealOffsetPx.snapTo(0f)
                                                contentRevealAlpha.animateTo(1f, tween(180, easing = emergeEasing))
                                            }
                                        } else if (lockAxis == 2 && targetMode == IslandPresentationMode.EXPANDED && rawDragY <= -collapseThresholdPx) {
                                            dragOffsetY.animateTo(0f, spring(stiffness = 500f))
                                            callbacks.onCollapse()
                                        } else if (lockAxis == 2 && isMultiNotifStack && rawDragY <= -collapseThresholdPx) {
                                            dragOffsetY.animateTo(0f, spring(stiffness = 500f))
                                            callbacks.onNextNotificationInStack()
                                        } else if (lockAxis == 2 && isMultiNotifStack && rawDragY >= collapseThresholdPx) {
                                            dragOffsetY.animateTo(0f, spring(stiffness = 500f))
                                            callbacks.onPreviousNotificationInStack()
                                        } else if (lockAxis == 2 && rawDragY <= -collapseThresholdPx) {
                                            dragOffsetY.animateTo(0f, spring(stiffness = 500f))
                                            callbacks.onSwipeDismiss()
                                        } else {
                                            launch {
                                                dragOffsetX.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.60f, stiffness = 460f)
                                                )
                                            }
                                            launch {
                                                dragOffsetY.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.60f, stiffness = 460f)
                                                )
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragOffsetX.animateTo(0f, spring())
                                        dragOffsetY.animateTo(0f, spring())
                                    }
                                }
                            )
                        }
                    .combinedClickable(
                        onClick = {
                            if (settings.enableHaptics) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            callbacks.onPrimaryTap()
                        },
                        onLongClick = {
                            if (settings.enableHaptics) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            callbacks.onPrimaryLongPress()
                        }
                    )
                    .testTag("dynamic_island_pill"),
                contentAlignment = Alignment.Center
            ) {
                // Subtle obsidian glass top rim sheen for flagship finish
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.045f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val revealScale = contentRevealScale.value
                            alpha = contentRevealAlpha.value
                            scaleX = revealScale
                            scaleY = revealScale
                            translationY = contentRevealOffsetPx.value
                        },
                    contentAlignment = Alignment.Center
                ) {
                    IslandAnimatedBody(
                        renderedMode = renderedMode,
                        liveRenderedPrimary = liveRenderedPrimary,
                        state = state,
                        liveRenderedReplyAction = liveRenderedReplyAction,
                        showFullNotificationContent = settings.notificationShowFullContent,
                        callbacks = callbacks
                    )
                }
            }

            // Secondary Detached Bubble with Liquid Metaball Bridge
            if (displayedSplitBubble != null && splitProgress > 0.01f) {
                Box(
                    modifier = Modifier
                        .zIndex(1f)
                        .width(trailingSlotWidthDp)
                        .height(settings.pillHeightDp.dp)
                        .wrapContentWidth(align = Alignment.End, unbounded = true),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    SecondaryBubble(
                        activity = displayedSplitBubble,
                        height = settings.pillHeightDp.dp,
                        enableOutline = settings.enableEventOutline,
                        outlineColor = if (settings.outlineUseEventColor) {
                            activityAccentColor(displayedSplitBubble)
                        } else {
                            Color(settings.outlineCustomColorArgb)
                        },
                        outlineWidth = settings.eventOutlineWidthDp.coerceIn(0.5f, 4.0f).dp,
                        enableHaptics = settings.enableHaptics,
                        onClick = {
                            if (settings.enableHaptics) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            callbacks.onSecondaryTap()
                        },
                        onSwipeLeft = callbacks::onSecondarySwipeLeft,
                        onSwipeDown = callbacks::onSecondarySwipeDown,
                        modifier = Modifier.graphicsLayer {
                            val clamped = splitProgress.coerceIn(0f, 1f)
                            val bubbleScale = 0.74f + 0.26f * clamped
                            scaleX = bubbleScale
                            scaleY = bubbleScale
                            alpha = (clamped * 3.5f).coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun IslandAnimatedBody(
    renderedMode: IslandPresentationMode,
    liveRenderedPrimary: IslandActivity?,
    state: IslandUiState,
    liveRenderedReplyAction: NotificationActionItem?,
    showFullNotificationContent: Boolean,
    callbacks: IslandInteractionCallbacks
) {
    val bodyTargetKey = when (liveRenderedPrimary) {
        is IslandActivity.Notification -> renderedMode to "notif_stack"
        else -> renderedMode to liveRenderedPrimary?.id
    }
    AnimatedContent(
        targetState = bodyTargetKey,
        contentAlignment = Alignment.Center,
        transitionSpec = {
            val enter = fadeIn(tween(150, delayMillis = 30, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec = tween(175, delayMillis = 20, easing = FastOutSlowInEasing)
                )
            val exit = fadeOut(tween(80, easing = FastOutSlowInEasing)) +
                scaleOut(
                    targetScale = 0.94f,
                    animationSpec = tween(80, easing = FastOutSlowInEasing)
                )
            (enter togetherWith exit) using SizeTransform(clip = false)
        },
        label = "island_content"
    ) { (currentMode, _) ->
        when (currentMode) {
            IslandPresentationMode.HIDDEN -> Unit
            IslandPresentationMode.IDLE -> IdleIslandContent(state)
            IslandPresentationMode.COMPACT,
            IslandPresentationMode.SPLIT -> CompactIslandContent(liveRenderedPrimary, state)
            IslandPresentationMode.TOAST -> ToastIslandContent(
                primary = liveRenderedPrimary,
                state = state,
                showFullContent = showFullNotificationContent,
                callbacks = callbacks
            )
            IslandPresentationMode.EXPANDED -> ExpandedIslandContent(
                primary = liveRenderedPrimary,
                state = state,
                activeReplyAction = liveRenderedReplyAction,
                callbacks = callbacks
            )
        }
    }
}

internal fun activityAccentColor(activity: IslandActivity?): Color {
    return when (activity) {
        is IslandActivity.Media -> Color(activity.accentColorArgb)
        is IslandActivity.Notification -> Color(activity.accentColorArgb)
        is IslandActivity.Navigation -> Color(activity.accentColorArgb)
        is IslandActivity.DownloadProgress -> Color(activity.accentColorArgb)
        is IslandActivity.ScreenRecording -> CoralRed
        is IslandActivity.VoiceMemo -> CoralRed
        is IslandActivity.Call -> EmeraldGreen
        is IslandActivity.Timer -> AmberGlow
        is IslandActivity.Stopwatch -> AmberGlow
        is IslandActivity.Cast -> VioletAccent
        is IslandActivity.Torch -> AmberGlow
        is IslandActivity.SystemIndicator -> Color(activity.accentColorArgb)
        null -> Color.Black
    }
}

private fun resolveIslandDimensions(
    mode: IslandPresentationMode,
    primary: IslandActivity?,
    hasReplyField: Boolean,
    notificationQueueSize: Int,
    settings: IslandSettings,
    baseWidth: Dp,
    baseHeight: Dp,
    baseCorner: Dp
): Triple<Dp, Dp, Dp> {
    val slimHeight = baseHeight
    val slimCorner = slimHeight / 2
    fun widthOf(key: IslandEventWidthKey, extraMinDp: Dp = 16.dp): Dp {
        return maxOf(settings.widthFor(key).dp, baseWidth + extraMinDp)
    }

    return when (mode) {
        IslandPresentationMode.HIDDEN -> Triple(baseWidth, baseHeight, baseCorner)
        IslandPresentationMode.IDLE -> Triple(baseWidth, baseHeight, baseCorner)
        IslandPresentationMode.COMPACT -> when (primary) {
            is IslandActivity.Media -> Triple(widthOf(IslandEventWidthKey.MEDIA), slimHeight, slimCorner)
            is IslandActivity.Navigation -> Triple(widthOf(IslandEventWidthKey.NAVIGATION), slimHeight, slimCorner)
            is IslandActivity.ScreenRecording -> Triple(widthOf(IslandEventWidthKey.SCREEN_RECORDING), slimHeight, slimCorner)
            is IslandActivity.VoiceMemo -> Triple(widthOf(IslandEventWidthKey.VOICE_MEMO), slimHeight, slimCorner)
            is IslandActivity.Call -> if (primary.status == CallStatus.ACTIVE) {
                Triple(widthOf(IslandEventWidthKey.CALL), slimHeight, slimCorner)
            } else {
                Triple(maxOf(baseWidth + 32.dp, 156.dp), slimHeight, slimCorner)
            }
            is IslandActivity.Timer -> Triple(widthOf(IslandEventWidthKey.TIMER), slimHeight, slimCorner)
            is IslandActivity.Stopwatch -> Triple(widthOf(IslandEventWidthKey.STOPWATCH), slimHeight, slimCorner)
            is IslandActivity.Cast -> Triple(widthOf(IslandEventWidthKey.CAST), slimHeight, slimCorner)
            is IslandActivity.DownloadProgress -> Triple(widthOf(IslandEventWidthKey.DOWNLOAD), slimHeight, slimCorner)
            is IslandActivity.Torch -> Triple(widthOf(IslandEventWidthKey.TORCH), slimHeight, slimCorner)
            else -> Triple(baseWidth + 56.dp, slimHeight, slimCorner)
        }
        IslandPresentationMode.SPLIT -> Triple(maxOf(baseWidth + 58.dp, 188.dp), slimHeight, slimCorner)
        IslandPresentationMode.TOAST -> when (primary) {
            is IslandActivity.Notification -> {
                if (settings.notificationShowFullContent) {
                    val toastHeight = if (notificationQueueSize > 1) 114.dp else 104.dp
                    Triple(widthOf(IslandEventWidthKey.NOTIFICATION_TOAST, 24.dp), toastHeight, 32.dp)
                } else {
                    Triple(widthOf(IslandEventWidthKey.NOTIFICATION_COMPACT), slimHeight, slimCorner)
                }
            }
            is IslandActivity.SystemIndicator -> when (primary.type) {
                // Every system event stretches strictly horizontally without increasing vertical height
                IndicatorType.FACE_UNLOCK -> Triple(widthOf(IslandEventWidthKey.FACE_UNLOCK), slimHeight, slimCorner)
                IndicatorType.CHARGING -> Triple(widthOf(IslandEventWidthKey.CHARGING), slimHeight, slimCorner)
                IndicatorType.LOW_BATTERY -> Triple(widthOf(IslandEventWidthKey.LOW_BATTERY), slimHeight, slimCorner)
                IndicatorType.BLUETOOTH_CONNECTED,
                IndicatorType.BLUETOOTH_DISCONNECTED -> Triple(widthOf(IslandEventWidthKey.BLUETOOTH_DEVICE), slimHeight, slimCorner)
                IndicatorType.RECORDING_SAVED -> Triple(widthOf(IslandEventWidthKey.RECORDING_SAVED), slimHeight, slimCorner)
                IndicatorType.DND_ON,
                IndicatorType.DND_OFF -> Triple(widthOf(IslandEventWidthKey.DND), slimHeight, slimCorner)
                IndicatorType.BLUETOOTH_ON,
                IndicatorType.BLUETOOTH_OFF -> Triple(widthOf(IslandEventWidthKey.BLUETOOTH_POWER), slimHeight, slimCorner)
                IndicatorType.AIRPLANE_ON,
                IndicatorType.AIRPLANE_OFF -> Triple(widthOf(IslandEventWidthKey.AIRPLANE), slimHeight, slimCorner)
                IndicatorType.ALARM_SET -> Triple(widthOf(IslandEventWidthKey.ALARM), slimHeight, slimCorner)
                IndicatorType.FIND_MY -> Triple(widthOf(IslandEventWidthKey.FIND_MY), slimHeight, slimCorner)
                IndicatorType.SILENT,
                IndicatorType.VIBRATE,
                IndicatorType.RINGER_NORMAL -> Triple(widthOf(IslandEventWidthKey.SILENT), slimHeight, slimCorner)
                IndicatorType.HOTSPOT_ON,
                IndicatorType.HOTSPOT_OFF -> Triple(widthOf(IslandEventWidthKey.HOTSPOT), slimHeight, slimCorner)
                IndicatorType.TORCH_ON,
                IndicatorType.TORCH_OFF -> Triple(widthOf(IslandEventWidthKey.TORCH), slimHeight, slimCorner)
                IndicatorType.PRIVACY_MIC,
                IndicatorType.PRIVACY_CAMERA -> Triple(widthOf(IslandEventWidthKey.PRIVACY), slimHeight, slimCorner)
                IndicatorType.ACTION_CONFIRMED -> Triple(widthOf(IslandEventWidthKey.ACTION_CONFIRMED), slimHeight, slimCorner)
                IndicatorType.STOPWATCH_START -> Triple(widthOf(IslandEventWidthKey.STOPWATCH), slimHeight, slimCorner)
                IndicatorType.VPN_ON,
                IndicatorType.VPN_OFF -> Triple(widthOf(IslandEventWidthKey.VPN), slimHeight, slimCorner)
                IndicatorType.WIFI_CONNECTED,
                IndicatorType.WIFI_LOST -> Triple(widthOf(IslandEventWidthKey.WIFI), slimHeight, slimCorner)
                IndicatorType.BATTERY_SAVER_ON,
                IndicatorType.BATTERY_SAVER_OFF -> Triple(widthOf(IslandEventWidthKey.BATTERY_SAVER), slimHeight, slimCorner)
                IndicatorType.CAST_STARTED,
                IndicatorType.CAST_STOPPED -> Triple(widthOf(IslandEventWidthKey.CAST), slimHeight, slimCorner)
                IndicatorType.QUICK_SHARE -> Triple(widthOf(IslandEventWidthKey.QUICK_SHARE), slimHeight, slimCorner)
            }
            else -> Triple(260.dp, slimHeight, slimCorner)
        }
        IslandPresentationMode.EXPANDED -> when (primary) {
            is IslandActivity.Media -> Triple(360.dp, 208.dp, 38.dp)
            is IslandActivity.Navigation -> Triple(358.dp, 172.dp, 34.dp)
            is IslandActivity.Notification -> {
                val baseH = when {
                    hasReplyField -> 244.dp
                    primary.actions.isNotEmpty() -> 224.dp
                    else -> 208.dp
                }
                val height = if (notificationQueueSize > 1) baseH + 14.dp else baseH
                Triple(widthOf(IslandEventWidthKey.NOTIFICATION_TOAST, 24.dp), height, 34.dp)
            }
            is IslandActivity.ScreenRecording -> Triple(348.dp, 88.dp, 44.dp)
            is IslandActivity.VoiceMemo -> Triple(352.dp, 88.dp, 44.dp)
            is IslandActivity.DownloadProgress -> Triple(356.dp, 164.dp, 34.dp)
            is IslandActivity.Call -> Triple(358.dp, 90.dp, 45.dp)
            is IslandActivity.Timer -> Triple(348.dp, 86.dp, 43.dp)
            is IslandActivity.Stopwatch -> {
                val h = if (primary.laps.isNotEmpty()) 164.dp else 128.dp
                Triple(354.dp, h, 36.dp)
            }
            is IslandActivity.Cast -> Triple(350.dp, 114.dp, 36.dp)
            is IslandActivity.Torch -> {
                val h = if (primary.maxStrengthLevel > 1 || primary.isSimulated) 108.dp else 76.dp
                Triple(if (primary.maxStrengthLevel > 1 || primary.isSimulated) 312.dp else 292.dp, h, 34.dp)
            }
            else -> Triple(320.dp, 114.dp, 32.dp)
        }
    }
}

internal fun maneuverVector(direction: ManeuverDirection): ImageVector {
    return when (direction) {
        ManeuverDirection.LEFT -> Icons.Rounded.TurnLeft
        ManeuverDirection.RIGHT -> Icons.Rounded.TurnRight
        ManeuverDirection.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
        ManeuverDirection.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
        ManeuverDirection.U_TURN -> Icons.Rounded.UTurnLeft
        ManeuverDirection.ROUNDABOUT -> Icons.Rounded.RoundaboutRight
        ManeuverDirection.ARRIVED -> Icons.Rounded.Flag
        ManeuverDirection.STRAIGHT -> Icons.Rounded.Straight
    }
}

@Composable
private fun IdleIslandContent(state: IslandUiState) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        if (state.settings.enablePrivacyIndicators &&
            (state.privacyStatus.isMicActive || state.privacyStatus.isCameraActive)
        ) {
            PrivacyDotIndicator(
                isMicActive = state.privacyStatus.isMicActive,
                isCameraActive = state.privacyStatus.isCameraActive
            )
        }
    }
}

@Composable
private fun CutoutSafePillRow(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 13.dp,
    cutoutGap: Dp = 36.dp,
    leftAlignment: Alignment = Alignment.CenterStart,
    rightAlignment: Alignment = Alignment.CenterEnd,
    left: @Composable BoxScope.() -> Unit,
    right: @Composable BoxScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = leftAlignment,
            content = left
        )
        Spacer(modifier = Modifier.width(cutoutGap))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = rightAlignment,
            content = right
        )
    }
}

@Composable
private fun CompactIslandContent(
    primary: IslandActivity?,
    state: IslandUiState
) {
    val strings = LocalAppStrings.current
    when (primary) {
        is IslandActivity.Media -> {
            CutoutSafePillRow(
                horizontalPadding = 10.dp,
                left = {
                    val art = primary.albumArt
                    val artBitmap = remember(art) { art?.asImageBitmap() }
                    if (artBitmap != null) {
                        Image(
                            bitmap = artBitmap,
                            contentDescription = primary.trackTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(primary.accentColorArgb))
                        )
                    }
                },
                right = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (state.settings.enablePrivacyIndicators &&
                            (state.privacyStatus.isMicActive || state.privacyStatus.isCameraActive)
                        ) {
                            PrivacyDotIndicator(
                                isMicActive = state.privacyStatus.isMicActive,
                                isCameraActive = state.privacyStatus.isCameraActive
                            )
                        }
                        SpectralWaveform(
                            isPlaying = primary.isPlaying,
                            accentColor = Color(primary.accentColorArgb),
                            maxHeight = 16.dp
                        )
                    }
                }
            )
        }

        is IslandActivity.Navigation -> {
            val accent = Color(primary.accentColorArgb)
            CutoutSafePillRow(
                horizontalPadding = 10.dp,
                left = {
                    val bmp = primary.maneuverIcon
                    val bmpImage = remember(bmp) { bmp?.asImageBitmap() }
                    if (bmpImage != null) {
                        Image(
                            bitmap = bmpImage,
                            contentDescription = primary.instruction,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedManeuverSlideIcon(
                                direction = primary.direction,
                                tint = accent,
                                contentDescription = primary.instruction,
                                eventKey = primary.id to primary.direction
                            )
                        }
                    }
                },
                right = {
                    Text(
                        text = primary.distanceText,
                        color = TextPrimary,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }

        is IslandActivity.ScreenRecording -> {
            CutoutSafePillRow(
                horizontalPadding = 10.dp,
                left = { AnimatedRecPulseIcon(eventKey = primary.id) },
                right = {
                    Text(
                        text = formatShortTimerMs(primary.durationSec * 1000L),
                        color = CoralRed,
                        fontFamily = IslandDigitsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            )
        }

        is IslandActivity.VoiceMemo -> {
            CutoutSafePillRow(
                horizontalPadding = 10.dp,
                left = {
                    SpectralWaveform(
                        isPlaying = !primary.isPaused,
                        accentColor = CoralRed,
                        barCount = 7,
                        maxHeight = 16.dp
                    )
                },
                right = {
                    Text(
                        text = formatShortTimerMs(primary.durationSec * 1000L),
                        color = CoralRed,
                        fontFamily = IslandDigitsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            )
        }

        is IslandActivity.Call -> {
            val isAnswered = primary.status == CallStatus.ACTIVE
            CutoutSafePillRow(
                horizontalPadding = 10.dp,
                left = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AnimatedCallTiltIcon(
                            eventKey = primary.id,
                            isWaiting = !isAnswered
                        )
                        AnimatedVisibility(
                            visible = isAnswered,
                            enter = fadeIn(tween(180, delayMillis = 40)) + expandHorizontally(tween(200)),
                            exit = fadeOut(tween(110)) + shrinkHorizontally(tween(130))
                        ) {
                            Text(
                                text = formatShortTimerMs(primary.durationSec * 1000L),
                                color = EmeraldGreen,
                                fontFamily = IslandDigitsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                maxLines = 1,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                },
                right = {
                    AnimatedVisibility(
                        visible = isAnswered,
                        enter = fadeIn(tween(180, delayMillis = 50)) + scaleIn(initialScale = 0.85f),
                        exit = fadeOut(tween(100))
                    ) {
                        SpectralWaveform(
                            isPlaying = true,
                            accentColor = EmeraldGreen,
                            maxHeight = 16.dp
                        )
                    }
                }
            )
        }

        is IslandActivity.Timer -> {
            val progress = (primary.remainingMs.toFloat() / primary.totalMs.coerceAtLeast(1L))
            CutoutSafePillRow(
                horizontalPadding = 10.dp,
                left = {
                    CircularTimerRing(
                        progress = progress,
                        color = AmberGlow,
                        modifier = Modifier.size(18.dp)
                    )
                },
                right = {
                    Text(
                        text = formatShortTimerMs(primary.remainingMs),
                        color = AmberGlow,
                        fontFamily = IslandDigitsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            )
        }

        is IslandActivity.Stopwatch -> {
            CutoutSafePillRow(
                horizontalPadding = 10.dp,
                left = {
                    AnimatedStopwatchClockIcon(
                        isRunning = primary.isRunning,
                        eventKey = primary.id
                    )
                },
                right = {
                    Text(
                        text = formatStopwatchMs(primary.elapsedMs),
                        color = AmberGlow,
                        fontFamily = IslandDigitsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            )
        }

        is IslandActivity.Cast -> {
            CutoutSafePillRow(
                horizontalPadding = 12.dp,
                left = {
                    AnimatedCastWavesIcon(
                        active = true,
                        eventKey = primary.id
                    )
                },
                right = {
                    Text(
                        text = primary.deviceName,
                        color = VioletAccent,
                        fontFamily = IslandRoundedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }

        is IslandActivity.DownloadProgress -> {
            val pct = if (primary.max > 0) ((primary.progress * 100) / primary.max).coerceIn(0, 100) else 0
            val dlAccent = Color(primary.accentColorArgb)
            CutoutSafePillRow(
                horizontalPadding = 10.dp,
                left = {
                    AnimatedDownloadArrowIcon(
                        accent = dlAccent,
                        eventKey = primary.id
                    )
                },
                right = {
                    Box(
                        modifier = Modifier.size(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularTimerRing(
                            progress = if (primary.isIndeterminate) 0.65f else pct / 100f,
                            color = dlAccent,
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 2.4.dp
                        )
                        Text(
                            text = if (primary.isIndeterminate) "..." else "$pct%",
                            color = TextPrimary,
                            fontFamily = IslandDigitsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            )
        }

        is IslandActivity.Torch -> {
            CutoutSafePillRow(
                horizontalPadding = 12.dp,
                left = {
                    AnimatedTorchBeamIcon(
                        isOn = primary.isOn,
                        eventKey = primary.id
                    )
                },
                right = {
                    Text(
                        text = strings.indicatorOn,
                        color = AmberGlow,
                        fontSize = 15.5.sp,
                        lineHeight = 18.sp,
                        letterSpacing = (-0.25).sp,
                        fontFamily = IslandRoundedFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            )
        }

        else -> IdleIslandContent(state)
    }
}

@Composable
private fun SecondaryBubble(
    activity: IslandActivity,
    height: Dp,
    enableOutline: Boolean,
    outlineColor: Color,
    outlineWidth: Dp,
    enableHaptics: Boolean,
    onClick: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val swapThresholdPx = with(density) { 26.dp.toPx() }
    val openListThresholdPx = with(density) { 28.dp.toPx() }
    val directionSlopPx = with(density) { 6.dp.toPx() }
    val visualMaxLeftPx = with(density) { 22.dp.toPx() }
    val visualMaxDownPx = with(density) { 11.dp.toPx() }

    val visualX = remember { Animatable(0f) }
    val visualY = remember { Animatable(0f) }

    val bubbleWidth = when (activity) {
        is IslandActivity.DownloadProgress -> 54.dp
        else -> height
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                val vy = visualY.value
                val pullScale = 1f + (vy / (visualMaxDownPx * 8f)).coerceIn(0f, 0.12f)
                translationX = visualX.value
                translationY = vy
                scaleX = pullScale
                scaleY = pullScale
            }
            .width(bubbleWidth)
            .height(height)
            .shadow(
                elevation = 1.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.18f)
            )
            .clip(CircleShape)
            .background(IslandPureBlack)
            .then(
                if (enableOutline) {
                    Modifier.border(outlineWidth, outlineColor.copy(alpha = 0.82f), CircleShape)
                } else {
                    Modifier
                }
            )
            .pointerInput(activity.id) {
                var lockAxis = 0
                var accumX = 0f
                var accumY = 0f
                var rawDragX = 0f
                var rawDragY = 0f
                var hapticTriggered = false
                detectDragGestures(
                    onDragStart = {
                        lockAxis = 0
                        accumX = 0f
                        accumY = 0f
                        rawDragX = 0f
                        rawDragY = 0f
                        hapticTriggered = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (lockAxis == 0) {
                            accumX += dragAmount.x
                            accumY += dragAmount.y
                            if (hypot(accumX, accumY) >= directionSlopPx) {
                                lockAxis = if (abs(accumX) >= abs(accumY)) 1 else 2
                                rawDragX = accumX
                                rawDragY = accumY
                            }
                        } else if (lockAxis == 1) {
                            rawDragX += dragAmount.x
                        } else if (lockAxis == 2) {
                            rawDragY += dragAmount.y
                        }

                        scope.launch {
                            if (lockAxis == 1) {
                                val clampedVisualX = (rawDragX * 0.65f).coerceIn(-visualMaxLeftPx, 8f)
                                visualX.snapTo(clampedVisualX)
                                if (!hapticTriggered && rawDragX <= -swapThresholdPx) {
                                    hapticTriggered = true
                                    if (enableHaptics) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                            } else if (lockAxis == 2) {
                                val clampedVisualY = (rawDragY * 0.35f).coerceIn(-6f, visualMaxDownPx)
                                visualY.snapTo(clampedVisualY)
                                if (!hapticTriggered && rawDragY >= openListThresholdPx) {
                                    hapticTriggered = true
                                    if (enableHaptics) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            if (lockAxis == 1 && rawDragX <= -swapThresholdPx) {
                                visualX.animateTo(-visualMaxLeftPx, tween(70))
                                onSwipeLeft()
                                visualX.snapTo(0f)
                            } else if (lockAxis == 2 && rawDragY >= openListThresholdPx) {
                                visualY.animateTo(visualMaxDownPx, tween(70))
                                onSwipeDown()
                                visualY.snapTo(0f)
                            } else {
                                launch {
                                    visualX.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 480f))
                                }
                                launch {
                                    visualY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 480f))
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            visualX.animateTo(0f, spring())
                            visualY.animateTo(0f, spring())
                        }
                    }
                )
            }
            .clickable(onClick = onClick)
            .testTag("dynamic_island_split_bubble"),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = activity.id,
            contentAlignment = Alignment.Center,
            transitionSpec = {
                fadeIn(tween(170)) togetherWith fadeOut(tween(130))
            },
            label = "secondary_bubble_content"
        ) { _ ->
            when (activity) {
                is IslandActivity.Timer -> {
                    val progress = (activity.remainingMs.toFloat() / activity.totalMs.coerceAtLeast(1L))
                    CircularTimerRing(
                        progress = progress,
                        color = AmberGlow,
                        modifier = Modifier.size(height * 0.62f),
                        strokeWidth = 2.6.dp
                    )
                }
                is IslandActivity.DownloadProgress -> {
                    val pct = if (activity.max > 0) ((activity.progress * 100) / activity.max).coerceIn(0, 100) else 0
                    Box(contentAlignment = Alignment.Center) {
                        CircularTimerRing(
                            progress = pct / 100f,
                            color = Color(activity.accentColorArgb),
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "$pct%",
                            color = TextPrimary,
                            fontSize = 10.5.sp,
                            fontFamily = IslandDigitsFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                is IslandActivity.ScreenRecording -> {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(CoralRed)
                    )
                }
                is IslandActivity.VoiceMemo -> {
                    SpectralWaveform(
                        isPlaying = !activity.isPaused,
                        accentColor = CoralRed,
                        barCount = 4,
                        maxHeight = 14.dp
                    )
                }
                is IslandActivity.Torch -> {
                    Icon(
                        imageVector = Icons.Rounded.FlashlightOn,
                        contentDescription = strings.torchPillContentDesc,
                        tint = AmberGlow,
                        modifier = Modifier.size(18.dp)
                    )
                }
                is IslandActivity.Navigation -> {
                    Icon(
                        imageVector = maneuverVector(activity.direction),
                        contentDescription = activity.instruction,
                        tint = Color(activity.accentColorArgb),
                        modifier = Modifier.size(18.dp)
                    )
                }
                is IslandActivity.Stopwatch -> {
                    AnimatedStopwatchClockIcon(
                        isRunning = activity.isRunning,
                        eventKey = activity.id,
                        modifier = Modifier.size(19.dp)
                    )
                }
                is IslandActivity.Cast -> {
                    AnimatedCastWavesIcon(
                        active = true,
                        eventKey = activity.id,
                        modifier = Modifier.size(18.dp)
                    )
                }
                is IslandActivity.Media -> {
                    SpectralWaveform(
                        isPlaying = activity.isPlaying,
                        accentColor = Color(activity.accentColorArgb),
                        barCount = 4,
                        maxHeight = 15.dp
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = strings.activityPillContentDesc,
                        tint = ElectricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToastIslandContent(
    primary: IslandActivity?,
    state: IslandUiState,
    showFullContent: Boolean,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    when (primary) {
        is IslandActivity.Notification -> {
            val dir = if (state.notificationCycleDirection >= 0) 1 else -1
            AnimatedContent(
                targetState = primary,
                contentKey = { it.id },
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { w -> dir * (w / 3) } +
                        fadeIn(tween(190))) togetherWith
                        (slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { w -> -dir * (w / 3) } +
                            fadeOut(tween(150))) using
                        SizeTransform(clip = true)
                },
                label = "notif_stack_toast_switch"
            ) { currentNotif ->
                val icon = currentNotif.appIcon
                val iconBitmap = remember(icon) { icon?.asImageBitmap() }
                val queueSize = state.notificationQueue.size
                val currentIdx = state.notificationQueue.indexOfFirst { it.id == currentNotif.id }
                    .let { if (it >= 0) it else state.currentNotificationIndex }
                val isPriority = state.isCurrentNotificationPriority
                if (!showFullContent) {
                    CutoutSafePillRow(
                        horizontalPadding = 12.dp,
                        left = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap,
                                        contentDescription = currentNotif.appName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(currentNotif.accentColorArgb).copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Notifications,
                                            contentDescription = currentNotif.appName,
                                            tint = Color(currentNotif.accentColorArgb),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                if (isPriority) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(AmberGlow)
                                    )
                                }
                            }
                        },
                        right = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = if (queueSize > 1) "${currentNotif.appName} (${currentIdx + 1}/$queueSize)" else currentNotif.appName,
                                    color = TextPrimary,
                                    fontSize = 13.5.sp,
                                    fontFamily = ManropeFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .clickable { callbacks.onExpand() }
                                        .testTag("island_notif_expand"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = strings.expandNotificationContentDesc,
                                        tint = TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = currentNotif.appName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(currentNotif.accentColorArgb).copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = currentNotif.appName,
                                        tint = Color(currentNotif.accentColorArgb),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${currentNotif.appName} • ${strings.nowLabel}",
                                        color = Color(currentNotif.accentColorArgb),
                                        fontSize = 12.sp,
                                        fontFamily = ManropeFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isPriority) {
                                        PriorityNotificationChip()
                                    }
                                }
                                Text(
                                    text = currentNotif.title,
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    fontFamily = ManropeFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (currentNotif.text.isNotBlank()) {
                                    Text(
                                        text = currentNotif.text,
                                        color = TextSecondary,
                                        fontSize = 13.5.sp,
                                        fontFamily = ManropeFontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable { callbacks.onExpand() }
                                    .testTag("island_notif_expand"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = strings.expandNotificationContentDesc,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (queueSize > 1) {
                            NotificationStackDotsRow(
                                count = queueSize,
                                selectedIndex = currentIdx,
                                accent = Color(currentNotif.accentColorArgb),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        is IslandActivity.SystemIndicator -> {
            val accent = Color(primary.accentColorArgb)
            val eventKey = primary.type to primary.timestampMs
            when (primary.type) {
                IndicatorType.FACE_UNLOCK -> {
                    CutoutSafePillRow(
                        horizontalPadding = 0.dp,
                        leftAlignment = Alignment.Center,
                        left = { AnimatedUnlockPadlock(eventKey = primary.timestampMs) },
                        right = {}
                    )
                }

                IndicatorType.CHARGING -> {
                    val pct = primary.batteryPercent ?: 100
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedChargingBoltIcon(eventKey = eventKey) },
                        right = {
                            BatteryCapsuleGraphic(
                                percent = pct,
                                accentColor = EmeraldGreen
                            )
                        }
                    )
                }

                IndicatorType.LOW_BATTERY -> {
                    val pct = primary.batteryPercent ?: 20
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                AnimatedLowBatteryWarningIcon(eventKey = eventKey)
                                Text(
                                    text = strings.indicatorLowBattery,
                                    color = TextSecondary,
                                    fontSize = 13.5.sp,
                                    lineHeight = 15.sp,
                                    letterSpacing = (-0.3).sp,
                                    fontFamily = IslandRoundedFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        right = {
                            BatteryCapsuleGraphic(
                                percent = pct,
                                accentColor = CoralRed
                            )
                        }
                    )
                }

                IndicatorType.SILENT, IndicatorType.VIBRATE, IndicatorType.RINGER_NORMAL -> {
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedBellRingerBadge(type = primary.type, eventKey = eventKey) },
                        right = {
                            Text(
                                text = primary.title,
                                color = accent,
                                fontSize = 15.5.sp,
                                lineHeight = 18.sp,
                                letterSpacing = (-0.3).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.BLUETOOTH_CONNECTED, IndicatorType.BLUETOOTH_DISCONNECTED -> {
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (primary.type == IndicatorType.BLUETOOTH_CONNECTED) {
                                        AnimatedBluetoothContourIcon(
                                            enabled = true,
                                            eventKey = eventKey,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.BluetoothAudio,
                                            contentDescription = primary.title,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = primary.subtitle ?: strings.indicatorConnected,
                                        color = TextSecondary,
                                        fontSize = 10.5.sp,
                                        lineHeight = 12.sp,
                                        letterSpacing = (-0.2).sp,
                                        fontFamily = IslandRoundedFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = primary.title,
                                        color = TextPrimary,
                                        fontSize = 13.5.sp,
                                        lineHeight = 15.sp,
                                        letterSpacing = (-0.3).sp,
                                        fontFamily = IslandRoundedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        right = {
                            primary.batteryPercent?.let { pct ->
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularTimerRing(
                                        progress = pct / 100f,
                                        color = EmeraldGreen,
                                        modifier = Modifier.fillMaxSize(),
                                        strokeWidth = 2.2.dp
                                    )
                                    Text(
                                        text = "$pct%",
                                        color = EmeraldGreen,
                                        fontSize = 10.sp,
                                        letterSpacing = (-0.3).sp,
                                        fontFamily = IslandRoundedFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    )
                }

                IndicatorType.BLUETOOTH_ON, IndicatorType.BLUETOOTH_OFF -> {
                    val enabled = primary.type == IndicatorType.BLUETOOTH_ON
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedBluetoothContourIcon(enabled = enabled, eventKey = eventKey) },
                        right = {
                            Text(
                                text = if (enabled) "Bluetooth" else strings.indicatorOff,
                                color = if (enabled) ElectricBlue else TextSecondary,
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                letterSpacing = (-0.3).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.AIRPLANE_ON, IndicatorType.AIRPLANE_OFF -> {
                    val enabled = primary.type == IndicatorType.AIRPLANE_ON
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedAirplaneFlyInIcon(enabled = enabled, eventKey = eventKey) },
                        right = {
                            Text(
                                text = if (enabled) strings.indicatorAirplane else strings.indicatorOff,
                                color = if (enabled) AmberGlow else TextSecondary,
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                letterSpacing = (-0.3).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.TORCH_ON, IndicatorType.TORCH_OFF -> {
                    val isOn = primary.type == IndicatorType.TORCH_ON
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedTorchBeamIcon(isOn = isOn, eventKey = eventKey) },
                        right = {
                            Text(
                                text = if (isOn) strings.indicatorOn else strings.indicatorOff,
                                color = accent,
                                fontSize = 15.5.sp,
                                lineHeight = 18.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    )
                }

                IndicatorType.HOTSPOT_ON, IndicatorType.HOTSPOT_OFF -> {
                    val isOn = primary.type == IndicatorType.HOTSPOT_ON
                    val hotspotTint = if (isOn) DeepSkyBlue else TextSecondary
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedHotspotWavesIcon(isOn = isOn, eventKey = eventKey) },
                        right = {
                            Text(
                                text = if (isOn) strings.indicatorHotspot else strings.indicatorOff,
                                color = hotspotTint,
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                letterSpacing = (-0.3).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.DND_ON, IndicatorType.DND_OFF -> {
                    val isOn = primary.type == IndicatorType.DND_ON
                    val moonTint = if (isOn) DndIndigo else TextSecondary
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedDndMoonStarsIcon(isOn = isOn, eventKey = eventKey) },
                        right = {
                            Text(
                                text = if (isOn) strings.indicatorOn else strings.indicatorOff,
                                color = moonTint,
                                fontSize = 15.5.sp,
                                lineHeight = 18.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    )
                }

                IndicatorType.ALARM_SET -> {
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedAlarmClockChimeIcon(eventKey = eventKey) },
                        right = {
                            Text(
                                text = primary.subtitle.orEmpty(),
                                color = DndIndigo,
                                fontSize = 16.sp,
                                lineHeight = 18.sp,
                                letterSpacing = (-0.35).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    )
                }

                IndicatorType.RECORDING_SAVED -> {
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AnimatedRecPulseIcon(
                                        eventKey = eventKey,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = primary.subtitle ?: "0:00",
                                        color = CoralRed,
                                        fontSize = 12.5.sp,
                                        lineHeight = 14.sp,
                                        letterSpacing = (-0.3).sp,
                                        fontFamily = IslandRoundedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                Text(
                                    text = strings.indicatorRecordingSaved,
                                    color = TextPrimary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 13.sp,
                                    letterSpacing = (-0.2).sp,
                                    fontFamily = IslandRoundedFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        right = {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CoralRed.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = primary.title,
                                    tint = CoralRed,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    )
                }

                IndicatorType.FIND_MY -> {
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedFindMyBeaconIcon(eventKey = eventKey) },
                        right = {
                            Text(
                                text = strings.indicatorFindMy,
                                color = TextPrimary,
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                letterSpacing = (-0.3).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.PRIVACY_MIC, IndicatorType.PRIVACY_CAMERA -> {
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = {
                            AnimatedPrivacySensorIcon(
                                isCamera = primary.type == IndicatorType.PRIVACY_CAMERA,
                                accent = accent,
                                eventKey = eventKey
                            )
                        },
                        right = {
                            Text(
                                text = primary.title,
                                color = accent,
                                fontSize = 14.5.sp,
                                lineHeight = 17.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.ACTION_CONFIRMED -> {
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedCheckConfirmIcon(eventKey = eventKey) },
                        right = {
                            Text(
                                text = primary.title,
                                color = TextPrimary,
                                fontSize = 14.5.sp,
                                lineHeight = 17.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.STOPWATCH_START -> {
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedStopwatchClockIcon(isRunning = true, eventKey = eventKey) },
                        right = {
                            Text(
                                text = primary.title,
                                color = AmberGlow,
                                fontSize = 14.5.sp,
                                lineHeight = 17.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.VPN_ON, IndicatorType.VPN_OFF -> {
                    val active = primary.type == IndicatorType.VPN_ON
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedVpnShieldIcon(active = active, eventKey = eventKey) },
                        right = {
                            Text(
                                text = if (active) strings.indicatorVpnActive else strings.indicatorVpnOff,
                                color = if (active) EmeraldGreen else TextSecondary,
                                fontSize = 14.5.sp,
                                lineHeight = 17.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.WIFI_CONNECTED, IndicatorType.WIFI_LOST -> {
                    val connected = primary.type == IndicatorType.WIFI_CONNECTED
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedWifiWaveIcon(connected = connected, eventKey = eventKey) },
                        right = {
                            Text(
                                text = primary.subtitle ?: primary.title,
                                color = if (connected) ElectricBlue else CoralRed,
                                fontSize = 14.sp,
                                lineHeight = 16.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.BATTERY_SAVER_ON, IndicatorType.BATTERY_SAVER_OFF -> {
                    val enabled = primary.type == IndicatorType.BATTERY_SAVER_ON
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedBatterySaverLeafIcon(enabled = enabled, eventKey = eventKey) },
                        right = {
                            Text(
                                text = if (enabled) strings.indicatorBatterySaver else strings.indicatorSaverOff,
                                color = if (enabled) EmeraldGreen else TextSecondary,
                                fontSize = 13.5.sp,
                                lineHeight = 16.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.CAST_STARTED, IndicatorType.CAST_STOPPED -> {
                    val active = primary.type == IndicatorType.CAST_STARTED
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedCastWavesIcon(active = active, eventKey = eventKey) },
                        right = {
                            Text(
                                text = if (active) (primary.subtitle ?: "Cast") else strings.indicatorCastOff,
                                color = if (active) VioletAccent else TextSecondary,
                                fontSize = 13.5.sp,
                                lineHeight = 16.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                IndicatorType.QUICK_SHARE -> {
                    CutoutSafePillRow(
                        horizontalPadding = 13.dp,
                        left = { AnimatedQuickShareArrowsIcon(eventKey = eventKey) },
                        right = {
                            Text(
                                text = primary.subtitle ?: primary.title,
                                color = ElectricBlue,
                                fontSize = 13.5.sp,
                                lineHeight = 16.sp,
                                letterSpacing = (-0.25).sp,
                                fontFamily = IslandRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun ExpandedIslandContent(
    primary: IslandActivity?,
    state: IslandUiState,
    activeReplyAction: NotificationActionItem?,
    callbacks: IslandInteractionCallbacks
) {
    when (primary) {
        is IslandActivity.Media -> ExpandedMediaContent(primary, callbacks)
        is IslandActivity.Navigation -> ExpandedNavigationContent(primary, callbacks)
        is IslandActivity.Notification -> {
            val dir = if (state.notificationCycleDirection >= 0) 1 else -1
            AnimatedContent(
                targetState = primary,
                contentKey = { it.id },
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { w -> dir * (w / 3) } +
                        fadeIn(tween(190))) togetherWith
                        (slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { w -> -dir * (w / 3) } +
                            fadeOut(tween(150))) using
                        SizeTransform(clip = true)
                },
                label = "notif_stack_expanded_switch"
            ) { currentNotif ->
                val currentIdx = state.notificationQueue.indexOfFirst { it.id == currentNotif.id }
                    .let { if (it >= 0) it else state.currentNotificationIndex }
                ExpandedNotificationContent(
                    notif = currentNotif,
                    activeReply = activeReplyAction,
                    queueSize = state.notificationQueue.size,
                    currentIndex = currentIdx,
                    isPriority = state.isCurrentNotificationPriority,
                    callbacks = callbacks
                )
            }
        }
        is IslandActivity.ScreenRecording -> ExpandedScreenRecordingContent(primary, callbacks)
        is IslandActivity.VoiceMemo -> ExpandedVoiceMemoContent(primary, callbacks)
        is IslandActivity.DownloadProgress -> ExpandedDownloadContent(primary, callbacks)
        is IslandActivity.Call -> ExpandedCallContent(primary, callbacks)
        is IslandActivity.Timer -> ExpandedTimerContent(primary, callbacks)
        is IslandActivity.Stopwatch -> ExpandedStopwatchContent(primary, callbacks)
        is IslandActivity.Cast -> ExpandedCastContent(primary, callbacks)
        is IslandActivity.Torch -> ExpandedTorchContent(primary, callbacks)
        else -> Unit
    }
}

@Composable
private fun ExpandedNavigationContent(
    nav: IslandActivity.Navigation,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    val accent = Color(nav.accentColorArgb)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = nav.maneuverIcon
                val bmpImage = remember(bmp) { bmp?.asImageBitmap() }
                if (bmpImage != null) {
                    Image(
                        bitmap = bmpImage,
                        contentDescription = nav.instruction,
                        modifier = Modifier.size(34.dp)
                    )
                } else {
                    Icon(
                        imageVector = maneuverVector(nav.direction),
                        contentDescription = nav.instruction,
                        tint = accent,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = nav.distanceText,
                        color = accent,
                        fontSize = 22.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• ${nav.appName}",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontFamily = ManropeFontFamily,
                        maxLines = 1
                    )
                }
                Text(
                    text = nav.instruction,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (nav.etaText.isNotBlank()) {
                    Text(
                        text = nav.etaText,
                        color = TextMuted,
                        fontSize = 13.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { callbacks.onOpenNavigation(nav) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("island_nav_open")
            ) {
                Text(strings.navOpenMapsButton, fontFamily = ManropeFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Button(
                onClick = callbacks::onSwipeDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCard),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier
                    .weight(0.75f)
                    .height(38.dp)
                    .testTag("island_nav_dismiss")
            ) {
                Text(strings.hideButton, color = TextSecondary, fontFamily = ManropeFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun ExpandedScreenRecordingContent(
    rec: IslandActivity.ScreenRecording,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = formatShortTimerMs(rec.durationSec * 1000L),
                color = CoralRed,
                fontSize = 17.5.sp,
                fontFamily = IslandDigitsFontFamily,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = strings.screenRecordingTitle,
                color = TextPrimary,
                fontSize = 17.sp,
                fontFamily = ManropeFontFamily,
                fontWeight = FontWeight.SemiBold
            )
        }
        IosRecordingStopButton(
            onClick = callbacks::onStopScreenRecording,
            contentDescription = strings.stopScreenRecContentDesc
        )
    }
}

@Composable
private fun ExpandedVoiceMemoContent(
    memo: IslandActivity.VoiceMemo,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        SpectralWaveform(
            isPlaying = !memo.isPaused,
            accentColor = CoralRed,
            barCount = 11,
            maxHeight = 28.dp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = formatDurationMs(memo.durationSec * 1000L),
                color = CoralRed.copy(alpha = 0.85f),
                fontSize = 18.5.sp,
                fontFamily = IslandDigitsFontFamily,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            IosRecordingStopButton(
                onClick = callbacks::onStopVoiceMemo,
                contentDescription = strings.stopVoiceMemoContentDesc
            )
        }
    }
}

@Composable
private fun ExpandedMediaContent(
    media: IslandActivity.Media,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    val accent = Color(media.accentColorArgb)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val liveFraction = if (media.durationMs > 0L) {
        (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val sliderValue = if (isDragging) dragFraction else liveFraction

    Box(modifier = Modifier.fillMaxSize()) {
        // Pre-blurred album art backdrop computed once per track to avoid per-frame RenderEffect blur stalls
        val artBg = media.albumArt
        val artImageBitmap = remember(artBg) { artBg?.asImageBitmap() }
        val blurredBackdrop = remember(artBg) { artBg?.let { createFastBlurredBackdrop(it).asImageBitmap() } }
        if (blurredBackdrop != null) {
            Image(
                bitmap = blurredBackdrop,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                    }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (artImageBitmap != null) 0.44f else 0.90f),
                            accent.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = if (artImageBitmap != null) 0.68f else 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { callbacks.onOpenMedia(media) }
                        .testTag("island_media_open")
                ) {
                    if (artImageBitmap != null) {
                        Image(
                            bitmap = artImageBitmap,
                            contentDescription = media.trackTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.35f))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.trackTitle,
                            color = TextPrimary,
                            fontSize = 17.5.sp,
                            fontFamily = ManropeFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${media.artist} • ${media.audioDeviceName}",
                            color = TextPrimary.copy(alpha = 0.78f),
                            fontSize = 14.sp,
                            fontFamily = ManropeFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                SpectralWaveform(
                    isPlaying = media.isPlaying,
                    accentColor = Color.White,
                    maxHeight = 20.dp
                )
            }

            Column {
                WavyMediaScrubber(
                    progress = sliderValue,
                    isPlaying = media.isPlaying,
                    onSeekProgress = { frac ->
                        isDragging = true
                        dragFraction = frac
                    },
                    onSeekFinished = { frac ->
                        isDragging = false
                        callbacks.onMediaSeek((frac * media.durationMs).toLong())
                    },
                    modifier = Modifier.testTag("island_media_seekbar")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatShortTimerMs((sliderValue * media.durationMs).toLong()),
                        color = TextPrimary.copy(alpha = 0.78f),
                        fontSize = 13.sp,
                        fontFamily = IslandDigitsFontFamily,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = "-${formatShortTimerMs((media.durationMs - (sliderValue * media.durationMs).toLong()).coerceAtLeast(0L))}",
                        color = TextPrimary.copy(alpha = 0.78f),
                        fontSize = 13.sp,
                        fontFamily = IslandDigitsFontFamily,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(34.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = callbacks::onMediaPrevious,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("island_media_prev")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = strings.prevTrackContentDesc,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(
                        onClick = callbacks::onMediaPlayPause,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .testTag("island_media_play_pause")
                    ) {
                        Icon(
                            imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (media.isPlaying) strings.pauseContentDesc else strings.playContentDesc,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(
                        onClick = callbacks::onMediaNext,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("island_media_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = strings.nextTrackContentDesc,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = media.audioDeviceName,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedNotificationContent(
    notif: IslandActivity.Notification,
    activeReply: NotificationActionItem?,
    queueSize: Int,
    currentIndex: Int,
    isPriority: Boolean,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    val accent = Color(notif.accentColorArgb)
    var replyText by remember(notif.id) { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val icon = notif.appIcon
            val iconBitmap = remember(icon) { icon?.asImageBitmap() }
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = notif.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = notif.appName,
                        tint = accent
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = notif.appName,
                        color = accent,
                        fontSize = 13.sp,
                        fontFamily = ManropeFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isPriority) {
                        PriorityNotificationChip()
                    }
                }
                Text(
                    text = notif.title,
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = callbacks::onCollapse,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.collapseContentDesc,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (queueSize > 1) {
            NotificationStackDotsRow(
                count = queueSize,
                selectedIndex = currentIndex,
                accent = accent,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(
            text = notif.text.ifBlank { strings.newNotificationFallback },
            color = TextPrimary.copy(alpha = 0.88f),
            fontSize = 16.sp,
            lineHeight = 21.sp,
            fontFamily = ManropeFontFamily,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )

        if (activeReply != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(SurfaceCard)
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (replyText.isEmpty()) {
                        Text(
                            text = strings.inlineReplyPlaceholder,
                            color = TextMuted,
                            fontSize = 15.sp,
                            fontFamily = ManropeFontFamily
                        )
                    }
                    BasicTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        singleLine = true,
                        cursorBrush = SolidColor(ElectricBlue),
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontFamily = ManropeFontFamily
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (replyText.isNotBlank()) callbacks.onSubmitInlineReply(replyText)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("island_inline_reply_input")
                    )
                }

                IconButton(
                    onClick = { callbacks.onSubmitInlineReply(replyText) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ElectricBlue)
                        .testTag("island_inline_reply_send")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.sendReplyContentDesc,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = callbacks::onCancelInlineReply,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SurfaceCard)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.cancelReplyContentDesc,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                notif.actions.take(2).forEachIndexed { idx, action ->
                    Button(
                        onClick = { callbacks.onNotificationAction(action) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (action.isReplyAction) accent.copy(alpha = 0.24f) else SurfaceCard,
                            contentColor = if (action.isReplyAction) accent else TextPrimary
                        ),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("island_notif_action_$idx")
                    ) {
                        if (action.isReplyAction) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = action.title,
                            fontFamily = ManropeFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = { callbacks.onOpenNotification(notif) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("island_notif_open")
                ) {
                    Text(
                        text = strings.openButton,
                        fontFamily = ManropeFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = callbacks::onDismissNotification,
                    modifier = Modifier
                        .size(width = 40.dp, height = 38.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(CoralRed)
                        .testTag("island_notif_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.dismissButton,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedDownloadContent(
    dl: IslandActivity.DownloadProgress,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    val accent = Color(dl.accentColorArgb)
    val fraction = if (dl.max > 0) (dl.progress.toFloat() / dl.max.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (fraction * 100).toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = dl.title,
                        tint = accent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dl.appName,
                        color = accent,
                        fontSize = 13.sp,
                        fontFamily = ManropeFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = dl.title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontFamily = ManropeFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier.size(46.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularTimerRing(
                    progress = if (dl.isIndeterminate) 0.65f else fraction,
                    color = accent,
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 3.2.dp
                )
                Text(
                    text = if (dl.isIndeterminate) "..." else "$pct%",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontFamily = IslandDigitsFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (dl.isIndeterminate) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accent,
                trackColor = SurfaceCard
            )
        } else {
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accent,
                trackColor = SurfaceCard
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            Button(
                onClick = { callbacks.onOpenDownload(dl) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("island_download_open")
            ) {
                Text(strings.openButton, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = ManropeFontFamily)
            }
            Button(
                onClick = callbacks::onSwipeDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCard),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(strings.hideButton, color = TextSecondary, fontSize = 14.sp, fontFamily = ManropeFontFamily)
            }
        }
    }
}

@Composable
private fun ExpandedCallContent(
    call: IslandActivity.Call,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable { callbacks.onOpenCall(call) }
                .testTag("island_call_open")
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(EmeraldGreen.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = call.callerName,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                val subtitleText = when (call.status) {
                    CallStatus.INCOMING -> call.callerSubtitle.ifBlank { strings.incomingCall }
                    CallStatus.OUTGOING -> strings.outgoingCall
                    CallStatus.ACTIVE -> formatShortTimerMs(call.durationSec * 1000L)
                }
                val subtitleColor = when (call.status) {
                    CallStatus.INCOMING -> TextSecondary
                    CallStatus.OUTGOING -> EmeraldGreen.copy(alpha = 0.85f)
                    CallStatus.ACTIVE -> EmeraldGreen
                }
                Text(
                    text = subtitleText,
                    color = subtitleColor,
                    fontSize = 14.sp,
                    fontFamily = if (call.status == CallStatus.ACTIVE) IslandDigitsFontFamily else ManropeFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = if (call.status == CallStatus.ACTIVE) TextStyle(fontFeatureSettings = "tnum") else TextStyle.Default
                )
                Text(
                    text = call.callerName,
                    color = TextPrimary,
                    fontSize = 18.5.sp,
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (call.status == CallStatus.ACTIVE) {
                IconButton(
                    onClick = callbacks::onToggleCallMute,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (call.isMicMuted) AmberGlow else Color.White.copy(alpha = 0.16f))
                        .testTag("island_call_mute")
                ) {
                    Icon(
                        imageVector = if (call.isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (call.isMicMuted) strings.unmuteMicContentDesc else strings.muteMicContentDesc,
                        tint = if (call.isMicMuted) Color.Black else Color.White
                    )
                }
            }
            IconButton(
                onClick = callbacks::onEndCall,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CoralRed)
                    .testTag("island_call_decline")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CallEnd,
                    contentDescription = strings.declineCallContentDesc,
                    tint = Color.White
                )
            }
            if (call.status == CallStatus.INCOMING) {
                IconButton(
                    onClick = callbacks::onAcceptCall,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmeraldGreen)
                        .testTag("island_call_accept")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = strings.acceptCallContentDesc,
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedTimerContent(
    timer: IslandActivity.Timer,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = callbacks::onToggleTimerPause,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(AmberGlow.copy(alpha = 0.28f))
                    .testTag("island_timer_pause")
            ) {
                Icon(
                    imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (timer.isPaused) strings.resumeContentDesc else strings.pauseContentDesc,
                    tint = AmberGlow
                )
            }
            IconButton(
                onClick = callbacks::onCancelTimer,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .testTag("island_timer_cancel")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.cancelTimerContentDesc,
                    tint = Color.White
                )
            }
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = timer.label,
                color = AmberGlow,
                fontSize = 15.sp,
                fontFamily = ManropeFontFamily,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 5.dp)
            )
            Text(
                text = formatShortTimerMs(timer.remainingMs),
                color = AmberGlow,
                fontSize = 35.sp,
                fontFamily = IslandDigitsFontFamily,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun ExpandedTorchContent(
    torch: IslandActivity.Torch,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    val maxLevel = if (torch.isSimulated) torch.maxStrengthLevel.coerceAtLeast(5) else torch.maxStrengthLevel
    val supportsVariableStrength = maxLevel > 1
    val clampedLevel = torch.strengthLevel.coerceIn(1, maxLevel.coerceAtLeast(1))
    val targetFraction = (clampedLevel.toFloat() / maxLevel.coerceAtLeast(1).toFloat()).coerceIn(0.15f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "torch_fill"
    )
    val pct = (targetFraction * 100).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AmberGlow.copy(alpha = (0.16f + 0.20f * targetFraction))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FlashlightOn,
                        contentDescription = strings.torchOnContentDesc,
                        tint = AmberGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = strings.torchTitle,
                    color = TextPrimary,
                    fontSize = 17.5.sp,
                    fontFamily = IslandRoundedFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(AmberGlow.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (supportsVariableStrength) "$pct%" else strings.indicatorOn,
                        color = AmberGlow,
                        fontSize = 13.sp,
                        fontFamily = IslandDigitsFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            Button(
                onClick = callbacks::onTurnOffTorch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberGlow,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(17.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("island_torch_off_button")
            ) {
                Text(
                    text = strings.indicatorOff,
                    fontFamily = IslandRoundedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        if (supportsVariableStrength) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                    .pointerInput(maxLevel) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            val level = (1 + (frac * (maxLevel - 1)).roundToInt()).coerceIn(1, maxLevel)
                            callbacks.onSetTorchStrength(level)
                        }
                    }
                    .pointerInput(maxLevel) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            val level = (1 + (frac * (maxLevel - 1)).roundToInt()).coerceIn(1, maxLevel)
                            callbacks.onSetTorchStrength(level)
                        }
                    }
                    .testTag("island_torch_strength_slider"),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFill)
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    AmberGlow.copy(alpha = 0.85f),
                                    AmberGlow
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (step in 1..maxLevel) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (step <= clampedLevel) {
                                        Color.Black.copy(alpha = 0.35f)
                                    } else {
                                        Color.White.copy(alpha = 0.32f)
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PriorityNotificationChip() {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AmberGlow.copy(alpha = 0.22f))
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text(
            text = strings.priorityChipLabel,
            color = AmberGlow,
            fontSize = 10.sp,
            fontFamily = IslandRoundedFontFamily,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun NotificationStackDotsRow(
    count: Int,
    selectedIndex: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.testTag("island_notif_stack_dots"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val capped = count.coerceAtMost(8)
            for (i in 0 until capped) {
                val active = i == (selectedIndex % capped)
                Box(
                    modifier = Modifier
                        .width(if (active) 14.dp else 5.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(if (active) accent else Color.White.copy(alpha = 0.28f))
                )
            }
            Text(
                text = "${selectedIndex + 1}/$count",
                color = TextMuted,
                fontSize = 10.5.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun ExpandedStopwatchContent(
    stopwatch: IslandActivity.Stopwatch,
    callbacks: IslandInteractionCallbacks
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedStopwatchClockIcon(
                    isRunning = stopwatch.isRunning,
                    eventKey = stopwatch.id,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = stopwatch.label,
                        color = AmberGlow,
                        fontSize = 12.5.sp,
                        fontFamily = ManropeFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatStopwatchMs(stopwatch.elapsedMs),
                        color = TextPrimary,
                        fontSize = 28.sp,
                        fontFamily = IslandDigitsFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = callbacks::onToggleStopwatchPause,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(AmberGlow.copy(alpha = 0.24f))
                        .testTag("island_stopwatch_pause")
                ) {
                    Icon(
                        imageVector = if (stopwatch.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (stopwatch.isRunning) strings.pauseContentDesc else strings.resumeContentDesc,
                        tint = AmberGlow
                    )
                }
                IconButton(
                    onClick = callbacks::onLapStopwatch,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .testTag("island_stopwatch_lap")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = strings.stopwatchLapContentDesc,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = callbacks::onResetStopwatch,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(CoralRed.copy(alpha = 0.22f))
                        .testTag("island_stopwatch_reset")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.stopwatchResetContentDesc,
                        tint = CoralRed,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        if (stopwatch.laps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stopwatch.laps.forEachIndexed { idx, lapMs ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceCard)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = strings.stopwatchLapLabel(stopwatch.laps.size - idx, formatStopwatchMs(lapMs)),
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedCastContent(
    cast: IslandActivity.Cast,
    callbacks: IslandInteractionCallbacks
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(VioletAccent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedCastWavesIcon(
                    active = true,
                    eventKey = cast.id,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cast.appName,
                    color = VioletAccent,
                    fontSize = 13.sp,
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = cast.deviceName,
                    color = TextPrimary,
                    fontSize = 17.5.sp,
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Button(
            onClick = callbacks::onDisconnectCast,
            colors = ButtonDefaults.buttonColors(
                containerColor = CoralRed.copy(alpha = 0.22f),
                contentColor = CoralRed
            ),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            modifier = Modifier
                .height(38.dp)
                .testTag("island_cast_disconnect")
        ) {
            Text(
                text = LocalAppStrings.current.castDisconnectButton,
                fontFamily = ManropeFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
        }
    }
}

private fun createFastBlurredBackdrop(source: Bitmap): Bitmap {
    val w = 36
    val h = 36
    val scaled = Bitmap.createScaledBitmap(source, w, h, true)
    val working = if (scaled.config == Bitmap.Config.ARGB_8888) {
        scaled.copy(Bitmap.Config.ARGB_8888, true)
    } else {
        Bitmap.createScaledBitmap(source, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
    }
    if (scaled !== working && scaled !== source) {
        scaled.recycle()
    }
    val pixels = IntArray(w * h)
    val temp = IntArray(w * h)
    working.getPixels(pixels, 0, w, 0, 0, w, h)
    val radius = 3
    val window = radius * 2 + 1
    repeat(2) {
        // Horizontal pass
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                for (dx in -radius..radius) {
                    val sx = (x + dx).coerceIn(0, w - 1)
                    val px = pixels[rowOffset + sx]
                    a += (px ushr 24) and 0xFF
                    r += (px ushr 16) and 0xFF
                    g += (px ushr 8) and 0xFF
                    b += px and 0xFF
                }
                temp[rowOffset + x] = ((a / window) shl 24) or
                    ((r / window) shl 16) or
                    ((g / window) shl 8) or
                    (b / window)
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            for (y in 0 until h) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                for (dy in -radius..radius) {
                    val sy = (y + dy).coerceIn(0, h - 1)
                    val px = temp[sy * w + x]
                    a += (px ushr 24) and 0xFF
                    r += (px ushr 16) and 0xFF
                    g += (px ushr 8) and 0xFF
                    b += px and 0xFF
                }
                pixels[y * w + x] = ((a / window) shl 24) or
                    ((r / window) shl 16) or
                    ((g / window) shl 8) or
                    (b / window)
            }
        }
    }
    working.setPixels(pixels, 0, w, 0, 0, w, h)
    return working
}
