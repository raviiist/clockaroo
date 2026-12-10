package com.dhruvaxtechnologies.clockaroo

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.time.ZonedDateTime

/* ---------------- model ---------------- */

data class AlarmSound(val res: Int, val nameRes: Int, val emoji: String)

val ALARM_SOUNDS = listOf(
    AlarmSound(R.raw.alarm_cuckoo, R.string.s_cuckoo, "🐦"),
    AlarmSound(R.raw.alarm_bells, R.string.s_bells, "🔔"),
    AlarmSound(R.raw.alarm_magic, R.string.s_magic, "✨"),
    AlarmSound(R.raw.alarm_boing, R.string.s_boing, "🦘"),
    AlarmSound(R.raw.alarm_robot, R.string.s_robot, "🤖"),
)

/** label = index into [Routine] (wake up, breakfast, school…) */
data class Alarm(
    val id: Int,
    val minutes: Int,
    val sound: Int,
    val label: Int,
    val repeat: Boolean,
    val enabled: Boolean,
) {
    val routine: Routine get() = Routine.entries.getOrElse(label) { Routine.WAKE }
    val soundInfo: AlarmSound get() = ALARM_SOUNDS.getOrElse(sound) { ALARM_SOUNDS[0] }
}

object AlarmStore {
    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(ctx: Context): List<Alarm> =
        sp(ctx).getString("alarms", "").orEmpty().split(';').mapNotNull { row ->
            val p = row.split(',')
            if (p.size < 6) null else runCatching {
                Alarm(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4] == "1", p[5] == "1")
            }.getOrNull()
        }

    fun save(ctx: Context, list: List<Alarm>) {
        sp(ctx).edit().putString(
            "alarms",
            list.joinToString(";") { "${it.id},${it.minutes},${it.sound},${it.label},${if (it.repeat) 1 else 0},${if (it.enabled) 1 else 0}" },
        ).apply()
    }

    fun nextId(list: List<Alarm>) = (list.maxOfOrNull { it.id } ?: 0) + 1
}

/* ---------------- scheduling ---------------- */

object AlarmScheduler {
    private const val EXTRA_ID = "alarm_id"
    private const val EXTRA_SNOOZE = "snooze"

    fun nextTrigger(minutes: Int, from: ZonedDateTime = ZonedDateTime.now()): Long {
        var t = from.withHour(minutes / 60).withMinute(minutes % 60).withSecond(0).withNano(0)
        if (!t.isAfter(from)) t = t.plusDays(1)
        return t.toInstant().toEpochMilli()
    }

    private fun am(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)

    fun canExact(ctx: Context): Boolean = Build.VERSION.SDK_INT < 31 || am(ctx).canScheduleExactAlarms()

