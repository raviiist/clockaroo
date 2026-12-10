package com.dhruvaxtechnologies.clockaroo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

enum class ChallengeType(val emoji: String, val titleRes: Int, val descRes: Int, val minAge: Int, val colors: List<Color>) {
    SET("🎯", R.string.ch_set, R.string.ch_set_desc, 0, listOf(Color(0xFFFF7A00), Color(0xFFFFB020))),
    READ("👀", R.string.ch_read, R.string.ch_read_desc, 0, listOf(Color(0xFF6C4BFF), Color(0xFF9B6BFF))),
    MATCH("🔍", R.string.ch_match, R.string.ch_match_desc, 0, listOf(Color(0xFF00897B), Color(0xFF00C9A7))),
    MYDAY("🏠", R.string.ch_myday, R.string.ch_myday_desc, 0, listOf(Color(0xFFE91E63), Color(0xFFFF7BC0))),
    FIX("🔧", R.string.ch_fix, R.string.ch_fix_desc, 0, listOf(Color(0xFF1E88E5), Color(0xFF42A5F5))),
    HOWLONG("⏳", R.string.ch_howlong, R.string.ch_howlong_desc, 1, listOf(Color(0xFF8E24AA), Color(0xFFBA68C8))),
    SPEED("⚡", R.string.ch_speed, R.string.ch_speed_desc, 0, listOf(Color(0xFFF4511E), Color(0xFFFF8A65))),
}

data class Question(
    val type: ChallengeType,
    val target: Int,
    val start: Int,
    val options: List<Int> = emptyList(),
    val routine: Routine? = null,
    val duration: Int = 0,
)

/* ---------------- question maker ---------------- */

object Questions {
    /** Minute step used in challenges: 4–5 yrs o'clock & half past, 6 yrs 5-minute steps, 7–8 yrs any minute. */
    fun step(age: Int) = when (age) {
        0 -> 30
        1 -> 5
        else -> 1
    }

    private fun valid(t: Int, age: Int): Boolean = (t % 60) % step(age) == 0

    fun randomTime(age: Int): Int {
        val st = step(age)
        val h = Random.nextInt(12)
        val m = Random.nextInt(60 / st) * st
        return h * 60 + m + if (Random.nextBoolean()) 720 else 0
    }

    private fun roundTo(t: Int, st: Int): Int = TimeWords.norm(((t + st / 2) / st) * st)

    /** Wrong answers children typically give: hour off by one, hands mixed up, mirrored minute. */
    fun distractors(target: Int, age: Int, n: Int = 2): List<Int> {
        val t = target % 720
        val half = (target / 720) * 720
        val h = t / 60
        val m = t % 60
        val cands = mutableListOf(
            ((h + 1) % 12) * 60 + m,
            ((h + 11) % 12) * 60 + m,
            h * 60 + (60 - m) % 60,
            ((m / 5) % 12) * 60 + (h * 5) % 60,
            h * 60 + (m + 30) % 60,
            h * 60 + (m + 15) % 60,
            h * 60 + (m + 45) % 60,
            ((h + 1) % 12) * 60 + (m + 30) % 60,
        ).filter { valid(it, age) && it != t }.distinct().shuffled().toMutableList()
        var guard = 0
        while (cands.size < n && guard++ < 50) {
            val r = randomTime(age) % 720
            if (r != t && r !in cands) cands.add(r)
        }
        return cands.take(n).map { it + half }
    }

