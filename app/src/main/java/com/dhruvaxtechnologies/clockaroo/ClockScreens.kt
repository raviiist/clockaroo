package com.dhruvaxtechnologies.clockaroo

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime
import java.util.Locale
import kotlin.random.Random

/** Clock on a glowing stage on top (or left in landscape), info panel below (or right). */
@Composable
fun ClockAndPanel(
    modifier: Modifier,
    clock: @Composable (Modifier) -> Unit,
    panel: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val landscape = maxWidth > maxHeight
        if (landscape) {
            val s = minOf(maxHeight * 0.96f, maxWidth * 0.52f)
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                ClockStage(Modifier.size(s).padding(6.dp)) { clock(Modifier.fillMaxSize()) }
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = panel,
                )
            }
        } else {
            val s = minOf(maxWidth * 0.96f, maxHeight * 0.6f)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                ClockStage(Modifier.size(s)) { clock(Modifier.fillMaxSize()) }
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = panel,
                )
            }
        }
    }
}

/** LED-style digital clock with each digit in its own glowing tile, so children connect it to the analog clock. */
@Composable
fun DigitalClock(time: Int, seconds: Int? = null, big: Boolean = true) {
    val am = TimeWords.isAm(time)
    val text = TimeWords.digital(time) + (seconds?.let { String.format(Locale.US, ":%02d", it) } ?: "")
    val fs = if (big) 40.sp else 27.sp
    // digits always read left-to-right, even in Arabic
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Press3D(null, colors = listOf(Color(0xFF3A2F6B), Color(0xFF15102E)), shape = RoundedCornerShape(20.dp), depth = 5.dp) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            text.forEach { ch ->
                if (ch == ':') {
                    Text(":", color = Color(0xFF7CFFCB), fontSize = fs, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                } else {
                    Box(
                        Modifier
                            .padding(horizontal = 2.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF2B2353), Color(0xFF0C0920))))
                            .padding(horizontal = 4.dp),
                    ) {
                        Text(
                            "$ch", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = fs,
                            style = TextStyle(color = Color(0xFF7CFFCB), shadow = Shadow(Color(0xFF00E5A0), Offset.Zero, 18f)),
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(if (am) R.string.am else R.string.pm),
                color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = if (big) 18.sp else 14.sp,
            )
        }
    }    }
}

@Composable
fun TimePanel(time: Int, seconds: Int? = null) {
    val app = deps().app
    SoftCard(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            DigitalClock(time, seconds)
            Spacer(Modifier.height(10.dp))
            Text(
                TimeWords.phrase(app.langCode, time), color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center, lineHeight = 31.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                TimeWords.periodEmoji(time) + " " + stringResource(TimeWords.periodRes(time)),
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFEDE7FF))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                color = Grape, fontSize = 16.sp, fontWeight = FontWeight.Black,
            )
        }
    }
}

/* ---------------- free play ---------------- */

@Composable
fun PlayClockScreen(onBack: () -> Unit) {
    val d = deps()
    val app = d.app
    var themeI by rememberSaveable { mutableIntStateOf(app.themeForVisit()) }
    var time by rememberSaveable { mutableIntStateOf(LocalTime.now().minutesOfDay()) }
    val theme = THEMES[themeI.coerceIn(0, THEMES.lastIndex)]
    val res = LocalContext.current.resources
    fun say() {
        if (app.voice) d.speaker.speak(TimeWords.phrase(app.langCode, time) + ", " + res.getString(TimeWords.periodRes(time)))
    }

    SkyBackground(time.toFloat()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar(theme.emoji + " " + stringResource(theme.nameRes), onBack) { StarChip(app.stars) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToggleChip("Ⅻ " + stringResource(R.string.roman), app.showRoman) { app.showRoman = !app.showRoman }
                ToggleChip("🎨 " + stringResource(R.string.zones), app.showZones) { app.showZones = !app.showZones }
                ToggleChip("60 " + stringResource(R.string.minute_numbers), app.showMinuteNums) { app.showMinuteNums = !app.showMinuteNums }
            }
            ClockAndPanel(
                Modifier.weight(1f).padding(top = 4.dp),
                clock = { m ->
                    AnalogClock(
                        totalMinutes = time,
                        theme = theme,
                        modifier = m,
                        onTimeChange = { time = it },
                        snapStep = 1, // every single minute, with a tick
                        showRoman = app.showRoman,
                        showZones = app.showZones,
                        showMinuteNumbers = app.showMinuteNums,
                        onDragEnd = { say() },
                        onNumberTap = { n -> if (app.voice) d.speaker.speak("$n") },
                    )
                },
                panel = {
                    TimePanel(time)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RoundAction("➖", Blue3D) { time = TimeWords.norm(time - 1); d.sounds.minuteTick(time); say() }
                        RoundAction("🔊", Orange3D) { say() }
                        RoundAction("➕", Blue3D) { time = TimeWords.norm(time + 1); d.sounds.minuteTick(time); say() }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RoundAction("🎲", Pink3D) { time = Random.nextInt(1440); say() }
                        RoundAction(if (TimeWords.isAm(time)) "🌙" else "☀️", Grape3D) { time = (time + 720) % 1440 }
                        RoundAction("🎨", Mint3D) { themeI = app.nextTheme(themeI); app.themeIndex = themeI }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.hands_hint), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, style = Outline)
                    Spacer(Modifier.height(16.dp))
                },
            )
        }
    }
}

