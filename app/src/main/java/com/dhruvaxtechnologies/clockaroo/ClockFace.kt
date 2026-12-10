package com.dhruvaxtechnologies.clockaroo

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/* ======================= clock designs ======================= */

enum class NumStyle { FULL, QUARTERS, NONE, ROMAN, PETALS }
enum class FaceShape { CIRCLE, SQUIRCLE }
enum class Kind { CLASSIC, OWL, CUCKOO, CAT, ALARM, MODERN, ROCKET, FLOWER, GRANDFATHER, AQUARIUM, TEDDY, PLANET }

data class ClockTheme(
    val kind: Kind,
    val nameRes: Int,
    val emoji: String,
    /** face centre and outer radius, as a fraction of the (square) canvas */
    val cx: Float, val cy: Float, val r: Float,
    val shape: FaceShape,
    val nums: NumStyle,
    val face: Color, val face2: Color,
    val numbers: Color, val ticks: Color, val accent: Color,
    val hourHand: Color, val minuteHand: Color,
    /** null = no seconds hand (half of the designs have one) */
    val secondHand: Color?,
    val rim: Color, val rim2: Color,
    val body: Color, val body2: Color,
    val starsNeeded: Int,
)

private fun c(v: Long) = Color(v)

val THEMES = listOf(
    ClockTheme(Kind.CLASSIC, R.string.th_classic, "☀️", .5f, .5f, .42f, FaceShape.CIRCLE, NumStyle.FULL,
        c(0xFFFFFDF5), c(0xFFFFEDC2), c(0xFF3A2A10), c(0xFF8A5A00), c(0xFFFF7A00), c(0xFF3D5AFE), c(0xFFFF3D7F),
        c(0xFFE53935), c(0xFFFFC14D), c(0xFFE06A00), c(0xFFFFB020), c(0xFFE06A00), 0),
    ClockTheme(Kind.OWL, R.string.th_owl, "🦉", .5f, .63f, .27f, FaceShape.CIRCLE, NumStyle.QUARTERS,
        c(0xFFFFF8E7), c(0xFFF1DDB8), c(0xFF5D4037), c(0xFF8D6E63), c(0xFFFF8F00), c(0xFF4E342E), c(0xFFFF8F00),
        null, c(0xFFC8A27A), c(0xFF7B5236), c(0xFFA1785A), c(0xFF5D3F2A), 4),
    ClockTheme(Kind.CUCKOO, R.string.th_cuckoo, "🐦", .5f, .53f, .22f, FaceShape.CIRCLE, NumStyle.FULL,
        c(0xFFFFFBF0), c(0xFFF2E2C4), c(0xFF3E2723), c(0xFF6D4C41), c(0xFFC62828), c(0xFF3E2723), c(0xFFC62828),
        c(0xFF2E7D32), c(0xFFE0B07A), c(0xFF8B5A2B), c(0xFFB5703A), c(0xFF6B3A1E), 8),
    ClockTheme(Kind.CAT, R.string.th_cat, "🐱", .5f, .62f, .21f, FaceShape.CIRCLE, NumStyle.FULL,
        c(0xFFFFFFFF), c(0xFFF2F2F2), c(0xFF263238), c(0xFF546E7A), c(0xFFEC407A), c(0xFF263238), c(0xFFEC407A),
        null, c(0xFFFFD08A), c(0xFFF57C00), c(0xFFFFB74D), c(0xFFE8710A), 12),
    ClockTheme(Kind.ALARM, R.string.th_alarm, "⏰", .5f, .56f, .32f, FaceShape.CIRCLE, NumStyle.FULL,
        c(0xFFFFFFFF), c(0xFFFFF0F0), c(0xFFB71C1C), c(0xFFE57373), c(0xFF1E88E5), c(0xFF263238), c(0xFF1E88E5),
        c(0xFFF44336), c(0xFFFF6B6B), c(0xFFB71C1C), c(0xFFFFE082), c(0xFFF9A825), 18),
    ClockTheme(Kind.MODERN, R.string.th_modern, "⬛", .5f, .5f, .41f, FaceShape.SQUIRCLE, NumStyle.QUARTERS,
        c(0xFF2E3B42), c(0xFF12191D), c(0xFFFFFFFF), c(0xFF80CBC4), c(0xFF1DE9B6), c(0xFFFFFFFF), c(0xFF1DE9B6),
        c(0xFFFF4081), c(0xFF4DB6AC), c(0xFF00564B), c(0xFF4DB6AC), c(0xFF00564B), 24),
    ClockTheme(Kind.ROCKET, R.string.th_rocket, "🚀", .5f, .45f, .22f, FaceShape.CIRCLE, NumStyle.FULL,
        c(0xFFE3F2FD), c(0xFFB3D7F7), c(0xFF0D47A1), c(0xFF1976D2), c(0xFFFF5722), c(0xFF0D47A1), c(0xFFFF5722),
        null, c(0xFFE0E6EA), c(0xFF78909C), c(0xFFF5F7F8), c(0xFFA7B6BE), 30),
    ClockTheme(Kind.FLOWER, R.string.th_flower, "🌸", .5f, .48f, .25f, FaceShape.CIRCLE, NumStyle.PETALS,
        c(0xFFFFFBD0), c(0xFFFFE082), c(0xFFFFFFFF), c(0xFFF9A825), c(0xFF8E24AA), c(0xFF6A1B9A), c(0xFF2E7D32),
        null, c(0xFFFFD54F), c(0xFFF57F17), c(0xFFF06292), c(0xFFAB47BC), 38),
    ClockTheme(Kind.GRANDFATHER, R.string.th_grandfather, "🕰️", .5f, .29f, .21f, FaceShape.CIRCLE, NumStyle.ROMAN,
        c(0xFFFFF8E1), c(0xFFEBD49F), c(0xFF3E2723), c(0xFF5D4037), c(0xFFB8860B), c(0xFF212121), c(0xFFB8860B),
        c(0xFFC62828), c(0xFFF0CF6A), c(0xFF9C7A1C), c(0xFF9A5527), c(0xFF4E2709), 46),
    ClockTheme(Kind.AQUARIUM, R.string.th_aquarium, "🐠", .5f, .5f, .41f, FaceShape.CIRCLE, NumStyle.FULL,
        c(0xFF6FD3FF), c(0xFF0277BD), c(0xFFFFFFFF), c(0xFFE1F5FE), c(0xFFFFEB3B), c(0xFFFFEB3B), c(0xFFFF7043),
        null, c(0xFFE1F5FE), c(0xFF4FC3F7), c(0xFF4FC3F7), c(0xFF0277BD), 55),
    ClockTheme(Kind.TEDDY, R.string.th_teddy, "🧸", .5f, .66f, .25f, FaceShape.CIRCLE, NumStyle.FULL,
        c(0xFFFFFAF3), c(0xFFFFE0C2), c(0xFF5D4037), c(0xFF8D6E63), c(0xFFE91E63), c(0xFF5D4037), c(0xFFE91E63),
        c(0xFFFF7043), c(0xFFFFB3C7), c(0xFFE91E63), c(0xFFC08552), c(0xFF7B4A2A), 65),
    ClockTheme(Kind.PLANET, R.string.th_planet, "🪐", .5f, .5f, .31f, FaceShape.CIRCLE, NumStyle.NONE,
        c(0xFF9575CD), c(0xFF3A1C8C), c(0xFFFFFFFF), c(0xFFFFFFFF), c(0xFFFFD54F), c(0xFFFFD54F), c(0xFF64FFDA),
        null, c(0xFFC5B3F0), c(0xFF5E35B1), c(0xFFFFCC80), c(0xFFFF8A65), 75),
)

