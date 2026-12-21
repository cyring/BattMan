package fr.cyring.battman.ui

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.core.content.ContextCompat
import fr.cyring.battman.R

class DoNotDisturbMonitor(private val context: Context) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    var doNotDisturbMode by mutableIntStateOf(NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
        private set

    private fun setDoNotDisturbState() {
        doNotDisturbMode = try {
            notificationManager?.currentInterruptionFilter
                ?: NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        } catch (_: SecurityException) {
            NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }
    }

    private val receiverDND = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED) {
                setDoNotDisturbState()
            }
        }
    }

    private var isRegistered = false

    fun startListening() {
        setDoNotDisturbState()
        if (isRegistered == false) {
            val filter = IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            ContextCompat.registerReceiver(
                context,
                receiverDND,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isRegistered = true
        }
    }

    fun stopListening() {
        if (isRegistered == true) {
            try {
                context.unregisterReceiver(receiverDND)
                isRegistered = false
            } catch (_: Exception) {
                isRegistered = false
            }
            setDoNotDisturbState()
        }
    }

    fun buildDndStatus(context: Context): AnnotatedString = buildAnnotatedString {
        when (doNotDisturbMode) {
            NotificationManager.INTERRUPTION_FILTER_UNKNOWN -> append(context.getString(R.string.unsupported))
            NotificationManager.INTERRUPTION_FILTER_ALL -> {
                appendInlineIcon(IG.DND_OFF, context.getString(R.string._dnd_))
                append(' ')
                append(context.getString(R.string.off))
            }
            NotificationManager.INTERRUPTION_FILTER_PRIORITY -> {
                appendInlineIcon(IG.DND_PRIORITY, context.getString(R.string._dnd_))
                append(' ')
                append(context.getString(R.string.dnd_priority))
            }
            NotificationManager.INTERRUPTION_FILTER_NONE -> {
                appendInlineIcon(IG.DND_SILENCE, context.getString(R.string._dnd_))
                append(' ')
                append(context.getString(R.string.dnd_silence))
            }
            NotificationManager.INTERRUPTION_FILTER_ALARMS -> {
                appendInlineIcon(IG.DND_ALARMS, context.getString(R.string._dnd_))
                append(' ')
                append(context.getString(R.string.dnd_alarms))
            }
        }
    }
}