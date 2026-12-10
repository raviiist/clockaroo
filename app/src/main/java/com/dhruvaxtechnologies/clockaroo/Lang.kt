package com.dhruvaxtechnologies.clockaroo

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Languages the whole app (screens + spoken time) can run in. Add a new one here + a values-xx folder. */
enum class AppLang(val code: String, val nativeName: String, val sample: String, val ttsTag: String) {
    EN("en", "English", "Aa", "en-IN"),
    HI("hi", "हिन्दी", "अ", "hi-IN"),
    KN("kn", "ಕನ್ನಡ", "ಅ", "kn-IN"),
    TA("ta", "தமிழ்", "அ", "ta-IN"),
    TE("te", "తెలుగు", "అ", "te-IN"),
    BN("bn", "বাংলা", "অ", "bn-IN"),
    ZH("zh", "中文", "文", "zh-CN"),
    ES("es", "Español", "Ñ", "es-ES"),
    AR("ar", "العربية", "ع", "ar-SA"),
    FR("fr", "Français", "Fr", "fr-FR"),
    PT("pt", "Português", "Ã", "pt-BR"),
    RU("ru", "Русский", "Я", "ru-RU"),
    JA("ja", "日本語", "あ", "ja-JP"),
    DE("de", "Deutsch", "Ä", "de-DE");

    val ttsLocale: Locale get() = Locale.forLanguageTag(ttsTag)

    companion object {
        fun of(code: String?): AppLang = entries.firstOrNull { it.code == code } ?: EN
    }
}

/** Standard Android way: wrap the Activity context with the chosen locale so every string resource follows it. */
object LocaleHelper {
    fun wrap(base: Context): Context {
        val code = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString("lang", null)
            ?: return base
        val locale = Locale.forLanguageTag(code)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}

/** How a time is said in each language, in the way children learn it at school. */
object TimeWords {

    fun norm(total: Int): Int = ((total % 1440) + 1440) % 1440

    /** "3:05" style, 12-hour, always Latin digits like a real digital clock. */
    fun digital(total: Int): String {
        val t = norm(total)
        val h = (t / 60) % 12
        return String.format(Locale.US, "%d:%02d", if (h == 0) 12 else h, t % 60)
    }

    fun isAm(total: Int): Boolean = norm(total) < 720

    fun phrase(lang: String, total: Int): String {
        val t = norm(total)
        val h24 = t / 60
        val m = t % 60
        val h = if (h24 % 12 == 0) 12 else h24 % 12
        val nx = if (h == 12) 1 else h + 1
        return when (lang) {
            "hi" -> hi(h, nx, m)
            "kn" -> kn(h, m)
            "es" -> es(h, nx, m)
            "zh" -> zh(h, m)
            "ta" -> if (m == 0) "$h மணி" else "$h மணி $m நிமிடம்"
            "te" -> if (m == 0) "$h గంటలు" else "$h గంటల $m నిమిషాలు"
            "bn" -> bn(h, nx, m)
            "ar" -> ar(h, nx, m)
            "fr" -> fr(h, nx, m)
            "pt" -> pt(h, nx, m)
            "ru" -> ru(h, m)
            "ja" -> when (m) {
                0 -> "${h}時ちょうど"
                30 -> "${h}時半"
                else -> "${h}時${m}分"
            }
            "de" -> de(h, nx, m)
            else -> en(h, nx, m)
        }
    }

    private fun en(h: Int, nx: Int, m: Int): String = when {
        m == 0 -> "$h o'clock"
        m == 15 -> "quarter past $h"
        m == 30 -> "half past $h"
        m == 45 -> "quarter to $nx"
        m < 30 -> if (m == 1) "1 minute past $h" else "$m minutes past $h"
        else -> (60 - m).let { if (it == 1) "1 minute to $nx" else "$it minutes to $nx" }
    }

    private fun hi(h: Int, nx: Int, m: Int): String = when {
        m == 0 -> "$h बजे"
        m == 30 -> when (h) {
            1 -> "डेढ़ बजे"
            2 -> "ढाई बजे"
            else -> "साढ़े $h बजे"
        }
        m == 15 -> "सवा $h बजे"
        m == 45 -> "पौने $nx बजे"
        m < 30 -> "$h बजकर $m मिनट"
        else -> "$nx बजने में ${60 - m} मिनट"
    }

    private fun kn(h: Int, m: Int): String =
        if (m == 0) "$h ಗಂಟೆ" else "$h ಗಂಟೆ $m ನಿಮಿಷ"

