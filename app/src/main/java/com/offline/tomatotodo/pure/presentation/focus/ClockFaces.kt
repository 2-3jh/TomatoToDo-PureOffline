package com.offline.tomatotodo.pure.presentation.focus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offline.tomatotodo.pure.domain.model.ClockStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val LocalClockAccentColor = compositionLocalOf { Color.White }
private val LocalClockFontFamily = compositionLocalOf<FontFamily?> { null }

@Composable
fun FocusClockFace(
    style: ClockStyle,
    displayMillis: Long,
    progress: Float,
    todoName: String,
    statusLabel: String,
    customFontFamily: FontFamily? = null,
    accentColor: Color = Color.White,
    minimalMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val totalSec = (displayMillis / 1000L).coerceAtLeast(0L)
    val mm = (totalSec / 60L).toInt()
    val ss = (totalSec % 60L).toInt()
    val formatted = String.format("%02d:%02d", mm, ss)
    val safeName = if (minimalMode) "" else todoName
    val safeStatus = if (minimalMode) "" else statusLabel

    CompositionLocalProvider(
        LocalClockAccentColor provides accentColor,
        LocalClockFontFamily provides customFontFamily,
        LocalTextStyle provides LocalTextStyle.current.let { base ->
            if (customFontFamily != null) base.copy(fontFamily = customFontFamily, color = accentColor)
            else base.copy(color = accentColor)
        }
    ) {
        when (style) {
            ClockStyle.STANDARD_RING -> StandardRingClock(formatted, progress, safeName, safeStatus, modifier)
            ClockStyle.DIGITAL_LED -> DigitalLedClock(formatted, safeName, safeStatus, modifier)
            ClockStyle.FLIP_CLOCK -> FlipClockFace(mm, ss, safeName, safeStatus, modifier)
            ClockStyle.DOODLE -> DoodleClockFace(formatted, progress, safeName, safeStatus, modifier)
            ClockStyle.MINIMAL_DIAL -> MinimalDialClock(formatted, progress, safeName, safeStatus, modifier)
            ClockStyle.MATRIX_RAIN -> MatrixRainClock(formatted, safeName, safeStatus, modifier)
            ClockStyle.FIREWORK_PARTICLES -> FireworkParticlesClock(formatted, progress, safeName, safeStatus, modifier)
            ClockStyle.JELLY_BUBBLES -> JellyBubblesClock(formatted, progress, safeName, safeStatus, modifier)
            ClockStyle.FLOW_POSTER -> FlowPosterClock(formatted, safeName, safeStatus, modifier)
            ClockStyle.MINIMAL_DOTS -> MinimalDotsClock(formatted, progress, safeName, safeStatus, modifier)
            ClockStyle.ANALOG_CLOCK -> AnalogClockFace(mm, ss, formatted, safeName, safeStatus, modifier)
        }
    }
}

@Composable
private fun StandardRingClock(
    formatted: String,
    progress: Float,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    val accent = LocalClockAccentColor.current
    Box(modifier = modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            drawArc(
                color = accent.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(formatted, fontSize = 52.sp, fontWeight = FontWeight.Bold, color = accent)
            if (todoName.isNotEmpty() || statusLabel.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                if (todoName.isNotEmpty()) Text(todoName, fontSize = 15.sp, color = accent.copy(alpha = 0.9f))
                if (statusLabel.isNotEmpty()) Text(statusLabel, fontSize = 12.sp, color = accent.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
private fun DigitalLedClock(
    formatted: String,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    val accent = LocalClockAccentColor.current
    val customFont = LocalClockFontFamily.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.45f))
            .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(horizontal = 36.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = formatted,
            fontSize = 60.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = customFont ?: FontFamily.Monospace,
            color = if (accent == Color.White) Color(0xFF00E5FF) else accent
        )
        Spacer(Modifier.height(8.dp))
        Text(todoName, fontSize = 15.sp, color = Color.White.copy(alpha = 0.9f))
        Text(statusLabel, fontSize = 12.sp, color = Color(0xFF00E5FF).copy(alpha = 0.75f))
    }
}

@Composable
private fun FlipClockFace(
    mm: Int,
    ss: Int,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MechanicalFlipCard(value = String.format("%02d", mm))
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.85f)))
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.85f)))
            }
            MechanicalFlipCard(value = String.format("%02d", ss))
        }
        if (todoName.isNotEmpty() || statusLabel.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            if (todoName.isNotEmpty()) Text(todoName, fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Medium)
            if (statusLabel.isNotEmpty()) Text(statusLabel, fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
        }
    }
}

