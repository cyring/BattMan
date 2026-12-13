package fr.cyring.battman.network

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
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