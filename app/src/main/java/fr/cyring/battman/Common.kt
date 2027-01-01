package fr.cyring.battman

import android.content.Context
import android.content.ContentResolver
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.LocaleList
import android.os.Looper
import android.provider.Settings
import androidx.annotation.StringRes
import android.annotation.SuppressLint
import java.util.Locale
import org.xmlpull.v1.XmlPullParser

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
    const val FACTORY: Int = AVG + 1
    const val EST_CAP: Int = FACTORY + 1
    const val PLUG: Int = EST_CAP + 1
    const val REMAIN: Int = PLUG + 1
    const val FULL: Int = REMAIN + 1
    const val BAT_SAV: Int = FULL + 1
    const val HEADROOM: Int = BAT_SAV + 1
    const val THERMAL: Int = HEADROOM + 1
    const val PRESENT: Int = THERMAL + 1
    const val BAT_LOW: Int = PRESENT + 1
    const val PREDICT: Int = BAT_LOW + 1
    const val EMPTY: Int = PREDICT + 1
    const val ADAPT_CN: Int = EMPTY + 1
    const val DAT_SAVER: Int = ADAPT_CN + 1
    const val BRIGHT: Int = DAT_SAVER + 1
    const val ADAPTIVE: Int = BRIGHT + 1
    const val DARK_MOD: Int = ADAPTIVE + 1
    const val NIGHT_LT: Int = DARK_MOD + 1
    const val INVERSION: Int = NIGHT_LT + 1
    const val EXTRA_DIM: Int = INVERSION + 1
    const val TOUCH: Int = EXTRA_DIM + 1
    const val UI_MODE: Int = TOUCH + 1
    const val SMOOTH: Int = UI_MODE + 1
    @Suppress("SpellCheckingInspection")
    const val DISP_RES: Int = SMOOTH + 1
    const val DENSITY: Int = DISP_RES + 1
    const val HDR: Int = DENSITY + 1
    const val ARR: Int = HDR + 1
    const val TIMEOUT: Int = ARR + 1
    const val SCR_SAV: Int = TIMEOUT + 1
    const val SCR_OFF: Int = SCR_SAV + 1
    const val AWAKE: Int = SCR_OFF + 1
    const val SCR_CAST: Int = AWAKE + 1
    const val DND: Int = SCR_CAST + 1
    const val TORCH: Int = DND + 1
    const val AUDIO: Int = TORCH + 1
    const val RINGER: Int = AUDIO + 1
    const val LOCATION: Int = RINGER + 1
    const val BT_MOD: Int = LOCATION + 1
    const val NFC: Int = BT_MOD + 1
    const val WIFI: Int = NFC + 1
    const val CELLULAR: Int = WIFI + 1
    const val INTERNET: Int = CELLULAR + 1
    const val AIRPLANE: Int = INTERNET + 1
    const val A11Y_SVC: Int = AIRPLANE + 1
    const val A11Y_TOUCH: Int = A11Y_SVC + 1
    const val A11Y_SPK: Int = A11Y_TOUCH + 1
    const val A11Y_HAPTIC: Int = A11Y_SPK + 1
    const val A11Y_AUD: Int = A11Y_HAPTIC + 1
    const val A11Y_VIS: Int = A11Y_AUD + 1
    const val A11Y_GEN: Int = A11Y_VIS + 1
    const val A11Y_BRA: Int = A11Y_GEN + 1
    const val AI_AS: Int = A11Y_BRA + 1
    const val AI_NPU: Int = AI_AS + 1
    const val AI_INPUT: Int = AI_NPU + 1
    const val AI_NLP: Int = AI_INPUT + 1
    const val AI_VLM: Int = AI_NLP + 1
    const val AI_VOICE: Int = AI_VLM + 1
    const val XIAO_AS: Int = AI_VOICE + 1
    const val XIAO_INPUT: Int = XIAO_AS + 1
    const val XIAO_NLP: Int = XIAO_INPUT + 1
    const val XIAO_VOICE: Int = XIAO_NLP + 1
    const val BIXBY_AS: Int = XIAO_VOICE + 1
    const val BIXBY_INPUT: Int = BIXBY_AS + 1
    const val BIXBY_NLP: Int = BIXBY_INPUT + 1
    const val BIXBY_VLM: Int = BIXBY_NLP + 1
    const val BIXBY_VOICE: Int = BIXBY_VLM + 1
    const val DEEP_ROW_TAIL: Int = BIXBY_VOICE + 1
}

fun currentLocale(cfg: Configuration): Locale {
    return if (cfg.locales.isEmpty == false) {
        cfg.locales[0]
    } else {
        Locale.getDefault()
    }
}

private var cachedLanguageList: List<String>? = null

fun languageList(ctx: Context): List<String> {
    cachedLanguageList?.let { return it }

    val baseConfig = ctx.resources.configuration
    val seenLanguages = mutableSetOf<String>()

    val result = buildList {
        for (loc in Locale.getAvailableLocales()) {
            val lang = loc.language
            if (lang.isEmpty() || seenLanguages.add(lang) == false) {
                continue
            }
            val cfg = Configuration(baseConfig).apply { setLocale(loc) }
            val code = ctx.createConfigurationContext(cfg)
                .getString(R.string.language)
                .trim()
            if (code.isNotEmpty() && code !in this) {
                add(code)
            }
        }
    }

    cachedLanguageList = result
    return result
}

