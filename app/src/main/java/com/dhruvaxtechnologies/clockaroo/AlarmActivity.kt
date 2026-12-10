package com.dhruvaxtechnologies.clockaroo

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The "Ring ring!" screen. Its own activity so it can wake the phone and appear over
 * the lock screen when the alarm goes off, without exposing the rest of the app.
 */
class AlarmActivity : ComponentActivity() {
    private var speaker: Speaker? = null
    private var current by mutableStateOf<Alarm?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()

        val a = AlarmRinger.alarmFrom(intent) ?: RingState.get(this)
        if (a == null) {
            finish(); return
        }
        current = a
        AlarmRinger.cancelNotification(this, a.id) // stop the notification sound; this screen plays it instead
        AlarmBus.ringScreenOpen = true

        val app = AppState(getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
        val sp = Speaker(applicationContext).also { it.setLanguage(AppLang.of(app.lang).ttsLocale) }
        speaker = sp
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Grape, secondary = Mint, tertiary = Sun)) {
                current?.let { al ->
                    AlarmRingOverlay(
                        al, app.voice, sp, app.langCode,
                        onStop = { stopRinging() },
                        onSnooze = {
                            AlarmScheduler.snooze(this, al)
                            stopRinging()
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val a = AlarmRinger.alarmFrom(intent) ?: return
        AlarmRinger.cancelNotification(this, a.id)
        if (a.id != current?.id) current = a
    }

    private fun stopRinging() {
        current?.let { AlarmRinger.cancelNotification(this, it.id) }
        RingState.clear(this)
        current = null
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        AlarmBus.ringScreenOpen = false
        speaker?.shutdown()
    }
}
