package com.dhruvaxtechnologies.clockaroo

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Speaks the time. Prefers Google's speech engine (best Indian-language voices) when it is installed. */
class Speaker(private val ctx: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var wanted: Locale? = null

    /** True when the phone has no voice for the chosen language. */
    var missing by mutableStateOf(false)
        private set

    init {
        val google = "com.google.android.tts"
        val hasGoogle = try {
            ctx.packageManager.getPackageInfo(google, 0); true
        } catch (_: Exception) {
            false
        }
        val listener = TextToSpeech.OnInitListener { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.setSpeechRate(0.9f)
                tts?.setPitch(1.1f)
                wanted?.let { apply(it) }
            } else missing = true
        }
        tts = if (hasGoogle) TextToSpeech(ctx, listener, google) else TextToSpeech(ctx, listener)
    }

    fun setLanguage(locale: Locale) {
        wanted = locale
        if (ready) apply(locale)
    }

    private fun apply(locale: Locale) {
        val r = tts?.setLanguage(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        missing = r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED
    }

    /** @param alarmVolume speak on the phone's ALARM volume (used while an alarm rings) */
    fun speak(text: String, alarmVolume: Boolean = false) {
        if (!ready) return
        val params = android.os.Bundle()
        if (alarmVolume) params.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_ALARM)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "ttp")
    }

    fun installVoiceIntent(): Intent =
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun shutdown() {
        tts?.stop(); tts?.shutdown(); tts = null
    }
}

/** Tiny built-in sound effects (generated, no copyrighted audio). */
class Sounds(ctx: Context, private val enabled: () -> Boolean) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(5)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()

    private val tick = pool.load(ctx, R.raw.tick, 1)
    private val pop = pool.load(ctx, R.raw.pop, 1)
    private val success = pool.load(ctx, R.raw.success, 1)
    private val oops = pool.load(ctx, R.raw.oops, 1)
    private val unlock = pool.load(ctx, R.raw.unlock, 1)
    private val tock = pool.load(ctx, R.raw.tock, 1)
    private val chime = pool.load(ctx, R.raw.chime, 1)
    private val cuckoo = pool.load(ctx, R.raw.cuckoo, 1)
    private var lastTick = 0L

    private fun play(id: Int, vol: Float, rate: Float = 1f) {
        if (enabled()) pool.play(id, vol, vol, 1, 0, rate)
    }

    fun tick() = play(tick, 0.35f, 0.95f + (Math.random() * 0.1).toFloat())

    /** Called for every minute the hand moves: "tick", a deeper "tock" on every 5 minutes. */
    fun minuteTick(minuteOfDay: Int) {
        val now = System.currentTimeMillis()
        val five = minuteOfDay % 5 == 0
        if (!five && now - lastTick < 28) return // very fast drags: don't machine-gun the speaker
        lastTick = now
        if (five) play(tock, 0.6f) else play(tick, 0.4f, 0.95f + (Math.random() * 0.1).toFloat())
    }

    /** On the hour: a chime, or "cuckoo!" on the cuckoo clock. */
    fun hourChime(cuckooBird: Boolean) = if (cuckooBird) play(cuckoo, 0.8f) else play(chime, 0.6f)
    fun pop() = play(pop, 0.45f)
    fun success() = play(success, 0.7f)
    fun oops() = play(oops, 0.5f)
    fun unlock() = play(unlock, 0.7f)

    fun release() = pool.release()
}