/* ======================= geometry helpers ======================= */

private enum class Hand { NONE, HOUR, MINUTE }

private fun modf(a: Float, b: Float) = ((a % b) + b) % b
private fun wrapf(d: Float, period: Float) = modf(d + period / 2f, period) - period / 2f
private fun angDiff(a: Float, b: Float) = abs(wrapf(a - b, 360f))
private fun rad(deg: Float) = Math.toRadians(deg.toDouble()).toFloat()

/** Distance from centre to the face edge at a given angle (1 for circles, more toward corners for squircles). */
private fun shapeK(shape: FaceShape, deg: Float): Float {
    if (shape == FaceShape.CIRCLE) return 1f
    val n = 5f
    val a = rad(deg)
    return 1f / (abs(sin(a)).pow(n) + abs(cos(a)).pow(n)).pow(1f / n)
}

private class G(val s: Float, val ox: Float, val oy: Float) {
    fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    fun v(f: Float) = f * s
}

private val STAR_DOTS = Random(7).let { r -> List(40) { Triple(r.nextFloat() * 2f - 1f, r.nextFloat() * 2f - 1f, r.nextFloat()) } }
private val BUBBLES = Random(11).let { r -> List(9) { Triple(r.nextFloat() * 1.6f - 0.8f, r.nextFloat(), 0.025f + r.nextFloat() * 0.035f) } }

/* ======================= the interactive clock ======================= */

/**
 * Analog clock. Children drag ONLY the hour and minute hands, one minute at a time;
 * the seconds hand (on half of the designs) keeps running by itself and ignores touches.
 *
 * @param totalMinutes minutes since midnight (0..1439)
 * @param onTimeChange null = clock can't be dragged
 * @param live true for a clock that follows real time (cuckoo pops and chimes on the hour)
 * @param ringing shakes the clock (alarm ringing)
 */
@Composable
fun AnalogClock(
    totalMinutes: Int,
    theme: ClockTheme,
    modifier: Modifier = Modifier,
    onTimeChange: ((Int) -> Unit)? = null,
    snapStep: Int = 1,
    showRoman: Boolean = true,
    showZones: Boolean = false,
    showMinuteNumbers: Boolean = false,
    secondHand: Boolean = theme.secondHand != null,
    ghostMinutes: Int? = null,
    compact: Boolean = false,
    touchable: Boolean = true,
    live: Boolean = false,
    ringing: Boolean = false,
    onDragEnd: () -> Unit = {},
    onNumberTap: ((Int) -> Unit)? = null,
) {
    val deps = LocalDepsOrNull.current
    val haptic = LocalHapticFeedback.current
    val pastLabel = stringResource(R.string.past)
    val toLabel = stringResource(R.string.to)

    // Continuous minutes so the hands never spin backwards across 12.
    var cont by remember { mutableIntStateOf(totalMinutes) }
    LaunchedEffect(totalMinutes) {
        val cur = TimeWords.norm(cont)
        val target = TimeWords.norm(totalMinutes)
        if (cur != target) cont += wrapf((target - cur).toFloat(), 1440f).roundToInt()
    }

    var dragging by remember { mutableStateOf(false) }
    var activeHand by remember { mutableStateOf(Hand.NONE) }
    val shown by animateFloatAsState(
        targetValue = cont.toFloat(),
        animationSpec = if (dragging) spring(stiffness = Spring.StiffnessHigh)
        else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
        label = "clock",
    )

    // Animation clock for pendulums, eyes, fish, flames…
    val tState = produceState(0f) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { n -> value = (n - start) / 1e9f }
    }

    val secState = produceState(0f, secondHand) {
        if (!secondHand) return@produceState
        while (true) {
            withFrameMillis {
                val now = System.currentTimeMillis()
                val sec = (now / 1000) % 60
                val f = min(1f, (now % 1000) / 180f)
                val e = 1f - (1f - f) * (1f - f)
                value = (sec + e - 1f) * 6f
            }
        }
    }

    // Cuckoo bird pops out / chime when the hour changes.
    var popAt by remember { mutableFloatStateOf(-100f) }
    var firstHour by remember { mutableStateOf(true) }
    if (live) {
        LaunchedEffect(totalMinutes / 60) {
            if (!firstHour) {
                popAt = tState.value
                deps?.sounds?.hourChime(theme.kind == Kind.CUCKOO)
            }
            firstHour = false
        }
    }

    var flipped by remember { mutableStateOf<Int?>(null) }
    var flipKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(flipKey) {
        if (flipped != null) {
            delay(2200); flipped = null
        }
    }
    val flipScale by animateFloatAsState(if (flipped != null) 1f else 0f, spring(0.4f, 500f), label = "flip")

    val onChange by rememberUpdatedState(onTimeChange)
    val onEnd by rememberUpdatedState(onDragEnd)
    val onTap by rememberUpdatedState(onNumberTap)
    val step by rememberUpdatedState(snapStep.coerceAtLeast(1))
    val design by rememberUpdatedState(theme)
    val interactive = onTimeChange != null

    val paints = remember { ClockPaints() }

    val gesture = if (!touchable) Modifier else Modifier.pointerInput(interactive, showMinuteNumbers, compact) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val d = design
            val sz = min(size.width, size.height).toFloat()
            val ox = (size.width - sz) / 2f
            val oy = (size.height - sz) / 2f
            val cx = ox + d.cx * sz
            val cy = oy + d.cy * sz
            val ri = d.r * sz * 0.88f
            fun angleOf(p: Offset): Float =
                modf(Math.toDegrees(atan2((p.x - cx).toDouble(), (cy - p.y).toDouble())).toFloat(), 360f)
            fun distOf(p: Offset): Float = hypot(p.x - cx, p.y - cy)

            val a0 = angleOf(down.position)
            val d0 = distOf(down.position)
            val cur = cont.toFloat()
            val dm = angDiff(a0, modf(cur, 60f) * 6f)
            val dh = angDiff(a0, modf(cur, 720f) / 2f)
            var hand = Hand.NONE
            if (interactive && d0 < ri * 1.7f) {
                hand = when {
                    d0 < ri * 0.6f && dh < 40f && dh <= dm -> Hand.HOUR
                    dm < 34f -> Hand.MINUTE
                    dh < 34f -> Hand.HOUR
                    else -> Hand.NONE
                }
            }

            if (hand == Hand.NONE) {
                // Not on a hand: maybe a tap on a number → show its Roman twin.
                val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                if (compact) return@awaitEachGesture
                var best = -1
                var bd = Float.MAX_VALUE
                for (n in 1..12) {
                    val nr = numeralRadius(d, ri, sz, showMinuteNumbers) * shapeK(d.shape, n * 30f)
                    val px = cx + nr * sin(rad(n * 30f))
                    val py = cy - nr * cos(rad(n * 30f))
                    val dd = hypot(up.position.x - px, up.position.y - py)
                    if (dd < bd) {
                        bd = dd; best = n
                    }
                }
                if (bd < ri * 0.22f) {
                    flipped = best; flipKey++
                    onTap?.invoke(best)
                }
                return@awaitEachGesture
            }

            down.consume()
            activeHand = hand
            dragging = true
            var raw = cur
            while (true) {
                val ev = awaitPointerEvent()
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                if (!ch.pressed) break
                val a = angleOf(ch.position)
                raw += if (hand == Hand.MINUTE) wrapf(a / 6f - modf(raw, 60f), 60f)
                else wrapf(a * 2f - modf(raw, 720f), 720f)
                ch.consume()
                val snapped = (raw / step).roundToInt() * step
                if (snapped != cont) {
                    val oldHour = Math.floorDiv(cont, 60)
                    cont = snapped
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val m = TimeWords.norm(snapped)
                    if (Math.floorDiv(snapped, 60) != oldHour) {
                        popAt = tState.value
                        deps?.sounds?.hourChime(d.kind == Kind.CUCKOO)
                    } else {
                        deps?.sounds?.minuteTick(m)
                    }
                    onChange?.invoke(m)
                }
            }
            dragging = false
            activeHand = Hand.NONE
            onEnd()
        }
    }

    Canvas(modifier.aspectRatio(1f).then(gesture)) {
        val sz = size.minDimension
        val g = G(sz, (size.width - sz) / 2f, (size.height - sz) / 2f)
        val t = tState.value // read while drawing → only redraws, no recomposition each frame
        val st = ClockState(
            t = t, shown = shown, secAngle = secState.value, secondHand = secondHand, popAge = t - popAt,
            activeHand = activeHand, ghost = ghostMinutes, flipped = flipped, flipScale = flipScale,
            showRoman = showRoman, showZones = showZones, showMinuteNumbers = showMinuteNumbers, compact = compact,
            pastLabel = pastLabel, toLabel = toLabel, ringing = ringing,
        )
        if (ringing) {
            rotate(sin(t * 45f) * 6f, g.p(theme.cx, theme.cy)) { drawWholeClock(theme, g, st, paints) }
        } else drawWholeClock(theme, g, st, paints)
    }
}

