package fr.cyring.battman.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

object IG {
    const val ZAP = "_ZAP_"
    const val MENU = "_MENU_"
    const val REFRESH = "_REFRESH_"
    const val RENEW = "_RENEW_"
    const val SCHEDULE = "_SCHEDULE_"
    const val THRESHOLD = "_THRESHOLD_"
    const val NOTIFICATIONS = "_NOTIFICATIONS_"
    const val STATUS_BAR = "_STATUS_BAR_"
    const val LANGUAGE = "_LANGUAGE_"
    const val THEME = "_THEME_"
    const val ACCESSIBILITY = "_ACCESSIBILITY_"
    const val RESET = "_RESET_"
    const val QUIT = "_QUIT_"
    const val BUG = "_BUGREPORT_"
    const val ELECTRIC_PLUG = "_ELECTRIC_PLUG_"
    const val BATTERY = "_BATTERY_"
    const val DISPLAY = "_DISPLAY_"
    const val NETWORK = "_NETWORK_"
    const val DATA_SAVER_ON = "_DATA_SAVER_ON_"
    const val DATA_SAVER_OFF = "_DATA_SAVER_OFF_"
    const val CAST = "_CAST_"
    const val DND_OFF = "_DND_OFF_"
    const val DND_SILENCE = "_DND_SILENCE_"
    const val DND_PRIORITY = "_DND_PRIORITY_"
    const val DND_ALARMS = "_DND_ALARMS_"
    const val ALARM_CLOCK = "_ALARM_CLOCK_"
    const val ARROW_DOWN = "_ARROW_DOWN_"
    const val ARROW_UP = "_ARROW_UP_"
    const val FOLD = "_FOLD_"
    @Suppress("unused")
    const val UNFOLD = "_UNFOLD_"
    const val CALC = "_CALC_"
    const val INFO = "_INFO_"
    const val WARN = "_WARN_"
    const val WAIT = "_WAIT_"
    const val ROOT = "_ROOT_"
    const val GEAR = "_GEAR_"
    const val TORCH = "_TORCH_"
    const val MIC = "_MIC_"
    const val GPS = "_GPS_"
    const val BT = "_BT_"
    const val AIRPLANE = "_AIRPLANE_"
    const val NFC = "_NFC_"
    const val WIFI = "_WIFI_"
    const val CELLULAR = "_CELLULAR_"
    const val INTERNET = "_INTERNET_"
    const val AI = "_AI_"
    const val XIAO = "_XIAO_"
    const val BIXBY = "_BIXBY_"
    const val RNG_NORMAL = "_RNG_NORMAL_"
    const val RNG_VIBRATE = "_RNG_VIBRATE_"
    const val RNG_SILENT = "_RNG_SILENT_"
    const val SDR = "_SDR_"
    const val HDR = "_HDR_"
    const val HDR_PLUS = "_HDR_PLUS_"
    const val HDR_AUTO = "_HDR_AUTO_"
    const val HDR_OFF = "_HDR_OFF_"
    const val ARR = "_ARR_"
    const val NIGHT_LT_ON = "_NIGHT_LT_ON_"
    const val NIGHT_LT_OFF = "_NIGHT_LT_OFF_"
    const val INVERT_COLORS_ON = "_INVERT_ON_"
    const val INVERT_COLORS_OFF = "_INVERT_OFF_"
    const val BRIGHTNESS_AUTO = "_BRIGHTNESS_AUTO_"
    const val EXTRA_DIM_ON = "_EXTRA_DIM_ON_"
    const val EXTRA_DIM_OFF = "_EXTRA_DIM_OFF_"
    const val SCREEN_SAVER = "_SCREEN_SAVER_"
    const val BATTERY_LOW = "_BATTERY_LOW_"
    const val BATTERY_SAVER = "_BATTERY_SAVER_"
    const val TOUCH_FINGER = "_TOUCH_FINGER_"
    const val DO_NOT_TOUCH = "_DO_NOT_TOUCH_"
    const val THERMAL_COLD = "_THERMAL_COLD_"
    const val THERMAL_HOT = "_THERMAL_HOT_"
}

