package com.dhruvaxtechnologies.clockaroo

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    private lateinit var app: AppState
    private lateinit var speaker: Speaker
    private lateinit var sounds: Sounds
    private lateinit var billing: Billing

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        app = AppState(getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
        speaker = Speaker(applicationContext).also { it.setLanguage(AppLang.of(app.lang).ttsLocale) }
        sounds = Sounds(applicationContext) { app.sound }
        billing = Billing(applicationContext) { runOnUiThread { app.unlocked = true } }
        billing.connect()
        AlarmScheduler.rescheduleAll(this)

        val deps = Deps(app, speaker, sounds, billing, this)
        val crashPrefs = getSharedPreferences(App.CRASH_PREFS, Context.MODE_PRIVATE)
        setContent {
            var report by remember { mutableStateOf(crashPrefs.getString("report", null)) }
            val r = report
            if (r != null) {
                CompositionLocalProvider(LocalDepsOrNull provides deps) {
                    CrashScreen(
                        r,
                        onShare = { shareText(this, r) },
                        onContinue = {
                            crashPrefs.edit().remove("report").apply()
                            report = null
                        },
                    )
                }
            } else {
                ClockarooApp(deps)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AlarmBus.foreground = true
        if (::billing.isInitialized) billing.restore()
        // An alarm went off while the phone was locked or the app was closed: show it now.
        RingState.get(this)?.let { a ->
            if (!AlarmBus.ringScreenOpen) runCatching { startActivity(AlarmRinger.ringScreenIntent(this, a)) }
        }
    }

    override fun onPause() {
        super.onPause()
        AlarmBus.foreground = false
    }

    override fun onDestroy() {
        super.onDestroy()
        speaker.shutdown()
        sounds.release()
        billing.end()
    }
}

sealed interface Dest {
    data object Language : Dest
    data object Age : Dest
    data object Home : Dest
    data object Play : Dest
    data object Real : Dest
    data object Challenges : Dest
    data class Run(val type: ChallengeType?, val daily: Boolean) : Dest
    data object Themes : Dest
    data object Stickers : Dest
    data class Gate(val then: Dest) : Dest
    data object Parent : Dest
    data object Alarm : Dest
}

@Composable
fun ClockarooApp(deps: Deps) {
    val app = deps.app
    val colors = lightColorScheme(primary = Grape, secondary = Mint, tertiary = Sun)
    CompositionLocalProvider(LocalDepsOrNull provides deps) {
        MaterialTheme(colorScheme = colors) {
            val start: Dest = when {
                app.lang == null -> Dest.Language
                app.age < 0 -> Dest.Age
                else -> Dest.Home
            }
            val stack = remember { mutableStateListOf(start) }
            fun go(d: Dest) {
                stack.add(d)
            }
            fun back() {
                if (stack.size > 1) stack.removeAt(stack.lastIndex)
            }
            fun home() {
                while (stack.size > 1) stack.removeAt(stack.lastIndex)
                if (stack[0] != Dest.Home) {
                    stack.clear(); stack.add(Dest.Home)
                }
            }
            /** Locked features open the parents' gate (Play policy: purchases stay behind a grown-up check). */
            fun open(d: Dest) {
                if (app.isFull) go(d) else go(Dest.Gate(Dest.Parent))
            }
            BackHandler(stack.size > 1) { back() }

            Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = stack.last(),
                transitionSpec = { (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.96f)) togetherWith fadeOut(tween(180)) },
                label = "nav",
            ) { dest ->
                when (dest) {
                    Dest.Language -> LanguageScreen(onPicked = { code ->
                        val changed = app.lang != code
                        app.lang = code
                        if (changed) deps.activity.recreate() else if (app.age < 0) go(Dest.Age) else home()
                    })
                    Dest.Age -> AgeScreen(onPicked = { level ->
                        app.applyAgeDefaults(level)
                        home()
                    })
                    Dest.Home -> HomeScreen(
                        onPlay = { go(Dest.Play) },
                        onReal = { open(Dest.Real) },
                        onChallenges = { open(Dest.Challenges) },
                        onDaily = { open(Dest.Run(null, daily = true)) },
                        onThemes = { open(Dest.Themes) },
                        onStickers = { open(Dest.Stickers) },
                        onAlarm = { open(Dest.Alarm) },
                        onParents = { go(Dest.Gate(Dest.Parent)) },
                    )
                    Dest.Play -> PlayClockScreen(onBack = { back() })
                    Dest.Real -> RealClockScreen(onBack = { back() })
                    Dest.Challenges -> ChallengesScreen(onBack = { back() }, onStart = { go(Dest.Run(it, daily = false)) })
                    is Dest.Run -> ChallengeRunScreen(dest.type, dest.daily, onBack = { back() }, onHome = { home() })
                    Dest.Themes -> ThemesScreen(onBack = { back() })
                    Dest.Stickers -> StickersScreen(onBack = { back() })
                    is Dest.Gate -> ParentGate(
                        onPass = { back(); go(dest.then) },
                        onBack = { back() },
                    )
                    Dest.Parent -> ParentScreen(
                        onBack = { back() },
                        onLanguage = { go(Dest.Language) },
                    )
                    Dest.Alarm -> AlarmScreen(onBack = { back() })
                }
            }

            }
        }
    }
}
