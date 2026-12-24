package fr.cyring.battman.network

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.net.ConnectivityManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.core.content.ContextCompat
import fr.cyring.battman.R
import fr.cyring.battman.Resolver
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.appendInlineIcon

object AdaptiveConnectivityState {
    const val UNKNOWN: Int = -1
    const val OFF: Int = 0
    const val ON: Int = 1

    const val KEY: String = "adaptive_connectivity_enabled"
}

class AdaptiveConnectivityMonitor(context: Context) {
    private val contentResolver = context.contentResolver
    private val adaptiveConnectivityUri: Uri? = Resolver.safeUriFor {
        Settings.Secure.getUriFor(AdaptiveConnectivityState.KEY)
    }

    var adaptiveConnectivityState by mutableIntStateOf(AdaptiveConnectivityState.UNKNOWN)
        private set

    private val observer = object : ContentObserver(Resolver.mainHandler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            updateAdaptiveConnectivityState()
        }
    }

    private var isRegistered: Boolean = false

    private fun updateAdaptiveConnectivityState() {
        adaptiveConnectivityState = when (Resolver.safeSecureString(contentResolver, AdaptiveConnectivityState.KEY)) {
            "1" -> AdaptiveConnectivityState.ON
            "0" -> AdaptiveConnectivityState.OFF
            else -> AdaptiveConnectivityState.UNKNOWN
        }
    }

    fun startListening() {
        updateAdaptiveConnectivityState()
        if (isRegistered == false) {
            isRegistered = Resolver.safeRegister(contentResolver, adaptiveConnectivityUri, observer)
        }
    }

    fun stopListening() {
        if (isRegistered == true) {
            Resolver.safeUnregister(contentResolver, observer)
            isRegistered = false
        }
    }

    fun buildAdaptiveConnectivityStatus(context: Context): AnnotatedString {
        return when (adaptiveConnectivityState) {
            AdaptiveConnectivityState.ON -> buildAnnotatedString {
                appendInlineIcon(IG.NETWORK, context.getString(R.string._network_))
                append(' ')
                append(context.getString(R.string.activated))
            }
            AdaptiveConnectivityState.OFF -> AnnotatedString(context.getString(R.string.deactivated))
            else -> buildAnnotatedString {
                append(context.getString(R.string.restricted))
                appendInlineIcon(IG.ROOT, context.getString(R.string._root_))
            }
        }
    }
}

class ConnectivityMonitor(private val context: Context) {
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    var restrictBackgroundStatus by mutableIntStateOf(
        ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED
    )
        private set

    private fun updateDataSaverState() {
        restrictBackgroundStatus = try {
            connectivityManager?.restrictBackgroundStatus
                ?: ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED
        } catch (_: SecurityException) {
            ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED
        }
    }

    private val dataSaverReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == ConnectivityManager.ACTION_RESTRICT_BACKGROUND_CHANGED) {
                updateDataSaverState()
            }
        }
    }

    private var isRegistered: Boolean = false

    fun startListening() {
        updateDataSaverState()
        if (isRegistered == false) {
            val filter = IntentFilter(ConnectivityManager.ACTION_RESTRICT_BACKGROUND_CHANGED)
            ContextCompat.registerReceiver(context, dataSaverReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            isRegistered = true
        }
    }

    fun stopListening() {
        if (isRegistered == true) {
            try {
                context.unregisterReceiver(dataSaverReceiver)
            } catch (_: Exception) {
                /* NOP */
            } finally {
                isRegistered = false
            }
            updateDataSaverState()
        }
    }

    fun buildDataSaver(context: Context): AnnotatedString {
        if (connectivityManager != null) {
            val status = if (isRegistered == true)
                restrictBackgroundStatus
            else
                try {
                    connectivityManager.restrictBackgroundStatus
                } catch (_: SecurityException) {
                    ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED
                }

            when (status) {
                ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED -> return buildAnnotatedString {
                    appendInlineIcon(IG.DATA_SAVER_ON, context.getString(R.string._data_saver_on_))
                    append(' ')
                    append(context.getString(R.string.activated))
                }
                ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED -> return buildAnnotatedString {
                    appendInlineIcon(IG.DATA_SAVER_OFF, context.getString(R.string._data_saver_off_))
                    append(' ')
                    append(context.getString(R.string.deactivated))
                }
                ConnectivityManager.RESTRICT_BACKGROUND_STATUS_WHITELISTED -> return buildAnnotatedString {
                    appendInlineIcon(IG.DATA_SAVER_ON, context.getString(R.string._data_saver_on_))
                    append(' ')
                    append(context.getString(R.string.application))
                }
            }
        }
        return AnnotatedString(context.getString(R.string.unsupported))
    }
}