@Composable
fun RoundAction(emoji: String, colors: List<Color> = White3D, onClick: () -> Unit) {
    Press3D(onClick, Modifier.size(54.dp), colors, CircleShape, depth = 5.dp) {
        Text(emoji, fontSize = 24.sp)
    }
}

/* ---------------- real clock ---------------- */

@Composable
fun RealClockScreen(onBack: () -> Unit) {
    val d = deps()
    val app = d.app
    val now by rememberNow()
    val time = now.minutesOfDay()
    var themeI by rememberSaveable { mutableIntStateOf(if (app.themeAvailable(app.themeIndex)) app.themeIndex else 0) }
    val theme = THEMES[themeI]
    val res = LocalContext.current.resources
    SkyBackground(time.toFloat()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar("⏱️ " + stringResource(R.string.home_real), onBack) { StarChip(app.stars) }
            ClockAndPanel(
                Modifier.weight(1f),
                clock = { m ->
                    AnalogClock(
                        totalMinutes = time, theme = theme, modifier = m,
                        showRoman = app.showRoman, showZones = false, showMinuteNumbers = app.showMinuteNums,
                        secondHand = true, live = true,
                        onNumberTap = { n -> if (app.voice) d.speaker.speak("$n") },
                    )
                },
                panel = {
                    TimePanel(time, now.second)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RoundAction("🔊", Orange3D) {
                            d.speaker.speak(TimeWords.phrase(app.langCode, time) + ", " + res.getString(TimeWords.periodRes(time)))
                        }
                        RoundAction("🎨", Mint3D) { themeI = app.nextTheme(themeI) }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.real_hint), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, style = Outline)
                    Spacer(Modifier.height(16.dp))
                },
            )
        }
    }
}

/* ---------------- clock styles ---------------- */

@Composable
fun ThemesScreen(onBack: () -> Unit) {
    val d = deps()
    val app = d.app
    val now by rememberNow()
    SkyBackground(now.minutesOfDay().toFloat()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar("🎨 " + stringResource(R.string.themes_title), onBack) { StarChip(app.stars) }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        ToggleChip("🔄 " + stringResource(R.string.themes_auto), app.autoTheme) { app.autoTheme = !app.autoTheme }
                    }
                }
                itemsIndexed(THEMES) { i, th ->
                    val available = app.themeAvailable(i)
                    val selected = app.themeIndex == i
                    Press3D(
                        { if (available) app.themeIndex = i else d.sounds.oops() },
                        colors = if (selected) listOf(Color(0xFFFFFDE7), Color(0xFFFFE082)) else White3D,
                        shape = RoundedCornerShape(26.dp),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                                AnalogClock(
                                    totalMinutes = now.minutesOfDay(), theme = th, modifier = Modifier.fillMaxSize(),
                                    compact = true, touchable = false,
                                )
                                if (!available) {
                                    Box(
                                        Modifier
                                            .fillMaxSize(0.6f)
                                            .shadow(6.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center,
                                    ) { Text("🔒", fontSize = 34.sp) }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(th.emoji + " " + stringResource(th.nameRes), color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp, textAlign = TextAlign.Center)
                            val sub = when {
                                selected -> "✔"
                                !available && app.stars < th.starsNeeded -> stringResource(R.string.themes_need, th.starsNeeded)
                                !available -> stringResource(R.string.locked)
                                th.secondHand != null -> "⏱ " + stringResource(R.string.themes_seconds)
                                else -> " "
                            }
                            Text(sub, color = Grape, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- sticker book ---------------- */

@Composable
fun StickersScreen(onBack: () -> Unit) {
    val app = deps().app
    val have = app.stickers
    val now by rememberNow()
    SkyBackground(now.minutesOfDay().toFloat()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar("📒 " + stringResource(R.string.stickers_title), onBack) { StarChip(app.stars) }
            Text(
                stringResource(R.string.stickers_count, have.size, STICKERS.size),
                Modifier.fillMaxWidth(), color = Color.White, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, style = Outline,
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(86.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(STICKERS) { i, s ->
                    val got = i in have
                    Press3D(null, Modifier.aspectRatio(1f), if (got) White3D else listOf(Color.White.copy(alpha = 0.3f), Color.White.copy(alpha = 0.15f)), CircleShape, depth = 5.dp) {
                        Text(if (got) s else "?", fontSize = if (got) 40.sp else 30.sp, color = Color.White, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