fun glyphVectorFor(glyphId: String): ImageVector = when (glyphId) {
    IG.ZAP -> Icons.Default.Bolt
    IG.MENU -> Icons.Default.Menu
    IG.REFRESH -> Icons.Default.Refresh
    IG.RENEW -> Icons.Default.Autorenew
    IG.SCHEDULE -> Icons.Default.Schedule
    IG.THRESHOLD -> Icons.Default.NotificationsActive
    IG.NOTIFICATIONS -> Icons.Default.Notifications
    IG.STATUS_BAR -> Icons.Default.Battery4Bar
    IG.LANGUAGE -> Icons.Default.Language
    IG.THEME -> Icons.Default.Palette
    IG.ACCESSIBILITY -> Icons.Default.Accessibility
    IG.RESET -> Icons.Default.ResetTv
    IG.QUIT -> Icons.Default.PowerSettingsNew
    IG.BUG -> Icons.Default.BugReport
    IG.ELECTRIC_PLUG -> Icons.Default.Power
    IG.BATTERY -> Icons.Default.BatteryChargingFull
    IG.DISPLAY -> Icons.Default.BrightnessHigh
    IG.NETWORK -> Icons.Default.Cable
    IG.DATA_SAVER_ON -> Icons.Default.DataSaverOn
    IG.DATA_SAVER_OFF -> Icons.Default.DataSaverOff
    IG.CAST -> Icons.Default.Cast
    IG.DND_OFF -> Icons.Default.DoNotDisturbOff
    IG.DND_SILENCE -> Icons.Default.DoNotDisturbOnTotalSilence
    IG.DND_PRIORITY -> Icons.Default.DoNotDisturbAlt
    IG.DND_ALARMS -> Icons.Default.DoNotDisturbOn
    IG.ALARM_CLOCK -> Icons.Default.Alarm
    IG.ARROW_DOWN -> Icons.Default.ArrowDownward
    IG.ARROW_UP -> Icons.Default.ArrowUpward
    IG.CALC -> Icons.Default.Calculate
    IG.INFO -> Icons.Default.Info
    IG.WARN -> Icons.Default.WarningAmber
    IG.WAIT -> Icons.Default.Timelapse
    IG.ROOT -> Icons.Default.Adb
    IG.GEAR -> Icons.Default.Settings
    IG.TORCH -> Icons.Default.FlashlightOn
    IG.MIC -> Icons.Default.Mic
    IG.GPS -> Icons.Default.GpsFixed
    IG.BT -> Icons.Default.Bluetooth
    IG.AIRPLANE -> Icons.Default.AirplanemodeActive
    IG.NFC -> Icons.Default.Nfc
    IG.WIFI -> Icons.Default.Wifi
    IG.CELLULAR -> Icons.Default.SignalCellular4Bar
    IG.INTERNET -> Icons.Default.Public
    IG.AI -> Icons.Default.AutoAwesome
    IG.XIAO -> Icons.Default.Star
    IG.BIXBY -> Icons.Default.Assistant
    IG.RNG_NORMAL -> Icons.AutoMirrored.Filled.VolumeUp
    IG.RNG_VIBRATE -> Icons.Default.Vibration
    IG.RNG_SILENT -> Icons.AutoMirrored.Filled.VolumeOff
    IG.SDR -> Icons.Default.Hd
    IG.HDR -> Icons.Default.HdrOn
    IG.HDR_PLUS -> Icons.Default.HdrPlus
    IG.HDR_AUTO -> Icons.Default.HdrAuto
    IG.HDR_OFF -> Icons.Default.HdrOff
    IG.ARR -> Icons.Default.SettingsInputHdmi
    IG.NIGHT_LT_ON -> Icons.Default.Bedtime
    IG.NIGHT_LT_OFF -> Icons.Default.Nightlight
    IG.INVERT_COLORS_ON -> Icons.Default.InvertColors
    IG.INVERT_COLORS_OFF -> Icons.Default.InvertColorsOff
    IG.BRIGHTNESS_AUTO -> Icons.Default.BrightnessAuto
    IG.EXTRA_DIM_ON -> Icons.Default.DarkMode
    IG.EXTRA_DIM_OFF -> Icons.Default.Nightlight
    IG.SCREEN_SAVER -> Icons.Default.BrightnessMedium
    IG.BATTERY_LOW -> Icons.Default.BatteryAlert
    IG.BATTERY_SAVER -> Icons.Default.BatterySaver
    IG.TOUCH_FINGER -> Icons.Default.Smartphone
    IG.DO_NOT_TOUCH -> Icons.Default.DoNotTouch
    IG.THERMAL_COLD -> Icons.Default.AcUnit
    IG.THERMAL_HOT -> Icons.Default.DeviceThermostat
    else -> Icons.Default.Info
}

