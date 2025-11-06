package com.example.coptimizer.analytics

import java.time.LocalDateTime

data class PerformanceAnalytics(
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val cpuUsage: Float = 0f,
    val memoryUsage: Float = 0f,
    val totalMemory: Long = 0,
    val thermalState: String = "Unknown",
    val foregroundAppCpuUsage: Float = 0f,
    val foregroundAppMemoryUsage: Float = 0f,
    val averageAppLaunchTime: Float = 0f,
    val performanceVsBatteryScore: Float = 0f
)
