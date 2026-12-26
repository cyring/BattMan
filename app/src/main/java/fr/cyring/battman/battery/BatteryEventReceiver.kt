package fr.cyring.battman.battery

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import fr.cyring.battman.MainActivity
import fr.cyring.battman.EnumTextOrRes
import fr.cyring.battman.C
import fr.cyring.battman.R
import fr.cyring.battman.battery.BatteryMonitor.Companion.updateBatteryLevel
import fr.cyring.battman.battery.BatteryMonitor.Companion.batteryAlertThreshold
import fr.cyring.battman.battery.BatteryMonitor.Companion.batteryPercent
import fr.cyring.battman.battery.BatteryMonitor.Companion.batteryStatusBar
import fr.cyring.battman.ui.components.makeBatteryIcon

enum class NOTIFICATION(val id: Int, val importance: Int, val channel: String, private val sequence: EnumTextOrRes) {
    BATTERY_ICON(1000, NotificationManager.IMPORTANCE_DEFAULT, "battman_status_icon", EnumTextOrRes.Raw("Status Icon")),
    BATTERY_ALERT(1001, NotificationManager.IMPORTANCE_HIGH, "battman_battery_alerts", EnumTextOrRes.ResEnum(R.string.battery_alerts_channel_name));

    fun channelName(context: Context): CharSequence = sequence.resolve(context)
}

fun showNotification(context: Context, percentLevel: Int, notify: NOTIFICATION) {
    fun statusIcon(context: Context, manager: NotificationManager, percentLevel: Int, notify: NOTIFICATION): Notification {
        manager.createNotificationChannel(
            NotificationChannel(notify.channel, notify.channelName(context), notify.importance).apply {
                enableVibration(false)
                setShowBadge(false)
                setSound(null, null)
            }
        )
        val icon = makeBatteryIcon(context, percentLevel)
        val clamped = percentLevel.coerceIn(0, 100)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notify.id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = Notification.Builder(context, notify.channel)

        builder
            .setSmallIcon(icon)
            .setContentTitle("${percentLevel}%")
            .setContentIntent(pendingIntent)
            .setGroup(notify.channel)
            .setOngoing(true)
            .setOnlyAlertOnce(true)

        if (android.os.Build.VERSION.SDK_INT >= 36) {
            val progressStyle = Notification.ProgressStyle()
                .setProgress(clamped)
            builder.setStyle(progressStyle)
        } else {
            builder.setProgress(100, clamped, false)
        }
        val notification = builder.build()

        return notification
    }

    fun lowBattery(context: Context, manager: NotificationManager, percentLevel: Int, notify: NOTIFICATION): Notification {
        manager.createNotificationChannel(
            NotificationChannel(notify.channel, notify.channelName(context), notify.importance).apply {
                description = context.getString(R.string.battery_alerts_channel_desc)
            }
        )
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )
        val message = context.getString(R.string.battery_low_alert_text)

        val notification = NotificationCompat.Builder(context, notify.channel)
            .setSmallIcon(android.R.drawable.ic_lock_idle_low_battery)
            .setContentTitle(context.getString(R.string.battman_alert_title, percentLevel))
            .setContentText(message)
            .setGroup(notify.channel)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return notification
    }

    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    if (notificationManager != null)
    {
        try {
            val notification: Notification = when (notify) {
                NOTIFICATION.BATTERY_ICON -> statusIcon(context, notificationManager, percentLevel, notify)
                NOTIFICATION.BATTERY_ALERT -> lowBattery(context, notificationManager, percentLevel, notify)
            }
            notificationManager.notify(notify.id, notification)
        } catch (_: SecurityException) {
            /* NOP */
        }
    }
}

class BatteryEventReceiver : BroadcastReceiver() {
    companion object {
        private var alertShown = false
        private var alertCount = 0
        var maxAlerts = C.DEFAULT_MAX_ALERTS

        fun resetAlertCount() {
            alertCount = 0
        }

        fun cancelNotification(context: Context, id: Int) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (notificationManager != null) {
                try {
                    notificationManager.cancel(id)
                } catch (_: SecurityException){
                    // NOP
                }
            }
            alertShown = false
        }

        fun evaluateBatteryAlert(
            context: Context,
            intent: Intent,
            condition: (mask: Int) -> Boolean
        ) {
            val mask = updateBatteryLevel(intent)

            val isAlertThresholdMet = batteryAlertThreshold > 0
                    && batteryPercent <= batteryAlertThreshold

            if (isAlertThresholdMet && condition(mask)) {
                if (maxAlerts == 0 || alertCount < maxAlerts) {
                    showNotification(context, batteryPercent, NOTIFICATION.BATTERY_ALERT)
                    alertShown = true
                    alertCount++
                }
            } else if (batteryPercent > batteryAlertThreshold) {
                cancelNotification(context, NOTIFICATION.BATTERY_ALERT.id)
                alertCount = 0
            } else if (alertShown == true) {
                cancelNotification(context, NOTIFICATION.BATTERY_ALERT.id)
            }
        }

        fun frontMonitor(context: Context, intent: Intent) =
            evaluateBatteryAlert(context, intent) { mask ->
                (mask and BatteryTrendMask.TREND_DECREASING) != 0 &&
                        (mask and (BatteryTrendMask.STATE_CHARGING or BatteryTrendMask.STATE_FULL)) == 0
            }

        fun agentMonitor(context: Context, intent: Intent) {
            evaluateBatteryAlert(context, intent) { mask ->
                (mask and (BatteryTrendMask.STATE_DISCHARGING or BatteryTrendMask.STATE_NOT_CHARGING)) != 0
            }
            if (batteryStatusBar == true) {
                showNotification(context, batteryPercent, NOTIFICATION.BATTERY_ICON)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BATTERY_CHANGED -> {
                frontMonitor(context, intent)

                if (batteryStatusBar == true) {
                    showNotification(context, batteryPercent, NOTIFICATION.BATTERY_ICON)
                }
            }
            Intent.ACTION_POWER_CONNECTED -> {
                cancelNotification(context, NOTIFICATION.BATTERY_ALERT.id)
            }
        }
    }
}