private class ClockPaints {
    val num = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
    }
    val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
}

private class ClockState(
    val t: Float, val shown: Float, val secAngle: Float, val secondHand: Boolean, val popAge: Float,
    val activeHand: Hand, val ghost: Int?, val flipped: Int?, val flipScale: Float,
    val showRoman: Boolean, val showZones: Boolean, val showMinuteNumbers: Boolean, val compact: Boolean,
    val pastLabel: String, val toLabel: String, val ringing: Boolean,
)

private fun numeralRadius(d: ClockTheme, ri: Float, sz: Float, minuteNums: Boolean): Float = when (d.nums) {
    NumStyle.PETALS -> d.r * sz * 1.42f
    else -> ri * (if (minuteNums) 0.62f else 0.73f)
}

/* ======================= drawing ======================= */

private fun DrawScope.drawWholeClock(d: ClockTheme, g: G, s: ClockState, p: ClockPaints) {
    val ctr = g.p(d.cx, d.cy)
    val r = g.v(d.r)
    val ri = r * 0.88f

    drawBack(d, g, s)

    // rim with a 3D bevel
    if (d.shape == FaceShape.CIRCLE) {
        drawCircle(Color.Black.copy(alpha = 0.22f), r, ctr + Offset(0f, r * 0.07f))
        drawCircle(Brush.linearGradient(listOf(d.rim, d.rim2), ctr - Offset(r, r), ctr + Offset(r, r)), r, ctr)
        drawCircle(Brush.linearGradient(listOf(d.rim2, d.rim), ctr - Offset(r, r), ctr + Offset(r, r)), r * 0.94f, ctr)
        drawCircle(Color.White.copy(alpha = 0.35f), r * 0.985f, ctr, style = Stroke(r * 0.02f))
    } else {
        translate(0f, r * 0.07f) { drawPath(squircle(ctr, r * 1.0f), Color.Black.copy(alpha = 0.22f)) }
        drawPath(squircle(ctr, r), Brush.linearGradient(listOf(d.rim, d.rim2), ctr - Offset(r, r), ctr + Offset(r, r)))
        drawPath(squircle(ctr, r * 0.94f), Brush.linearGradient(listOf(d.rim2, d.rim), ctr - Offset(r, r), ctr + Offset(r, r)))
    }

    // face
    val facePath = if (d.shape == FaceShape.CIRCLE) Path().apply { addOval(Rect(ctr, ri)) } else squircle(ctr, ri)
    drawPath(facePath, Brush.radialGradient(listOf(d.face, d.face2), ctr - Offset(ri * 0.25f, ri * 0.3f), ri * 1.5f))
    clipPath(facePath) {
        drawFaceArt(d, ctr, ri, s)
        // inner shadow for depth
        drawCircle(
            Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f)), ctr, ri * 1.25f),
            ri * 1.3f, ctr,
        )
    }

    if (s.showZones && !s.compact) {
        val tl = Offset(ctr.x - ri * 0.86f, ctr.y - ri * 0.86f)
        val sz = Size(ri * 1.72f, ri * 1.72f)
        drawArc(Color(0xFFFF9800).copy(alpha = 0.18f), -90f, 180f, true, tl, sz)
        drawArc(Color(0xFF2196F3).copy(alpha = 0.18f), 90f, 180f, true, tl, sz)
        drawLabel(s.pastLabel, ctr.x + ri * 0.3f, ctr.y + ri * 0.22f, ri * 0.075f, Color(0xFFE65100), p.small)
        drawLabel(s.toLabel, ctr.x - ri * 0.3f, ctr.y + ri * 0.22f, ri * 0.075f, Color(0xFF1565C0), p.small)
    }

    // minute ticks (follow the face shape)
    for (i in 0 until 60) {
        val deg = i * 6f
        val k = shapeK(d.shape, deg)
        val major = i % 5 == 0
        val a = rad(deg)
        val o = ri * 0.965f * k
        val inn = (if (major) ri * 0.865f else ri * 0.915f) * k
        drawLine(
            d.ticks, Offset(ctr.x + o * sin(a), ctr.y - o * cos(a)), Offset(ctr.x + inn * sin(a), ctr.y - inn * cos(a)),
            strokeWidth = if (major) ri * 0.026f else ri * 0.011f, cap = StrokeCap.Round,
        )
    }

    drawNumbers(d, g, ctr, ri, s, p)

    if (d.kind == Kind.PLANET) drawPlanetRingFront(d, ctr, r, s.t)

    // hands
    val hourLen = ri * 0.52f
    val hourW = ri * 0.12f
    val minLen = ri * 0.78f
    val minW = ri * 0.08f
    s.ghost?.let { gm ->
        val gf = gm.toFloat()
        drawHand(modf(gf, 720f) / 2f, hourLen, hourW, d.hourHand, ctr, ri, false, 0.3f)
        drawHand(modf(gf, 60f) * 6f, minLen, minW, d.minuteHand, ctr, ri, false, 0.3f)
    }
    drawHand(modf(s.shown, 720f) / 2f, hourLen, hourW, d.hourHand, ctr, ri, s.activeHand == Hand.HOUR, 1f)
    drawHand(modf(s.shown, 60f) * 6f, minLen, minW, d.minuteHand, ctr, ri, s.activeHand == Hand.MINUTE, 1f)

    if (s.secondHand) {
        val sc = d.secondHand ?: Color(0xFFE53935)
        rotate(s.secAngle, ctr) {
            drawLine(Color.Black.copy(alpha = 0.18f), Offset(ctr.x + ri * 0.02f, ctr.y + ri * 0.2f), Offset(ctr.x + ri * 0.02f, ctr.y - ri * 0.83f), ri * 0.02f, StrokeCap.Round)
            drawLine(sc, Offset(ctr.x, ctr.y + ri * 0.18f), Offset(ctr.x, ctr.y - ri * 0.85f), ri * 0.018f, StrokeCap.Round)
            drawCircle(sc, ri * 0.045f, Offset(ctr.x, ctr.y + ri * 0.15f))
        }
    }

    // centre cap (3D)
    drawCircle(Brush.radialGradient(listOf(Color.White, d.hourHand), ctr - Offset(ri * 0.03f, ri * 0.03f), ri * 0.1f), ri * 0.08f, ctr)

    // glass shine
    if (d.shape == FaceShape.CIRCLE) {
        drawArc(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.Transparent), ctr.y - ri, ctr.y),
            200f, 110f, false, ctr - Offset(ri * 0.86f, ri * 0.86f), Size(ri * 1.72f, ri * 1.72f),
            style = Stroke(ri * 0.06f, cap = StrokeCap.Round),
        )
    }
    drawOval(Color.White.copy(alpha = 0.10f), ctr - Offset(ri * 0.62f, ri * 0.9f), Size(ri * 1.24f, ri * 0.62f))

    drawFront(d, g, s)
}

