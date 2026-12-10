package com.dhruvaxtechnologies.clockaroo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin
import kotlin.random.Random

val Ink = Color(0xFF2B2250)
val Grape = Color(0xFF6C4BFF)
val Mint = Color(0xFF00C9A7)
val Coral = Color(0xFFFF6B6B)
val Sun = Color(0xFFFFB020)

val Orange3D = listOf(Color(0xFFFFC14D), Color(0xFFFF7A00))
val Grape3D = listOf(Color(0xFFA48BFF), Color(0xFF5B3BEF))
val Mint3D = listOf(Color(0xFF5FF0CF), Color(0xFF00A884))
val Pink3D = listOf(Color(0xFFFF9EC9), Color(0xFFE91E63))
val Blue3D = listOf(Color(0xFF7CC4FF), Color(0xFF1E6FE0))
val Purple3D = listOf(Color(0xFFD79CF0), Color(0xFF8E24AA))
val Red3D = listOf(Color(0xFFFF8A80), Color(0xFFE53935))
val White3D = listOf(Color.White, Color(0xFFEDE7FF))

class Deps(
    val app: AppState,
    val speaker: Speaker,
    val sounds: Sounds,
    val billing: Billing,
    val activity: MainActivity,
)

val LocalDepsOrNull = staticCompositionLocalOf<Deps?> { null }

@Composable
fun deps(): Deps = LocalDepsOrNull.current ?: error("Deps not provided")

val Outline = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.3f), Offset(0f, 4f), 8f))

fun shade(c: Color, f: Float = 0.7f) = Color(c.red * f, c.green * f, c.blue * f, c.alpha)

/**
 * Chunky 3D surface: a darker "lip" underneath and a glossy top that sinks when pressed.
 * Used for every button and card so the whole app feels like soft toy plastic.
 */
@Composable
fun Press3D(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    colors: List<Color> = Grape3D,
    shape: Shape = RoundedCornerShape(26.dp),
    depth: Dp = 6.dp,
    enabled: Boolean = true,
    sound: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val d = LocalDepsOrNull.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed) depth * 0.75f else 0.dp, spring(dampingRatio = 0.5f, stiffness = 900f), label = "sink")
    val cols = if (enabled) colors else listOf(Color(0xFFCFCFCF), Color(0xFF9E9E9E))
    val lip = shade(cols.last(), 0.68f)
    val click = if (onClick != null) Modifier.clickable(interactionSource = src, indication = null, enabled = enabled) {
        if (sound) d?.sounds?.pop()
        onClick()
    } else Modifier
    Box(modifier.then(click), propagateMinConstraints = true) {
        // lip + soft floor shadow
        Box(
            Modifier
                .matchParentSize()
                .padding(top = depth)
                .shadow(8.dp, shape)
                .clip(shape)
                .background(lip)
        )
        Box(
            Modifier
                .padding(bottom = depth)
                .offset(y = sink)
                .clip(shape)
                .background(Brush.verticalGradient(cols))
                .drawBehind {
                    // glossy highlight on the top half
                    drawRect(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.0f)), 0f, size.height * 0.55f),
                        size = Size(size.width, size.height * 0.55f),
                    )
                },
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

/** Old name kept: every tappable thing bounces + pops. */
@Composable
fun Bouncy(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    sound: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val d = LocalDepsOrNull.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed) 3.dp else 0.dp, spring(dampingRatio = 0.45f, stiffness = 900f), label = "press")
    Box(
        modifier
            .offset(y = sink)
            .clickable(interactionSource = src, indication = null, enabled = enabled) {
                if (sound) d?.sounds?.pop()
                onClick()
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun BigCard(
    emoji: String,
    title: String,
    subtitle: String?,
    colors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    badge: String? = null,
) {
    val cols = if (colors.size >= 2) listOf(colors.first().let { Color(minOf(1f, it.red + .12f), minOf(1f, it.green + .12f), minOf(1f, it.blue + .12f)) }, colors.last()) else colors
    Press3D(onClick, modifier.heightIn(min = 132.dp), cols, RoundedCornerShape(28.dp), depth = 7.dp, contentAlignment = Alignment.TopStart) {
        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            Column {
                Text(emoji, fontSize = 46.sp, style = Outline)
                Spacer(Modifier.height(6.dp))
                Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, lineHeight = 22.sp, style = Outline)
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (locked) Text("🔒", Modifier.align(Alignment.TopEnd), fontSize = 22.sp)
            if (badge != null && !locked) {
                Text(
                    badge,
                    Modifier
                        .align(Alignment.TopEnd)
                        .shadow(4.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
fun TopBar(title: String, onBack: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Press3D(onBack, Modifier.size(52.dp), White3D, CircleShape, depth = 5.dp) {
            Text(if (LocalLayoutDirection.current == LayoutDirection.Rtl) "›" else "‹", fontSize = 38.sp, color = Grape, fontWeight = FontWeight.Black, modifier = Modifier.offset(y = (-4).dp))
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            Text(
                title,
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.10f))))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black,
                maxLines = 1, overflow = TextOverflow.Ellipsis, style = Outline,
            )
        }
        Spacer(Modifier.width(8.dp))
        trailing()
    }
}

@Composable
fun StarChip(stars: Int) {
    Press3D(null, colors = listOf(Color(0xFFFFF3B0), Color(0xFFFFC107)), shape = RoundedCornerShape(20.dp), depth = 4.dp) {
        Text("⭐ $stars", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = Color(0xFF5D3A00), fontWeight = FontWeight.Black, fontSize = 17.sp)
    }
}

@Composable
fun ToggleChip(label: String, on: Boolean, onClick: () -> Unit) {
    Press3D(onClick, colors = if (on) White3D else listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.25f)), shape = RoundedCornerShape(18.dp), depth = 4.dp) {
        Text(
            (if (on) "✓ " else "") + label, Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            color = if (on) Grape else Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp,
        )
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Color> = Grape3D,
    enabled: Boolean = true,
    height: Dp = 58.dp,
    fontSize: Int = 20,
) {
    Press3D(onClick, modifier.height(height), colors, RoundedCornerShape(height / 2), depth = 6.dp, enabled = enabled) {
        Text(
            text, Modifier.padding(horizontal = 22.dp), color = Color.White, fontSize = fontSize.sp, fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center, style = Outline, maxLines = 1,
        )
    }
}

/** Glassy white card with a 3D lip, for prompts and info. */
@Composable
fun SoftCard(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Press3D(null, modifier, listOf(Color.White, Color(0xFFF1ECFF)), RoundedCornerShape(26.dp), depth = 6.dp) {
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center, content = content)
    }
}

