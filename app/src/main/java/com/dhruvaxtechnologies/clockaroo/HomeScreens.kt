package com.dhruvaxtechnologies.clockaroo

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalTime

/** Current time, updated every second. */
@Composable
fun rememberNow(): State<LocalTime> = produceState(LocalTime.now()) {
    while (true) {
        value = LocalTime.now()
        delay(1000L - (System.currentTimeMillis() % 1000L))
    }
}

fun LocalTime.minutesOfDay(): Int = hour * 60 + minute

/** Index of a clock design that changes every few seconds (for the home hero and mascot). */
@Composable
fun rememberRotatingDesign(everyMs: Long = 3500L): State<Int> {
    val app = LocalDepsOrNull.current?.app
    return produceState(0) {
        while (true) {
            delay(everyMs)
            val avail = THEMES.indices.filter { app?.themeAvailable(it) ?: true }
            val pool = if (avail.size > 1) avail else THEMES.indices.toList()
            value = pool[(pool.indexOf(value) + 1) % pool.size]
        }
    }
}

/** Gradient, chunky app title. */
@Composable
fun AppTitle(size: Int = 40) {
    Text(
        stringResource(R.string.app_name),
        style = TextStyle(
            brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFFF59D), Color(0xFFFFC107))),
            fontSize = size.sp, fontWeight = FontWeight.Black,
            shadow = Shadow(Color(0xFF5B3BEF).copy(alpha = 0.7f), Offset(0f, 6f), 2f),
        ),
    )
}

/* ---------------- first launch: language ---------------- */

