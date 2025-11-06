package com.example.coptimizer.analytics

import java.time.LocalDateTime

data class BrightnessAnalytics(
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val currentBrightness: Int = 0,
    val brightnessMode: String = "Unknown",
    val autoBrightnessEnabled: Boolean = false,
    val batteryLevel: Int = 0,
    val screenOnTime: Long = 0,
    val isScreenOn: Boolean = false
)
