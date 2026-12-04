package fr.cyring.battman

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import java.util.Locale

object C {
    const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L

    const val FONT_SIZE_SYSTEM: Int = 0
    const val FONT_SIZE_SMALL: Int = FONT_SIZE_SYSTEM + 1
    const val FONT_SIZE_MEDIUM: Int = FONT_SIZE_SMALL + 1
    const val FONT_SIZE_LARGE: Int = FONT_SIZE_MEDIUM + 1

    const val THEME_SYSTEM: Int = 0
    const val THEME_LIGHT: Int = THEME_SYSTEM + 1
    const val THEME_DARK: Int = THEME_LIGHT + 1

    const val BATTERY_ALERT_THRESHOLD = 10
    const val MIN_ALERT_THRESHOLD = 0
    const val MAX_ALERT_THRESHOLD = 100

    const val DEFAULT_MAX_ALERTS = 3
    const val MIN_MAX_ALERTS = 0
    const val MAX_MAX_ALERTS = 10

    const val CASE_FOCUS = 0
    const val CASE_AWAY = 1

    const val PREF_FOCUS = "focusRefresh"
    const val PREF_AWAY = "awayRefresh"

    const val PREF_TIME_FOCUS = "focusRefreshTime"
    const val PREF_TIME_AWAY = "awayRefreshTime"

    const val MIN_TIME_FOCUS = 0L
    const val MAX_TIME_FOCUS = 25000L
    const val DEFAULT_TIME_FOCUS = 3000L

    const val MIN_TIME_AWAY = 0L
    const val MAX_TIME_AWAY = 360L
    const val DEFAULT_TIME_AWAY = 15L

    const val DEFAULT_AUTO_FOCUS = true
    const val DEFAULT_AUTO_AWAY = false

    const val DEEP_ROW_HEAD: Int = 0
    const val LEVEL: Int = DEEP_ROW_HEAD
    const val CYCLE: Int = LEVEL + 1
    const val STATUS: Int = CYCLE + 1
    const val HEALTH: Int = STATUS + 1
    const val TECH: Int = HEALTH + 1
    const val VOLTAGE: Int = TECH + 1
    const val TEMP: Int = VOLTAGE + 1
    const val ENERGY: Int = TEMP + 1
    const val CHARGE: Int = ENERGY + 1
    const val CURRENT: Int = CHARGE + 1
    const val AVG: Int = CURRENT + 1
    const val PLUG: Int = AVG + 1
    const val REMAIN: Int = PLUG + 1
    const val FULL: Int = REMAIN + 1
    const val BAT_SAV: Int = FULL + 1
    const val THERMAL: Int = BAT_SAV + 1
    const val PRESENT: Int = THERMAL + 1
    const val BAT_LOW: Int = PRESENT + 1
    const val PREDICT: Int = BAT_LOW + 1
    const val EMPTY: Int = PREDICT + 1
    const val BRIGHT: Int = EMPTY + 1
    const val ADAPTIVE: Int = BRIGHT + 1
    const val DARK_MOD: Int = ADAPTIVE + 1
    const val NIGHT_LT: Int = DARK_MOD + 1
    const val TOUCH: Int = NIGHT_LT + 1
    const val SMOOTH: Int = TOUCH + 1
    const val DISP_RES: Int = SMOOTH + 1
    const val DENSITY: Int = DISP_RES + 1
    const val TIMEOUT: Int = DENSITY + 1
    const val SCR_SAV: Int = TIMEOUT + 1
    const val SCR_OFF: Int = SCR_SAV + 1
    const val AWAKE: Int = SCR_OFF + 1
    const val TORCH: Int = AWAKE + 1
    const val AUDIO: Int = TORCH + 1
    const val LOCATION: Int = AUDIO + 1
    const val BT_MOD: Int = LOCATION + 1
    const val WIFI: Int = BT_MOD + 1
    const val CELLULAR: Int = WIFI + 1
    const val INTERNET: Int = CELLULAR + 1
    const val AIRPLANE: Int = INTERNET + 1
    const val AI_AS: Int = AIRPLANE + 1
    const val AI_NPU: Int = AI_AS + 1
    const val AI_INPUT: Int = AI_NPU + 1
    const val AI_NLP: Int = AI_INPUT + 1
    const val AI_VLM: Int = AI_NLP + 1
    const val AI_VOICE: Int = AI_VLM + 1
    const val DEEP_ROW_TAIL: Int = AI_VOICE + 1
    // Boot Stages
    object STAGE {
        const val CTRL = 0
        const val THM = CTRL + 1
        const val DATA = THM + 1
    }
}

fun Long.hasStage(bit: Int): Boolean = (this and (1L shl bit)) != 0L
fun Long.withStage(bit: Int): Long = this or (1L shl bit)
//TODO: Reserved fun Long.withoutStage(bit: Int): Long = this and (1L shl bit).inv()

/*TODO: Reserved functions
fun SharedPreferences.getLongInBounds(key: String, min: Long, max: Long, default: Long): Long {
    val value = getLong(key, default)
    return if (value in min..max) value else default
}

fun SharedPreferences.getIntInBounds(key: String, min: Int, max: Int, default: Int): Int {
    val value = getInt(key, default)
    return if (value in min..max) value else default
}
*/
fun currentLocale(cfg: Configuration): Locale {
    return if (cfg.locales.isEmpty == false) {
        cfg.locales[0]
    } else {
        Locale.getDefault()
    }
}

