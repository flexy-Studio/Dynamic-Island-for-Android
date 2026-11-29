package com.example.island.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.island.localization.LocalAppStrings
import com.example.island.model.IndicatorType
import com.example.island.model.ManeuverDirection
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepSkyBlue
import com.example.ui.theme.DndIndigo
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private const val STRETCH_LEAD_IN_MS = 90L
private val CrispBrakeEasing = CubicBezierEasing(0.14f, 0.95f, 0.25f, 1.0f)
private val StaticZeroFloatState = object : State<Float> {
    override val value: Float get() = 0f
}

@Composable
fun AnimatedAirplaneFlyInIcon(
    enabled: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = CrispBrakeEasing)
        )
    }

    val strings = LocalAppStrings.current
    val tint = if (enabled) AmberGlow else TextSecondary

    Box(
        modifier = modifier
            .width(34.dp)
            .height(26.dp)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AirplanemodeActive,
            contentDescription = "${strings.indicatorAirplane} ${if (enabled) strings.indicatorOn else strings.indicatorOff}",
            tint = tint,
            modifier = Modifier
                .size(21.dp)
                .graphicsLayer {
                    val p = progress.value
                    // Flies cleanly from left boundary across the clipped box and brakes with slight recoil
                    val overshoot = if (p < 0.82f) {
                        (p / 0.82f) * 1.08f
                    } else {
                        1.08f - ((p - 0.82f) / 0.18f) * 0.08f
                    }
                    val bankTilt = if (p < 0.85f) (1f - p / 0.85f) * -14f else 0f
                    val startOffset = -size.width * 1.55f
                    translationX = startOffset * (1f - overshoot)
                    rotationZ = 90f + bankTilt
                    alpha = if (p <= 0.02f) 0f else 1f
                }
        )
    }
}

