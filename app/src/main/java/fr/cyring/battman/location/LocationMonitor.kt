package fr.cyring.battman.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import fr.cyring.battman.Resolver
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.appendInlineIcon

object LocationProviderMask {
    const val OFF: Int = 0
    const val GPS: Int = 1 shl 0
    const val NETWORK: Int = 1 shl 1

    const val ACTIVE_MASK: Int = GPS or NETWORK
}

class LocationMonitor(private val context: Context) {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var isLocationSupported: Boolean = true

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

        val gpsEnabled = isProviderReady(LocationManager.GPS_PROVIDER) == true
        if (gpsEnabled == true) {
            mask = mask or LocationProviderMask.GPS
        }
        val netEnabled = isProviderReady(LocationManager.NETWORK_PROVIDER) == true
        if (netEnabled == true) {
            mask = mask or LocationProviderMask.NETWORK
        }

        isLocationSupported = isLocationSupported or gpsEnabled or netEnabled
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

    private fun bluetoothScanAlways() = Resolver.safeGlobalInt(
        context.contentResolver,
        "ble_scan_always_enabled",
        defaultValue = -1)

    fun buildLocationStatus(context: Context): AnnotatedString {
        val bleScanAlways = bluetoothScanAlways()
        val wifiService = WiFiService(context)
        val currentMask = providerMask
        if (isLocationSupported == false) {
            return AnnotatedString(context.getString(R.string.unsupported))
        }
        if (currentMask == 0) {
            return AnnotatedString(context.getString(R.string.deactivated))
        }
        return buildAnnotatedString {
            var space: Char

            appendInlineIcon(IG.GPS, context.getString(R.string._gps_))
            append(' ')

            if (currentMask and LocationProviderMask.GPS == LocationProviderMask.GPS) { append("[GPS]"); space = Char(0) }
            else { withStyle(M.labelOff) { append("GPS") }; space = ' ' }

            if (currentMask and LocationProviderMask.NETWORK == LocationProviderMask.NETWORK) { append("[NET]"); space = Char(0) }
            else { if (space != Char(0)) append(space); withStyle(M.labelOff) { append("NET") }; space = ' ' }

            if (wifiService.status.isReachable == true) {
                if (wifiService.status.isScanAlways == true) { append("[WiFi]"); space = Char(0) }
                else { if (space != Char(0)) append(space); withStyle(M.labelOff) { append("WiFi") }; space = ' ' }
            }
            if (bleScanAlways != -1) {
                if (bleScanAlways == 1) { append("[BT]") }
                else { if (space != Char(0)) append(space); withStyle(M.labelOff) { append("BT") } }
            }
            if (currentMask and LocationProviderMask.ACTIVE_MASK.inv() != 0) append("[?]")
        }
    }
}