private val TopHalfShape = GenericShape { size, _ ->
    lineTo(size.width, 0f)
    lineTo(size.width, size.height * 0.5f)
    lineTo(0f, size.height * 0.5f)
    close()
}

private val BottomHalfShape = GenericShape { size, _ ->
    moveTo(0f, size.height * 0.5f)
    lineTo(size.width, size.height * 0.5f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
private fun MechanicalFlipCard(value: String) {
    var previousValue by remember { mutableStateOf(value) }
    var currentValue by remember { mutableStateOf(value) }
    val flipAngle = remember { Animatable(180f) }

    LaunchedEffect(value) {
        if (value != currentValue) {
            previousValue = currentValue
            currentValue = value
            flipAngle.snapTo(0f)
            flipAngle.animateTo(
                targetValue = 180f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
            previousValue = value
        }
    }

    val density = LocalDensity.current.density
    val angle = flipAngle.value

    Box(
        modifier = Modifier
            .size(width = 114.dp, height = 134.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF14161B))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        // Static Top Half (New Value)
        FlipHalfDigit(
            digit = currentValue,
            isTop = true,
            modifier = Modifier.fillMaxSize().clip(TopHalfShape)
        )
        // Static Bottom Half (Old Value while flipping top, then New Value)
        FlipHalfDigit(
            digit = if (angle < 90f) previousValue else currentValue,
            isTop = false,
            modifier = Modifier.fillMaxSize().clip(BottomHalfShape)
        )

        // 3D Animated Flap
        if (angle < 90f) {
            FlipHalfDigit(
                digit = previousValue,
                isTop = true,
                shadeAlpha = (angle / 90f) * 0.45f,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(TopHalfShape)
                    .graphicsLayer {
                        rotationX = -angle
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                        cameraDistance = 14f * density
                    }
            )
        } else if (angle < 180f) {
            FlipHalfDigit(
                digit = currentValue,
                isTop = false,
                shadeAlpha = ((180f - angle) / 90f) * 0.35f,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(BottomHalfShape)
                    .graphicsLayer {
                        rotationX = 180f - angle
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                        cameraDistance = 14f * density
                    }
            )
        }

        // Center mechanical hinge gap & side pins
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(2.dp)
                .background(Color.Black.copy(alpha = 0.85f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(width = 5.dp, height = 14.dp)
                .background(Color(0xFF3A3F4B), RoundedCornerShape(2.dp))
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = 5.dp, height = 14.dp)
                .background(Color(0xFF3A3F4B), RoundedCornerShape(2.dp))
        )
    }
}

@Composable
private fun FlipHalfDigit(
    digit: String,
    isTop: Boolean,
    shadeAlpha: Float = 0f,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (isTop) {
        Brush.verticalGradient(listOf(Color(0xFF282C36), Color(0xFF1D2028)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF191B22), Color(0xFF222630)))
    }
    val accent = LocalClockAccentColor.current
    val digitColor = if (accent == Color.White) Color(0xFFF3F4F6) else accent
    val effectiveFont = LocalClockFontFamily.current ?: FontFamily.Monospace
    Box(
        modifier = modifier.background(bgBrush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit,
            fontSize = 66.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = effectiveFont,
            color = digitColor
        )
        if (shadeAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = shadeAlpha))
            )
        }
    }
}