@Composable
fun AnimatedWifiWaveIcon(
    connected: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
    }

    val activeColor = if (connected) ElectricBlue else TextSecondary
    Canvas(modifier = modifier.size(24.dp)) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.82f
        val strokePx = w * 0.11f
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

        // Bottom dot lights up first
        val dotAlpha = (p / 0.22f).coerceIn(0f, 1f)
        val dotScale = 0.45f + 0.55f * dotAlpha
        drawCircle(
            color = if (connected) activeColor.copy(alpha = dotAlpha) else Color.White.copy(alpha = 0.45f),
            radius = w * 0.085f * dotScale,
            center = Offset(cx, cy)
        )

        // Wave passes upward across 3 arcs from bottom dot (zero list allocation)
        for (i in 0..2) {
            val arcStart = when (i) {
                0 -> 0.14f
                1 -> 0.36f
                else -> 0.58f
            }
            val r = when (i) {
                0 -> w * 0.24f
                1 -> w * 0.42f
                else -> w * 0.60f
            }
            val segP = ((p - arcStart) / 0.34f).coerceIn(0f, 1f)
            val baseAlpha = if (connected) (0.20f + 0.80f * segP) else 0.35f
            val glowBoost = if (connected && segP > 0.05f && segP < 0.95f) 1.25f else 1f
            drawArc(
                color = activeColor.copy(alpha = (baseAlpha * glowBoost).coerceIn(0f, 1f)),
                startAngle = -132f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = stroke
            )
        }

        if (!connected) {
            val slashP = ((p - 0.18f) / 0.72f).coerceIn(0f, 1f)
            if (slashP > 0.01f) {
                drawLine(
                    color = CoralRed,
                    start = Offset(w * 0.20f, h * 0.20f),
                    end = Offset(w * (0.20f + 0.62f * slashP), h * (0.20f + 0.62f * slashP)),
                    strokeWidth = strokePx * 1.05f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun AnimatedBluetoothContourIcon(
    enabled: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val drawProgress = remember(eventKey) { Animatable(0f) }
    val fullPath = remember { Path() }
    val partialPath = remember { Path() }
    val measure = remember { PathMeasure() }

    LaunchedEffect(eventKey) {
        drawProgress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 430, easing = FastOutSlowInEasing)
        )
    }

    val tint = if (enabled) ElectricBlue else TextSecondary

    Canvas(modifier = modifier.size(22.dp)) {
        val p = drawProgress.value
        val w = size.width
        val h = size.height
        val cx = w * 0.48f
        val topY = h * 0.14f
        val botY = h * 0.86f
        val rightX = w * 0.76f
        val leftX = w * 0.24f

        // Contour traced continuously from bottom -> top -> diagonals -> lock
        fullPath.rewind()
        fullPath.moveTo(cx, botY)
        fullPath.lineTo(cx, topY)
        fullPath.lineTo(rightX, h * 0.32f)
        fullPath.lineTo(leftX, h * 0.68f)
        fullPath.moveTo(leftX, h * 0.32f)
        fullPath.lineTo(rightX, h * 0.68f)
        fullPath.lineTo(cx, botY)

        measure.setPath(fullPath, false)
        val totalLen = measure.length
        partialPath.rewind()
        measure.getSegment(0f, totalLen * p.coerceIn(0f, 1f), partialPath, true)

        drawPath(
            path = partialPath,
            color = tint,
            style = Stroke(
                width = w * 0.115f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun AnimatedStopwatchClockIcon(
    isRunning: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val introProgress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        introProgress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        introProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = CrispBrakeEasing)
        )
    }

    val liveSweepState: State<Float> = if (isRunning) {
        rememberInfiniteTransition(label = "sw_live").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sw_tick"
        )
    } else {
        StaticZeroFloatState
    }

    Canvas(modifier = modifier.size(22.dp)) {
        val p = introProgress.value
        // Sweeps quickly 335 degrees then settles with brake wobble at 25 deg
        val introAngle = if (p < 0.84f) {
            -90f + (p / 0.84f) * 415f
        } else {
            325f - ((p - 0.84f) / 0.16f) * 35f
        }
        val plungerPress = sin(p * PI.toFloat()).coerceAtLeast(0f) * 0.08f
        val handDeg = if (p < 0.99f || !isRunning) introAngle else (290f + liveSweepState.value)

        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round)
        val center = Offset(w * 0.5f, h * 0.56f)
        val radius = w * 0.36f

        // Top button plunger
        val topY = h * (0.10f + plungerPress)
        drawLine(
            color = AmberGlow,
            start = Offset(w * 0.39f, topY),
            end = Offset(w * 0.61f, topY),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = AmberGlow,
            start = Offset(w * 0.5f, topY),
            end = Offset(w * 0.5f, center.y - radius),
            strokeWidth = w * 0.09f
        )

        // Side trigger lug
        drawLine(
            color = AmberGlow.copy(alpha = 0.85f),
            start = Offset(w * 0.78f, h * 0.27f),
            end = Offset(w * 0.86f, h * 0.35f),
            strokeWidth = w * 0.095f,
            cap = StrokeCap.Round
        )

        // Dial ring
        drawCircle(
            color = AmberGlow,
            radius = radius,
            center = center,
            style = stroke
        )

        // Rotating & locking clock hand
        val rad = (handDeg * PI / 180.0).toFloat()
        drawLine(
            color = Color.White,
            start = center,
            end = Offset(
                center.x + cos(rad) * radius * 0.68f,
                center.y + sin(rad) * radius * 0.68f
            ),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round
        )
        drawCircle(color = AmberGlow, radius = w * 0.065f, center = center)
    }
}

