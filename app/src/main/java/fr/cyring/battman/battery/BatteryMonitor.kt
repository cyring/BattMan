package fr.cyring.battman.battery

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.text.format.DateFormat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.core.text.util.LocalePreferences
import com.google.common.base.Strings
import fr.cyring.battman.C
import fr.cyring.battman.Controller
import fr.cyring.battman.M
import fr.cyring.battman.Preferences
import fr.cyring.battman.R
import fr.cyring.battman.battery.BatteryEventReceiver.Companion.cancelNotification
import fr.cyring.battman.readSystemXmlItemText
import fr.cyring.battman.ui.appendInlineIcon
import fr.cyring.battman.ui.IG
import fr.cyring.battman.waitingStyle
import java.util.Date
import java.util.TimeZone
import kotlin.Int
import kotlin.time.Duration.Companion.milliseconds

object BatteryTrendMask {
    // Section 1 (Bits 0-3): Trend (Discrete 1-bit flags)
    const val TREND_INCREASING = 1 shl 0        // Bit 0  (0b00000000000000000000000000000001)
    const val TREND_DECREASING = 1 shl 1        // Bit 1  (0b00000000000000000000000000000010)
    const val TREND_UNCHANGED  = 1 shl 2        // Bit 2  (0b00000000000000000000000000000100)

    // Section 2 (Bits 4-8): Battery Charge Status (Discrete 1-bit flags)
    const val STATE_UNKNOWN      = 1 shl 4       // Bit 4  (0b00000000000000000000000000010000)
    const val STATE_CHARGING     = 1 shl 5       // Bit 5  (0b00000000000000000000000000100000)
    const val STATE_DISCHARGING  = 1 shl 6       // Bit 6  (0b00000000000000000000000001000000)
    const val STATE_NOT_CHARGING = 1 shl 7       // Bit 7  (0b00000000000000000000000010000000)
    const val STATE_FULL         = 1 shl 8       // Bit 8  (0b00000000000000000000000100000000)
    const val MASK_CHARGE        = STATE_UNKNOWN or STATE_CHARGING or STATE_DISCHARGING or STATE_NOT_CHARGING or STATE_FULL

    // Section 3 (Bits 9-10): App/Screen Lifecycle (Discrete 1-bit flags)
    const val STATE_RESUMED = 1 shl 9           // Bit 9  (0b00000000000000000000001000000000)
}

class BatteryMonitor(context: Context, private val controller: Controller) {
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager

    private fun extra(intent: Intent, key: String, default: Int = -1) = intent.getIntExtra(key, default)

    companion object {
        var timeRemainingMs by mutableLongStateOf(-1L)
        var predictionMs by mutableLongStateOf(-1L)
        var batteryAlertThreshold by mutableIntStateOf(C.BATTERY_ALERT_THRESHOLD)
        var maxAlerts by mutableIntStateOf(C.DEFAULT_MAX_ALERTS)
        var batteryPercent by mutableIntStateOf(100)
        var batteryStatusBar by mutableStateOf(false)
        var previousPercent = -1

        var batteryTrendMask: Int = BatteryTrendMask.TREND_UNCHANGED
            private set

        fun updateBatteryLevel(intent: Intent, isResumedEvent: Boolean = false): Int {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            batteryPercent = if (scale > 0 && level >= 0) level * 100 / scale else -1

            // Nibble 1: Trend
            val trendBits = when {
                isResumedEvent || (batteryTrendMask and BatteryTrendMask.STATE_RESUMED) != 0 -> {
                    BatteryTrendMask.TREND_DECREASING
                }
                previousPercent != -1 && batteryPercent != -1 -> when {
                    batteryPercent > previousPercent -> BatteryTrendMask.TREND_INCREASING
                    batteryPercent < previousPercent -> BatteryTrendMask.TREND_DECREASING
                    else -> BatteryTrendMask.TREND_UNCHANGED
                }
                else -> BatteryTrendMask.TREND_UNCHANGED
            }
            previousPercent = batteryPercent

            // Nibble 2: Battery Charge Status
            val rawStatus = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val chargeBits = when (rawStatus) {
                BatteryManager.BATTERY_STATUS_CHARGING -> BatteryTrendMask.STATE_CHARGING
                BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryTrendMask.STATE_DISCHARGING
                BatteryManager.BATTERY_STATUS_FULL -> BatteryTrendMask.STATE_FULL
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryTrendMask.STATE_NOT_CHARGING
                BatteryManager.BATTERY_STATUS_UNKNOWN -> BatteryTrendMask.STATE_UNKNOWN
                else -> BatteryTrendMask.STATE_UNKNOWN
            }

            // Nibble 3: App Lifecycle State
            val stateBits = if (isResumedEvent) BatteryTrendMask.STATE_RESUMED else 0

            batteryTrendMask = trendBits or chargeBits or stateBits
            return batteryTrendMask
        }

        fun readFrameworkBatteryCapacity(): String? =
            readSystemXmlItemText(
                resName = "power_profile",
                attrValue = "battery.capacity",
            )?.takeIf { it.isNotBlank() }

        object Capacity {
            var factory: String? = null
                set(value) {
                    field = value
                    milliamp = value?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                }
            var milliamp: Int = 0
                private set
        }
    }