fun restoreLocaleFromTag(
    ctx: Context,
    cfg: Configuration,
    languageTag: String,
    targetContext: Context = ctx,
    langList: List<String> = languageList(ctx)
): Configuration {
    val targetLocale = Locale.forLanguageTag(languageTag)
    if (targetLocale.language.isEmpty()) {
        return cfg
    }

    val orderedLocales = buildList {
        add(targetLocale)
        for (code in langList) {
            val loc = Locale.forLanguageTag(code)
            val sameLanguage = loc.language.equals(targetLocale.language, ignoreCase = true)
            val sameExactTag = loc.toLanguageTag().equals(targetLocale.toLanguageTag(), ignoreCase = true)
            if (sameLanguage == false && sameExactTag == false) {
                add(loc)
            }
        }
    }

    Locale.setDefault(orderedLocales.first())

    val config = Configuration(cfg).apply {
        setLocales(LocaleList(*orderedLocales.toTypedArray()))
    }

    @Suppress("DEPRECATION")
    targetContext.resources.updateConfiguration(config, targetContext.resources.displayMetrics)

    if (ctx !== targetContext) {
        @Suppress("DEPRECATION")
        ctx.resources.updateConfiguration(config, ctx.resources.displayMetrics)
    }

    return config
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

    fun getAll(
        context: Context,
        name: String = DEFAULT_PREFS_NAME
    ): Map<String, *> {
        return store(context, name).all
    }
}

object AppConfig {
    val DEBUG: Boolean by lazy {
        runCatching {
            Class.forName("fr.cyring.battman.BuildConfig").getField("DEBUG").getBoolean(null)
        }.getOrDefault(false)
    }

    val VERSION_NAME: String by lazy {
        runCatching {
            Class.forName("fr.cyring.battman.BuildConfig").getField("VERSION_NAME").get(null) as String
        }.getOrDefault("")
    }

    val ENABLE_FIREBASE: Boolean by lazy {
        runCatching {
            Class.forName("fr.cyring.battman.BuildConfig").getField("ENABLE_FIREBASE").getBoolean(null)
        }.getOrDefault(false)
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
}

object Resolver {
    val mainHandler = Handler(Looper.getMainLooper())

    fun safeUriFor(uriProvider: () -> Uri?): Uri? {
        return try {
            uriProvider()
        } catch (_: Exception) {
            null
        }
    }

    fun safeRegister(
        contentResolver: ContentResolver,
        uri: Uri?,
        observer: ContentObserver,
        notifyForDescendants: Boolean = false
    ): Boolean {
        val target = uri ?: return false
        return try {
            contentResolver.registerContentObserver(target, notifyForDescendants, observer)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun safeUnregister(
        contentResolver: ContentResolver,
        observer: ContentObserver
    ) {
        try {
            contentResolver.unregisterContentObserver(observer)
        } catch (_: SecurityException) {
            // NOP
        } catch (_: IllegalStateException) {
            // NOP
        }
    }

    fun safeSecureString(
        contentResolver: ContentResolver,
        key: String
    ): String? {
        return try {
            Settings.Secure.getString(contentResolver, key)
        } catch (_: Exception) {
            null
        }
    }

    fun safeGlobalInt(
        contentResolver: ContentResolver,
        key: String,
        defaultValue: Int = 0
    ): Int {
        return try {
            Settings.Global.getInt(contentResolver, key, defaultValue)
        } catch (_: Exception) {
            defaultValue
        }
    }

    fun safeSecureInt(
        contentResolver: ContentResolver,
        key: String,
        defaultValue: Int? = null
    ): Int? {
        return try {
            Settings.Secure.getInt(contentResolver, key)
        } catch (_: Exception) {
            defaultValue
        }
    }
}

sealed interface EnumTextOrRes {
    data class Raw(val value: CharSequence) : EnumTextOrRes
    data class ResEnum(@StringRes val resource: Int) : EnumTextOrRes

    fun resolve(context: Context): CharSequence = when (this) {
        is Raw -> value
        is ResEnum -> context.getString(resource)
    }
}

@SuppressLint("DiscouragedApi")
fun readSystemXmlItemText(
    resName: String,
    resType: String = "xml",
    packageName: String = "android",
    tagName: String = "item",
    attrName: String = "name",
    attrValue: String,
    trim: Boolean = true,
): String? {
    val sysRes = Resources.getSystem()
    val resId = sysRes.getIdentifier(resName, resType, packageName)
    if (resId != 0) {
        var parser: XmlResourceParser? = null
        return try {
            parser = sysRes.getXml(resId)
            var event = parser.eventType
            var matchingTag = false

            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        matchingTag = parser.name == tagName &&
                                parser.getAttributeValue(null, attrName) == attrValue
                    }

                    XmlPullParser.TEXT -> {
                        if (matchingTag) {
                            val raw = parser.text ?: return null
                            return if (trim) raw.trim() else raw
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        if (parser.name == tagName) matchingTag = false
                    }
                }
                event = parser.next()
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            parser?.close()
        }
    } else
        return null
}