private fun DrawScope.drawNumbers(d: ClockTheme, g: G, ctr: Offset, ri: Float, s: ClockState, p: ClockPaints) {
    val withMinutes = s.showMinuteNumbers && !s.compact
    if (withMinutes) {
        for (i in 0 until 12) {
            val deg = i * 30f
            val a = rad(deg)
            val rr = ri * 0.79f * shapeK(d.shape, deg)
            drawLabel(if (i == 0) "60" else "${i * 5}", ctr.x + rr * sin(a), ctr.y - rr * cos(a), ri * 0.07f, d.accent, p.small)
        }
    }
    val nrBase = numeralRadius(d, ri, g.s, withMinutes)
    for (n in 1..12) {
        val deg = n * 30f
        val a = rad(deg)
        val k = shapeK(d.shape, deg)
        val nr = nrBase * (if (d.nums == NumStyle.PETALS) 1f else k)
        val x = ctr.x + nr * sin(a)
        val y = ctr.y - nr * cos(a)
        val isFlip = s.flipped == n
        val bump = if (isFlip) 1f + 0.35f * s.flipScale else 1f
        val quarter = n % 3 == 0
        val roman = TimeWords.roman(n)
        when {
            isFlip -> {
                val txt = if (d.nums == NumStyle.ROMAN) "$n" else roman
                drawLabel(txt, x, y, ri * 0.17f * bump, d.accent, p.num, shadow = true)
            }
            d.nums == NumStyle.FULL -> drawLabel("$n", x, y, ri * (if (s.compact) 0.22f else 0.17f), d.numbers, p.num, shadow = !s.compact)
            d.nums == NumStyle.ROMAN -> drawLabel(roman, x, y, ri * (if (s.compact) 0.17f else 0.135f), d.numbers, p.num)
            d.nums == NumStyle.PETALS -> drawLabel("$n", x, y, g.v(0.075f), d.numbers, p.num, shadow = true)
            d.nums == NumStyle.QUARTERS ->
                if (quarter) drawLabel("$n", x, y, ri * 0.24f, d.numbers, p.num, shadow = true)
                else drawCircle(d.accent, ri * 0.04f, Offset(ctr.x + nr * 1.06f * sin(a), ctr.y - nr * 1.06f * cos(a)))
            else -> { // NONE: just glowing dots
                val dr = if (quarter) ri * 0.075f else ri * 0.045f
                val pr = ri * 0.8f
                val o = Offset(ctr.x + pr * sin(a), ctr.y - pr * cos(a))
                drawCircle(d.accent.copy(alpha = 0.35f), dr * 1.8f, o)
                drawCircle(d.accent, dr, o)
            }
        }
        // small Roman (or Arabic) learning ring
        val ringOn = !s.compact && s.showRoman && d.nums != NumStyle.NONE && !isFlip
        if (ringOn) {
            val alt = if (d.nums == NumStyle.ROMAN) "$n" else roman
            val ir = (if (d.nums == NumStyle.PETALS) ri * 0.62f else nrBase * k - ri * 0.22f)
            drawLabel(alt, ctr.x + ir * sin(a), ctr.y - ir * cos(a), ri * 0.07f, d.numbers.copy(alpha = 0.6f).let { if (d.nums == NumStyle.PETALS) d.accent else it }, p.small)
        }
    }
}

/* ---------- 3D helpers ---------- */

private fun DrawScope.ball(center: Offset, r: Float, light: Color, dark: Color) {
    drawCircle(Brush.radialGradient(listOf(light, dark), center - Offset(r * 0.35f, r * 0.4f), r * 1.5f), r, center)
    drawOval(Color.White.copy(alpha = 0.35f), center - Offset(r * 0.55f, r * 0.7f), Size(r * 0.6f, r * 0.38f))
}

private fun DrawScope.blob(center: Offset, w: Float, h: Float, light: Color, dark: Color) {
    drawOval(
        Brush.radialGradient(listOf(light, dark), center - Offset(w * 0.18f, h * 0.22f), maxOf(w, h) * 0.75f),
        center - Offset(w / 2f, h / 2f), Size(w, h),
    )
}

