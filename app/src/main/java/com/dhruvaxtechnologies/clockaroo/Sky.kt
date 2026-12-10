package com.dhruvaxtechnologies.clockaroo

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class SkyKey(val h: Float, val top: Color, val bottom: Color)

private val SKY = listOf(
    SkyKey(0f, Color(0xFF0B1033), Color(0xFF1F2A68)),
    SkyKey(4.5f, Color(0xFF141A4A), Color(0xFF2E3A80)),
    SkyKey(6f, Color(0xFF5A5AB8), Color(0xFFFFA77A)),
    SkyKey(8f, Color(0xFF6EC6F5), Color(0xFFFFE3A3)),
    SkyKey(12f, Color(0xFF3FA9F5), Color(0xFFBDE8FF)),
    SkyKey(16f, Color(0xFF4F9FE6), Color(0xFFFFE0A0)),
    SkyKey(18f, Color(0xFF7B4FA0), Color(0xFFFF8A5B)),
    SkyKey(19.5f, Color(0xFF2E2A72), Color(0xFFB55A8C)),
    SkyKey(21f, Color(0xFF0E1440), Color(0xFF26306E)),
    SkyKey(24f, Color(0xFF0B1033), Color(0xFF1F2A68)),
)

private fun skyAt(h: Float): Pair<Color, Color> {
    for (i in 0 until SKY.size - 1) {
        val a = SKY[i]
        val b = SKY[i + 1]
        if (h >= a.h && h <= b.h) {
            val t = (h - a.h) / (b.h - a.h)
            return lerp(a.top, b.top, t) to lerp(a.bottom, b.bottom, t)
        }
    }
    return SKY[0].top to SKY[0].bottom
}

/** 0 at night … 1 at noon. */
fun daylight(minutes: Float): Float {
    val h = ((minutes / 60f) % 24f + 24f) % 24f
    if (h < 5f || h > 19f) return 0f
    return ((sin((h - 6f) / 12f * PI.toFloat()) + 0.25f) / 1.25f).coerceIn(0f, 1f)
}

private val STARS = Random(42).let { r -> List(55) { Triple(r.nextFloat(), r.nextFloat() * 0.62f, r.nextFloat()) } }

/**
 * Background that follows the time on the clock: sunrise, blue day, sunset, moon and stars.
 * That way children see that 8 in the morning and 8 at night look different.
 */
@Composable
fun SkyBackground(minutes: Float, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val inf = rememberInfiniteTransition(label = "sky")
    val drift by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "drift")
    val twinkle by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse), label = "tw")

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) { drawSky(minutes, drift, twinkle) }
        content()
    }
}

private fun DrawScope.drawSky(minutes: Float, drift: Float, twinkle: Float) {
    val h = ((minutes / 60f) % 24f + 24f) % 24f
    val (top, bottom) = skyAt(h)
    val w = size.width
    val ht = size.height
    drawRect(Brush.verticalGradient(listOf(top, bottom)))
    val day = daylight(minutes)
    val night = (1f - day * 2.2f).coerceIn(0f, 1f)

    // stars
    if (night > 0f) {
        STARS.forEach { (x, y, p) ->
            val a = night * (0.45f + 0.55f * ((sin((twinkle + p) * 2f * PI.toFloat()) + 1f) / 2f))
            drawCircle(Color.White.copy(alpha = a), (1.2f + p * 2.4f) * density, Offset(x * w, y * ht))
        }
    }

    // sun (6 am – 6 pm)
    if (h in 5.6f..18.4f) {
        val t = (h - 6f) / 12f
        val x = w * (0.1f + 0.8f * t)
        val y = ht * 0.6f - sin(t.coerceIn(0f, 1f) * PI.toFloat()) * ht * 0.48f
        val sr = w.coerceAtMost(ht) * 0.07f
        drawCircle(Brush.radialGradient(listOf(Color(0x66FFF3B0), Color(0x00FFF3B0)), Offset(x, y), sr * 3f), sr * 3f, Offset(x, y))
        drawCircle(Color(0xFFFFE066), sr, Offset(x, y))
        drawCircle(Color(0xFFFFF7C2), sr * 0.65f, Offset(x - sr * 0.15f, y - sr * 0.15f))
    }

    // moon (6 pm – 6 am)
    val nh = (h - 18f + 24f) % 24f
    if (nh <= 12.4f) {
        val t = nh / 12f
        val x = w * (0.1f + 0.8f * t)
        val y = ht * 0.6f - sin(t.coerceIn(0f, 1f) * PI.toFloat()) * ht * 0.45f
        val mr = w.coerceAtMost(ht) * 0.055f
        val moonA = (1f - day * 1.5f).coerceIn(0f, 1f)
        drawCircle(Color(0xFFFFF8E1).copy(alpha = moonA), mr, Offset(x, y))
        drawCircle(top.copy(alpha = moonA), mr * 0.85f, Offset(x + mr * 0.45f, y - mr * 0.2f))
    }

    // clouds
    if (day > 0.15f) {
        val ca = (day * 0.9f).coerceAtMost(0.85f)
        listOf(Triple(0.0f, 0.16f, 1f), Triple(0.45f, 0.28f, 0.75f), Triple(0.8f, 0.1f, 0.6f)).forEach { (base, yy, s) ->
            val x = (((base + drift * (0.6f + s * 0.4f)) % 1.4f) - 0.2f) * w
            val y = yy * ht
            val cr = w.coerceAtMost(ht) * 0.05f * s
            val col = Color.White.copy(alpha = ca)
            drawCircle(col, cr * 1.2f, Offset(x, y))
            drawCircle(col, cr, Offset(x - cr * 1.3f, y + cr * 0.3f))
            drawCircle(col, cr, Offset(x + cr * 1.3f, y + cr * 0.3f))
            drawCircle(col, cr * 0.9f, Offset(x + cr * 0.4f, y - cr * 0.6f))
        }
    }

    // rolling hills
    val back = lerp(Color(0xFF1C3A4A), Color(0xFF8FD07F), day)
    val front = lerp(Color(0xFF13302C), Color(0xFF4CAF50), day)
    val p1 = Path().apply {
        moveTo(0f, ht * 0.86f)
        cubicTo(w * 0.25f, ht * 0.78f, w * 0.45f, ht * 0.9f, w * 0.7f, ht * 0.82f)
        cubicTo(w * 0.85f, ht * 0.78f, w * 0.95f, ht * 0.8f, w, ht * 0.83f)
        lineTo(w, ht); lineTo(0f, ht); close()
    }
    drawPath(p1, back)
    val p2 = Path().apply {
        moveTo(0f, ht * 0.92f)
        cubicTo(w * 0.3f, ht * 0.86f, w * 0.6f, ht * 0.97f, w, ht * 0.9f)
        lineTo(w, ht); lineTo(0f, ht); close()
    }
    drawPath(p2, front)
}