    fun exactSettingsIntent(ctx: Context): Intent =
        if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName))
        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))

    private fun broadcast(ctx: Context, a: Alarm, snooze: Boolean): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java)
            .putExtra(EXTRA_ID, a.id).putExtra(EXTRA_SNOOZE, snooze)
            .putExtra("min", a.minutes).putExtra("sound", a.sound).putExtra("label", a.label)
        val code = if (snooze) 100_000 + a.id else a.id
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun showApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun setAt(ctx: Context, at: Long, pi: PendingIntent) {
        val m = am(ctx)
        try {
            if (canExact(ctx)) m.setAlarmClock(AlarmManager.AlarmClockInfo(at, showApp(ctx)), pi)
            else m.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (_: SecurityException) {
            m.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun schedule(ctx: Context, a: Alarm) {
        cancel(ctx, a)
        if (a.enabled) setAt(ctx, nextTrigger(a.minutes), broadcast(ctx, a, false))
    }

    fun snooze(ctx: Context, a: Alarm, minutes: Int = 5) {
        setAt(ctx, System.currentTimeMillis() + minutes * 60_000L, broadcast(ctx, a, true))
    }

    fun cancel(ctx: Context, a: Alarm) {
        am(ctx).cancel(broadcast(ctx, a, false))
    }

    fun rescheduleAll(ctx: Context) {
        AlarmStore.load(ctx).forEach { schedule(ctx, it) }
    }

    fun alarmFrom(intent: Intent): Alarm? {
        val id = intent.getIntExtra(EXTRA_ID, -1)
        if (id < 0) return null
        return Alarm(id, intent.getIntExtra("min", 0), intent.getIntExtra("sound", 0), intent.getIntExtra("label", 0), false, true)
    }

    fun isSnooze(intent: Intent) = intent.getBooleanExtra(EXTRA_SNOOZE, false)
}

/* ---------------- ringing ---------------- */

/** Shared flags between the app screens and the ring screen. */
object AlarmBus {
    @Volatile var foreground = false
    @Volatile var ringScreenOpen = false
    const val NOTIF_BASE = 4000
}

/** Remembers an alarm that is ringing right now, so opening the app later still shows it. */
object RingState {
    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun set(ctx: Context, a: Alarm) {
        sp(ctx).edit().putString("ringing", "${a.id},${a.minutes},${a.sound},${a.label},${System.currentTimeMillis()}").apply()
    }

    /** The ringing alarm, if it started less than 15 minutes ago. */
    fun get(ctx: Context): Alarm? {
        val p = sp(ctx).getString("ringing", null)?.split(',') ?: return null
        if (p.size < 5) return null
        val at = p[4].toLongOrNull() ?: return null
        if (System.currentTimeMillis() - at > 15 * 60_000L) {
            clear(ctx); return null
        }
        return runCatching { Alarm(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toInt(), false, true) }.getOrNull()
    }

    fun clear(ctx: Context) {
        sp(ctx).edit().remove("ringing").apply()
    }
}

/** Plays a sound on the phone's ALARM volume (same level as the phone's own alarm clock). */
fun alarmPlayer(ctx: Context, res: Int, loop: Boolean): MediaPlayer? = runCatching {
    MediaPlayer().apply {
        setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        )
        setDataSource(ctx, Uri.parse("android.resource://${ctx.packageName}/$res"))
        isLooping = loop
        prepare()
        start()
    }
}.getOrNull()

object AlarmRinger {
    private fun channelId(sound: Int) = "alarm_ring_${sound}_v2"

    private fun ensureChannel(ctx: Context, sound: Int) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        // old v1 channels (media volume confusion) are removed
        for (i in ALARM_SOUNDS.indices) runCatching { nm.deleteNotificationChannel("alarm_sound_${i}_v1") }
        val id = channelId(sound)
        if (nm.getNotificationChannel(id) != null) return
        val s = ALARM_SOUNDS.getOrElse(sound) { ALARM_SOUNDS[0] }
        val ch = NotificationChannel(id, ctx.getString(R.string.home_alarm) + " · " + ctx.getString(s.nameRes), NotificationManager.IMPORTANCE_HIGH)
        ch.setSound(
            Uri.parse("android.resource://${ctx.packageName}/${s.res}"),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
        )
        ch.enableVibration(true)
        ch.setBypassDnd(false)
        ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        nm.createNotificationChannel(ch)
    }

    private fun extras(i: Intent, a: Alarm): Intent =
        i.putExtra("alarm_id", a.id).putExtra("min", a.minutes).putExtra("sound", a.sound).putExtra("label", a.label)

    fun ringScreenIntent(ctx: Context, a: Alarm): Intent =
        extras(Intent(ctx, AlarmActivity::class.java), a)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)

    private fun action(ctx: Context, a: Alarm, act: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, code, extras(Intent(ctx, AlarmActionReceiver::class.java).setAction(act), a),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Full-screen alarms need a permission that Android 14+ lets the user switch off. */
    fun canFullScreen(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 34 || ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    fun fullScreenSettingsIntent(ctx: Context): Intent =
        if (Build.VERSION.SDK_INT >= 34) Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + ctx.packageName))
        else Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)

    fun ring(ctx0: Context, a: Alarm) {
        val ctx = LocaleHelper.wrap(ctx0)
        RingState.set(ctx0, a)
        // App open on screen: show the ring screen straight away.
        if (AlarmBus.foreground || AlarmBus.ringScreenOpen) {
            runCatching { ctx0.startActivity(ringScreenIntent(ctx0, a)) }
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(ctx, a.sound)
        val screen = PendingIntent.getActivity(
            ctx, a.id, ringScreenIntent(ctx0, a), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(ctx, channelId(a.sound))
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(a.routine.emoji + " " + ctx.getString(a.routine.nameRes) + " · " + TimeWords.digital(a.minutes))
            .setContentText(ctx.getString(R.string.alarm_notif_text))
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(screen)
            // Wakes the screen and shows the ring screen, even on the lock screen.
            .setFullScreenIntent(screen, true)
            .addAction(Notification.Action.Builder(null, "⏹ " + ctx.getString(R.string.alarm_stop), action(ctx0, a, AlarmActionReceiver.STOP, 200_000 + a.id)).build())
            .addAction(Notification.Action.Builder(null, "😴 " + ctx.getString(R.string.alarm_snooze), action(ctx0, a, AlarmActionReceiver.SNOOZE, 300_000 + a.id)).build())
            .setOngoing(true)
            .setAutoCancel(true)
            // swiping the notification away counts as Stop (so it won't pop up again later)
            .setDeleteIntent(action(ctx0, a, AlarmActionReceiver.STOP, 400_000 + a.id))
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT
        ctx.getSystemService(NotificationManager::class.java).notify(AlarmBus.NOTIF_BASE + a.id, n)
    }

    fun cancelNotification(ctx: Context, id: Int) {
        ctx.getSystemService(NotificationManager::class.java).cancel(AlarmBus.NOTIF_BASE + id)
    }

    fun alarmFrom(i: Intent?): Alarm? {
        val id = i?.getIntExtra("alarm_id", -1) ?: -1
        if (id < 0) return null
        return Alarm(id, i!!.getIntExtra("min", 0), i.getIntExtra("sound", 0), i.getIntExtra("label", 0), false, true)
    }
}

/** Stop / Snooze buttons on the alarm notification. */
class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val a = AlarmRinger.alarmFrom(intent) ?: return
        AlarmRinger.cancelNotification(ctx, a.id)
        RingState.clear(ctx)
        if (intent.action == SNOOZE) AlarmScheduler.snooze(ctx, a)
    }

    companion object {
        const val STOP = "com.dhruvaxtechnologies.clockaroo.STOP"
        const val SNOOZE = "com.dhruvaxtechnologies.clockaroo.SNOOZE"
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val fromIntent = AlarmScheduler.alarmFrom(intent) ?: return
        if (AlarmScheduler.isSnooze(intent)) {
            AlarmRinger.ring(ctx, fromIntent); return
        }
        val list = AlarmStore.load(ctx)
        val a = list.find { it.id == fromIntent.id } ?: return
        if (!a.enabled) return
        if (a.repeat) AlarmScheduler.schedule(ctx, a)
        else AlarmStore.save(ctx, list.map { if (it.id == a.id) it.copy(enabled = false) else it })
        AlarmRinger.ring(ctx, a)
    }
}

/** Phones forget alarms after a restart or time change; put them back. */
class AlarmBootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        AlarmScheduler.rescheduleAll(ctx)
    }
}