private fun squircle(c: Offset, r: Float): Path = Path().apply {
    val n = 160
    for (i in 0..n) {
        val deg = i * 360f / n
        val rr = r * shapeK(FaceShape.SQUIRCLE, deg)
        val x = c.x + rr * sin(rad(deg))
        val y = c.y - rr * cos(rad(deg))
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun tri(a: Offset, b: Offset, c: Offset) = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }

private fun darker(c: Color, f: Float = 0.75f) = Color(c.red * f, c.green * f, c.blue * f, c.alpha)

/* ---------- what sits behind each clock face ---------- */

private fun DrawScope.drawBack(d: ClockTheme, g: G, s: ClockState) {
    val t = s.t
    when (d.kind) {
        Kind.CLASSIC -> {
            // little sun rays around the bezel
            val ctr = g.p(d.cx, d.cy)
            for (i in 0 until 12) rotate(i * 30f + 15f, ctr) {
                drawPath(tri(Offset(ctr.x - g.v(.035f), ctr.y - g.v(.40f)), Offset(ctr.x + g.v(.035f), ctr.y - g.v(.40f)), Offset(ctr.x, ctr.y - g.v(.49f))), Brush.verticalGradient(listOf(d.body, d.body2), ctr.y - g.v(.49f), ctr.y - g.v(.40f)))
            }
        }
        Kind.OWL -> {
            // wings flap a little
            val flap = 6f + 4f * sin(t * 2.5f)
            rotate(flap, g.p(.2f, .45f)) { blob(g.p(.14f, .64f), g.v(.17f), g.v(.38f), d.body, d.body2) }
            rotate(-flap, g.p(.8f, .45f)) { blob(g.p(.86f, .64f), g.v(.17f), g.v(.38f), d.body, d.body2) }
            // ear tufts
            drawPath(tri(g.p(.22f, .22f), g.p(.17f, .03f), g.p(.40f, .14f)), d.body2)
            drawPath(tri(g.p(.78f, .22f), g.p(.83f, .03f), g.p(.60f, .14f)), d.body2)
            // body
            blob(g.p(.5f, .55f), g.v(.78f), g.v(.86f), d.body, d.body2)
            // feet
            for (x in listOf(.40f, .60f)) blob(g.p(x, .955f), g.v(.11f), g.v(.06f), Color(0xFFFFC107), Color(0xFFE65100))
            // eyes: follow the minute hand and blink
            val look = rad(modf(s.shown, 60f) * 6f)
            val blink = (t % 4.2f) < 0.14f
            for (x in listOf(.355f, .645f)) {
                val e = g.p(x, .23f)
                drawCircle(Color(0xFFFFB300), g.v(.11f), e)
                drawCircle(Color.White, g.v(.088f), e)
                val pp = e + Offset(sin(look) * g.v(.03f), -cos(look) * g.v(.03f))
                drawCircle(Color(0xFF212121), g.v(.045f), pp)
                drawCircle(Color.White, g.v(.014f), pp - Offset(g.v(.015f), g.v(.015f)))
                if (blink) drawOval(d.body2, e - Offset(g.v(.11f), g.v(.11f)), Size(g.v(.22f), g.v(.22f)))
            }
            drawPath(tri(g.p(.465f, .30f), g.p(.535f, .30f), g.p(.5f, .365f)), Color(0xFFFF9800))
        }
        Kind.CUCKOO -> {
            // pine-cone weights on chains
            for ((x, len) in listOf(.40f to .13f, .60f to .10f)) {
                drawLine(Color(0xFF8D8D8D), g.p(x, .80f), g.p(x, .80f + len), g.v(.008f))
                blob(g.p(x, .83f + len), g.v(.055f), g.v(.10f), Color(0xFFA1683A), Color(0xFF4E2A10))
            }
            // pendulum
            val pivot = g.p(.5f, .79f)
            rotate(18f * sin(t * PI.toFloat()), pivot) {
                drawLine(Color(0xFFC9A227), pivot, pivot + Offset(0f, g.v(.13f)), g.v(.012f))
                ball(pivot + Offset(0f, g.v(.15f)), g.v(.04f), Color(0xFFFFE082), Color(0xFFB8860B))
            }
            // roof + house
            drawPath(tri(g.p(.5f, .015f), g.p(.98f, .37f), g.p(.02f, .37f)), Brush.verticalGradient(listOf(darker(d.body2, 0.9f), darker(d.body2, 0.6f)), g.p(0f, .0f).y, g.p(0f, .37f).y))
            drawRoundRect(
                Brush.horizontalGradient(listOf(d.body2, d.body, d.body2), g.p(.18f, 0f).x, g.p(.82f, 0f).x),
                g.p(.18f, .30f), Size(g.v(.64f), g.v(.50f)), CornerRadius(g.v(.02f)),
            )
            drawPath(tri(g.p(.5f, .10f), g.p(.84f, .34f), g.p(.16f, .34f)), Brush.verticalGradient(listOf(d.body, d.body2), g.p(0f, .1f).y, g.p(0f, .34f).y))
            // carved leaves
            for ((x, y, rot) in listOf(Triple(.5f, .035f, 0f), Triple(.44f, .06f, -40f), Triple(.56f, .06f, 40f), Triple(.2f, .80f, -30f), Triple(.8f, .80f, 30f))) {
                rotate(rot, g.p(x, y)) { blob(g.p(x, y), g.v(.05f), g.v(.09f), Color(0xFF66BB6A), Color(0xFF1B5E20)) }
            }
            // little door + bird
            val door = g.p(.5f, .22f)
            drawRoundRect(Color(0xFF3E2110), door - Offset(g.v(.055f), g.v(.06f)), Size(g.v(.11f), g.v(.11f)), CornerRadius(g.v(.05f), g.v(.05f)))
            val age = s.popAge
            if (age in 0f..1.6f) {
                val out = sin((age / 1.6f) * PI.toFloat())
                val bc = door + Offset(0f, g.v(.02f) * out)
                val br = g.v(.05f) * (0.5f + 0.6f * out)
                ball(bc, br, Color(0xFFFFE082), Color(0xFFFFA000))
                drawCircle(Color.Black, br * 0.15f, bc + Offset(br * 0.3f, -br * 0.25f))
                drawPath(tri(bc + Offset(br * 0.75f, -br * 0.15f), bc + Offset(br * 1.35f, 0f), bc + Offset(br * 0.75f, br * 0.2f)), Color(0xFFFF6D00))
            }
        }
        Kind.CAT -> {
            // swinging tail
            val pivot = g.p(.5f, .86f)
            rotate(22f * sin(t * 2.6f), pivot) {
                val tail = Path().apply {
                    moveTo(pivot.x, pivot.y); cubicTo(pivot.x - g.v(.08f), pivot.y + g.v(.05f), pivot.x + g.v(.08f), pivot.y + g.v(.09f), pivot.x, pivot.y + g.v(.13f))
                }
                drawPath(tail, d.body2, style = Stroke(g.v(.05f), cap = StrokeCap.Round))
            }
            // body + paws
            blob(g.p(.5f, .63f), g.v(.60f), g.v(.58f), d.body, d.body2)
            for (x in listOf(.31f, .69f)) blob(g.p(x, .89f), g.v(.15f), g.v(.08f), Color(0xFFFFE0B2), Color(0xFFFFB74D))
            // ears
            drawPath(tri(g.p(.33f, .17f), g.p(.35f, .005f), g.p(.48f, .09f)), d.body2)
            drawPath(tri(g.p(.67f, .17f), g.p(.65f, .005f), g.p(.52f, .09f)), d.body2)
            drawPath(tri(g.p(.36f, .14f), g.p(.37f, .04f), g.p(.45f, .09f)), Color(0xFFF8BBD0))
            drawPath(tri(g.p(.64f, .14f), g.p(.63f, .04f), g.p(.55f, .09f)), Color(0xFFF8BBD0))
            // head
            ball(g.p(.5f, .2f), g.v(.165f), d.body, d.body2)
            // eyes look left-right with the tail
            val look = g.v(.016f) * sin(t * 2.6f)
            for (x in listOf(.44f, .56f)) {
                drawOval(Color.White, g.p(x - .035f, .14f), Size(g.v(.07f), g.v(.09f)))
                drawOval(Color(0xFF1B5E20), g.p(x - .018f, .15f) + Offset(look, 0f), Size(g.v(.036f), g.v(.07f)))
                drawCircle(Color.White, g.v(.008f), g.p(x - .006f, .165f) + Offset(look, 0f))
            }
            drawPath(tri(g.p(.485f, .235f), g.p(.515f, .235f), g.p(.5f, .255f)), Color(0xFFEC407A))
            for (side in listOf(-1f, 1f)) {
                for (dy in listOf(-.012f, .012f)) drawLine(Color(0xFF5D4037), g.p(.5f + side * .06f, .255f), g.p(.5f + side * .2f, .245f + dy * 2f), g.v(.005f))
            }
            // bow tie
            drawPath(tri(g.p(.5f, .355f), g.p(.43f, .32f), g.p(.43f, .39f)), Color(0xFFE53935))
            drawPath(tri(g.p(.5f, .355f), g.p(.57f, .32f), g.p(.57f, .39f)), Color(0xFFE53935))
            drawCircle(Color(0xFFB71C1C), g.v(.018f), g.p(.5f, .355f))
        }
        Kind.ALARM -> {
            // legs, bells, handle, hammer
            drawLine(Color(0xFF37474F), g.p(.33f, .82f), g.p(.24f, .97f), g.v(.045f), StrokeCap.Round)
            drawLine(Color(0xFF37474F), g.p(.67f, .82f), g.p(.76f, .97f), g.v(.045f), StrokeCap.Round)
            drawArc(Color(0xFF455A64), 180f, 180f, false, g.p(.34f, .04f), Size(g.v(.32f), g.v(.22f)), style = Stroke(g.v(.03f), cap = StrokeCap.Round))
            val shake = if (s.ringing) sin(t * 60f) * g.v(.025f) else 0f
            drawLine(Color(0xFF455A64), g.p(.5f, .22f), g.p(.5f, .12f) + Offset(shake, 0f), g.v(.02f), StrokeCap.Round)
            ball(g.p(.5f, .115f) + Offset(shake, 0f), g.v(.025f), Color(0xFFB0BEC5), Color(0xFF455A64))
            for ((x, rot) in listOf(.27f to -30f, .73f to 30f)) rotate(rot, g.p(x, .2f)) {
                drawArc(Brush.radialGradient(listOf(d.body, d.body2), g.p(x - .04f, .12f), g.v(.17f)), 180f, 180f, true, g.p(x - .13f, .08f), Size(g.v(.26f), g.v(.24f)))
                drawCircle(Color(0xFF455A64), g.v(.02f), g.p(x, .07f))
            }
        }
        Kind.MODERN -> {
            // floating "stand" shadow
            drawOval(Color.Black.copy(alpha = 0.15f), g.p(.2f, .93f), Size(g.v(.6f), g.v(.05f)))
        }
        Kind.ROCKET -> {
            // flickering flame
            val fl = 1f + 0.18f * sin(t * 22f) + 0.1f * sin(t * 37f)
            val base = g.p(.5f, .83f)
            val flame = { w: Float, l: Float -> Path().apply { moveTo(base.x - w, base.y); cubicTo(base.x - w, base.y + l * 0.5f, base.x, base.y + l * 0.8f, base.x, base.y + l); cubicTo(base.x, base.y + l * 0.8f, base.x + w, base.y + l * 0.5f, base.x + w, base.y); close() } }
            drawPath(flame(g.v(.1f), g.v(.16f) * fl), Brush.verticalGradient(listOf(Color(0xFFFF6D00), Color(0x00FF6D00)), base.y, base.y + g.v(.17f)))
            drawPath(flame(g.v(.055f), g.v(.1f) * fl), Color(0xFFFFEB3B))
            // fins
            drawPath(tri(g.p(.27f, .58f), g.p(.10f, .86f), g.p(.30f, .80f)), Brush.linearGradient(listOf(Color(0xFFFF5252), Color(0xFFB71C1C)), g.p(.1f, .6f), g.p(.3f, .86f)))
            drawPath(tri(g.p(.73f, .58f), g.p(.90f, .86f), g.p(.70f, .80f)), Brush.linearGradient(listOf(Color(0xFFFF5252), Color(0xFFB71C1C)), g.p(.9f, .6f), g.p(.7f, .86f)))
            // body (cylinder shading)
            val body = Path().apply {
                moveTo(g.p(.24f, .80f).x, g.p(.24f, .80f).y)
                lineTo(g.p(.24f, .30f).x, g.p(.24f, .30f).y)
                cubicTo(g.p(.24f, .14f).x, g.p(.24f, .14f).y, g.p(.4f, .04f).x, g.p(.4f, .04f).y, g.p(.5f, .0f).x, g.p(.5f, .0f).y)
                cubicTo(g.p(.6f, .04f).x, g.p(.6f, .04f).y, g.p(.76f, .14f).x, g.p(.76f, .14f).y, g.p(.76f, .30f).x, g.p(.76f, .30f).y)
                lineTo(g.p(.76f, .80f).x, g.p(.76f, .80f).y)
                close()
            }
            drawPath(body, Brush.horizontalGradient(listOf(d.body2, d.body, Color.White, d.body, d.body2), g.p(.24f, 0f).x, g.p(.76f, 0f).x))
            clipPath(body) {
                drawRect(Brush.horizontalGradient(listOf(Color(0xFFB71C1C), Color(0xFFFF5252), Color(0xFFB71C1C)), g.p(.24f, 0f).x, g.p(.76f, 0f).x), g.p(.2f, 0f), Size(g.v(.6f), g.v(.15f)))
                drawRect(Color(0xFFE53935), g.p(.2f, .71f), Size(g.v(.6f), g.v(.035f)))
            }
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF37474F), Color(0xFF90A4AE), Color(0xFF37474F)), g.p(.36f, 0f).x, g.p(.64f, 0f).x), g.p(.36f, .80f), Size(g.v(.28f), g.v(.04f)))
        }
        Kind.FLOWER -> {
            drawLine(Color(0xFF43A047), g.p(.5f, .8f), g.p(.5f, 1f), g.v(.04f))
            rotate(-35f, g.p(.4f, .93f)) { blob(g.p(.4f, .93f), g.v(.16f), g.v(.06f), Color(0xFF81C784), Color(0xFF2E7D32)) }
            rotate(35f, g.p(.6f, .91f)) { blob(g.p(.6f, .91f), g.v(.16f), g.v(.06f), Color(0xFF81C784), Color(0xFF2E7D32)) }
            val ctr = g.p(d.cx, d.cy)
            for (i in 0 until 12) {
                val ang = i * 30f + 30f
                val breathe = 1f + 0.04f * sin(t * 2f + i)
                rotate(ang, ctr) {
                    val pc = Offset(ctr.x, ctr.y - g.v(.355f))
                    val col = if (i % 2 == 0) d.body else d.body2
                    blob(pc, g.v(.15f) * breathe, g.v(.21f) * breathe, Color.White.copy(alpha = 0.9f).compositeOver(col, 0.35f), col)
                }
            }
        }
        Kind.GRANDFATHER -> {
            // tall wooden case with crown, window and pendulum
            drawRoundRect(Color.Black.copy(alpha = 0.2f), g.p(.25f, .08f), Size(g.v(.52f), g.v(.92f)), CornerRadius(g.v(.04f)))
            drawRoundRect(Brush.horizontalGradient(listOf(d.body2, d.body, d.body2), g.p(.24f, 0f).x, g.p(.76f, 0f).x), g.p(.24f, .06f), Size(g.v(.52f), g.v(.90f)), CornerRadius(g.v(.04f)))
            drawArc(Brush.horizontalGradient(listOf(d.body2, d.body, d.body2), g.p(.22f, 0f).x, g.p(.78f, 0f).x), 180f, 180f, true, g.p(.22f, .0f), Size(g.v(.56f), g.v(.16f)))
            ball(g.p(.5f, .015f), g.v(.022f), Color(0xFFFFE082), Color(0xFFB8860B))
            drawRoundRect(Color(0xFFD4AF37), g.p(.27f, .09f), Size(g.v(.46f), g.v(.84f)), CornerRadius(g.v(.03f)), style = Stroke(g.v(.006f)))
            val win = g.p(.35f, .55f)
            drawRoundRect(Color(0xFF2A160A), win, Size(g.v(.30f), g.v(.38f)), CornerRadius(g.v(.03f)))
            val pivot = g.p(.5f, .555f)
            rotate(12f * sin(t * PI.toFloat()), pivot) {
                drawLine(Color(0xFFD4AF37), pivot, pivot + Offset(0f, g.v(.28f)), g.v(.012f))
                ball(pivot + Offset(0f, g.v(.30f)), g.v(.055f), Color(0xFFFFF3B0), Color(0xFFB8860B))
            }
            drawRoundRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), win, win + Offset(g.v(.3f), g.v(.38f))), win, Size(g.v(.30f), g.v(.38f)), CornerRadius(g.v(.03f)))
            drawRect(darker(d.body2, 0.8f), g.p(.22f, .945f), Size(g.v(.56f), g.v(.05f)))
        }
        Kind.TEDDY -> {
            // arms + feet + body + head with ears
            for (x in listOf(.34f, .66f)) {
                blob(g.p(x, .95f), g.v(.2f), g.v(.1f), d.body, d.body2)
                blob(g.p(x, .955f), g.v(.1f), g.v(.05f), Color(0xFFFFE0C2), Color(0xFFD7A27A))
            }
            blob(g.p(.5f, .67f), g.v(.68f), g.v(.6f), d.body, d.body2)
            for (x in listOf(.33f, .67f)) {
                ball(g.p(x, .09f), g.v(.075f), d.body, d.body2)
                drawCircle(Color(0xFFE8B48A), g.v(.04f), g.p(x, .09f))
            }
            ball(g.p(.5f, .23f), g.v(.19f), d.body, d.body2)
            blob(g.p(.5f, .30f), g.v(.15f), g.v(.10f), Color(0xFFFFE8D2), Color(0xFFE0B48A))
            drawOval(Color(0xFF3E2723), g.p(.475f, .27f), Size(g.v(.05f), g.v(.035f)))
            for (x in listOf(.43f, .57f)) {
                drawCircle(Color(0xFF212121), g.v(.022f), g.p(x, .2f))
                drawCircle(Color.White, g.v(.007f), g.p(x - .006f, .193f))
            }
            for (x in listOf(.36f, .64f)) drawCircle(Color(0xFFFF8A80).copy(alpha = 0.45f), g.v(.03f), g.p(x, .27f))
            drawArc(Color(0xFF3E2723), 20f, 140f, false, g.p(.47f, .28f), Size(g.v(.06f), g.v(.04f)), style = Stroke(g.v(.006f), cap = StrokeCap.Round))
            // little arms hugging the clock
            for ((x, rot) in listOf(.2f to 25f, .8f to -25f)) rotate(rot, g.p(x, .62f)) { blob(g.p(x, .66f), g.v(.15f), g.v(.3f), d.body, d.body2) }
        }
        Kind.PLANET -> {
            val ctr = g.p(d.cx, d.cy)
            // twinkling stars + orbiting moon
            STAR_DOTS.forEach { (x, y, ph) ->
                val o = Offset(g.ox + (0.5f + x * 0.48f) * g.s, g.oy + (0.5f + y * 0.48f) * g.s)
                if (hypot(o.x - ctr.x, o.y - ctr.y) > g.v(.34f)) {
                    val a = 0.4f + 0.6f * ((sin(t * 2f + ph * 6f) + 1f) / 2f)
                    drawCircle(Color.White.copy(alpha = a), g.v(.005f + ph * .006f), o)
                }
            }
            val mo = ctr + Offset(cos(t * 0.6f) * g.v(.44f), sin(t * 0.6f) * g.v(.16f) - g.v(.1f))
            if (sin(t * 0.6f) < 0f) ball(mo, g.v(.04f), Color(0xFFF5F5F5), Color(0xFF9E9E9E))
            ringHalf(d, ctr, g.v(d.r), back = true)
        }
        Kind.AQUARIUM -> {
            // pebbles under the bowl
            drawOval(Color.Black.copy(alpha = 0.18f), g.p(.18f, .92f), Size(g.v(.64f), g.v(.06f)))
        }
    }
}