    fun make(type: ChallengeType, age: Int, app: AppState): Question {
        val st = step(age)
        return when (type) {
            ChallengeType.SET -> {
                val t = randomTime(age)
                val half = (t / 720) * 720
                Question(type, t, half + if (t % 720 == 0) 180 else 0)
            }
            ChallengeType.FIX -> {
                val t = randomTime(age)
                val offs = listOf(60, -60, 30, -30, 120, 180, 15, -15, 45).filter { it % st == 0 }
                Question(type, t, TimeWords.norm(t + offs.random()))
            }
            ChallengeType.MYDAY -> {
                val r = Routine.entries.random()
                val t = roundTo(app.routineTime(r), st)
                val half = (t / 720) * 720
                Question(type, t, half + if (t % 720 == 0) 180 else 0, routine = r)
            }
            ChallengeType.READ, ChallengeType.SPEED, ChallengeType.MATCH -> {
                val t = randomTime(age)
                Question(type, t, t, (distractors(t, age) + t).shuffled())
            }
            ChallengeType.HOWLONG -> {
                val durs = if (age <= 1) listOf(15, 30, 45, 60) else listOf(10, 15, 20, 25, 30, 35, 40, 45, 50, 60, 90)
                val dur = durs.random()
                val s = randomTime(age.coerceAtLeast(1)).let { roundTo(it, 5) }
                val t = TimeWords.norm(s + dur)
                val stepWrong = if (age <= 1) 15 else 5
                val wrong = listOf(t + stepWrong, t - stepWrong, t + 60, s - dur, t - 60)
                    .map { TimeWords.norm(it) }.filter { it % 720 != t % 720 }.distinct().shuffled().take(2)
                Question(type, t, s, (wrong + t).shuffled(), duration = dur)
            }
        }
    }
}

/* ---------------- list of challenges ---------------- */

@Composable
fun ChallengesScreen(onBack: () -> Unit, onStart: (ChallengeType) -> Unit) {
    val app = deps().app
    val now by rememberNow()
    val age = app.age.coerceAtLeast(0)
    SkyBackground(now.minutesOfDay().toFloat()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar("🏆 " + stringResource(R.string.home_challenges), onBack) { StarChip(app.stars) }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(ChallengeType.entries.filter { age >= it.minAge }) { t ->
                    val best = app.best(t)
                    BigCard(
                        t.emoji, stringResource(t.titleRes), stringResource(t.descRes), t.colors,
                        { onStart(t) }, Modifier.fillMaxWidth(),
                        badge = if (best > 0) "⭐".repeat(best) else null,
                    )
                }
            }
        }
    }
}

/* ---------------- playing a round ---------------- */

private data class RoundResult(val stars: Int, val sticker: Int?, val newTheme: ClockTheme?, val bonus: Int)