enum class Net {
    UNAVAILABLE,
    DISCONNECTED,
    CONNECTED
}

enum class AiCapability {
    AI_SA_CAP,
    AI_CORE_CAP,
    AI_PROMPT_CAP,
    AI_NLP_CAP,
    AI_VLM_CAP,
    AI_SPEECH_CAP
}

object Preferences {
    private const val DEFAULT_PREFS_NAME = "BattMan"

    private fun store(context: Context, name: String): SharedPreferences {
        return context.getSharedPreferences(name, Context.MODE_PRIVATE)
    }

    fun getInt(
        context: Context,
        key: String,
        default: Int,
        name: String = DEFAULT_PREFS_NAME
    ): Int {
        return store(context, name).getInt(key, default)
    }

    @Suppress("ApplySharedPref")
    fun putInt(
        context: Context,
        key: String,
        value: Int,
        commit: Boolean = false,
        name: String = DEFAULT_PREFS_NAME
    ) {
        val editor = store(context, name).edit()
        editor.putInt(key, value)
        if (commit == true) {
            editor.commit()
        } else {
            editor.apply()
        }
    }

    fun getIntInBounds(
        context: Context,
        key: String,
        min: Int,
        max: Int,
        default: Int,
        name: String = DEFAULT_PREFS_NAME
    ): Int {
        val value = getInt(context, key, default, name)
        if (value in min..max) {
            return value
        }
        return default
    }

    fun getLong(
        context: Context,
        key: String,
        default: Long,
        name: String = DEFAULT_PREFS_NAME
    ): Long {
        return store(context, name).getLong(key, default)
    }

    @Suppress("ApplySharedPref")
    fun putLong(
        context: Context,
        key: String,
        value: Long,
        commit: Boolean = false,
        name: String = DEFAULT_PREFS_NAME
    ) {
        val editor = store(context, name).edit()
        editor.putLong(key, value)
        if (commit == true) {
            editor.commit()
        } else {
            editor.apply()
        }
    }

    fun getLongInBounds(
        context: Context,
        key: String,
        min: Long,
        max: Long,
        default: Long,
        name: String = DEFAULT_PREFS_NAME
    ): Long {
        val value = getLong(context, key, default, name)
        if (value in min..max) {
            return value
        }
        return default
    }

    fun getBoolean(
        context: Context,
        key: String,
        default: Boolean,
        name: String = DEFAULT_PREFS_NAME
    ): Boolean {
        return store(context, name).getBoolean(key, default)
    }

    @Suppress("ApplySharedPref")
    fun putBoolean(
        context: Context,
        key: String,
        value: Boolean,
        commit: Boolean = false,
        name: String = DEFAULT_PREFS_NAME
    ) {
        val editor = store(context, name).edit()
        editor.putBoolean(key, value)
        if (commit == true) {
            editor.commit()
        } else {
            editor.apply()
        }
    }

    fun getString(
        context: Context,
        key: String,
        default: String? = null,
        name: String = DEFAULT_PREFS_NAME
    ): String? {
        return store(context, name).getString(key, default)
    }

    fun putString(
        context: Context,
        key: String,
        value: String?,
        commit: Boolean = false,
        name: String = DEFAULT_PREFS_NAME
    ): Boolean {
        val editor = store(context, name).edit()
        editor.putString(key, value)
        if (commit == true) {
            return editor.commit()
        } else {
            editor.apply()
            return true
        }
    }

    fun remove(
        context: Context,
        key: String,
        commit: Boolean = false,
        name: String = DEFAULT_PREFS_NAME
    ): Boolean {
        val editor = store(context, name).edit()
        editor.remove(key)
        if (commit == true) {
            return editor.commit()
        } else {
            editor.apply()
            return true
        }
    }

    fun getAll(
        context: Context,
        name: String = DEFAULT_PREFS_NAME
    ): Map<String, *> {
        return store(context, name).all
    }
}

object RuleStore {
    private const val PREFS_NAME = "BattMan.Rules"
    private val cache = mutableMapOf<String, String>()
    private var initialized = false

    fun init(context: Context) {
        if (initialized == false) {
            Preferences.getAll(context, PREFS_NAME).forEach { (key, value) ->
                if (value is String) {
                    cache[key] = value
                }
            }
            initialized = true
        }
    }

    private fun nameOf(context: Context, key: Int): String? =
        if (key != 0) {
            context.resources.getResourceEntryName(key)
        } else
            null

    fun resolve(context: Context, key: Int, defaultExpr: String): String =
        nameOf(context, key)?.let { cache[it] } ?: defaultExpr

    fun save(context: Context, key: Int, expr: String): Boolean {
        val name = nameOf(context, key)
        if (name != null) {
            cache[name] = expr
            return Preferences.putString(context, name, expr, commit = true, name = PREFS_NAME)
        } else
            return false
    }

    fun resetToDefault(context: Context, key: Int): Boolean {
        val name = nameOf(context, key)
        if (name != null) {
            cache.remove(name)
            return Preferences.remove(context, name, commit = true, name = PREFS_NAME)
        } else
            return false
    }
}