package fr.cyring.battman.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.location.LocationManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.core.content.ContextCompat
import fr.cyring.battman.M
import fr.cyring.battman.R
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.appendInlineIcon

object LocationProviderMask {
    const val OFF: Int = 0
    const val GPS: Int = 1 shl 0
    const val NETWORK: Int = 1 shl 1
    const val FUSED: Int = 1 shl 2

    fun activeMask(): Int {
        var mask = GPS or NETWORK
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            mask = mask or FUSED
        }
        return mask
    }
}

class LocationMonitor(private val context: Context) {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    var providerMask by mutableIntStateOf(LocationProviderMask.OFF)
        private set

    private fun isProviderReady(provider: String): Boolean {
        return try {
            locationManager.isProviderEnabled(provider) == true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun updateProviderMask() {
        var mask = LocationProviderMask.OFF
        if (isProviderReady(LocationManager.GPS_PROVIDER) == true) {
            mask = mask or LocationProviderMask.GPS
        }
        if (isProviderReady(LocationManager.NETWORK_PROVIDER) == true) {
            mask = mask or LocationProviderMask.NETWORK
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (isProviderReady(LocationManager.FUSED_PROVIDER) == true) {
                mask = mask or LocationProviderMask.FUSED
            }
        }
        providerMask = mask
    }

    private val providerReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            if (intent.action == LocationManager.PROVIDERS_CHANGED_ACTION) {
                updateProviderMask()
            }
        }
    }

    private var isRegistered: Boolean = false

    fun startListening() {
        updateProviderMask()
        if (isRegistered == false) {
            val filter = IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION)
            ContextCompat.registerReceiver(
                context,
                providerReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isRegistered = true
        }
    }

    fun stopListening() {
        if (isRegistered == true) {
            try {
                context.unregisterReceiver(providerReceiver)
            } catch (_: Exception) {
                // NOP
            }
            isRegistered = false
        }
    }

    fun buildLocationStatus(context: Context): AnnotatedString {
        val currentMask = providerMask
        if (currentMask == 0) {
            return AnnotatedString(context.getString(R.string.deactivated))
        }
        if (currentMask == -1) {
            return AnnotatedString(context.getString(R.string.unsupported))
        }
        val knownMask = LocationProviderMask.activeMask()
        return buildAnnotatedString {
            var space: Char
            appendInlineIcon(IG.GPS, context.getString(R.string._gps_))
            append(' ')

            if (currentMask and LocationProviderMask.GPS == LocationProviderMask.GPS) { append("[GPS]"); space = Char(0) }
            else { withStyle(M.labelOff) { append("GPS") }; space = ' ' }

            if (currentMask and LocationProviderMask.NETWORK == LocationProviderMask.NETWORK) { append("[NET]"); space = Char(0) }
            else { if (space != Char(0)) append(space); withStyle(M.labelOff) { append("NET") }; space = ' ' }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (currentMask and LocationProviderMask.FUSED == LocationProviderMask.FUSED) { append("[FUSED]") }
                else { if (space != Char(0)) append(space); withStyle(M.labelOff) { append("FUSED") } }
            }
            if (currentMask and knownMask.inv() != 0) append("[?]")
        }
    }
}