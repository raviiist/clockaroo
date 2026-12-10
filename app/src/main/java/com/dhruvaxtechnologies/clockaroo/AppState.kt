package com.dhruvaxtechnologies.clockaroo

import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import java.time.LocalDate
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

const val TRIAL_DAYS = 10
const val PRODUCT_ID = "clockaroo_full_unlock"
const val PREFS_NAME = "clockaroo"

/* ---------- small helpers so every setting is both saved and observable by Compose ---------- */

private class IntPref(val sp: SharedPreferences, val key: String, def: Int) : ReadWriteProperty<Any?, Int> {
    private val st = mutableIntStateOf(sp.getInt(key, def))
    override fun getValue(thisRef: Any?, property: KProperty<*>): Int = st.intValue
    override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) {
        st.intValue = value; sp.edit().putInt(key, value).apply()
    }
}

private class BoolPref(val sp: SharedPreferences, val key: String, def: Boolean) : ReadWriteProperty<Any?, Boolean> {
    private val st = mutableStateOf(sp.getBoolean(key, def))
    override fun getValue(thisRef: Any?, property: KProperty<*>): Boolean = st.value
    override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) {
        st.value = value; sp.edit().putBoolean(key, value).apply()
    }
}

private class StrPref(val sp: SharedPreferences, val key: String) : ReadWriteProperty<Any?, String?> {
    private val st = mutableStateOf(sp.getString(key, null))
    override fun getValue(thisRef: Any?, property: KProperty<*>): String? = st.value
    override fun setValue(thisRef: Any?, property: KProperty<*>, value: String?) {
        st.value = value; sp.edit().putString(key, value).apply()
    }
}

/* ---------- routines for the "My day" challenge ---------- */

enum class Routine(val id: String, val emoji: String, val nameRes: Int, val defaultMin: Int) {
    WAKE("wake", "⏰", R.string.r_wake, 6 * 60 + 30),
    BREAKFAST("breakfast", "🥣", R.string.r_breakfast, 7 * 60 + 30),
    SCHOOL("school", "🏫", R.string.r_school, 8 * 60 + 30),
    LUNCH("lunch", "🍱", R.string.r_lunch, 13 * 60),
    PLAY("play", "⚽", R.string.r_play, 17 * 60),
    HOMEWORK("homework", "📚", R.string.r_homework, 18 * 60),
    BATH("bath", "🛁", R.string.r_bath, 19 * 60 + 30),
    DINNER("dinner", "🍽️", R.string.r_dinner, 20 * 60),
    SLEEP("sleep", "🌙", R.string.r_sleep, 21 * 60),
}

val STICKERS = listOf(
    "🐶", "🐱", "🦁", "🐯", "🐼", "🐨", "🐸", "🐵", "🦄", "🐙",
    "🦋", "🐞", "🐢", "🐬", "🦖", "🚀", "🚂", "🚁", "🌈", "⭐",
    "🌻", "🍓", "🍩", "🍦", "🎈", "🎁", "🏆", "👑", "💎", "🎨",
)

/* ---------- the whole app's saved state ---------- */

class AppState(private val sp: SharedPreferences) {
    var lang by StrPref(sp, "lang")
    var age by IntPref(sp, "age", -1)              // 0 = 4–5 yrs, 1 = 6 yrs, 2 = 7–8 yrs
    var stars by IntPref(sp, "stars", 0)
    var unlocked by BoolPref(sp, "unlocked", false)
    var themeIndex by IntPref(sp, "theme", 0)
    var autoTheme by BoolPref(sp, "autoTheme", true)
    var showRoman by BoolPref(sp, "roman", true)
    var showZones by BoolPref(sp, "zones", true)
    var showMinuteNums by BoolPref(sp, "minNums", true)
    var sound by BoolPref(sp, "sound", true)
    var voice by BoolPref(sp, "voice", true)
    var lastDaily by IntPref(sp, "lastDaily", -1)
    private var stickersRaw by StrPref(sp, "stickers")

    init {
        // Developer's personal build: always fully unlocked.
        if (OWNER_BUILD) unlocked = true
    }

    val langCode: String get() = lang ?: "en"

    val firstLaunch: Long = sp.getLong("first", 0L).let {
        if (it == 0L) {
            val now = System.currentTimeMillis(); sp.edit().putLong("first", now).apply(); now
        } else it
    }

