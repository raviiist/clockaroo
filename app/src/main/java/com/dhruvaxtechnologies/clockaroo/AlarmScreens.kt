package com.dhruvaxtechnologies.clockaroo

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalTime

val ALARM_DESIGN: ClockTheme get() = THEMES.first { it.kind == Kind.ALARM }

/* ---------------- list of alarms ---------------- */

@Composable
fun AlarmScreen(onBack: () -> Unit) {
    val d = deps()
    val ctx = LocalContext.current
    var alarms by remember { mutableStateOf(AlarmStore.load(ctx)) }
    var editing by remember { mutableStateOf<Alarm?>(null) }
    var notifOk by remember { mutableStateOf(notificationsAllowed(ctx)) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifOk = it }
    val now by rememberNow()

    fun persist(list: List<Alarm>) {
        alarms = list
        AlarmStore.save(ctx, list)
    }

    val e = editing
    if (e != null) {
        AlarmEditor(
            e,
            onSave = { a ->
                val list = if (alarms.any { it.id == a.id }) alarms.map { if (it.id == a.id) a else it } else alarms + a
                persist(list)
                AlarmScheduler.schedule(ctx, a)
                if (!notifOk && Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                if (d.app.voice) d.speaker.speak(ctx.getString(R.string.alarm_set_for, TimeWords.phrase(d.app.langCode, a.minutes)))
                editing = null
            },
            onCancel = { editing = null },
        )
        return
    }

    SkyBackground(now.minutesOfDay().toFloat()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar("⏰ " + stringResource(R.string.alarm_title), onBack)
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (!notifOk && Build.VERSION.SDK_INT >= 33) item {
                    SoftCard(Modifier.fillMaxWidth()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🔔 " + stringResource(R.string.alarm_notif_off), color = Ink, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(8.dp))
                            PillButton(stringResource(R.string.alarm_notif_btn), { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, colors = Orange3D, height = 48.dp, fontSize = 16)
                        }
                    }
                }
                if (!AlarmScheduler.canExact(ctx)) item {
                    Text(
                        "⏳ " + stringResource(R.string.alarm_late_hint), Modifier.fillMaxWidth(),
                        color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, style = Outline,
                    )
                }
                if (alarms.isEmpty()) item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        AnalogClock(now.minutesOfDay(), ALARM_DESIGN, Modifier.size(170.dp), compact = true, touchable = false, ringing = true)
                        Text(stringResource(R.string.alarm_none), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, style = Outline)
                    }
                }
                items(alarms, key = { it.id }) { a ->
                    AlarmRow(
                        a, now.minutesOfDay(), // refreshes the "rings in" countdown every minute
                        onToggle = { on ->
                            val upd = a.copy(enabled = on)
                            persist(alarms.map { if (it.id == a.id) upd else it })
                            AlarmScheduler.schedule(ctx, upd)
                        },
                        onEdit = { editing = a },
                        onDelete = {
                            AlarmScheduler.cancel(ctx, a)
                            persist(alarms.filter { it.id != a.id })
                        },
                    )
                }
                item {
                    PillButton(
                        "＋ " + stringResource(R.string.alarm_new),
                        {
                            val t = LocalTime.now().minutesOfDay()
                            editing = Alarm(AlarmStore.nextId(alarms), TimeWords.norm(t + 5), 0, 0, repeat = true, enabled = true)
                        },
                        Modifier.fillMaxWidth(), Red3D, height = 64.dp, fontSize = 22,
                    )
                }
            }
        }
    }
}

fun notificationsAllowed(ctx: android.content.Context): Boolean =
    Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

