package fr.cyring.battman.network

import android.content.Context
import android.net.wifi.WifiManager

data object WiFiStatus {
    var isReachable: Boolean = false
    var isScanAlways: Boolean = false
}

class WiFiMonitor(context: Context) {
    val status: WiFiStatus = WiFiStatus

    init {
        @Suppress("DEPRECATION")
        try {
            val wifiManager = context.applicationContext.getSystemService(WifiManager::class.java)
            status.isScanAlways = wifiManager?.isScanAlwaysAvailable == true
            status.isReachable = wifiManager != null
        } catch (_: Exception) {
            status.isReachable = false
            status.isScanAlways = false
        }
    }
}