    init {
        batteryAlertThreshold = Preferences.getIntInBounds(context, "batteryAlertThreshold", C.MIN_ALERT_THRESHOLD, C.MAX_ALERT_THRESHOLD, C.BATTERY_ALERT_THRESHOLD)

        maxAlerts = Preferences.getIntInBounds(context, "maxAlerts", C.MIN_MAX_ALERTS, C.MAX_MAX_ALERTS, C.DEFAULT_MAX_ALERTS)
        BatteryEventReceiver.maxAlerts = maxAlerts

        batteryStatusBar = Preferences.getBoolean(context, "batteryStatusBar", false)

        Capacity.factory = readFrameworkBatteryCapacity()
    }

    fun updateBatteryAlertThreshold(context: Context, value: Int) {
        batteryAlertThreshold = value
        Preferences.putInt(context, "batteryAlertThreshold", value)
    }

    fun updateMaxAlerts(context: Context, value: Int) {
        maxAlerts = value
        BatteryEventReceiver.maxAlerts = value
        BatteryEventReceiver.resetAlertCount()
        Preferences.putInt(context, "maxAlerts", value)
    }

    fun toggleBatteryStatusBar(context: Context) {
        batteryStatusBar = batteryStatusBar.not()
        if (batteryStatusBar == false) {
            cancelNotification(context, NOTIFICATION.BATTERY_ICON.id)
        } else {
            showNotification(context, batteryPercent, NOTIFICATION.BATTERY_ICON)
        }
        Preferences.putBoolean(context, "batteryStatusBar", batteryStatusBar)
    }

    fun buildWaitingText(context: Context): AnnotatedString = buildAnnotatedString {
        appendInlineIcon(IG.WAIT, context.getString(R.string._wait_))
        append(' ')
        append(context.getString(R.string.waiting).waitingStyle())
    }

    private fun formatTargetTime(context: Context, durationMs: Long, iconId: String, altText: String = " "): AnnotatedString {
        if (durationMs <= 0L) {
            return buildWaitingText(context)
        }
        val targetMs = System.currentTimeMillis() + durationMs
        val timeString = DateFormat.getTimeFormat(context).format(Date(targetMs))

        val now = System.currentTimeMillis()
        val tz = TimeZone.getDefault()
        val nowDays = (now + tz.getOffset(now)) / C.MILLIS_PER_DAY
        val targetDays = (targetMs + tz.getOffset(targetMs)) / C.MILLIS_PER_DAY
        val dayString = when (val diffDays = (targetDays - nowDays).toInt()) {
            0 -> context.getString(R.string.today)
            1 -> context.getString(R.string.tomorrow)
            else -> context.getString(R.string.in_days, diffDays)
        }

        return buildAnnotatedString {
            appendInlineIcon(iconId, altText)
            append(' ')
            append(dayString)
            append(' ')
            append(timeString)
        }
    }