@Composable
private fun DoodleClockFace(
    formatted: String,
    progress: Float,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    Box(modifier = modifier.size(255.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
            drawCircle(
                color = Color(0xFFFFE082).copy(alpha = 0.35f),
                style = Stroke(width = 6.dp.toPx(), pathEffect = dash)
            )
            drawArc(
                color = Color(0xFFFFD54F),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val doodleFont = LocalClockFontFamily.current ?: FontFamily.Cursive
            val accent = LocalClockAccentColor.current
            Text(
                formatted,
                fontSize = 50.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = doodleFont,
                color = if (accent == Color.White) Color(0xFFFFF8E1) else accent
            )
            if (todoName.isNotEmpty()) Text(todoName, fontSize = 15.sp, color = Color.White)
            if (statusLabel.isNotEmpty()) Text(statusLabel, fontSize = 12.sp, color = Color(0xFFFFE082))
        }
    }
}

@Composable
private fun MinimalDialClock(
    formatted: String,
    progress: Float,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    Box(modifier = modifier.size(250.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 12.dp.toPx()
            for (i in 0 until 60) {
                val angle = (i * 6.0 - 90.0) * PI / 180.0
                val inner = if (i % 5 == 0) radius - 14.dp.toPx() else radius - 7.dp.toPx()
                val active = (i / 60f) <= progress
                drawLine(
                    color = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                    start = Offset(center.x + (inner * cos(angle)).toFloat(), center.y + (inner * sin(angle)).toFloat()),
                    end = Offset(center.x + (radius * cos(angle)).toFloat(), center.y + (radius * sin(angle)).toFloat()),
                    strokeWidth = if (i % 5 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(formatted, fontSize = 46.sp, fontWeight = FontWeight.Light, color = Color.White)
            if (todoName.isNotEmpty()) Text(todoName, fontSize = 14.sp, color = Color.White.copy(alpha = 0.85f))
            if (statusLabel.isNotEmpty()) Text(statusLabel, fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
        }
    }
}

@Composable
private fun MatrixRainClock(
    formatted: String,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    val infinite = rememberInfiniteTransition(label = "matrix")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "matrix_phase"
    )
    Box(
        modifier = modifier
            .size(width = 270.dp, height = 220.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF041408).copy(alpha = 0.82f))
            .border(1.dp, Color(0xFF00FF66).copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 14
            val colWidth = size.width / cols
            for (c in 0 until cols) {
                val y = ((phase + c * 0.17f) % 1f) * size.height
                drawLine(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xFF00FF66).copy(alpha = 0.35f)),
                        startY = (y - 60f).coerceAtLeast(0f),
                        endY = y
                    ),
                    start = Offset(c * colWidth + colWidth / 2f, (y - 60f).coerceAtLeast(0f)),
                    end = Offset(c * colWidth + colWidth / 2f, y),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val matrixFont = LocalClockFontFamily.current ?: FontFamily.Monospace
            val accent = LocalClockAccentColor.current
            Text(
                formatted,
                fontSize = 54.sp,
                fontFamily = matrixFont,
                fontWeight = FontWeight.Bold,
                color = if (accent == Color.White) Color(0xFF00FF66) else accent
            )
            Text(todoName, fontSize = 14.sp, color = Color(0xFFB9F6CA))
            Text(statusLabel, fontSize = 11.sp, color = Color(0xFF00E676))
        }
    }
}

@Composable
private fun FireworkParticlesClock(
    formatted: String,
    progress: Float,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    val infinite = rememberInfiniteTransition(label = "firework")
    val pulse by infinite.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "firework_pulse"
    )
    Box(modifier = modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension / 2f - 8.dp.toPx()
            for (i in 0 until 24) {
                val angle = (i * 15.0) * PI / 180.0
                val r = maxR * (0.72f + 0.25f * pulse)
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) Color(0xFFFF8A65) else Color(0xFFFFD54F),
                    radius = if (i % 3 == 0) 4.dp.toPx() else 2.5.dp.toPx(),
                    center = Offset(px, py),
                    alpha = 0.7f
                )
            }
            drawArc(
                color = Color(0xFFFFAB40),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(formatted, fontSize = 50.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(todoName, fontSize = 15.sp, color = Color.White)
            Text(statusLabel, fontSize = 12.sp, color = Color(0xFFFFCC80))
        }
    }
}