private fun Color.compositeOver(base: Color, amount: Float) = Color(
    base.red + (red - base.red) * amount, base.green + (green - base.green) * amount, base.blue + (blue - base.blue) * amount, 1f,
)

private fun DrawScope.ringHalf(d: ClockTheme, ctr: Offset, r: Float, back: Boolean) {
    rotate(-18f, ctr) {
        drawArc(
            Brush.horizontalGradient(listOf(d.body2, d.body, Color.White, d.body, d.body2), ctr.x - r * 1.55f, ctr.x + r * 1.55f),
            if (back) 180f else 0f, 180f, false,
            ctr - Offset(r * 1.55f, r * 0.42f), Size(r * 3.1f, r * 0.84f),
            style = Stroke(r * 0.13f),
        )
    }
}

private fun DrawScope.drawPlanetRingFront(d: ClockTheme, ctr: Offset, r: Float, t: Float) {
    ringHalf(d, ctr, r, back = false)
    val mo = ctr + Offset(cos(t * 0.6f) * r * 1.42f, sin(t * 0.6f) * r * 0.52f - r * 0.32f)
    if (sin(t * 0.6f) >= 0f) ball(mo, r * 0.13f, Color(0xFFF5F5F5), Color(0xFF9E9E9E))
}

/** Things drawn on the face itself, under the numbers. */
private fun DrawScope.drawFaceArt(d: ClockTheme, ctr: Offset, ri: Float, s: ClockState) {
    val t = s.t
    when (d.kind) {
        Kind.CLASSIC -> for (i in 0 until 12) drawArc(Color(0xFFFFE9A8).copy(alpha = 0.55f), i * 30f, 15f, true, ctr - Offset(ri, ri), Size(ri * 2, ri * 2))
        Kind.OWL -> for (row in 0..3) for (k in -3..3) {
            val o = ctr + Offset(k * ri * 0.28f + (row % 2) * ri * 0.14f, ri * (0.15f + row * 0.22f))
            drawArc(Color(0xFFD7B98E).copy(alpha = 0.5f), 0f, 180f, false, o - Offset(ri * 0.1f, ri * 0.08f), Size(ri * 0.2f, ri * 0.14f), style = Stroke(ri * 0.02f))
        }
        Kind.AQUARIUM -> {
            // seaweed
            for ((x, h) in listOf(-0.55f to 0.55f, -0.35f to 0.4f, 0.5f to 0.5f, 0.68f to 0.35f)) {
                val p = Path()
                val bx = ctr.x + x * ri
                val by = ctr.y + ri
                p.moveTo(bx, by)
                var yy = 0f
                while (yy < h) {
                    yy += 0.05f
                    p.lineTo(bx + sin(t * 2f + yy * 8f + x * 5f) * ri * 0.05f, by - yy * ri)
                }
                drawPath(p, Color(0xFF2E7D32), style = Stroke(ri * 0.05f, cap = StrokeCap.Round))
            }
            // sand
            drawOval(Color(0xFFFFE0A3), ctr + Offset(-ri * 1.1f, ri * 0.82f), Size(ri * 2.2f, ri * 0.5f))
            // fish swimming round
            for ((i, f) in listOf(Triple(0.62f, 0.45f, Color(0xFFFF7043)), Triple(0.42f, -0.35f, Color(0xFFFFEB3B)), Triple(0.75f, 0.28f, Color(0xFFF06292))).withIndex()) {
                val (rr, speed, col) = f
                val ang = t * speed + i * 2.1f
                val pos = ctr + Offset(cos(ang) * ri * rr, sin(ang) * ri * rr * 0.55f - ri * 0.05f)
                val dir = if (speed > 0) 1f else -1f
                val facing = if (-sin(ang) * dir > 0) 1f else -1f
                val fw = ri * 0.2f
                drawOval(col, pos - Offset(fw / 2, fw * 0.3f), Size(fw, fw * 0.6f))
                drawPath(tri(pos + Offset(-facing * fw * 0.45f, 0f), pos + Offset(-facing * fw * 0.8f, -fw * 0.3f), pos + Offset(-facing * fw * 0.8f, fw * 0.3f)), col)
                drawCircle(Color.Black, fw * 0.06f, pos + Offset(facing * fw * 0.25f, -fw * 0.07f))
            }
            // bubbles
            BUBBLES.forEach { (x, ph, sz) ->
                val y = 1f - ((t * 0.12f + ph) % 1f) * 2f
                drawCircle(Color.White.copy(alpha = 0.6f), ri * sz, ctr + Offset(x * ri * 0.8f, y * ri), style = Stroke(ri * 0.008f))
            }
        }
        Kind.PLANET -> {
            for (i in -4..4) {
                drawRect(
                    (if (i % 2 == 0) Color.White else Color(0xFF311B92)).copy(alpha = 0.10f),
                    Offset(ctr.x - ri, ctr.y + i * ri * 0.22f - ri * 0.06f), Size(ri * 2f, ri * 0.12f),
                )
            }
            for ((x, y, rr) in listOf(Triple(-0.4f, -0.3f, 0.09f), Triple(0.35f, 0.4f, 0.07f), Triple(0.15f, -0.55f, 0.05f))) {
                drawCircle(Color.Black.copy(alpha = 0.12f), ri * rr, ctr + Offset(x * ri, y * ri))
            }
        }
        Kind.FLOWER -> for (k in 1..3) drawCircle(Color(0xFFFFD54F).copy(alpha = 0.6f), ri * k / 3.6f, ctr, style = Stroke(ri * 0.03f))
        Kind.MODERN -> drawCircle(Color(0xFF1DE9B6).copy(alpha = 0.08f), ri * 0.6f, ctr)
        else -> {}
    }
}

