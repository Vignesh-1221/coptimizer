package com.example.coptimizer.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager

object NetworkQualityUtils {
    data class Quality(
        val wifiMbps: Int?,
        val mobileMbps: Int?,
        val wifiConnected: Boolean,
        val wifiEnabled: Boolean,
        val mobileConnected: Boolean
    )

    fun getCurrentQuality(context: Context): Quality {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val wm = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val active = cm.activeNetwork
        val caps = active?.let { cm.getNetworkCapabilities(it) }

        // allNetworks deprecated in API 29+, use alternative approach
        val wifiNetwork = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            // For API 29+, use activeNetwork with NetworkCallback for monitoring
            // For now, check active network and activeNetworkInfo for WiFi
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) active else null
        } else {
            @Suppress("DEPRECATION")
            cm.allNetworks.firstOrNull { (cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) }
        }
        val wifiCaps = wifiNetwork?.let { cm.getNetworkCapabilities(it) }
        
        val mobileNetwork = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) active else null
        } else {
            @Suppress("DEPRECATION")
            cm.allNetworks.firstOrNull { (cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) }
        }
        val mobileCaps = mobileNetwork?.let { cm.getNetworkCapabilities(it) }

        val wifiDownMbps = when {
            wifiCaps != null -> (wifiCaps.linkDownstreamBandwidthKbps / 1000)
            else -> {
                // connectionInfo deprecated in API 31+, use NetworkCapabilities when possible
                @Suppress("DEPRECATION")
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S && wm.connectionInfo != null) {
                    wm.connectionInfo.linkSpeed // already Mbps
                } else {
                    null
                }
            }
        }
        val mobileDownMbps = mobileCaps?.let { it.linkDownstreamBandwidthKbps / 1000 }

        val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val mobileConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

        return Quality(
            wifiMbps = wifiDownMbps,
            mobileMbps = mobileDownMbps,
            wifiConnected = wifiConnected,
            wifiEnabled = wm.isWifiEnabled,
            mobileConnected = mobileConnected
        )
    }
}


