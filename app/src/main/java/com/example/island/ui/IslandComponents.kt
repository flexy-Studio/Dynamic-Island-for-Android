package com.example.island.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.IslandDigitsFontFamily
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private val StaticZeroState = object : State<Float> {
    override val value: Float get() = 0f
}

@Composable
fun SpectralWaveform(
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 6,
    maxHeight: Dp = 18.dp
) {
    val phase1State: State<Float>
    val phase2State: State<Float>
    val phase3State: State<Float>

    if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "waveform")
        phase1State = infiniteTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(420, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar1"
        )
        phase2State = infiniteTransition.animateFloat(
            initialValue = 0.9f,
            targetValue = 0.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(540, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar2"
        )
        phase3State = infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(360, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar3"
        )
    } else {
        phase1State = StaticZeroState
        phase2State = StaticZeroState
        phase3State = StaticZeroState
    }

    val totalWidth = 2.5.dp * barCount + 2.dp * (barCount - 1).coerceAtLeast(0)
    // Single-pass Canvas draws all bars in DrawScope without per-frame child Box layout/recomposition
    Canvas(
        modifier = modifier
            .width(totalWidth)
            .height(maxHeight)
    ) {
        val barWidthPx = 2.5.dp.toPx()
        val gapPx = 2.dp.toPx()
        val radiusPx = 2.dp.toPx()
        val corner = CornerRadius(radiusPx, radiusPx)
        val p1 = phase1State.value
        val p2 = phase2State.value
        val p3 = phase3State.value

        for (i in 0 until barCount) {
            val rawFraction = if (isPlaying) {
                when (i % 6) {
                    0 -> p1 * 0.65f + 0.15f
                    1 -> p2
                    2 -> p3
                    3 -> (p1 + p2) * 0.5f
                    4 -> p2 * 0.85f + 0.1f
                    else -> p3 * 0.6f + 0.2f
                }
            } else {
                0.24f
            }
            val barH = size.height * rawFraction.coerceIn(0.2f, 1f)
            val left = i * (barWidthPx + gapPx)
            val top = (size.height - barH) * 0.5f
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(left, top),
                size = Size(barWidthPx, barH),
                cornerRadius = corner
            )
        }
    }
}

/**
 * Samsung One UI / Android 14+ style flowing squiggly media scrubber.
 * Animates continuous sine waves along the played segment while playing,
 * flattening smoothly when paused, and supports direct tap & drag seeking.
 */