@Composable
fun ChallengeRunScreen(type: ChallengeType?, daily: Boolean, onBack: () -> Unit, onHome: () -> Unit) {
    val d = deps()
    val app = d.app
    val age = app.age.coerceAtLeast(0)
    val lang = app.langCode
    val res = LocalContext.current.resources
    val scope = rememberCoroutineScope()
    val isSpeed = type == ChallengeType.SPEED
    val total = 5
    val allowed = remember(age) { ChallengeType.entries.filter { it != ChallengeType.SPEED && age >= it.minAge } }

    var seed by remember { mutableIntStateOf(0) }
    var qIndex by remember { mutableIntStateOf(0) }
    var mistakes by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<RoundResult?>(null) }
    var confetti by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(60) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val theme = remember(seed) {
        THEMES.indices.filter { app.themeAvailable(it) }.randomOrNull()?.let { THEMES[it] } ?: THEMES[0]
    }
    val q = remember(qIndex, seed) { Questions.make(type ?: allowed.random(), age, app) }
    var clockTime by remember(qIndex, seed) { mutableIntStateOf(q.start) }
    var wrongTries by remember(qIndex, seed) { mutableIntStateOf(0) }
    val wrongPicks = remember(qIndex, seed) { mutableStateListOf<Int>() }
    val shake = remember { Animatable(0f) }

    fun finish() {
        if (result != null) return
        val stars = if (isSpeed) when {
            score >= 10 -> 3
            score >= 6 -> 2
            score >= 1 -> 1
            else -> 0
        } else when {
            mistakes == 0 -> 3
            mistakes <= 2 -> 2
            else -> 1
        }
        val bonus = if (daily && !app.dailyDone) 3 else 0
        val before = app.stars
        app.stars = before + stars + bonus
        val newTheme = THEMES.firstOrNull { it.starsNeeded in (before + 1)..app.stars }
        val sticker = if (stars == 3 || bonus > 0) app.awardSticker() else null
        if (daily) app.markDailyDone()
        app.finishRound(type, stars)
        if (newTheme != null || sticker != null) d.sounds.unlock() else d.sounds.success()
        confetti++
        result = RoundResult(stars, sticker, newTheme, bonus)
    }

    fun correct() {
        busy = true
        feedback = res.getStringArray(R.array.praise).random()
        d.sounds.success()
        confetti++
        app.record(q.type, true, q.target)
        if (app.voice) d.speaker.speak(TimeWords.phrase(lang, q.target))
        score++
        scope.launch {
            delay(if (isSpeed) 500 else 1400)
            feedback = null
            busy = false
            if (!isSpeed && qIndex + 1 >= total) finish() else qIndex++
        }
    }

    fun wrong() {
        mistakes++
        wrongTries++
        app.record(q.type, false, q.target)
        d.sounds.oops()
        feedback = res.getString(if (wrongTries >= 2 && q.options.isEmpty()) R.string.hint else R.string.wrong)
        scope.launch { shake.shake() }
    }

    fun checkClock() {
        if (busy) return
        // hands move minute by minute; the youngest get a little wiggle room
        val tol = when (age) {
            0 -> 2
            1 -> 1
            else -> 0
        }
        val diff = Math.floorMod(clockTime - q.target + 360, 720) - 360
        if (kotlin.math.abs(diff) <= tol) {
            clockTime = TimeWords.norm(clockTime - diff)
            correct()
        } else wrong()
    }

    fun pick(opt: Int) {
        if (busy) return
        if (opt % 720 == q.target % 720) correct() else {
            wrongPicks.add(opt); wrong()
        }
    }

    /** The question as a sentence to speak — many 4–6 year olds can't read it yet. */
    fun promptSpeech(): String {
        val phrase = TimeWords.phrase(lang, q.target)
        return when (q.type) {
            ChallengeType.SET -> res.getString(R.string.q_set, phrase)
            ChallengeType.FIX -> res.getString(R.string.q_fix, phrase)
            ChallengeType.MYDAY -> res.getString(R.string.q_myday, res.getString((q.routine ?: Routine.BREAKFAST).nameRes), phrase)
            ChallengeType.READ, ChallengeType.SPEED -> res.getString(R.string.q_read)
            ChallengeType.MATCH -> res.getString(R.string.q_match, phrase)
            ChallengeType.HOWLONG -> res.getString(R.string.q_howlong, TimeWords.phrase(lang, q.start), q.duration)
        }
    }
    LaunchedEffect(qIndex, seed) {
        if (!isSpeed && app.voice) {
            delay(450)
            d.speaker.speak(promptSpeech())
        }
    }

    if (isSpeed) {
        LaunchedEffect(seed) {
            timeLeft = 60
            while (timeLeft > 0) {
                delay(1000); timeLeft--
            }
            finish()
        }
    }

    val skyTime = if (q.options.isEmpty() || q.type == ChallengeType.HOWLONG) clockTime else q.target

    SkyBackground(skyTime.toFloat()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            val title = if (daily) "🌟 " + stringResource(R.string.home_daily) else q.type.emoji + " " + stringResource(q.type.titleRes)
            TopBar(title, onBack) {
                if (isSpeed) StarChip(score) // shows score in speed round
                else StarChip(app.stars)
            }

            // progress dots / timer
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.Center) {
                if (isSpeed) {
                    Text(
                        "⏱ " + stringResource(R.string.time_left, timeLeft), color = Color.White,
                        fontSize = 20.sp, fontWeight = FontWeight.Black, style = Outline,
                    )
                } else {
                    for (i in 0 until total) {
                        Text(
                            if (i < qIndex) "⭐" else if (i == qIndex) "🌟" else "⚪",
                            Modifier.padding(horizontal = 4.dp),
                            fontSize = if (i == qIndex) 28.sp else 22.sp,
                        )
                    }
                }
            }

            // prompt
            SoftCard(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .offset { IntOffset(shake.value.roundToInt(), 0) }
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BouncyBuddy()
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val phrase = TimeWords.phrase(lang, q.target)
                    val digital = TimeWords.digital(q.target)
                    when (q.type) {
                        ChallengeType.SET -> {
                            PromptText(stringResource(R.string.q_set, phrase)); DigitalClock(q.target, big = false)
                        }
                        ChallengeType.FIX -> {
                            PromptText(stringResource(R.string.q_fix, phrase)); DigitalClock(q.target, big = false)
                        }
                        ChallengeType.MYDAY -> {
                            val r = q.routine ?: Routine.BREAKFAST
                            Text(r.emoji, fontSize = 44.sp)
                            PromptText(stringResource(R.string.q_myday, stringResource(r.nameRes), digital))
                            Text(phrase, color = Grape, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                        ChallengeType.READ, ChallengeType.SPEED -> PromptText(stringResource(R.string.q_read))
                        ChallengeType.MATCH -> {
                            PromptText(stringResource(R.string.q_match, phrase)); DigitalClock(q.target, big = false)
                        }
                        ChallengeType.HOWLONG -> PromptText(stringResource(R.string.q_howlong, TimeWords.digital(q.start), q.duration))
                    }
                    feedback?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(it, color = if (busy) Color(0xFF00A884) else Coral, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                    }
                }
                if (!isSpeed) {
                    Spacer(Modifier.width(6.dp))
                    RoundAction("🔊", Orange3D) { d.speaker.speak(promptSpeech()) }
                }
                }
            }

            when (q.type) {
                ChallengeType.SET, ChallengeType.FIX, ChallengeType.MYDAY -> {
                    ClockAndPanel(
                        Modifier.weight(1f),
                        clock = { m ->
                            AnalogClock(
                                totalMinutes = clockTime, theme = theme, modifier = m,
                                onTimeChange = { v -> if (!busy) { clockTime = v } },
                                snapStep = 1,
                                showRoman = app.showRoman, showZones = app.showZones, showMinuteNumbers = app.showMinuteNums,
                                ghostMinutes = if (wrongTries >= 2) q.target else null,
                            )
                        },
                        panel = {
                            Spacer(Modifier.height(8.dp))
                            DigitalClock(clockTime, big = false)
                            Spacer(Modifier.height(12.dp))
                            PillButton("✔ " + stringResource(R.string.check), { checkClock() }, Modifier.fillMaxWidth(0.75f), Mint3D, height = 64.dp, fontSize = 24)
                            Spacer(Modifier.height(16.dp))
                        },
                    )
                }
                ChallengeType.READ, ChallengeType.SPEED, ChallengeType.HOWLONG -> {
                    ClockAndPanel(
                        Modifier.weight(1f),
                        clock = { m ->
                            if (q.type == ChallengeType.HOWLONG) {
                                // Children may turn the hands to work it out.
                                AnalogClock(
                                    totalMinutes = clockTime, theme = theme, modifier = m,
                                    onTimeChange = { clockTime = it }, snapStep = 1,
                                    showRoman = app.showRoman, showZones = app.showZones, showMinuteNumbers = true,
                                )
                            } else {
                                AnalogClock(
                                    totalMinutes = q.target, theme = theme, modifier = m,
                                    showRoman = app.showRoman, showZones = false, showMinuteNumbers = app.showMinuteNums,
                                )
                            }
                        },
                        panel = {
                            Spacer(Modifier.height(4.dp))
                            q.options.forEach { opt ->
                                val bad = opt in wrongPicks
                                OptionButton(
                                    top = TimeWords.digital(opt),
                                    bottom = if (q.type == ChallengeType.HOWLONG) null else TimeWords.phrase(lang, opt),
                                    bad = bad,
                                    good = busy && opt % 720 == q.target % 720,
                                ) { if (!bad) pick(opt) }
                                Spacer(Modifier.height(10.dp))
                            }
                        },
                    )
                }
                ChallengeType.MATCH -> {
                    Row(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        q.options.forEach { opt ->
                            val bad = opt in wrongPicks
                            val good = busy && opt % 720 == q.target % 720
                            val sc by animateFloatAsState(if (good) 1.08f else if (bad) 0.9f else 1f, spring(0.5f), label = "m")
                            Press3D(
                                { if (!bad) pick(opt) },
                                Modifier.weight(1f).graphicsLayer { scaleX = sc; scaleY = sc; alpha = if (bad) 0.4f else 1f },
                                if (good) Mint3D else White3D, RoundedCornerShape(24.dp),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .padding(6.dp)
                                ) {
                                    AnalogClock(opt, theme, Modifier.fillMaxSize(), compact = true, touchable = false, secondHand = false)
                                }
                            }
                        }
                    }
                }
            }
        }

        ConfettiBurst(confetti)

        result?.let { r ->
            ResultOverlay(
                r,
                onAgain = {
                    result = null; qIndex = 0; mistakes = 0; score = 0; feedback = null; busy = false; seed++
                },
                onHome = onHome,
            )
        }
    }
}