@Composable
fun LanguageScreen(onPicked: (String) -> Unit) {
    val now by rememberNow()
    SkyBackground(now.minutesOfDay().toFloat()) {
        FloatingBalloons()
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(120)
            AppTitle()
            Spacer(Modifier.height(6.dp))
            Text(
                "🌐 Choose language · भाषा चुनें · ಭಾಷೆ ಆಯ್ಕೆಮಾಡಿ · Elige idioma · Choisir la langue · 选择语言 · 言語 · اختر اللغة",
                color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, style = Outline,
            )
            Spacer(Modifier.height(16.dp))
            val palette = listOf(Grape3D, Orange3D, Pink3D, Mint3D, Blue3D, Purple3D, Red3D)
            AppLang.entries.chunked(2).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEachIndexed { c, l ->
                        Press3D({ onPicked(l.code) }, Modifier.weight(1f).padding(vertical = 6.dp), palette[(r * 2 + c) % palette.size], contentAlignment = Alignment.CenterStart) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Brush.radialGradient(listOf(Color.White, Color(0xFFE8E0FF)))),
                                    contentAlignment = Alignment.Center,
                                ) { Text(l.sample, fontSize = 19.sp, fontWeight = FontWeight.Black, color = Ink) }
                                Spacer(Modifier.width(10.dp))
                                Text(l.nativeName, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, style = Outline, maxLines = 1)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/* ---------------- first launch: age ---------------- */

@Composable
fun AgeScreen(onPicked: (Int) -> Unit) {
    val now by rememberNow()
    SkyBackground(now.minutesOfDay().toFloat()) {
        FloatingBalloons()
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(100)
            Text(stringResource(R.string.age_title), color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, style = Outline)
            Spacer(Modifier.height(16.dp))
            val items = listOf(
                Triple("🐣", R.string.age_little, R.string.age_little_desc),
                Triple("🐥", R.string.age_middle, R.string.age_middle_desc),
                Triple("🦉", R.string.age_big, R.string.age_big_desc),
            )
            val colors = listOf(Orange3D, Mint3D, Grape3D)
            items.forEachIndexed { i, (e, t, s) ->
                BigCard(e, stringResource(t), stringResource(s), colors[i], { onPicked(i) }, Modifier.fillMaxWidth().padding(vertical = 7.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.age_note), color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, textAlign = TextAlign.Center, style = Outline)
        }
    }
}

/* ---------------- mascot: a bouncing live clock that keeps changing its look ---------------- */

@Composable
fun Mascot(sizeDp: Int) {
    val inf = rememberInfiniteTransition(label = "mascot")
    val wob by inf.animateFloat(-6f, 6f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "w")
    val bob by inf.animateFloat(0f, -10f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "b")
    val now by rememberNow()
    val design by rememberRotatingDesign()
    AnalogClock(
        totalMinutes = now.minutesOfDay(), theme = THEMES[design],
        modifier = Modifier
            .size(sizeDp.dp)
            .graphicsLayer { rotationZ = wob; translationY = bob * density },
        compact = true, touchable = false,
    )
}

/* ---------------- home ---------------- */

@Composable
fun HomeScreen(
    onPlay: () -> Unit,
    onReal: () -> Unit,
    onChallenges: () -> Unit,
    onDaily: () -> Unit,
    onThemes: () -> Unit,
    onStickers: () -> Unit,
    onAlarm: () -> Unit,
    onParents: () -> Unit,
) {
    val d = deps()
    val app = d.app
    val now by rememberNow()
    val full = app.isFull
    val design by rememberRotatingDesign()
    SkyBackground(now.minutesOfDay().toFloat()) {
        FloatingBalloons()
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StarChip(app.stars)
                Spacer(Modifier.weight(1f))
                Press3D(onParents, colors = listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.3f)), shape = RoundedCornerShape(18.dp), depth = 4.dp) {
                    Text("👪 " + stringResource(R.string.home_parents), Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black, style = Outline)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        AppTitle(44)
                        Text(
                            stringResource(R.string.now_is) + " " + TimeWords.digital(now.minutesOfDay()) + " " +
                                stringResource(if (TimeWords.isAm(now.minutesOfDay())) R.string.am else R.string.pm) +
                                "  " + TimeWords.periodEmoji(now.minutesOfDay()),
                            color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, style = Outline,
                        )
                    }
                }
                // HERO: big, bold "Play with the clock" with a live 3D clock
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Press3D(onPlay, Modifier.fillMaxWidth().height(196.dp), listOf(Color(0xFFFFD36E), Color(0xFFFF6A00)), RoundedCornerShape(34.dp), depth = 9.dp, contentAlignment = Alignment.CenterStart) {
                        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.home_play), color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Black,
                                    lineHeight = 34.sp, style = Outline,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(stringResource(R.string.home_play_desc), color = Color.White.copy(alpha = 0.95f), fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "▶ " + stringResource(R.string.home_play_go),
                                    Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color.White)
                                        .padding(horizontal = 16.dp, vertical = 7.dp),
                                    color = Color(0xFFE65100), fontSize = 16.sp, fontWeight = FontWeight.Black,
                                )
                            }
                            AnalogClock(
                                totalMinutes = now.minutesOfDay(), theme = THEMES[design], modifier = Modifier.size(150.dp),
                                compact = true, touchable = false,
                            )
                        }
                    }
                }
                item {
                    BigCard("🏆", stringResource(R.string.home_challenges), null, Grape3D, onChallenges, locked = !full)
                }
                item {
                    BigCard(
                        "🌟", stringResource(R.string.home_daily),
                        listOfNotNull(
                            if (app.dailyDone) stringResource(R.string.home_daily_done) else null,
                            if (app.currentStreak >= 2) "🔥 " + stringResource(R.string.streak_days, app.currentStreak) else null,
                        ).joinToString("\n").ifEmpty { null },
                        Pink3D, onDaily, locked = !full,
                        badge = if (!app.dailyDone) "+3 ⭐" else "✔",
                    )
                }
                item { BigCard("⏱️", stringResource(R.string.home_real), null, Mint3D, onReal, locked = !full) }
                item { BigCard("⏰", stringResource(R.string.home_alarm), null, Red3D, onAlarm, locked = !full) }
                item { BigCard("🎨", stringResource(R.string.home_themes), "✨ ${THEMES.size}", Blue3D, onThemes, locked = !full) }
                item {
                    BigCard(
                        "📒", stringResource(R.string.home_stickers),
                        stringResource(R.string.stickers_count, app.stickers.size, STICKERS.size),
                        Purple3D, onStickers, locked = !full,
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    // Kept deliberately small and light, as asked.
                    val trial = when {
                        app.unlocked -> ""
                        app.trialDaysLeft() > 0 -> stringResource(R.string.trial_days_left, app.trialDaysLeft())
                        else -> stringResource(R.string.trial_ended)
                    }
                    Text(trial, Modifier.fillMaxWidth().padding(top = 4.dp), color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