    fun trialDaysLeft(): Int {
        val used = ((System.currentTimeMillis() - firstLaunch) / 86_400_000L).toInt()
        return (TRIAL_DAYS - used).coerceIn(0, TRIAL_DAYS)
    }

    /** Full access = bought, or still inside the 15-day free trial. */
    val isFull: Boolean get() = unlocked || trialDaysLeft() > 0

    fun applyAgeDefaults(level: Int) {
        age = level
        showRoman = level >= 1
        showMinuteNums = level >= 1
        showZones = true
    }

    /* ---- clock styles ---- */
    fun themeAvailable(i: Int): Boolean =
        i == 0 || (isFull && stars >= THEMES[i].starsNeeded)

    fun nextTheme(from: Int): Int {
        for (k in 1..THEMES.size) {
            val i = (from + k) % THEMES.size
            if (themeAvailable(i)) return i
        }
        return 0
    }

    /** Called when the play clock opens: rotates to the next style the child has earned. */
    fun themeForVisit(): Int {
        if (!themeAvailable(themeIndex)) themeIndex = 0
        if (autoTheme) themeIndex = nextTheme(themeIndex)
        return themeIndex
    }

    /* ---- stickers ---- */
    val stickers: Set<Int>
        get() = stickersRaw.orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet()

    fun awardSticker(): Int? {
        val have = stickers
        val free = STICKERS.indices.filter { it !in have }
        if (free.isEmpty()) return null
        val s = free.random()
        stickersRaw = (have + s).joinToString(",")
        return s
    }

    /* ---- routines ---- */
    val routineTimes = mutableStateMapOf<String, Int>().apply {
        Routine.entries.forEach { put(it.id, sp.getInt("r_" + it.id, it.defaultMin)) }
    }

    fun routineTime(r: Routine): Int = routineTimes[r.id] ?: r.defaultMin

    fun setRoutine(r: Routine, minutes: Int) {
        val v = ((minutes % 1440) + 1440) % 1440
        routineTimes[r.id] = v
        sp.edit().putInt("r_" + r.id, v).apply()
    }

    /* ---- daily challenge ---- */
    fun today(): Int = LocalDate.now().toEpochDay().toInt()
    val dailyDone: Boolean get() = lastDaily == today()
    var dailyStreak by IntPref(sp, "streak", 0)

    /** Days in a row the daily challenge was played (0 once a day is missed). */
    val currentStreak: Int get() = if (lastDaily >= today() - 1) dailyStreak else 0

    fun markDailyDone() {
        val t = today()
        if (lastDaily == t) return
        dailyStreak = if (lastDaily == t - 1) dailyStreak + 1 else 1
        lastDaily = t
    }

    /* ---- progress stats (shown in Parents' corner) ---- */
    fun record(type: ChallengeType, ok: Boolean, target: Int) {
        val k = if (ok) "ok_" else "bad_"
        sp.edit().putInt(k + type.name, sp.getInt(k + type.name, 0) + 1).apply()
        if (!ok) {
            val key = target % 720
            val map = missed().toMutableMap()
            map[key] = (map[key] ?: 0) + 1
            sp.edit().putString("missed", map.entries.joinToString(";") { "${it.key}:${it.value}" }).apply()
        }
    }

    fun finishRound(type: ChallengeType?, earned: Int) {
        sp.edit().putInt("rounds", rounds() + 1).apply()
        if (type != null && earned > best(type)) sp.edit().putInt("best_" + type.name, earned).apply()
    }

    fun rounds(): Int = sp.getInt("rounds", 0)
    fun best(type: ChallengeType): Int = sp.getInt("best_" + type.name, 0)

    fun accuracy(type: ChallengeType): Int? {
        val ok = sp.getInt("ok_" + type.name, 0)
        val bad = sp.getInt("bad_" + type.name, 0)
        return if (ok + bad == 0) null else ok * 100 / (ok + bad)
    }

    private fun missed(): Map<Int, Int> =
        sp.getString("missed", "").orEmpty().split(';').mapNotNull {
            val p = it.split(':')
            if (p.size == 2) p[0].toIntOrNull()?.let { k -> p[1].toIntOrNull()?.let { v -> k to v } } else null
        }.toMap()

    fun trickyTimes(): List<Pair<Int, Int>> = missed().entries.sortedByDescending { it.value }.take(6).map { it.key to it.value }
}
