package fr.cyring.battman.display

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.provider.Settings.System.getInt
import android.util.DisplayMetrics
import android.view.Display
import android.view.Display.HdrCapabilities.*
import android.widget.Toast
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import fr.cyring.battman.C
import fr.cyring.battman.M
import fr.cyring.battman.Preferences
import fr.cyring.battman.Resolver
import fr.cyring.battman.R
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.appendInlineIcon
import fr.cyring.battman.waitingStyle
import kotlin.Int
import kotlin.time.Duration.Companion.milliseconds

private const val UI_UNDEFINED: Int = 0
private const val UI_NORMAL: Int = UI_UNDEFINED + 1
private const val UI_DESK: Int = UI_NORMAL + 1
private const val UI_CAR: Int = UI_DESK + 1
private const val UI_TELEVISION: Int = UI_CAR + 1
private const val UI_APPLIANCE: Int = UI_TELEVISION + 1
private const val UI_WATCH: Int = UI_APPLIANCE + 1
private const val UI_VR_HEADSET: Int = UI_WATCH + 1
private const val UI_UNKNOWN: Int = UI_VR_HEADSET + 1
private const val UI_FAILURE: Int = UI_UNKNOWN + 1

private val uiResource = arrayOf(
    /* UI_UNDEFINED */  R.string.undefined,
    /* UI_NORMAL    */  R.string.ui_normal,
    /* UI_DESK      */  R.string.ui_desk,
    /* UI_CAR       */  R.string.ui_car,
    /* UI_TELEVISION*/  R.string.ui_television,
    /* UI_APPLIANCE */  R.string.ui_appliance,
    /* UI_WATCH     */  R.string.ui_watch,
    /* UI_VR_HEADSET*/  R.string.ui_vr_headset,
    /* UI_UNKNOWN   */  R.string.unknown,
    /* UI_FAILURE   */  R.string.unsupported
)

data class DisplayInfo(
    val brightness: Int,
    val adaptive: Boolean,
    val darkState: Boolean,
    val nightState: Boolean?,
    val inversion: Boolean?,
    val extraDim: Boolean?,
    val touchKind: Int,
    val refreshRate: Float,
    val resolution: ResolutionMetrics,
    val density: DensityMetrics,
    val screenTimeoutMs: Long,
    val screenSaver: Boolean?,
    val stayAwake: Int,
    val ui: UiMode,
    val hdr: HdrCap,
    val arr: Int
) {
    data class ResolutionMetrics(
        val currentWidth: Int = 0,
        val currentHeight: Int = 0,
        val factoryWidth: Int = 0,
        val factoryHeight: Int = 0
    )

    data class DensityMetrics(
        val dpi: Int = 0,
        val ref: Int = 160,
        val scaling: Float = 0f,
        val percent: Float = 0f
    ) {
        companion object {
            fun percentFrom(
                dpi: Int,
                referenceDpi: Int = DisplayMetrics.DENSITY_DEFAULT
            ): Float {
                if ((dpi <= 0) || (referenceDpi <= 0)) {
                    return 0f
                }
                return ((dpi.toFloat() - referenceDpi.toFloat()) / referenceDpi.toFloat()) * 100f
            }

            fun from(
                dpi: Int,
                scaling: Float,
                referenceDpi: Int = DisplayMetrics.DENSITY_DEFAULT
            ): DensityMetrics {
                if (dpi <= 0) {
                    return DensityMetrics()
                }
                val resolvedScaling = if (scaling > 0f) {
                    scaling
                } else {
                    dpi.toFloat() / DisplayMetrics.DENSITY_DEFAULT.toFloat()
                }
                val percent = percentFrom(
                    dpi = dpi,
                    referenceDpi = referenceDpi
                )
                return DensityMetrics(
                    dpi = dpi,
                    ref = referenceDpi,
                    scaling = resolvedScaling,
                    percent = percent
                )
            }
        }
    }

    data class UiMode(
        val mode: Int
    )

    data class HdrCap(
        val type: Int
    )
}

private const val HDR_SDR: Int = 0
private const val DOLBY_VISION: Int = HDR_SDR + 1
private const val HDR10: Int = DOLBY_VISION + 1
private const val HLG: Int = HDR10 + 1
private const val HDR10_PLUS: Int = HLG + 1
private const val HLG_PLUS: Int = HDR10_PLUS + 1
private const val HDR_AUTO: Int = HLG_PLUS + 1
private const val HDR_INVALID: Int = HDR_AUTO + 1