/** Shake used for gentle "try again" feedback. */
suspend fun Animatable<Float, AnimationVector1D>.shake() {
    for (v in listOf(18f, -16f, 12f, -8f, 4f, 0f)) animateTo(v, tween(45))
}

/** Soft halo + floor shadow that makes a clock look like it sits on a stage. */
@Composable
fun ClockStage(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val c = center
            val r = size.minDimension / 2f
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0f)), c, r * 1.05f), r * 1.05f, c)
            drawOval(
                Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent), Offset(c.x, c.y + r * 0.95f), r * 0.7f),
                Offset(c.x - r * 0.7f, c.y + r * 0.86f), Size(r * 1.4f, r * 0.18f),
            )
        }
        content()
    }
}

/* ---------------- floating balloons (home decoration) ---------------- */

private val BALLOON_COLORS = listOf(Color(0xFFFF5252), Color(0xFFFFD740), Color(0xFF69F0AE), Color(0xFF40C4FF), Color(0xFFE040FB), Color(0xFFFF9100))
private val BALLOONS = Random(5).let { r -> List(7) { Triple(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 0.6f) } }

@Composable
fun FloatingBalloons(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "balloons")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(40_000, easing = LinearEasing)), label = "t")
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val br = minOf(w, h) * 0.045f
        BALLOONS.forEachIndexed { i, (x0, ph, sp) ->
            val y = h * (1.15f - ((t * sp + ph) % 1f) * 1.4f)
            val x = w * x0 + sin((t * 40f + i) * 1.3f) * br * 0.8f
            val col = BALLOON_COLORS[i % BALLOON_COLORS.size]
            val s = br * (0.8f + 0.4f * (i % 3) / 2f)
            drawLine(Color.White.copy(alpha = 0.5f), Offset(x, y + s * 1.2f), Offset(x + sin(t * 30f + i) * s * 0.3f, y + s * 3.2f), s * 0.06f)
            drawOval(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f), col, shade(col, 0.75f)), Offset(x - s * 0.35f, y - s * 0.45f), s * 1.6f),
                Offset(x - s, y - s * 1.2f), Size(s * 2f, s * 2.4f), alpha = 0.85f,
            )
        }
    }
}

/* ---------------- confetti ---------------- */

private class Bit(val x0: Float, val vx: Float, val vy: Float, val size: Float, val rot: Float, val spin: Float, val color: Color)

private val CONFETTI_COLORS = listOf(Color(0xFFFF5252), Color(0xFFFFD740), Color(0xFF69F0AE), Color(0xFF40C4FF), Color(0xFFE040FB), Color(0xFFFF6E40))

@Composable
fun ConfettiBurst(trigger: Int, modifier: Modifier = Modifier) {
    var t by remember { mutableFloatStateOf(-1f) }
    val bits = remember(trigger) {
        List(if (trigger == 0) 0 else 120) {
            Bit(
                0.5f + (Random.nextFloat() - 0.5f) * 0.3f,
                (Random.nextFloat() - 0.5f) * 1.1f,
                -0.5f - Random.nextFloat() * 0.9f,
                0.012f + Random.nextFloat() * 0.016f,
                Random.nextFloat() * 360f,
                (Random.nextFloat() - 0.5f) * 720f,
                CONFETTI_COLORS.random(),
            )
        }
    }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            t = (now - start) / 1e9f
            if (t > 2.6f) {
                t = -1f; break
            }
        }
    }
    Canvas(modifier.fillMaxSize()) {
        if (t < 0f) return@Canvas
        val w = size.width
        val h = size.height
        val fade = (1f - t / 2.6f).coerceIn(0f, 1f)
        bits.forEach { b ->
            val x = b.x0 * w + b.vx * t * w
            val y = h * 0.42f + (b.vy * t + 0.95f * t * t) * h
            val s = b.size * w
            rotate(b.rot + b.spin * t, Offset(x, y)) {
                drawRect(b.color.copy(alpha = fade), Offset(x - s / 2f, y - s / 4f), Size(s, s / 2f))
            }
        }
    }
}