@Composable
private fun PromptText(s: String) {
    Text(s, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, lineHeight = 27.sp)
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun OptionButton(top: String, bottom: String?, bad: Boolean, good: Boolean, onClick: () -> Unit) {
    Press3D(onClick, Modifier.fillMaxWidth(), if (good) Mint3D else if (bad) listOf(Color(0xFFE0E0E0), Color(0xFFBDBDBD)) else White3D, RoundedCornerShape(24.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(top, color = if (good) Color.White else Ink, fontSize = 28.sp, fontWeight = FontWeight.Black)
            if (bottom != null) Text(bottom, color = if (good) Color.White else Grape, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ResultOverlay(r: RoundResult, onAgain: () -> Unit, onHome: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        SoftCard(Modifier.padding(24.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.result_title), color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Row {
                    for (i in 0 until 3) {
                        var shown by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            delay(250L + i * 300L); shown = true
                        }
                        val sc by animateFloatAsState(if (shown) 1f else 0f, spring(0.35f, 400f), label = "star")
                        Text(
                            if (i < r.stars) "⭐" else "☆",
                            Modifier
                                .padding(horizontal = 4.dp)
                                .graphicsLayer { scaleX = sc; scaleY = sc },
                            fontSize = 52.sp, color = Color(0xFFBDBDBD),
                        )
                    }
                }
                Text(stringResource(R.string.result_stars, r.stars + r.bonus), color = Grape, fontSize = 20.sp, fontWeight = FontWeight.Black)
                r.sticker?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(STICKERS[it], fontSize = 56.sp)
                    Text(stringResource(R.string.result_sticker), color = Ink, fontWeight = FontWeight.Bold)
                }
                r.newTheme?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        it.emoji + " " + stringResource(R.string.result_theme, stringResource(it.nameRes)),
                        color = Color(0xFFE65100), fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("🔁 " + stringResource(R.string.play_again), onAgain, fontSize = 16, height = 50.dp)
                    PillButton("🏠", onHome, colors = listOf(Color(0xFFFF7A00), Sun), fontSize = 18, height = 50.dp)
                }
                Spacer(Modifier.width(1.dp))
            }
        }
    }
}

/** Little kangaroo buddy (Clockaroo's mascot) hopping next to each question. */
@Composable
fun BouncyBuddy() {
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "roo")
    val hop by inf.animateFloat(
        0f, -12f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(450), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "hop",
    )
    Text("🦘", Modifier.graphicsLayer { translationY = hop * density }.padding(end = 8.dp), fontSize = 46.sp)
}