private val hdrLogo: Array<Triple<String, Int, String>> = arrayOf(
    /* HDR_SDR      */  Triple(IG.SDR,      R.string._hdr_, "SDR"),
    /* DOLBY_VISION */  Triple(IG.HDR,      R.string._hdr_, "Dolby Vision"),
    /* HDR10        */  Triple(IG.HDR,      R.string._hdr_, "HDR10"),
    /* HLG          */  Triple(IG.HDR,      R.string._hdr_, "HLG"),
    /* HDR10_PLUS   */  Triple(IG.HDR_PLUS, R.string._hdr_, "HDR10+"),
    /* HLG_PLUS     */  Triple(IG.HDR_PLUS, R.string._hdr_, "HLG+"),
    /* HDR_AUTO     */  Triple(IG.HDR_AUTO, R.string._hdr_, "Auto"),
    /* HDR_INVALID  */  Triple(IG.HDR_OFF,  R.string._hdr_, "?")
)

private const val ARR_NO: Int = 0
private const val ARR_YES: Int = ARR_NO + 1
private const val ARR_NA: Int = ARR_YES + 1

private val arrLogo: Array<Triple<String, Int, Int>> = arrayOf(
    /* ARR_NO   */  Triple(IG.ARR, R.string._arr_, R.string.no),
    /* ARR_YES  */  Triple(IG.ARR, R.string._arr_, R.string.yes),
    /* ARR_NA   */  Triple(IG.WARN, R.string._warn_, R.string.unavailable)
)

object Display {
    fun collect(ctx: Context): DisplayInfo {
        val displayManager = ctx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val defaultDisplay = try {
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        } catch (_: Exception) {
            null
        }

        val resolver = ctx.contentResolver
        val sysConf = ctx.resources.configuration

        val brightness = try {
            getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, -1)
        } catch (_: Exception) {
            -1
        }

        val adaptive = try {
            getInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } catch (_: Exception) {
            false
        }

        val screenTimeoutMs = try {
            Settings.System.getLong(resolver, Settings.System.SCREEN_OFF_TIMEOUT, -1L)
        } catch (_: Exception) {
            -1L
        }

        val screenSaver = Resolver.safeSecureInt(resolver, "screensaver_enabled")?.let { it != 0 }

        val stayAwake = try {
            Settings.Global.getInt(ctx.contentResolver, Settings.Global.STAY_ON_WHILE_PLUGGED_IN)
        } catch (_: Exception) {
            -1
        }

        fun computeResolutionMetrics(display: Display?): DisplayInfo.ResolutionMetrics {
            if (display == null) {
                return DisplayInfo.ResolutionMetrics()
            }
            return try {
                val activeMode = display.mode ?: run {
                    return DisplayInfo.ResolutionMetrics()
                }
                val curWidth = activeMode.physicalWidth
                val curHeight = activeMode.physicalHeight
                if (curWidth <= 0 || curHeight <= 0) {
                    return DisplayInfo.ResolutionMetrics()
                }
                val modes = display.supportedModes.orEmpty()
                val factoryMode = modes.maxByOrNull { mode ->
                    mode.physicalWidth.toLong() * mode.physicalHeight.toLong()
                } ?: activeMode

                DisplayInfo.ResolutionMetrics(
                    currentWidth = curWidth,
                    currentHeight = curHeight,
                    factoryWidth = factoryMode.physicalWidth,
                    factoryHeight = factoryMode.physicalHeight
                )
            } catch (_: Exception) {
                DisplayInfo.ResolutionMetrics()
            }
        }

        val resolution: DisplayInfo.ResolutionMetrics = computeResolutionMetrics(defaultDisplay)
        val displayMetrics: DisplayMetrics = ctx.resources.displayMetrics

        val uiModeManager = ctx.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val uiModeType: Int = try {
            when (uiModeManager?.currentModeType) {
                Configuration.UI_MODE_TYPE_UNDEFINED -> UI_UNDEFINED
                Configuration.UI_MODE_TYPE_NORMAL -> UI_NORMAL
                Configuration.UI_MODE_TYPE_DESK -> UI_DESK
                Configuration.UI_MODE_TYPE_CAR -> UI_CAR
                Configuration.UI_MODE_TYPE_TELEVISION -> UI_TELEVISION
                Configuration.UI_MODE_TYPE_APPLIANCE -> UI_APPLIANCE
                Configuration.UI_MODE_TYPE_WATCH -> UI_WATCH
                Configuration.UI_MODE_TYPE_VR_HEADSET -> UI_VR_HEADSET
                else -> UI_UNKNOWN
            }
        } catch (_: Exception) {
            UI_FAILURE
        }