@Composable
private fun AlarmRow(a: Alarm, @Suppress("UNUSED_PARAMETER") nowMinute: Int, onToggle: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Press3D(onEdit, Modifier.fillMaxWidth(), if (a.enabled) White3D else listOf(Color(0xFFEEEEEE), Color(0xFFD5D5D5)), RoundedCornerShape(26.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(a.routine.emoji, fontSize = 40.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    TimeWords.digital(a.minutes) + " " + stringResource(if (TimeWords.isAm(a.minutes)) R.string.am else R.string.pm),
                    color = if (a.enabled) Ink else Ink.copy(alpha = 0.45f), fontSize = 30.sp, fontWeight = FontWeight.Black,
                )
                Text(
                    stringResource(a.routine.nameRes) + " · " + a.soundInfo.emoji + " " + stringResource(a.soundInfo.nameRes) + " · " +
                        stringResource(if (a.repeat) R.string.alarm_every_day else R.string.alarm_once),
                    color = Grape, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                )
                if (a.enabled) {
                    val left = ((AlarmScheduler.nextTrigger(a.minutes) - System.currentTimeMillis()) / 60_000L).toInt().coerceAtLeast(0) + 1
                    Text(
                        "⏳ " + stringResource(R.string.alarm_in, left / 60, left % 60),
                        color = Coral, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
            Switch(a.enabled, onToggle, colors = SwitchDefaults.colors(checkedTrackColor = Coral))
            Spacer(Modifier.width(6.dp))
            RoundAction("🗑️", Red3D, onDelete)
        }
    }
}

/* ---------------- set / edit an alarm on the clock ---------------- */

@Composable
private fun AlarmEditor(start: Alarm, onSave: (Alarm) -> Unit, onCancel: () -> Unit) {
    val d = deps()
    val app = d.app
    val ctx = LocalContext.current
    var minutes by remember { mutableIntStateOf(start.minutes) }
    var sound by remember { mutableIntStateOf(start.sound) }
    var label by remember { mutableIntStateOf(start.label) }
    var repeat by remember { mutableStateOf(start.repeat) }
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { player[0]?.release(); player[0] = null } }
    fun preview(i: Int) {
        player[0]?.release()
        player[0] = alarmPlayer(ctx, ALARM_SOUNDS[i].res, loop = false) // preview at the real alarm volume
    }
    BackHandler { onCancel() }

    SkyBackground(minutes.toFloat()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TopBar("⏰ " + stringResource(R.string.alarm_new), onCancel)
            ClockAndPanel(
                Modifier.weight(1f),
                clock = { m ->
                    AnalogClock(
                        totalMinutes = minutes, theme = ALARM_DESIGN, modifier = m,
                        onTimeChange = { minutes = it }, snapStep = 1,
                        showRoman = false, showZones = false, showMinuteNumbers = true,
                        onDragEnd = { if (app.voice) d.speaker.speak(TimeWords.phrase(app.langCode, minutes)) },
                    )
                },
                panel = {
                    Text(stringResource(R.string.alarm_set_hint), color = Color.White, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, style = Outline)
                    Spacer(Modifier.height(8.dp))
                    DigitalClock(minutes, big = false)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val am = TimeWords.isAm(minutes)
                        ToggleChip("☀️ " + stringResource(R.string.am), am) { if (!am) minutes -= 720 }
                        ToggleChip("🌙 " + stringResource(R.string.pm), !am) { if (am) minutes += 720 }
                    }
                    Spacer(Modifier.height(14.dp))
                    SectionTitle(stringResource(R.string.alarm_what))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Routine.entries.forEachIndexed { i, r ->
                            ToggleChip(r.emoji + " " + stringResource(r.nameRes), label == i) { label = i }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    SectionTitle(stringResource(R.string.alarm_sound))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ALARM_SOUNDS.forEachIndexed { i, s ->
                            ToggleChip(s.emoji + " " + stringResource(s.nameRes) + " ▶", sound == i) { sound = i; preview(i) }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ToggleChip("🔁 " + stringResource(R.string.alarm_every_day), repeat) { repeat = true }
                        ToggleChip("1️⃣ " + stringResource(R.string.alarm_once), !repeat) { repeat = false }
                    }
                    Spacer(Modifier.height(18.dp))
                    PillButton(
                        "✔ " + stringResource(R.string.alarm_save),
                        { onSave(start.copy(minutes = TimeWords.norm(minutes), sound = sound, label = label, repeat = repeat, enabled = true)) },
                        Modifier.fillMaxWidth(0.85f), Mint3D, height = 64.dp, fontSize = 22,
                    )
                    Spacer(Modifier.height(20.dp))
                },
            )
        }
    }
}

@Composable
private fun SectionTitle(s: String) {
    Text(s, Modifier.fillMaxWidth().padding(bottom = 6.dp), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, style = Outline)
}

/* ---------------- ring ring! ---------------- */

@Composable
fun AlarmRingOverlay(alarm: Alarm, voice: Boolean, speaker: Speaker, lang: String, onStop: () -> Unit, onSnooze: () -> Unit) {
    val ctx = LocalContext.current
    val now by rememberNow()
    // Same volume as the phone's own alarm clock (alarm stream), never the media volume.
    DisposableEffect(alarm.id) {
        val mp = alarmPlayer(ctx, alarm.soundInfo.res, loop = true)
        onDispose { runCatching { mp?.stop() }; mp?.release() }
    }
    LaunchedEffect(alarm.id) {
        delay(800)
        if (voice) speaker.speak(
            ctx.getString(R.string.alarm_ring, ctx.getString(alarm.routine.nameRes)) + " " + TimeWords.phrase(lang, LocalTime.now().minutesOfDay()),
            alarmVolume = true,
        )
        // Like a real alarm clock, give up after 5 minutes.
        delay(5 * 60_000L)
        onStop()
    }
    BackHandler { onStop() }
    val inf = rememberInfiniteTransition(label = "ring")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "p")
    val hop by inf.animateFloat(0f, -18f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "h")
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF7043), Color(0xFFD81B60)))),
        contentAlignment = Alignment.Center,
    ) {
        ConfettiBurst(1)
        Column(
            Modifier.safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.alarm_ring, stringResource(alarm.routine.nameRes)),
                color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, style = Outline,
                modifier = Modifier.graphicsLayer { scaleX = 1f + pulse * 0.06f; scaleY = 1f + pulse * 0.06f },
            )
            Text(alarm.routine.emoji, Modifier.graphicsLayer { translationY = hop * density }, fontSize = 64.sp)
            AnalogClock(
                now.minutesOfDay(), ALARM_DESIGN, Modifier.size(240.dp),
                touchable = false, ringing = true, secondHand = true,
            )
            Spacer(Modifier.height(10.dp))
            DigitalClock(now.minutesOfDay(), big = true)
            Spacer(Modifier.height(22.dp))
            PillButton("⏹ " + stringResource(R.string.alarm_stop), onStop, Modifier.fillMaxWidth(0.8f), Red3D, height = 70.dp, fontSize = 26)
            Spacer(Modifier.height(14.dp))
            PillButton("😴 " + stringResource(R.string.alarm_snooze), onSnooze, Modifier.fillMaxWidth(0.8f), Blue3D, height = 56.dp, fontSize = 19)
        }
    }
}
