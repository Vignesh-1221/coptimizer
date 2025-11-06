package com.example.coptimizer.analytics

import java.time.LocalDateTime

data class DataAnalytics(
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val totalDataUsage: Long = 0,
    val wifiDataUsage: Long = 0,
    val mobileDataUsage: Long = 0,
    val backgroundDataUsage: Long = 0,
    val foregroundDataUsage: Long = 0,
    val dataPerApp: Map<String, Long> = emptyMap(),
    val peakUsageHours: List<Int> = emptyList(),
    val currentNetworkType: String = "Unknown"
)