val defaultInlineGlyphIds = listOf(
    IG.THEME,
    IG.ARROW_DOWN,
    IG.ARROW_UP,
    IG.NETWORK,
    IG.DATA_SAVER_ON,
    IG.DATA_SAVER_OFF,
    IG.CAST,
    IG.DND_OFF,
    IG.DND_SILENCE,
    IG.DND_PRIORITY,
    IG.DND_ALARMS,
    IG.CALC,
    IG.INFO,
    IG.WARN,
    IG.WAIT,
    IG.ROOT,
    IG.TORCH,
    IG.MIC,
    IG.GPS,
    IG.BT,
    IG.AIRPLANE,
    IG.NFC,
    IG.WIFI,
    IG.CELLULAR,
    IG.INTERNET,
    IG.RNG_NORMAL,
    IG.RNG_VIBRATE,
    IG.RNG_SILENT,
    IG.SDR,
    IG.HDR,
    IG.HDR_PLUS,
    IG.HDR_AUTO,
    IG.HDR_OFF,
    IG.ARR,
    IG.NIGHT_LT_ON,
    IG.NIGHT_LT_OFF,
    IG.INVERT_COLORS_ON,
    IG.INVERT_COLORS_OFF,
    IG.BRIGHTNESS_AUTO,
    IG.EXTRA_DIM_ON,
    IG.EXTRA_DIM_OFF,
    IG.SCREEN_SAVER,
    IG.BATTERY_LOW,
    IG.BATTERY_SAVER,
    IG.TOUCH_FINGER,
    IG.DO_NOT_TOUCH,
    IG.THERMAL_COLD,
    IG.THERMAL_HOT
)

data class InlineLabel(
    val text: AnnotatedString,
    val inlineContent: Map<String, InlineTextContent> = emptyMap()
)

fun AnnotatedString.Builder.appendInlineIcon(
    id: String,
    alternateText: String = " "
) {
    appendInlineContent(id, alternateText)
}

@Composable
fun rememberSingleInlineIcon(
    id: String,
    icon: ImageVector,
    size: TextUnit = 1.em,
    rotation: Float = 0f,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null
): Map<String, InlineTextContent> = remember(id, icon, size, rotation, tint, contentDescription) {
    mapOf(
        id to InlineTextContent(
            placeholder = Placeholder(
                width = size,
                height = size,
                placeholderVerticalAlign = PlaceholderVerticalAlign.Center
            )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(rotation)
            )
        }
    )
}

@Composable
fun buildSingleGlyphLabel(
    glyphId: String,
    alt: String = " ",
    icon: ImageVector,
    size: TextUnit = 1.em,
    rotation: Float = 0f,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null
): InlineLabel {
    val text = buildAnnotatedString {
        appendInlineIcon(glyphId, alternateText = alt)
    }
    val inlineContent = rememberSingleInlineIcon(
        id = glyphId,
        icon = icon,
        size = size,
        rotation = rotation,
        tint = tint,
        contentDescription = contentDescription
    )
    return InlineLabel(text = text, inlineContent = inlineContent)
}

@Composable
fun buildCollapsibleLabel(
    label: String,
    hasExpr: Boolean,
    isExpanded: Boolean,
    icon: ImageVector = Icons.Default.KeyboardArrowDown,
    tint: Color = LocalContentColor.current,
    size: TextUnit = 1.em
): InlineLabel {
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded && hasExpr) 180f else 0f,
        label = "collapsibleLabelRotation"
    )

    val text = buildAnnotatedString {
        if (hasExpr) {
            appendInlineIcon(IG.FOLD, alternateText = " ")
        } else {
            append("  ")
        }
        append(label)
    }

    val inlineContent = if (hasExpr) {
        rememberSingleInlineIcon(
            id = IG.FOLD,
            icon = icon,
            size = size,
            rotation = rotation,
            tint = tint,
            contentDescription = null
        )
    } else {
        emptyMap()
    }

    return InlineLabel(text = text, inlineContent = inlineContent)
}

@Composable
fun rememberInlineGlyphContent(
    glyphIds: List<String> = defaultInlineGlyphIds,
    size: TextUnit = 1.em,
    tint: Color = LocalContentColor.current
): Map<String, InlineTextContent> {
    val entries = glyphIds.map { id ->
        val vector = glyphVectorFor(id)
        id to InlineTextContent(
            placeholder = Placeholder(
                width = size,
                height = size,
                placeholderVerticalAlign = PlaceholderVerticalAlign.Center
            )
        ) {
            Icon(
                imageVector = vector,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
    return remember(glyphIds, size, tint) { entries.toMap() }
}