@Composable
fun AnimatedVpnShieldIcon(
    active: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    val shieldPath = remember { Path() }
    val partialPath = remember { Path() }
    val measure = remember { PathMeasure() }

    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 410, easing = FastOutSlowInEasing)
        )
    }

    val tint = if (active) EmeraldGreen else TextSecondary

    Canvas(modifier = modifier.size(22.dp)) {
        val p = progress.value
        val w = size.width
        val h = size.height
        shieldPath.rewind()
        shieldPath.moveTo(w * 0.50f, h * 0.10f)
        shieldPath.lineTo(w * 0.84f, h * 0.24f)
        shieldPath.lineTo(w * 0.84f, h * 0.50f)
        shieldPath.quadraticTo(w * 0.82f, h * 0.78f, w * 0.50f, h * 0.91f)
        shieldPath.quadraticTo(w * 0.18f, h * 0.78f, w * 0.16f, h * 0.50f)
        shieldPath.lineTo(w * 0.16f, h * 0.24f)
        shieldPath.close()

        measure.setPath(shieldPath, false)
        partialPath.rewind()
        val traceFrac = (p / 0.68f).coerceIn(0f, 1f)
        measure.getSegment(0f, measure.length * traceFrac, partialPath, true)

        drawPath(
            path = partialPath,
            color = tint,
            style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Inner lock snaps shut in second beat
        val lockP = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
        if (lockP > 0.01f) {
            val bodyW = w * 0.30f * lockP
            val bodyH = h * 0.22f * lockP
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.50f - bodyW / 2f, h * 0.49f),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            val shackleOffsetY = if (active) (1f - lockP) * h * 0.09f else h * 0.07f
            drawArc(
                color = tint,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.39f, h * 0.34f - shackleOffsetY),
                size = Size(w * 0.22f, h * 0.22f),
                style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun AnimatedBatterySaverLeafIcon(
    enabled: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    val batteryPath = remember { Path() }
    val segPath = remember { Path() }
    val measure = remember { PathMeasure() }

    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 380, easing = CrispBrakeEasing)
        )
    }

    val tint = if (enabled) EmeraldGreen else TextSecondary

    Canvas(modifier = modifier.size(23.dp)) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val outlineP = (p / 0.55f).coerceIn(0f, 1f)
        batteryPath.rewind()
        batteryPath.addRoundRect(
            RoundRect(
                left = w * 0.10f,
                top = h * 0.24f,
                right = w * 0.82f,
                bottom = h * 0.76f,
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
            )
        )
        measure.setPath(batteryPath, false)
        segPath.rewind()
        measure.getSegment(0f, measure.length * outlineP, segPath, true)
        drawPath(
            path = segPath,
            color = tint,
            style = Stroke(width = w * 0.095f, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = tint.copy(alpha = outlineP),
            topLeft = Offset(w * 0.86f, h * 0.40f),
            size = Size(w * 0.08f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )

        val leafP = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
        if (leafP > 0.02f) {
            val plusArm = w * 0.13f * leafP
            val cx = w * 0.46f
            val cy = h * 0.50f
            val leafTint = if (enabled) Color.White else TextSecondary
            drawLine(
                color = leafTint,
                start = Offset(cx - plusArm, cy),
                end = Offset(cx + plusArm, cy),
                strokeWidth = w * 0.095f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = leafTint,
                start = Offset(cx, cy - plusArm),
                end = Offset(cx, cy + plusArm),
                strokeWidth = w * 0.095f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun AnimatedCastWavesIcon(
    active: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    val framePath = remember { Path() }
    val segPath = remember { Path() }
    val measure = remember { PathMeasure() }

    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
    }

    val tint = if (active) VioletAccent else TextSecondary

    Canvas(modifier = modifier.size(22.dp)) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val frameP = (p / 0.42f).coerceIn(0f, 1f)

        // Screen bezel draws first
        framePath.rewind()
        framePath.moveTo(w * 0.12f, h * 0.42f)
        framePath.lineTo(w * 0.12f, h * 0.22f)
        framePath.lineTo(w * 0.88f, h * 0.22f)
        framePath.lineTo(w * 0.88f, h * 0.78f)
        framePath.lineTo(w * 0.56f, h * 0.78f)
        measure.setPath(framePath, false)
        segPath.rewind()
        measure.getSegment(0f, measure.length * frameP, segPath, true)
        drawPath(segPath, color = tint, style = stroke)

        // Cast dot + 2 arcs ripple out from bottom-left corner
        val dotP = ((p - 0.25f) / 0.25f).coerceIn(0f, 1f)
        drawCircle(
            color = tint.copy(alpha = dotP),
            radius = w * 0.075f * (0.4f + 0.6f * dotP),
            center = Offset(w * 0.16f, h * 0.74f)
        )
        val arc1P = ((p - 0.38f) / 0.34f).coerceIn(0f, 1f)
        if (arc1P > 0.02f) {
            val r1 = w * 0.23f
            drawArc(
                color = tint.copy(alpha = arc1P),
                startAngle = -90f,
                sweepAngle = 90f * arc1P,
                useCenter = false,
                topLeft = Offset(w * 0.16f - r1, h * 0.74f - r1),
                size = Size(r1 * 2f, r1 * 2f),
                style = stroke
            )
        }
        val arc2P = ((p - 0.55f) / 0.40f).coerceIn(0f, 1f)
        if (arc2P > 0.02f) {
            val r2 = w * 0.39f
            drawArc(
                color = tint.copy(alpha = arc2P),
                startAngle = -90f,
                sweepAngle = 90f * arc2P,
                useCenter = false,
                topLeft = Offset(w * 0.16f - r2, h * 0.74f - r2),
                size = Size(r2 * 2f, r2 * 2f),
                style = stroke
            )
        }
    }
}

@Composable
fun AnimatedQuickShareArrowsIcon(
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    val topArrow = remember { Path() }
    val botArrow = remember { Path() }

    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 390, easing = CrispBrakeEasing)
        )
    }

    Canvas(modifier = modifier.size(23.dp)) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val slideP = (p / 0.68f).coerceIn(0f, 1f)

        val ringP = ((p - 0.52f) / 0.48f).coerceIn(0f, 1f)
        if (ringP > 0.01f) {
            drawCircle(
                color = ElectricBlue.copy(alpha = (1f - ringP * 0.65f)),
                radius = w * (0.28f + 0.18f * ringP),
                style = Stroke(width = w * 0.075f)
            )
        }

        val topShift = -w * 0.24f * (1f - slideP)
        topArrow.rewind()
        topArrow.moveTo(w * 0.24f + topShift, h * 0.38f)
        topArrow.lineTo(w * 0.72f + topShift, h * 0.38f)
        topArrow.lineTo(w * 0.56f + topShift, h * 0.22f)
        drawPath(topArrow, color = ElectricBlue, style = stroke)

        val botShift = w * 0.24f * (1f - slideP)
        botArrow.rewind()
        botArrow.moveTo(w * 0.76f + botShift, h * 0.62f)
        botArrow.lineTo(w * 0.28f + botShift, h * 0.62f)
        botArrow.lineTo(w * 0.44f + botShift, h * 0.78f)
        drawPath(botArrow, color = Color.White, style = stroke)
    }
}