/** Things drawn in front of the face (but behind nothing important). */
private fun DrawScope.drawFront(d: ClockTheme, g: G, s: ClockState) {
    when (d.kind) {
        Kind.ROCKET -> {
            // rivets round the porthole
            val ctr = g.p(d.cx, d.cy)
            val r = g.v(d.r) * 0.94f
            for (i in 0 until 10) {
                val a = rad(i * 36f + 18f)
                drawCircle(Color(0xFF607D8B), g.v(.008f), Offset(ctr.x + r * sin(a), ctr.y - r * cos(a)))
            }
        }
        Kind.AQUARIUM -> {
            // glass bowl highlight
            val ctr = g.p(d.cx, d.cy)
            val r = g.v(d.r)
            drawArc(Color.White.copy(alpha = 0.5f), 205f, 60f, false, ctr - Offset(r * 0.8f, r * 0.8f), Size(r * 1.6f, r * 1.6f), style = Stroke(r * 0.05f, cap = StrokeCap.Round))
        }
        else -> {}
    }
}

/* ---------- hands & text ---------- */

private fun handPath(c: Offset, len: Float, w: Float): Path = Path().apply {
    val tail = len * 0.16f
    moveTo(c.x - w * 0.5f, c.y + tail - w * 0.5f)
    lineTo(c.x - w * 0.36f, c.y - len + w * 0.9f)
    cubicTo(c.x - w * 0.36f, c.y - len + w * 0.2f, c.x - w * 0.1f, c.y - len, c.x, c.y - len)
    cubicTo(c.x + w * 0.1f, c.y - len, c.x + w * 0.36f, c.y - len + w * 0.2f, c.x + w * 0.36f, c.y - len + w * 0.9f)
    lineTo(c.x + w * 0.5f, c.y + tail - w * 0.5f)
    cubicTo(c.x + w * 0.5f, c.y + tail + w * 0.2f, c.x - w * 0.5f, c.y + tail + w * 0.2f, c.x - w * 0.5f, c.y + tail - w * 0.5f)
    close()
}