    private fun es(h: Int, nx: Int, m: Int): String {
        fun hr(x: Int) = if (x == 1) "la una" else "las $x"
        fun verb(x: Int) = if (x == 1) "Es" else "Son"
        return when {
            m == 0 -> "${verb(h)} ${hr(h)} en punto"
            m == 15 -> "${verb(h)} ${hr(h)} y cuarto"
            m == 30 -> "${verb(h)} ${hr(h)} y media"
            m == 45 -> "${verb(nx)} ${hr(nx)} menos cuarto"
            m < 30 -> "${verb(h)} ${hr(h)} y $m"
            else -> "${verb(nx)} ${hr(nx)} menos ${60 - m}"
        }
    }

    private fun zh(h: Int, m: Int): String = when (m) {
        0 -> "${h}点整"
        15 -> "${h}点一刻"
        30 -> "${h}点半"
        45 -> "${h}点三刻"
        else -> "${h}点${m}分"
    }

    private fun bn(h: Int, nx: Int, m: Int): String = when {
        m == 0 -> "$h টা"
        m == 30 -> when (h) {
            1 -> "দেড়টা"
            2 -> "আড়াইটা"
            else -> "সাড়ে $h টা"
        }
        m == 15 -> "সোয়া $h টা"
        m == 45 -> "পৌনে $nx টা"
        else -> "$h টা $m মিনিট"
    }

    private fun ar(h: Int, nx: Int, m: Int): String = when {
        m == 0 -> "الساعة $h"
        m == 15 -> "الساعة $h والربع"
        m == 30 -> "الساعة $h والنصف"
        m == 45 -> "الساعة $nx إلا ربعاً"
        m < 30 -> "الساعة $h و $m دقيقة"
        else -> "الساعة $nx إلا ${60 - m} دقيقة"
    }

    private fun fr(h: Int, nx: Int, m: Int): String {
        fun hr(x: Int) = if (x == 1) "1 heure" else "$x heures"
        return when {
            m == 0 -> "Il est ${hr(h)}"
            m == 15 -> "Il est ${hr(h)} et quart"
            m == 30 -> "Il est ${hr(h)} et demie"
            m == 45 -> "Il est ${hr(nx)} moins le quart"
            m < 30 -> "Il est ${hr(h)} $m"
            else -> "Il est ${hr(nx)} moins ${60 - m}"
        }
    }

    private fun pt(h: Int, nx: Int, m: Int): String {
        fun hr(x: Int) = if (x == 1) "É 1 hora" else "São $x horas"
        return when {
            m == 0 -> hr(h)
            m == 15 -> "$h e quinze"
            m == 30 -> "$h e meia"
            m < 30 -> "$h e $m"
            else -> "${60 - m} para ${if (nx == 1) "a 1" else "as $nx"}"
        }
    }

    private fun ru(h: Int, m: Int): String {
        fun plural(n: Int, one: String, few: String, many: String): String {
            val t = n % 100
            val u = n % 10
            return when {
                t in 11..14 -> many
                u == 1 -> one
                u in 2..4 -> few
                else -> many
            }
        }
        val hw = "$h " + plural(h, "час", "часа", "часов")
        return if (m == 0) hw else "$hw $m " + plural(m, "минута", "минуты", "минут")
    }

    private fun de(h: Int, nx: Int, m: Int): String = when {
        m == 0 -> "$h Uhr"
        m == 15 -> "Viertel nach $h"
        m == 30 -> "halb $nx"
        m == 45 -> "Viertel vor $nx"
        m < 30 -> "$m nach $h"
        else -> "${60 - m} vor $nx"
    }

    /** Part of day, used for the sky and for speaking ("…, afternoon"). */
    fun periodRes(total: Int): Int {
        val h = norm(total) / 60
        return when (h) {
            in 5..11 -> R.string.period_morning
            in 12..16 -> R.string.period_afternoon
            in 17..19 -> R.string.period_evening
            else -> R.string.period_night
        }
    }

    fun periodEmoji(total: Int): String {
        val h = norm(total) / 60
        return when (h) {
            in 5..11 -> "🌅"
            in 12..16 -> "☀️"
            in 17..19 -> "🌇"
            else -> "🌙"
        }
    }

    private val ROMAN = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")
    fun roman(n: Int): String = ROMAN[(n - 1).coerceIn(0, 11)]
}