        @Suppress("DEPRECATION")
        val sdkSwitch = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                defaultDisplay?.mode?.supportedHdrTypes[0]
            } else {
                defaultDisplay?.hdrCapabilities?.supportedHdrTypes[0]
            }
        } catch (_: Exception) {
            null
        }
        val hdrType: Int = when (sdkSwitch) {
            /* 0x00000001 */    HDR_TYPE_DOLBY_VISION -> DOLBY_VISION
            /* 0x00000002 */    HDR_TYPE_HDR10 -> HDR10
            /* 0x00000003 */    HDR_TYPE_HLG -> HLG
            /* 0x00000004 */    HDR_TYPE_HDR10_PLUS -> HDR10_PLUS
            /* 0x00000006 */    HDR_TYPE_HLG_PLUS -> HLG_PLUS
            @Suppress("SpellCheckingInspection")
            /* 0xFFFFFFFF */    HDR_TYPE_INVALID -> HDR_INVALID
            else -> if (defaultDisplay != null  && defaultDisplay.isHdr == true) HDR_AUTO else HDR_SDR
        }

        val arr: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && defaultDisplay != null) {
            if (defaultDisplay.hasArrSupport())
                ARR_YES
            else
                ARR_NO
        } else {
            ARR_NA
        }

        return DisplayInfo(
            brightness = brightness,
            adaptive = adaptive,
            darkState = (sysConf.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES,
            nightState = Resolver.safeSecureInt(resolver, "night_display_activated")?.let { it != 0 },
            inversion = Resolver.safeSecureInt(resolver, Settings.Secure.ACCESSIBILITY_DISPLAY_INVERSION_ENABLED)?.let { it != 0 },
            extraDim = Resolver.safeSecureInt(resolver, "reduce_bright_colors_activated")?.let { it != 0 },
            touchKind = sysConf.touchscreen,
            refreshRate = try {
                defaultDisplay?.refreshRate ?: 0f
            } catch (_: Exception) {
                0f
            },
            resolution = resolution,
            density = DisplayInfo.DensityMetrics.from(
                dpi = displayMetrics.densityDpi,
                scaling = displayMetrics.density
            ),
            screenTimeoutMs = screenTimeoutMs,
            screenSaver = screenSaver,
            stayAwake = stayAwake,
            ui = DisplayInfo.UiMode(
                mode = uiModeType
            ),
            hdr = DisplayInfo.HdrCap(
                type = hdrType
            ),
            arr = arr
        )
    }

    fun buildBrightness(ctx: Context, display: DisplayInfo): AnnotatedString = AnnotatedString(
        if (display.brightness >= 0) {
            display.brightness.toString()
        } else {
            ctx.getString(
                R.string.unknown
            )
        } + "/255"
    )

    fun buildAdaptiveMode(ctx: Context, display: DisplayInfo): AnnotatedString =
        if (display.adaptive) {
            buildAnnotatedString {
                appendInlineIcon(IG.BRIGHTNESS_AUTO, ctx.getString(R.string._display_))
                append(' ')
                append(ctx.getString(R.string.yes))
            }
        } else {
            AnnotatedString(ctx.getString(R.string.no))
        }

    fun buildDarkTheme(ctx: Context, display: DisplayInfo) = buildAnnotatedString {
        val themeMode = Preferences.getInt(ctx, "themeMode", C.THEME_SYSTEM)
        var space: Char

        appendInlineIcon(IG.THEME)
        append(' ')

        if (display.darkState) { append("[SYS]"); space = Char(0) }
        else { withStyle(M.labelOff) { append("SYS") }; space = ' ' }

        if (themeMode == C.THEME_DARK)  { append("[APP]") }
        else { if (space != Char(0)) append(space); withStyle(M.labelOff) { append("APP") } }
    }

    fun buildNightLight(ctx: Context, display: DisplayInfo): AnnotatedString =
        when (display.nightState) {
            true -> buildAnnotatedString {
                appendInlineIcon(IG.NIGHT_LT_ON, ctx.getString(R.string._night_light_on))
                append(' ')
                append(ctx.getString(R.string.activated))
            }
            false -> buildAnnotatedString {
                appendInlineIcon(IG.NIGHT_LT_OFF, ctx.getString(R.string._night_light_off))
                append(' ')
                append(ctx.getString(R.string.deactivated))
            }
            null -> buildAnnotatedString {
                append(ctx.getString(R.string.restricted))
                appendInlineIcon(IG.ROOT, ctx.getString(R.string._root_))
            }
        }

    fun buildInversion(ctx: Context, display: DisplayInfo): AnnotatedString =
        when (display.inversion) {
            true -> buildAnnotatedString {
                appendInlineIcon(IG.INVERT_COLORS_ON, ctx.getString(R.string._night_light_on))
                append(' ')
                append(ctx.getString(R.string.activated))
            }
            false -> buildAnnotatedString {
                appendInlineIcon(IG.INVERT_COLORS_OFF, ctx.getString(R.string._night_light_off))
                append(' ')
                append(ctx.getString(R.string.deactivated))
            }
            null -> buildAnnotatedString {
                append(ctx.getString(R.string.restricted))
                appendInlineIcon(IG.ROOT, ctx.getString(R.string._root_))
            }
        }

    fun buildExtraDIM(ctx: Context, display: DisplayInfo): AnnotatedString =
        when (display.extraDim) {
            true -> buildAnnotatedString {
                appendInlineIcon(IG.EXTRA_DIM_ON, ctx.getString(R.string._night_light_on))
                append(' ')
                append(ctx.getString(R.string.activated))
            }
            false -> buildAnnotatedString {
                appendInlineIcon(IG.EXTRA_DIM_OFF, ctx.getString(R.string._night_light_off))
                append(' ')
                append(ctx.getString(R.string.deactivated))
            }
            null -> buildAnnotatedString {
                append(ctx.getString(R.string.restricted))
                appendInlineIcon(IG.ROOT, ctx.getString(R.string._root_))
            }
        }

    fun buildTouchScreen(ctx: Context, display: DisplayInfo): AnnotatedString =
        when (display.touchKind) {
            Configuration.TOUCHSCREEN_FINGER -> buildAnnotatedString {
                appendInlineIcon(IG.TOUCH_FINGER, ctx.getString(R.string._touch_finger_))
                append(' ')
                append(ctx.getString(R.string.finger))
            }
            Configuration.TOUCHSCREEN_NOTOUCH -> buildAnnotatedString {
                appendInlineIcon(IG.DO_NOT_TOUCH, ctx.getString(R.string._do_not_touch_))
                append(' ')
                append(ctx.getString(R.string.notouch))
            }
            Configuration.TOUCHSCREEN_UNDEFINED -> AnnotatedString(ctx.getString(R.string.undefined))
            else -> AnnotatedString(ctx.getString(R.string.unknown))
        }

    fun buildSmoothDisplay(ctx: Context, display: DisplayInfo) = AnnotatedString(
        if (display.refreshRate == 0f) ctx.getString(
            R.string.unsupported
        ) else "${display.refreshRate.toInt()} Hz"
    )

    fun buildScreenTimeout(ctx: Context, display: DisplayInfo) = AnnotatedString(
        when {
        display.screenTimeoutMs < 0L -> ctx.getString(R.string.unknown)
        display.screenTimeoutMs == Int.MAX_VALUE.toLong() -> ctx.getString(R.string.never)
        else -> display.screenTimeoutMs.milliseconds.toComponents { _, h, m, s, ns ->
            if (h > 0) ctx.getString(
                R.string.duration_h_m_s_str_format, h, m, s
            ) else if (m > 0) ctx.getString(
                R.string.duration_m_s_str_format,
                m,
                s
            ) else ctx.getString(
                R.string.duration_ms_str_format, s, ns / 1_000_000L
            )
        }
    })

    fun buildScreenSaver(ctx: Context, display: DisplayInfo): AnnotatedString =
        when (display.screenSaver) {
            true -> buildAnnotatedString {
                appendInlineIcon(IG.SCREEN_SAVER, ctx.getString(R.string._screen_saver_))
                append(' ')
                append(ctx.getString(R.string.activated))
            }
            false -> AnnotatedString(ctx.getString(R.string.deactivated))
            null -> buildAnnotatedString {
                append(ctx.getString(R.string.restricted))
                appendInlineIcon(IG.ROOT, ctx.getString(R.string._root_))
            }
        }

    fun buildLastScreenOffDuration(ctx: Context, ms: Long): AnnotatedString = if (ms == -1L) {
        buildAnnotatedString {
            appendInlineIcon(IG.WAIT, ctx.getString(R.string._wait_))
            append(' ')
            append(ctx.getString(R.string.waiting).waitingStyle())
        }
    } else {
        val durationString = ms.milliseconds.toComponents { _, h, m, s, ns ->
            if (h > 0) ctx.getString(
                R.string.duration_h_m_s_str_format, h, m, s
            ) else if (m > 0) ctx.getString(
                R.string.duration_m_s_str_format,
                m,
                s
            ) else ctx.getString(
                R.string.duration_ms_str_format, s, ns / 1_000_000L
            )
        }
        buildAnnotatedString {
            appendInlineIcon(IG.CALC, ctx.getString(R.string._calc_))
            append(' ')
            append(durationString)
        }
    }

    fun buildStayAwake(ctx: Context, display: DisplayInfo) = buildAnnotatedString {
        var allMASK: Int = BatteryManager.BATTERY_PLUGGED_AC or BatteryManager.BATTERY_PLUGGED_USB or BatteryManager.BATTERY_PLUGGED_WIRELESS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            allMASK = allMASK or BatteryManager.BATTERY_PLUGGED_DOCK
        }
        when (display.stayAwake) {
            -1 -> append(ctx.getString(R.string.unsupported))
            0 -> append(ctx.getString(R.string.off))
            else -> {
                var space: Char

                if (display.stayAwake and BatteryManager.BATTERY_PLUGGED_AC == BatteryManager.BATTERY_PLUGGED_AC) { append("[AC]"); space = Char(0) }
                else { withStyle(M.labelOff) { append("AC") }; space = ' ' }

                if (display.stayAwake and BatteryManager.BATTERY_PLUGGED_USB == BatteryManager.BATTERY_PLUGGED_USB) { append("[USB]"); space = Char(0) }
                else { if (space != Char(0)) append(space); withStyle(M.labelOff) { append("USB") }; space = ' ' }

                if (display.stayAwake and BatteryManager.BATTERY_PLUGGED_WIRELESS == BatteryManager.BATTERY_PLUGGED_WIRELESS) { append("[WLS]"); space = Char(0) }
                else { if (space != Char(0)) append(space); withStyle(M.labelOff) { append("WLS") }; space = ' ' }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (display.stayAwake and BatteryManager.BATTERY_PLUGGED_DOCK == BatteryManager.BATTERY_PLUGGED_DOCK) { append("[DOCK]") }
                    else { if (space != Char(0)) append(space); withStyle(M.labelOff) { append("DOCK") } }
                }
                if (display.stayAwake and allMASK.inv() != 0) append("[?]")
            }
        }
    }

    fun buildResolutionMetrics(display: DisplayInfo) = buildAnnotatedString {
        append("${display.resolution.factoryWidth}x${display.resolution.factoryHeight} px")
    }

    fun buildDensityMetrics(ctx: Context, display: DisplayInfo) = buildAnnotatedString {
        withLink(
            LinkAnnotation.Clickable(
                tag = "reference_dpi",
                styles = TextLinkStyles(),
                linkInteractionListener = {
                    Toast.makeText(ctx, ctx.getString(R.string.reference_dpi, display.density.ref), Toast.LENGTH_LONG).show()
                }
            )
        ) {
            append("${display.density.dpi} dpi (${display.density.percent.toInt()}%)")
            appendInlineIcon(IG.INFO, ctx.getString(R.string._info_))
        }
    }

    fun buildUiMode(ctx: Context, display: DisplayInfo) = AnnotatedString(
        ctx.getString(uiResource[display.ui.mode])
    )

    fun buildHDR(ctx: Context, display: DisplayInfo) = buildAnnotatedString {
        appendInlineIcon(hdrLogo[display.hdr.type].first, ctx.getString(hdrLogo[display.hdr.type].second))
        append(' ')
        append(hdrLogo[display.hdr.type].third)
    }

    fun buildArr(ctx: Context, display: DisplayInfo) = buildAnnotatedString {
        appendInlineIcon(arrLogo[display.arr].first, ctx.getString(arrLogo[display.arr].second))
        append(' ')
        append(ctx.getString(arrLogo[display.arr].third))
    }
}