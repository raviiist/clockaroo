package com.dhruvaxtechnologies.clockaroo

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private val ParentBg = Brush.verticalGradient(listOf(Color(0xFF3B2F8F), Color(0xFF6C4BFF)))

/* ---------------- grown-up check ---------------- */

@Composable
fun ParentGate(onPass: () -> Unit, onBack: () -> Unit) {
    val d = deps()
    val scope = rememberCoroutineScope()
    val shake = remember { Animatable(0f) }
    val a = remember { Random.nextInt(4, 10) }
    val b = remember { Random.nextInt(4, 10) }
    val answer = a * b
    val options = remember {
        (listOf(answer, answer + a, answer - b, answer + 1 + Random.nextInt(3)).distinct() +
            listOf(answer + 10, answer - 10)).distinct().take(4).shuffled()
    }
    Box(Modifier.fillMaxSize().background(ParentBg)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar("🔐 " + stringResource(R.string.gate_title), onBack)
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .offset { IntOffset(shake.value.roundToInt(), 0) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(R.string.gate_desc), color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.gate_q, a, b), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, style = Outline)
                Spacer(Modifier.height(24.dp))
                options.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(vertical = 7.dp)) {
                        row.forEach { o ->
                            Bouncy({
                                if (o == answer) onPass() else {
                                    d.sounds.oops(); scope.launch { shake.shake() }; onBack()
                                }
                            }) {
                                Box(
                                    Modifier
                                        .size(110.dp, 70.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center,
                                ) { Text("$o", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Ink) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- parents' corner ---------------- */

@Composable
fun ParentScreen(onBack: () -> Unit, onLanguage: () -> Unit) {
    val d = deps()
    val app = d.app
    val billing = d.billing
    Box(Modifier.fillMaxSize().background(ParentBg)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar("👪 " + stringResource(R.string.parent_title), onBack)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                // ---- language: every supported language, right here ----
                Section {
                    Text("🌐 " + stringResource(R.string.set_language), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    AppLang.entries.chunked(2).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { l ->
                                val on = app.langCode == l.code
                                Press3D(
                                    {
                                        if (!on) {
                                            app.lang = l.code
                                            d.activity.recreate()
                                        }
                                    },
                                    Modifier.weight(1f).padding(vertical = 4.dp),
                                    if (on) Grape3D else White3D, RoundedCornerShape(16.dp), depth = 4.dp,
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        (if (on) "✓ " else "") + l.sample + "  " + l.nativeName,
                                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        color = if (on) Color.White else Ink, fontWeight = FontWeight.Black, fontSize = 15.sp, maxLines = 1,
                                    )
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // ---- unlock ----
                Section {
                    if (app.unlocked) {
                        Text("✅ " + stringResource(R.string.unlocked_thanks), color = Ink, fontWeight = FontWeight.Bold)
                    } else {
                        Text("🔓 " + stringResource(R.string.unlock_title), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.unlock_desc), color = Ink.copy(alpha = 0.8f), fontSize = 14.sp)
                        Spacer(Modifier.height(6.dp))
                        val left = app.trialDaysLeft()
                        Text(
                            if (left > 0) stringResource(R.string.trial_days_left, left) else stringResource(R.string.trial_ended),
                            color = Ink.copy(alpha = 0.5f), fontSize = 12.sp,
                        )
                        Spacer(Modifier.height(10.dp))
                        val price = billing.price
                        PillButton(
                            if (price != null) stringResource(R.string.unlock_btn, price) else stringResource(R.string.unlock_btn_noprice),
                            { billing.buy(d.activity) }, Modifier.fillMaxWidth(),
                            listOf(Color(0xFFFF7A00), Sun),
                        )
                        Spacer(Modifier.height(8.dp))
                        Bouncy({ billing.restore() }, Modifier.fillMaxWidth()) {
                            Text(
                                "↻ " + stringResource(R.string.restore), Modifier.padding(6.dp),
                                color = Grape, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                            )
                        }
                        if (billing.pending) {
                            Text("⏳ " + stringResource(R.string.billing_pending), color = Grape, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        if (billing.problem) {
                            Text(stringResource(R.string.billing_unavailable), color = Coral, fontSize = 13.sp)
                        }
                    }
                }

                // ---- progress ----
                Section {
                    Text("📈 " + stringResource(R.string.progress_title), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.rounds_played, app.rounds()) + "   ·   " + stringResource(R.string.total_stars, app.stars), color = Ink)
                    Spacer(Modifier.height(8.dp))
                    ChallengeType.entries.forEach { t ->
                        val acc = app.accuracy(t)
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(t.emoji + " " + stringResource(t.titleRes), Modifier.weight(1f), color = Ink, fontSize = 14.sp)
                            if (acc == null) Text("–", color = Ink.copy(alpha = 0.4f))
                            else {
                                Box(
                                    Modifier
                                        .width(90.dp)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0xFFE8E3FF))
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth(acc / 100f)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (acc >= 70) Mint else if (acc >= 40) Sun else Coral)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.accuracy, acc), color = Ink, fontSize = 13.sp, modifier = Modifier.width(80.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.tricky_title), color = Ink, fontWeight = FontWeight.Bold)
                    val tricky = app.trickyTimes()
                    if (tricky.isEmpty()) Text(stringResource(R.string.tricky_none), color = Ink.copy(alpha = 0.6f), fontSize = 14.sp)
                    else Text(
                        tricky.joinToString("   ") { (t, n) -> "${TimeWords.digital(t)} (×$n)" },
                        color = Coral, fontWeight = FontWeight.Bold,
                    )
                }

                // ---- settings ----
                Section {
                    Text("⚙️ " + stringResource(R.string.settings_title), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.set_age), color = Ink)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(R.string.age_little, R.string.age_middle, R.string.age_big).forEachIndexed { i, r ->
                            val on = app.age == i
                            Bouncy({ app.applyAgeDefaults(i) }) {
                                Text(
                                    stringResource(r),
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (on) Grape else Color(0xFFEDE7FF))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    color = if (on) Color.White else Grape, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    SwitchRow(stringResource(R.string.set_roman), app.showRoman) { app.showRoman = it }
                    SwitchRow(stringResource(R.string.set_zones), app.showZones) { app.showZones = it }
                    SwitchRow(stringResource(R.string.set_minutes), app.showMinuteNums) { app.showMinuteNums = it }
                    SwitchRow(stringResource(R.string.themes_auto), app.autoTheme) { app.autoTheme = it }
                    SwitchRow(stringResource(R.string.set_sound), app.sound) { app.sound = it }
                    SwitchRow(stringResource(R.string.set_voice), app.voice) { app.voice = it }
                    Spacer(Modifier.height(6.dp))
                    val sample = TimeWords.phrase(app.langCode, 3 * 60 + 30)
                    PillButton("🔊 " + stringResource(R.string.test_voice), { d.speaker.speak(sample) }, Modifier.fillMaxWidth(), height = 46.dp, fontSize = 16)
                    if (d.speaker.missing) {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.voice_missing), color = Coral, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        PillButton(
                            stringResource(R.string.install_voice),
                            { runCatching { d.activity.startActivity(d.speaker.installVoiceIntent()) } },
                            Modifier.fillMaxWidth(), listOf(Coral, Color(0xFFFF8A80)), height = 46.dp, fontSize = 15,
                        )
                    }
                }

                // ---- alarms: permissions only a grown-up should change ----
                Section {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    Text("⏰ " + stringResource(R.string.home_alarm), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(6.dp))
                    val exact = AlarmScheduler.canExact(ctx)
                    val notif = notificationsAllowed(ctx)
                    val fullScreen = AlarmRinger.canFullScreen(ctx)
                    if (exact && notif && fullScreen) Text("✅ " + stringResource(R.string.alarm_all_good), color = Ink, fontSize = 14.sp)
                    if (!fullScreen) {
                        Text(stringResource(R.string.alarm_fullscreen_hint), color = Ink.copy(alpha = 0.75f), fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        PillButton(
                            stringResource(R.string.alarm_fullscreen_btn),
                            { runCatching { d.activity.startActivity(AlarmRinger.fullScreenSettingsIntent(ctx)) } },
                            Modifier.fillMaxWidth(), Orange3D, height = 48.dp, fontSize = 16,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    if (!exact) {
                        Text(stringResource(R.string.alarm_late_hint), color = Ink.copy(alpha = 0.75f), fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        PillButton(
                            stringResource(R.string.alarm_exact_btn),
                            { runCatching { d.activity.startActivity(AlarmScheduler.exactSettingsIntent(ctx)) } },
                            Modifier.fillMaxWidth(), Orange3D, height = 48.dp, fontSize = 16,
                        )
                    }
                    if (!notif) {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.alarm_notif_off), color = Ink.copy(alpha = 0.75f), fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        PillButton(
                            stringResource(R.string.alarm_notif_btn),
                            {
                                runCatching {
                                    d.activity.startActivity(
                                        android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName),
                                    )
                                }
                            },
                            Modifier.fillMaxWidth(), Orange3D, height = 48.dp, fontSize = 16,
                        )
                    }
                }

                // ---- routines ----
                Section {
                    Text("🏠 " + stringResource(R.string.routines_title), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text(stringResource(R.string.routines_desc), color = Ink.copy(alpha = 0.7f), fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Routine.entries.forEach { r ->
                        val t = app.routineTime(r)
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(r.emoji + "  " + stringResource(r.nameRes), Modifier.weight(1f), color = Ink)
                            StepButton("−") { app.setRoutine(r, t - 15) }
                            Text(
                                TimeWords.digital(t) + " " + stringResource(if (TimeWords.isAm(t)) R.string.am else R.string.pm),
                                Modifier.width(96.dp), color = Ink, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                            )
                            StepButton("+") { app.setRoutine(r, t + 15) }
                        }
                    }
                }

                Section {
                    Text("🔒 " + stringResource(R.string.privacy_title), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.privacy_body), color = Ink.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 18.sp)
                }

                // Hidden developer signature: tap the version line 7 times.
                var taps by remember { mutableIntStateOf(0) }
                var showSignature by remember { mutableStateOf(false) }
                LaunchedEffect(taps) {
                    if (taps > 0) {
                        kotlinx.coroutines.delay(3000); taps = 0
                    }
                }
                Text(
                    stringResource(R.string.about) + "\nv${BuildInfo.VERSION} · DhruvaX Technologies",
                    Modifier
                        .fillMaxWidth()
                        .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                            taps++
                            if (taps >= 7) {
                                taps = 0
                                showSignature = true
                                d.sounds.unlock()
                            }
                        }
                        .padding(vertical = 20.dp),
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, textAlign = TextAlign.Center,
                )
                if (showSignature) DeveloperSignature { showSignature = false }
            }
        }
    }
}

@Composable
private fun Section(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .padding(16.dp),
        content = content,
    )
}

@Composable
private fun SwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = Ink, fontSize = 15.sp)
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Grape))
    }
}

@Composable
private fun StepButton(s: String, onClick: () -> Unit) {
    Bouncy(onClick) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0xFFEDE7FF)),
            contentAlignment = Alignment.Center,
        ) { Text(s, color = Grape, fontSize = 22.sp, fontWeight = FontWeight.Black) }
    }
}

/** The developer's signature card (hidden; revealed by 7 taps on the version line). */
@Composable
private fun DeveloperSignature(onClose: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Press3D(onClose, Modifier.fillMaxWidth(), listOf(Color(0xFFFFF8E1), Color(0xFFFFE0B2)), RoundedCornerShape(30.dp), depth = 8.dp) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Mascot(110)
                Spacer(Modifier.height(8.dp))
                Text("Designed & developed by", color = Ink.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Ravi Kumar", color = Color(0xFF5B3BEF), fontSize = 34.sp, fontWeight = FontWeight.Black)
                Text("DhruvaX Technologies", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Black)
                Text("Bengaluru, India", color = Ink.copy(alpha = 0.7f), fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                Text("Made with ❤️ for little learners", color = Coral, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}
