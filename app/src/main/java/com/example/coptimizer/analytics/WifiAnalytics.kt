package com.example.coptimizer.analytics

import java.time.LocalDateTime

data class WifiAnalytics(
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val wifiEnabled: Boolean = false,
    val isWifiConnected: Boolean = false,
    val isMobileConnected: Boolean = false,
    val signalStrength: Int = 0,
    val signalLevel: Int = 0,
    val linkSpeed: Int = 0,
    val wifiDataUsage: Long = 0,
    val mobileDataUsage: Long = 0,
    val batteryDrain: Float = 0f,
    val batterySavings: Float = 0f, // Added: Battery savings percentage when using WiFi
    val networkSwitches: Int = 0,
    val wifiUsage: Float = 0f
)