@Composable
fun WavyMediaScrubber(
    progress: Float,
    isPlaying: Boolean,
    onSeekProgress: (Float) -> Unit,
    onSeekFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.26f)
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val amplitudeFactorState = animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "wave_amp"
    )
    val animateWave = isPlaying || amplitudeFactorState.value > 0.005f
    val lastPhase = remember { mutableFloatStateOf(0f) }
    val wavePhaseState: State<Float> = if (animateWave) {
        val transition = rememberInfiniteTransition(label = "wavy_scrubber")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1150, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
    } else {
        lastPhase
    }
    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekProgress(frac)
                    onSeekFinished(frac)
                }
            }
            .pointerInput(Unit) {
                var latestFrac = clampedProgress
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        latestFrac = (startOffset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeekProgress(latestFrac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        latestFrac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeekProgress(latestFrac)
                    },
                    onDragEnd = {
                        onSeekFinished(latestFrac)
                    },
                    onDragCancel = {
                        onSeekFinished(latestFrac)
                    }
                )
            }
    ) {
        val centerY = size.height / 2f
        val thumbRadius = 5.5.dp.toPx()
        val usableStart = thumbRadius
        val usableEnd = (size.width - thumbRadius).coerceAtLeast(usableStart + 1f)
        val thumbX = usableStart + (usableEnd - usableStart) * clampedProgress

        // Inactive straight track on the right of the thumb
        if (thumbX < usableEnd) {
            drawLine(
                color = inactiveColor,
                start = Offset(thumbX, centerY),
                end = Offset(usableEnd, centerY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Active Samsung-style flowing sine wave on the left of the thumb
        val amplitudePx = 3.2.dp.toPx() * amplitudeFactorState.value
        val wavelengthPx = 20.dp.toPx()
        val wavePhase = wavePhaseState.value
        if (animateWave) {
            lastPhase.floatValue = wavePhase
        }
        wavePath.rewind()
        val stepPx = 2.5.dp.toPx()
        val twoPiOverWavelength = ((2.0 * PI) / wavelengthPx).toFloat()
        val invEndTaper = 1f / 10.dp.toPx()
        val invStartTaper = 1f / 6.dp.toPx()
        var x = usableStart
        var first = true
        while (x <= thumbX) {
            // Taper wave gently right near start and thumb for clean contact
            val edgeTaper = (((thumbX - x) * invEndTaper).coerceIn(0f, 1f) *
                ((x - usableStart) * invStartTaper).coerceIn(0f, 1f))
            val angle = (x - usableStart) * twoPiOverWavelength - wavePhase
            val y = centerY + sin(angle) * amplitudePx * edgeTaper
            if (first) {
                wavePath.moveTo(x, y)
                first = false
            } else {
                wavePath.lineTo(x, y)
            }
            x += stepPx
        }
        if (first) {
            wavePath.moveTo(usableStart, centerY)
        }
        wavePath.lineTo(thumbX, centerY)

        drawPath(
            path = wavePath,
            color = activeColor,
            style = Stroke(
                width = 3.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Thumb indicator
        drawCircle(
            color = activeColor.copy(alpha = 0.25f),
            radius = thumbRadius * 1.55f,
            center = Offset(thumbX, centerY)
        )
        drawCircle(
            color = activeColor,
            radius = thumbRadius,
            center = Offset(thumbX, centerY)
        )
    }
}

@Composable
fun CircularTimerRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.5.dp
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = color.copy(alpha = 0.22f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            style = stroke
        )
    }
}

@Composable
fun AnimatedUnlockPadlock(
    eventKey: Long,
    modifier: Modifier = Modifier
) {
    val openProgress = remember(eventKey) { Animatable(0f) }
    val scaleAnim = remember(eventKey) { Animatable(0.86f) }
    val glowAnim = remember(eventKey) { Animatable(0f) }
    val shacklePath = remember { Path() }
    val keyholePath = remember { Path() }

    LaunchedEffect(eventKey) {
        openProgress.snapTo(0f)
        scaleAnim.snapTo(0.86f)
        glowAnim.snapTo(0f)
        coroutineScope {
            launch {
                scaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                delay(110L)
                launch {
                    openProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.56f,
                            stiffness = 340f
                        )
                    )
                }
                launch {
                    delay(40L)
                    glowAnim.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing))
                    glowAnim.animateTo(0.45f, animationSpec = tween(420, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(50L)
                    scaleAnim.animateTo(1.10f, animationSpec = tween(140, easing = FastOutSlowInEasing))
                    scaleAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .size(24.dp)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
    ) {
        val p = openProgress.value
        val w = size.width
        val h = size.height
        val colorMix = ((p - 0.15f) / 0.7f).coerceIn(0f, 1f)
        val lockTint = lerp(Color.White, EmeraldGreen, colorMix)

        // Soft emerald radial halo behind lock on unlock
        val haloAlpha = glowAnim.value * 0.34f
        if (haloAlpha > 0.01f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldGreen.copy(alpha = haloAlpha),
                        EmeraldGreen.copy(alpha = 0f)
                    ),
                    center = Offset(w * 0.5f, h * 0.52f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.5f, h * 0.52f)
            )
        }

        val strokePx = w * 0.115f
        val bodyWidth = w * 0.54f
        val bodyHeight = h * 0.39f
        val bodyLeft = (w - bodyWidth) / 2f
        val recoilY = p * h * 0.02f
        val bodyTop = h * 0.48f + recoilY

        // Compact, shorter shackle anchored neatly on right hinge post
        val shackleRadius = w * 0.165f
        val closedShackleTop = bodyTop - shackleRadius - h * 0.055f
        val shackleTop = closedShackleTop - (p * h * 0.042f)
        val hingeX = w / 2f + shackleRadius
        val hingeY = bodyTop
        val pivotDeg = 24f * p

        rotate(degrees = pivotDeg, pivot = Offset(hingeX, hingeY)) {
            shacklePath.rewind()
            shacklePath.moveTo(w / 2f - shackleRadius, bodyTop)
            shacklePath.lineTo(w / 2f - shackleRadius, shackleTop + shackleRadius)
            shacklePath.arcTo(
                rect = Rect(
                    left = w / 2f - shackleRadius,
                    top = shackleTop,
                    right = w / 2f + shackleRadius,
                    bottom = shackleTop + shackleRadius * 2f
                ),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            shacklePath.lineTo(w / 2f + shackleRadius, bodyTop + strokePx * 0.35f)
            drawPath(
                path = shacklePath,
                color = lockTint,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Solid rounded lock body
        drawRoundRect(
            color = lockTint,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )

        // Precision keyhole cutout
        val khCenterX = w * 0.5f
        val khCenterY = bodyTop + bodyHeight * 0.42f
        val khRadius = w * 0.055f
        drawCircle(
            color = Color.Black.copy(alpha = 0.88f),
            radius = khRadius,
            center = Offset(khCenterX, khCenterY)
        )
        keyholePath.rewind()
        keyholePath.moveTo(khCenterX - khRadius * 0.48f, khCenterY + khRadius * 0.4f)
        keyholePath.lineTo(khCenterX + khRadius * 0.48f, khCenterY + khRadius * 0.4f)
        keyholePath.lineTo(khCenterX + khRadius * 0.34f, bodyTop + bodyHeight * 0.76f)
        keyholePath.lineTo(khCenterX - khRadius * 0.34f, bodyTop + bodyHeight * 0.76f)
        keyholePath.close()
        drawPath(
            path = keyholePath,
            color = Color.Black.copy(alpha = 0.88f)
        )
    }
}

@Composable
fun IosRecordingStopButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Stop recording"
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .border(2.2.dp, Color.White, CircleShape)
            .clickable(onClick = onClick)
            .testTag("island_recording_stop"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CoralRed)
        )
    }
}

@Composable
fun BatteryCapsuleGraphic(
    percent: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = percent.coerceIn(0, 100)
    val fraction = (clamped / 100f).coerceIn(0.08f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "battery_fill"
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(21.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.CenterStart
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(maxWidth * animatedFraction)
                        .height(maxHeight)
                        .background(accentColor.copy(alpha = 0.92f))
                )
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$clamped%",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    lineHeight = 13.sp,
                    letterSpacing = (-0.3).sp,
                    fontFamily = IslandDigitsFontFamily,
                    fontWeight = FontWeight.Black,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(7.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(Color.White.copy(alpha = 0.36f))
        )
    }
}

@Composable
fun PrivacyDotIndicator(
    isMicActive: Boolean,
    isCameraActive: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isMicActive && !isCameraActive) return

    val transition = rememberInfiniteTransition(label = "privacy_pulse")
    val alphaState = transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isCameraActive) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer { alpha = alphaState.value }
                    .clip(CircleShape)
                    .background(EmeraldGreen)
            )
        }
        if (isMicActive) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer { alpha = alphaState.value }
                    .clip(CircleShape)
                    .background(AmberGlow)
            )
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format("%02d:%02d", minutes, seconds)
}

fun formatShortTimerMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