    fun buildLevel(/*TODO:ctx: Context*/) = AnnotatedString("$batteryPercent%")

    fun buildCycle(ctx: Context, intent: Intent): AnnotatedString {
        val count = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            extra(intent, BatteryManager.EXTRA_CYCLE_COUNT)
        } else {
            -1
        }
        return AnnotatedString(if (count < 0) ctx.getString(R.string.unavailable) else count.toString())
    }

    fun buildStatus(ctx: Context) = AnnotatedString(ctx.getString(when (batteryTrendMask and BatteryTrendMask.MASK_CHARGE) {
        BatteryTrendMask.STATE_CHARGING -> R.string.charging
        BatteryTrendMask.STATE_DISCHARGING -> R.string.discharging
        BatteryTrendMask.STATE_FULL -> R.string.full
        BatteryTrendMask.STATE_NOT_CHARGING -> R.string.not_charging
        BatteryTrendMask.STATE_UNKNOWN -> R.string.unknown
        else -> R.string.undefined
    }))

    fun buildHealth(ctx: Context, intent: Intent) = AnnotatedString(ctx.getString(when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
        BatteryManager.BATTERY_HEALTH_GOOD -> R.string.good
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> R.string.overheated
        BatteryManager.BATTERY_HEALTH_DEAD -> R.string.dead
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> R.string.over_voltage
        BatteryManager.BATTERY_HEALTH_COLD -> R.string.cold
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> R.string.failure
        BatteryManager.BATTERY_HEALTH_UNKNOWN -> R.string.unknown
        else -> R.string.undefined
    }))

    fun buildLowBattery(ctx: Context, intent: Intent): AnnotatedString =
        if (intent.getBooleanExtra(BatteryManager.EXTRA_BATTERY_LOW, false) == true) {
            buildAnnotatedString {
                appendInlineIcon(IG.BATTERY_LOW, ctx.getString(R.string._battery_low_))
                append(' ')
                append(ctx.getString(R.string.yes))
            }
        } else {
            AnnotatedString(ctx.getString(R.string.no))
        }

    fun buildBatteryPlug(ctx: Context, intent: Intent) = AnnotatedString(ctx.getString(when (intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)) {
        0 -> R.string.on_battery
        BatteryManager.BATTERY_PLUGGED_AC -> R.string.ac_charger
        BatteryManager.BATTERY_PLUGGED_USB -> R.string.usb_plug
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> R.string.wireless
        BatteryManager.BATTERY_PLUGGED_DOCK -> R.string.dock
        else -> R.string.powered
    }))

    fun buildBatteryPresent(ctx: Context, intent: Intent) = AnnotatedString(ctx.getString(
        if (intent.getBooleanExtra(BatteryManager.EXTRA_PRESENT, false) == true) {
            R.string.yes
        } else {
            R.string.no
        }
    ))

    fun buildTechnology(intent: Intent): AnnotatedString {
        val extraTech = intent.getStringExtra(
            BatteryManager.EXTRA_TECHNOLOGY
        ) ?: "Unknown"

        return AnnotatedString(
            if (extraTech == "Unknown") {
                Build.MANUFACTURER
            } else {
                extraTech
            }
        )
    }

    fun buildBatterySaver(ctx: Context): AnnotatedString =
        if (powerManager != null) {
            if (powerManager.isPowerSaveMode == true) {
                buildAnnotatedString {
                    appendInlineIcon(IG.BATTERY_SAVER, ctx.getString(R.string._battery_low_))
                    append(' ')
                    append(ctx.getString(R.string.activated))
                }
            } else {
                AnnotatedString(ctx.getString(R.string.deactivated))
            }
        } else {
            AnnotatedString(ctx.getString(R.string.unsupported))
        }

    fun property(ctx: Context, manager: BatteryManager, id: Int): String {
        val value = manager.getIntProperty(id)
        return if (value == Int.MIN_VALUE) {
            ctx.getString(R.string.unavailable)
        } else {
            value.toString()
        }
    }

    fun buildThermalHeadroom(ctx: Context, width: Int): AnnotatedString {
        fun appendRulerString(label: String, leading: Int, trailing: Int) = buildAnnotatedString {
            appendInlineIcon(IG.THERMAL_COLD, "[")
            withStyle(M.labelOff) { append(Strings.repeat(".", leading)) }
            append(label)
            withStyle(M.labelOff) { append(Strings.repeat(".", trailing)) }
            appendInlineIcon(IG.THERMAL_HOT, "]")
        }

        fun formatHeadroomRuler(headroom: Float, width: Int): AnnotatedString {
            val pct = (100.0 * headroom).toInt()
            val label: String
            val spacing: Int
            val leading: Int
            val trailing: Int

            if (pct > 999) {
                label = "∞"
                spacing = width - label.length
                leading = spacing shr 1
                trailing = spacing - leading
            } else {
                label = "$pct%"
                spacing = width - label.length
                if (headroom <= 1.0f) {
                    leading = (headroom * spacing).toInt()
                    trailing = spacing - leading
                } else {
                    leading = spacing
                    trailing = 0
                }
            }
            return appendRulerString(label, leading, trailing)
        }

        fun formatHeadroomRuler(label: String, width: Int): AnnotatedString {
            val spacing: Int = width - label.length
            val leading: Int = spacing shr 1
            val trailing: Int = spacing - leading

            return appendRulerString(label, leading, trailing)
        }

        return if (powerManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
            try {
                val headroom = powerManager.getThermalHeadroom(30)
                if (headroom > 0.0f && headroom < Float.POSITIVE_INFINITY) {
                    formatHeadroomRuler(headroom, width)
                } else {
                    formatHeadroomRuler("#", width)
                }
            } catch (_: Throwable) {
                formatHeadroomRuler("?", width)
            }
        else
            AnnotatedString(ctx.getString(R.string.unsupported))
    }

    fun buildThermal(ctx: Context) = AnnotatedString(ctx.getString(
        if (powerManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                when (powerManager.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> R.string.none
                    PowerManager.THERMAL_STATUS_LIGHT -> R.string.light
                    PowerManager.THERMAL_STATUS_MODERATE -> R.string.moderate
                    PowerManager.THERMAL_STATUS_SEVERE -> R.string.severe
                    PowerManager.THERMAL_STATUS_CRITICAL -> R.string.critical
                    PowerManager.THERMAL_STATUS_EMERGENCY -> R.string.emergency
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> R.string.shutdown
                    else -> R.string.undefined
                }
            } else {
                R.string.unsupported
            }
        } else {
                R.string.unsupported
        }
    ))

    fun buildVoltage(ctx: Context, intent: Intent): AnnotatedString {
        val voltageMv: Int = extra(intent, BatteryManager.EXTRA_VOLTAGE)
        return AnnotatedString(
            if (voltageMv >= 0) {
                "%.3f V".format(controller.getTongue(C.CASE_FOCUS), voltageMv / 1000.0)
            } else {
                ctx.getString(R.string.unavailable)
            }
        )
    }

    fun buildTemperature(ctx: Context, intent: Intent): AnnotatedString {
        val temp: Int = extra(intent, BatteryManager.EXTRA_TEMPERATURE)
        return AnnotatedString(
            if (temp >= 0) {
                val celsius = temp / 10.0
                val unit = LocalePreferences.getTemperatureUnit()
                if (unit == LocalePreferences.TemperatureUnit.FAHRENHEIT) {
                    val fahrenheit = (celsius * 1.8) + 32.0
                    ctx.getString(R.string.fahrenheit_format)
                        .format(controller.getTongue(C.CASE_FOCUS), fahrenheit)
                } else {
                    ctx.getString(R.string.celsius_format).format(controller.getTongue(C.CASE_FOCUS), celsius)
                }
            } else {
                ctx.getString(R.string.unavailable)
            }
        )
    }

    fun buildEnergyCounter(ctx: Context, manager: BatteryManager): AnnotatedString {
        val energy: Long = manager.getLongProperty(BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER)
        return AnnotatedString(
            if (energy != Long.MIN_VALUE) {
                "$energy nWh"
            } else {
                ctx.getString(R.string.unavailable)
            }
        )
    }

    fun buildChargeCounter(ctx: Context, manager: BatteryManager) = AnnotatedString(property(ctx, manager, BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) + " µAh")

    fun buildCurrentNow(ctx: Context, manager: BatteryManager) = AnnotatedString(property(ctx, manager, BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) + " µA")

    fun buildCurrentAverage(ctx: Context, manager: BatteryManager) = AnnotatedString(property(ctx, manager, BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE) + " µA")

    fun buildFactoryCapacity(ctx: Context): AnnotatedString {
        return AnnotatedString(
            if (Capacity.factory.isNullOrEmpty() == false) "${Capacity.factory} mAh"
            else ctx.getString(R.string.undefined)
        )
    }

    fun buildEstimatedCapacity(ctx: Context, manager: BatteryManager): AnnotatedString {
        val ctr = manager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        return AnnotatedString(
            if (batteryPercent > 0 && ctr > 0L) {
                val div = 10L * batteryPercent
                val est = (ctr + (div shr 1)) / div
                if (Capacity.milliamp > 0) {
                    val soh = ((100L * est) + (Capacity.milliamp shr 1)) / Capacity.milliamp
                    "$est mAh ($soh%)"
                } else {
                    "$est mAh"
                }
            } else ctx.getString(R.string.undefined)
        )
    }

    fun buildRemaining(ctx: Context, ms: Long): Pair<AnnotatedString, AnnotatedString> {
        if (ms <= 0L) {
            val waitingLabel = buildWaitingText(ctx)
            return waitingLabel to waitingLabel
        } else {
            val remaining = AnnotatedString(ms.milliseconds.toComponents { d, h, m, _, _ ->
                if (d > 0) ctx.getString(R.string.duration_d_h_str_format, d, h)
                else if (h > 0) ctx.getString(R.string.duration_h_m_str_format, h, m)
                else ctx.getString(R.string.duration_m_str_format, m)
            })
            return remaining to formatTargetTime(ctx, ms, IG.ARROW_UP, ctx.getString(R.string._arrow_up_))
        }
    }

    fun buildPrediction(ctx: Context, ms: Long, default: AnnotatedString): Pair<AnnotatedString, AnnotatedString> {
        if (ms <= 0L) {
            val issue = when (ms) {
                -1L -> AnnotatedString(ctx.getString(R.string.unsupported))
                -2L -> AnnotatedString(ctx.getString(R.string.undefined))
                -3L -> default
                0L -> AnnotatedString(ctx.getString(R.string.unavailable))
                else -> AnnotatedString(ctx.getString(R.string.unknown))
            }
            val waiting = buildWaitingText(ctx)
            return issue to waiting
        } else {
            val duration = AnnotatedString(ms.milliseconds.toComponents { d, h, m, _, _ -> if (d > 0) ctx.getString(
                R.string.duration_d_h_str_format, d, h) else if (h > 0) ctx.getString(R.string.duration_h_m_str_format, h, m) else ctx.getString(
                R.string.duration_m_str_format, m) })
            return duration to formatTargetTime(ctx, ms, IG.ARROW_DOWN, ctx.getString(R.string._arrow_down_))
        }
    }

    fun ruleForLevel(ctx: Context): Pair<String, Boolean> {
        return  "${ctx.getString(R.string.level)} <= ${batteryAlertThreshold}%" +
                " && ${ctx.getString(R.string.state)}" +
                " & (!(${ctx.getString(R.string.charging)}|${ctx.getString(R.string.full)})" +
                " & (${ctx.getString(R.string.discharging)}|${ctx.getString(R.string.not_charging)}))" +
                " && (${ctx.getString(R.string.max_alerts)} == 0 || alertCount < ${maxAlerts})" to false
    }
}