package com.example.coptimizer.analytics

import java.time.LocalDateTime

data class BatteryAnalytics(
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val currentLevel: Int = 0,
    val isCharging: Boolean = false,
    val chargingRate: Float = 0f,
    val dischargingRate: Float = 0f,
    val temperature: Float = 0f,
    val voltage: Float = 0f,
    val health: String = "Unknown",
    val estimatedTimeRemaining: String = "Unknown",
    val topBatteryApps: List<String> = emptyList()
)