@Composable
fun AnimatedTorchBeamIcon(
    isOn: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    val beamPath = remember { Path() }

    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
        )
    }

    val tint = if (isOn) AmberGlow else TextSecondary

    Canvas(modifier = modifier.size(22.dp)) {
        val p = progress.value
        val w = size.width
        val h = size.height

        if (isOn) {
            val beamTopY = h * (0.40f - 0.30f * p)
            val spread = w * (0.14f + 0.24f * p)
            beamPath.rewind()
            beamPath.moveTo(w * 0.36f, h * 0.40f)
            beamPath.lineTo(w * 0.50f - spread, beamTopY)
            beamPath.lineTo(w * 0.50f + spread, beamTopY)
            beamPath.lineTo(w * 0.64f, h * 0.40f)
            beamPath.close()
            drawPath(
                path = beamPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AmberGlow.copy(alpha = 0.08f),
                        AmberGlow.copy(alpha = 0.65f * p)
                    )
                )
            )
        }

        // Torch head + handle
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.33f, h * 0.40f),
            size = Size(w * 0.34f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.40f, h * 0.52f),
            size = Size(w * 0.20f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
    }
}

@Composable
fun AnimatedDndMoonStarsIcon(
    isOn: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 400, easing = CrispBrakeEasing)
        )
    }

    val tint = if (isOn) DndIndigo else TextSecondary

    Canvas(modifier = modifier.size(22.dp)) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.46f, h * 0.52f)
        val tilt = -28f * (1f - p)
        rotate(degrees = tilt, pivot = center) {
            drawArc(
                color = tint,
                startAngle = 35f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.22f),
                size = Size(w * 0.58f, h * 0.58f),
                style = Stroke(width = w * 0.135f, cap = StrokeCap.Round)
            )
        }

        if (isOn) {
            val s1 = ((p - 0.38f) / 0.34f).coerceIn(0f, 1f)
            val s2 = ((p - 0.58f) / 0.36f).coerceIn(0f, 1f)
            drawCircle(
                color = tint.copy(alpha = s1),
                radius = w * 0.065f * s1,
                center = Offset(w * 0.78f, h * 0.28f)
            )
            drawCircle(
                color = Color.White.copy(alpha = s2 * 0.9f),
                radius = w * 0.048f * s2,
                center = Offset(w * 0.65f, h * 0.18f)
            )
        }
    }
}