@Composable
private fun JellyBubblesClock(
    formatted: String,
    progress: Float,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    val infinite = rememberInfiniteTransition(label = "jelly")
    val wobble by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "jelly_wobble"
    )
    Box(modifier = modifier.size(255.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = (size.minDimension / 2f - 16.dp.toPx()) * wobble
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF80DEEA).copy(alpha = 0.45f), Color(0xFFE040FB).copy(alpha = 0.25f))
                ),
                radius = r
            )
            val arcInset = 10.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.85f),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = Size(size.width - arcInset * 2f, size.height - arcInset * 2f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(formatted, fontSize = 48.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            if (todoName.isNotEmpty()) Text(todoName, fontSize = 15.sp, color = Color.White)
            if (statusLabel.isNotEmpty()) Text(statusLabel, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun FlowPosterClock(
    formatted: String,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    Column(modifier = modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (statusLabel.isNotEmpty()) {
            Text(statusLabel.uppercase(), fontSize = 12.sp, letterSpacing = 4.sp, color = Color.White.copy(alpha = 0.75f))
            Spacer(Modifier.height(6.dp))
        }
        Text(formatted, fontSize = 72.sp, fontWeight = FontWeight.Black, color = Color.White)
        if (todoName.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(todoName, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.92f))
        }
    }
}

@Composable
private fun MinimalDotsClock(
    formatted: String,
    progress: Float,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(formatted, fontSize = 54.sp, fontWeight = FontWeight.Thin, color = Color.White)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val totalDots = 10
            val lit = (progress * totalDots).toInt()
            for (i in 0 until totalDots) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (i <= lit) Color.White else Color.White.copy(alpha = 0.25f))
                )
            }
        }
        if (todoName.isNotEmpty() || statusLabel.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            if (todoName.isNotEmpty()) Text(todoName, fontSize = 15.sp, color = Color.White.copy(alpha = 0.9f))
            if (statusLabel.isNotEmpty()) Text(statusLabel, fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f))
        }
    }
}

@Composable
private fun AnalogClockFace(
    mm: Int,
    ss: Int,
    formatted: String,
    todoName: String,
    statusLabel: String,
    modifier: Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 8.dp.toPx()
                drawCircle(color = Color.White.copy(alpha = 0.14f), radius = radius)
                drawCircle(color = Color.White.copy(alpha = 0.7f), radius = radius, style = Stroke(width = 3.dp.toPx()))
                for (h in 0 until 12) {
                    val a = (h * 30.0 - 90.0) * PI / 180.0
                    drawLine(
                        color = Color.White,
                        start = Offset(center.x + ((radius - 12.dp.toPx()) * cos(a)).toFloat(), center.y + ((radius - 12.dp.toPx()) * sin(a)).toFloat()),
                        end = Offset(center.x + (radius * cos(a)).toFloat(), center.y + (radius * sin(a)).toFloat()),
                        strokeWidth = 2.5.dp.toPx()
                    )
                }
                val minAngle = ((mm % 60) * 6.0 - 90.0) * PI / 180.0
                drawLine(
                    color = Color.White,
                    start = center,
                    end = Offset(center.x + (radius * 0.65f * cos(minAngle)).toFloat(), center.y + (radius * 0.65f * sin(minAngle)).toFloat()),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val secAngle = (ss * 6.0 - 90.0) * PI / 180.0
                drawLine(
                    color = Color(0xFFFF7043),
                    start = center,
                    end = Offset(center.x + (radius * 0.82f * cos(secAngle)).toFloat(), center.y + (radius * 0.82f * sin(secAngle)).toFloat()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = center)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(formatted, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        Text("$todoName · $statusLabel", fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f))
    }
}