private fun DrawScope.drawHand(angle: Float, len: Float, w: Float, color: Color, c: Offset, ri: Float, glow: Boolean, alpha: Float) {
    rotate(angle, c) {
        val p = handPath(c, len, w)
        translate(ri * 0.02f, ri * 0.04f) { drawPath(p, Color.Black.copy(alpha = 0.22f * alpha)) }
        if (glow) drawPath(handPath(c, len * 1.05f, w * 2.2f), color.copy(alpha = 0.3f))
        // 3D: darker edge, lighter centre stripe
        drawPath(p, Brush.horizontalGradient(listOf(darker(color, 0.7f), color, darker(color, 0.85f)), c.x - w / 2, c.x + w / 2), alpha = alpha)
        drawLine(
            Color.White.copy(alpha = 0.4f * alpha),
            Offset(c.x - w * 0.12f, c.y - len * 0.12f), Offset(c.x - w * 0.12f, c.y - len * 0.8f),
            strokeWidth = w * 0.16f, cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawLabel(s: String, x: Float, y: Float, size: Float, color: Color, paint: Paint, shadow: Boolean = false) {
    paint.textSize = size
    val fm = paint.fontMetrics
    val by = y - (fm.ascent + fm.descent) / 2f
    if (shadow) {
        paint.color = Color.Black.copy(alpha = 0.22f * color.alpha).toArgb()
        drawContext.canvas.nativeCanvas.drawText(s, x + size * 0.04f, by + size * 0.06f, paint)
    }
    paint.color = color.toArgb()
    drawContext.canvas.nativeCanvas.drawText(s, x, by, paint)
}