@Composable
fun AnimatedHotspotWavesIcon(
    isOn: Boolean,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
    }

    val tint = if (isOn) DeepSkyBlue else TextSecondary

    Canvas(modifier = modifier.size(24.dp)) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.50f
        val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round)

        val centerP = (p / 0.28f).coerceIn(0f, 1f)
        drawCircle(color = tint.copy(alpha = centerP), radius = w * 0.095f * centerP, center = Offset(cx, cy))

        val innerP = ((p - 0.22f) / 0.38f).coerceIn(0f, 1f)
        val outerP = ((p - 0.45f) / 0.48f).coerceIn(0f, 1f)

        val r1 = w * 0.23f
        if (innerP > 0.02f) {
            val c1 = tint.copy(alpha = innerP)
            val topLeft1 = Offset(cx - r1, cy - r1)
            val size1 = Size(r1 * 2f, r1 * 2f)
            drawArc(c1, -52f, 104f, useCenter = false, topLeft = topLeft1, size = size1, style = stroke)
            drawArc(c1, 128f, 104f, useCenter = false, topLeft = topLeft1, size = size1, style = stroke)
        }

        val r2 = w * 0.39f
        if (outerP > 0.02f) {
            val c2 = tint.copy(alpha = outerP)
            val topLeft2 = Offset(cx - r2, cy - r2)
            val size2 = Size(r2 * 2f, r2 * 2f)
            drawArc(c2, -52f, 104f, useCenter = false, topLeft = topLeft2, size = size2, style = stroke)
            drawArc(c2, 128f, 104f, useCenter = false, topLeft = topLeft2, size = size2, style = stroke)
        }
    }
}

@Composable
fun AnimatedChargingBoltIcon(
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    val boltPath = remember { Path() }

    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f)
        )
    }

    Canvas(modifier = modifier.size(21.dp).clipToBounds()) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val dropY = -h * 0.48f * (1f - p)
        boltPath.rewind()
        boltPath.moveTo(w * 0.56f, h * 0.08f + dropY)
        boltPath.lineTo(w * 0.24f, h * 0.54f + dropY)
        boltPath.lineTo(w * 0.48f, h * 0.54f + dropY)
        boltPath.lineTo(w * 0.42f, h * 0.92f + dropY)
        boltPath.lineTo(w * 0.76f, h * 0.46f + dropY)
        boltPath.lineTo(w * 0.52f, h * 0.46f + dropY)
        boltPath.close()
        drawPath(boltPath, color = EmeraldGreen.copy(alpha = p.coerceIn(0f, 1f)))
    }
}

