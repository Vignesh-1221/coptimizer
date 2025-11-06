package com.example.coptimizer.optimization

import java.time.LocalDateTime

/**
 * Represents an optimization action that can be taken by the DecisionEngine
 */
data class OptimizationAction(
    val id: Int,
    val type: OptimizationType,
    val description: String,
    val timestamp: LocalDateTime,
    val parameters: Map<String, Any> = emptyMap(),
    val executed: Boolean = false,
    val success: Boolean = false,
    val errorMessage: String? = null
)

enum class OptimizationType {
    BRIGHTNESS_REDUCTION,
    WIFI_DISABLE,
    WIFI_ENABLE,
    BACKGROUND_APPS_KILL,
    DATA_RESTRICTION,
    PERFORMANCE_MODE_ENABLE,
    BATTERY_SAVER_ENABLE,
    // Automation-based optimization types
    AUTOMATION_RESTRICTION,
    AUTOMATION_QUARANTINE,
    AUTOMATION_MONITOR,
    NETWORK_OPTIMIZATION,
    // New intelligent optimization types
    NETWORK_CONTEXT_OPTIMIZATION,
    ADAPTIVE_WORK_SCHEDULING,
    THERMAL_AWARE_PERFORMANCE
}

/**
 * Represents the result of an optimization decision
 */
data class OptimizationDecision(
    val shouldOptimize: Boolean,
    val action: OptimizationAction?,
    val reason: String,
    val confidence: Float // 0.0 to 1.0
)

/**
 * Represents the context data needed for decision making
 */
data class OptimizationContext(
    val brightnessAnalytics: com.example.coptimizer.analytics.BrightnessAnalytics,
    val wifiAnalytics: com.example.coptimizer.analytics.WifiAnalytics,
    val batteryAnalytics: com.example.coptimizer.analytics.BatteryAnalytics,
    val dataAnalytics: com.example.coptimizer.analytics.DataAnalytics,
    val performanceAnalytics: com.example.coptimizer.analytics.PerformanceAnalytics,
    val timestamp: LocalDateTime = LocalDateTime.now()
)
