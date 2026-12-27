package fr.cyring.battman.location

import android.content.Context
import android.net.wifi.WifiManager

data object WiFiStatus {
    var isReachable: Boolean = false
    var isScanAlways: Boolean = false
}

class WiFiService(context: Context) {
    val status: WiFiStatus = WiFiStatus

    init {
        @Suppress("DEPRECATION")
        try {
            val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager

            status.isScanAlways = wifiManager?.isScanAlwaysAvailable == true
            status.isReachable = wifiManager != null
        } catch (_: Exception) {
            status.isReachable = false
            status.isScanAlways = false
        }
    }
}