@Composable
fun AnimatedLowBatteryWarningIcon(
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = LinearEasing)
        )
    }

    Canvas(
        modifier = modifier
            .size(20.dp)
            .graphicsLayer {
                val p = progress.value
                rotationZ = sin(p * PI.toFloat() * 4f) * exp(-p * 3f) * 8f
            }
    ) {
        val p = progress.value
        val w = size.width
        val h = size.height
        drawCircle(
            color = CoralRed.copy(alpha = 0.22f),
            radius = w * 0.46f
        )
        val drop = ((p - 0.1f) / 0.5f).coerceIn(0f, 1f)
        drawLine(
            color = CoralRed,
            start = Offset(w * 0.5f, h * 0.26f),
            end = Offset(w * 0.5f, h * (0.26f + 0.30f * drop)),
            strokeWidth = w * 0.13f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = CoralRed.copy(alpha = drop),
            radius = w * 0.075f,
            center = Offset(w * 0.5f, h * 0.72f)
        )
    }
}

@Composable
fun AnimatedAlarmClockChimeIcon(
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = LinearEasing)
        )
    }

    Canvas(
        modifier = modifier
            .size(21.dp)
            .graphicsLayer {
                val p = progress.value
                rotationZ = sin(p * PI.toFloat() * 5f) * exp(-p * 2.6f) * 14f
            }
    ) {
        val p = progress.value
        val handProgress = (p / 0.65f).coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.55f)
        val r = w * 0.35f
        drawCircle(
            color = DndIndigo,
            radius = r,
            center = center,
            style = Stroke(width = w * 0.105f)
        )
        // Twin alarm bells
        drawLine(
            color = DndIndigo,
            start = Offset(w * 0.16f, h * 0.24f),
            end = Offset(w * 0.30f, h * 0.14f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = DndIndigo,
            start = Offset(w * 0.84f, h * 0.24f),
            end = Offset(w * 0.70f, h * 0.14f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )
        // Hands snap
        drawLine(
            color = Color.White,
            start = center,
            end = Offset(center.x, center.y - r * 0.58f * handProgress),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = center,
            end = Offset(center.x + r * 0.45f * handProgress, center.y + r * 0.20f * handProgress),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun AnimatedDownloadArrowIcon(
    accent: Color,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    val arrowHead = remember { Path() }

    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 360f)
        )
    }

    Canvas(modifier = modifier.size(20.dp).clipToBounds()) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val yDrop = -h * 0.35f * (1f - p)
        val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(
            color = accent,
            start = Offset(w * 0.5f, h * 0.18f + yDrop),
            end = Offset(w * 0.5f, h * 0.68f + yDrop),
            strokeWidth = w * 0.12f,
            cap = StrokeCap.Round
        )
        arrowHead.rewind()
        arrowHead.moveTo(w * 0.28f, h * 0.48f + yDrop)
        arrowHead.lineTo(w * 0.50f, h * 0.70f + yDrop)
        arrowHead.lineTo(w * 0.72f, h * 0.48f + yDrop)
        drawPath(arrowHead, color = accent, style = stroke)
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(w * 0.24f, h * 0.84f),
            end = Offset(w * 0.76f, h * 0.84f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun AnimatedRecPulseIcon(
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val intro = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        intro.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        intro.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 420f))
    }
    val pulseState = rememberInfiniteTransition(label = "rec_dot").animateFloat(
        initialValue = 0.75f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_scale"
    )
    Canvas(modifier = modifier.size(16.dp)) {
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = size.minDimension * 0.46f,
            style = Stroke(width = size.minDimension * 0.11f)
        )
        drawCircle(
            color = CoralRed,
            radius = size.minDimension * 0.30f * intro.value * pulseState.value
        )
    }
}

@Composable
fun AnimatedBellRingerBadge(
    type: IndicatorType,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = LinearEasing)
        )
    }

    val strings = LocalAppStrings.current
    val (bg, icon, desc) = when (type) {
        IndicatorType.SILENT -> Triple(CoralRed, Icons.Rounded.NotificationsOff, strings.testSilentTitleSilent)
        IndicatorType.VIBRATE -> Triple(AmberGlow, Icons.Rounded.Vibration, strings.testSilentTitleSilent)
        else -> Triple(EmeraldGreen, Icons.Rounded.NotificationsActive, strings.testSilentTitleRing)
    }

    Box(
        modifier = modifier
            .width(34.dp)
            .height(20.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = Color.White,
            modifier = Modifier
                .size(13.dp)
                .graphicsLayer {
                    val p = progress.value
                    rotationZ = sin(p * PI.toFloat() * 5f) * exp(-p * 2.5f) * 18f
                }
        )
    }
}

@Composable
fun AnimatedCheckConfirmIcon(
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    val checkPath = remember { Path() }
    val segPath = remember { Path() }
    val measure = remember { PathMeasure() }

    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 390, easing = FastOutSlowInEasing)
        )
    }

    Canvas(modifier = modifier.size(20.dp)) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val ringP = (p / 0.48f).coerceIn(0f, 1f)
        drawArc(
            color = EmeraldGreen,
            startAngle = -90f,
            sweepAngle = 360f * ringP,
            useCenter = false,
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        )
        val checkP = ((p - 0.38f) / 0.62f).coerceIn(0f, 1f)
        if (checkP > 0.02f) {
            checkPath.rewind()
            checkPath.moveTo(w * 0.28f, h * 0.52f)
            checkPath.lineTo(w * 0.44f, h * 0.68f)
            checkPath.lineTo(w * 0.74f, h * 0.34f)
            measure.setPath(checkPath, false)
            segPath.rewind()
            measure.getSegment(0f, measure.length * checkP, segPath, true)
            drawPath(
                path = segPath,
                color = EmeraldGreen,
                style = Stroke(width = w * 0.115f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun AnimatedPrivacySensorIcon(
    isCamera: Boolean,
    accent: Color,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val scale = remember(eventKey) { Animatable(0.3f) }
    LaunchedEffect(eventKey) {
        scale.snapTo(0.3f)
        delay(STRETCH_LEAD_IN_MS)
        scale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 460f))
    }
    val strings = LocalAppStrings.current
    Icon(
        imageVector = if (isCamera) Icons.Rounded.CameraAlt else Icons.Rounded.Mic,
        contentDescription = strings.testPrivacyTitle,
        tint = accent,
        modifier = modifier
            .size(18.dp)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
    )
}

@Composable
fun AnimatedFindMyBeaconIcon(
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    Canvas(modifier = modifier.size(24.dp)) {
        val p = progress.value
        val outerR = size.minDimension * 0.48f * p
        val midR = size.minDimension * 0.30f * ((p - 0.15f) / 0.85f).coerceIn(0f, 1f)
        drawCircle(color = EmeraldGreen.copy(alpha = 0.22f * p), radius = outerR)
        drawCircle(color = EmeraldGreen.copy(alpha = 0.42f * p), radius = midR)
        drawCircle(color = Color.White, radius = size.minDimension * 0.15f)
    }
}

@Composable
fun AnimatedCallTiltIcon(
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.56f, stiffness = 400f)
        )
    }

    val strings = LocalAppStrings.current
    Icon(
        imageVector = Icons.Rounded.Call,
        contentDescription = strings.testCallTitle,
        tint = EmeraldGreen,
        modifier = modifier
            .size(16.dp)
            .graphicsLayer {
                val p = progress.value
                val scale = 0.65f + 0.35f * p
                rotationZ = -26f * (1f - p)
                scaleX = scale
                scaleY = scale
            }
    )
}

@Composable
fun AnimatedManeuverSlideIcon(
    direction: ManeuverDirection,
    tint: Color,
    contentDescription: String,
    eventKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember(eventKey) { Animatable(0f) }
    LaunchedEffect(eventKey) {
        progress.snapTo(0f)
        delay(STRETCH_LEAD_IN_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = CrispBrakeEasing)
        )
    }

    val dx = when (direction) {
        ManeuverDirection.LEFT, ManeuverDirection.SLIGHT_LEFT -> 6f
        ManeuverDirection.RIGHT, ManeuverDirection.SLIGHT_RIGHT -> -6f
        else -> 0f
    }
    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = maneuverVector(direction),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(15.dp)
                .graphicsLayer {
                    val p = progress.value
                    translationX = dx * (1f - p)
                    translationY = 6f * (1f - p)
                    alpha = p.coerceIn(0f, 1f)
                }
        )
    }
}
