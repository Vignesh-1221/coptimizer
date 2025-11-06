package com.example.coptimizer

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "automations")
data class Automation(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val description: String,
    val isActive: Boolean = false,
    val type: AutomationType,
    val iconResId: Int
)

enum class AutomationType {
    BRIGHTNESS_CONTROL,    // Focus: Brightness, ambient light, battery correlation
    WIFI_SAVER,           // Focus: WiFi usage, network switching, battery impact
    BATTERY_OPTIMIZER,    // Focus: Battery health, charging patterns, discharge rates
    DATA_SAVER,           // Focus: Data usage, network efficiency, cost optimization
    PERFORMANCE_MODE      // Focus: CPU, memory, thermal management, app performance
}

data class AutomationMetrics(
    val brightnessMetrics: BrightnessMetrics? = null,
    val wifiMetrics: WifiMetrics? = null,
    val batteryMetrics: BatteryMetrics? = null,
    val dataMetrics: DataMetrics? = null,
    val performanceMetrics: PerformanceMetrics? = null
)

data class BrightnessMetrics(
    val currentBrightness: Int,
    val ambientLightLevel: Float,
    val autoBrightnessEnabled: Boolean,
    val batteryCorrelation: Double,
    val optimalBrightness: Int,
    val brightnessChangesPerHour: Double
)

data class WifiMetrics(
    val wifiUsagePercentage: Double,
    val networkSwitchesPerDay: Int,
    val batterySavings: Double,
    val signalStrengthAvg: Double,
    val dataUsageWiFi: Long,
    val dataUsageMobile: Long
)

data class BatteryMetrics(
    val currentLevel: Int,
    val healthScore: Double,
    val dischargeRate: Double,
    val chargingFrequency: Double,
    val temperatureAvg: Double,
    val voltageAvg: Double,
    val estimatedTimeRemaining: String
)

data class DataMetrics(
    val totalDataUsage: Long,
    val wifiDataUsage: Long,
    val mobileDataUsage: Long,
    val dataEfficiency: Double,
    val backgroundDataUsage: Long,
    val foregroundDataUsage: Long
)

data class PerformanceMetrics(
    val cpuUsageAvg: Double,
    val memoryUsageAvg: Double,
    val thermalState: String,
    val appPerformanceScore: Double,
    val backgroundAppsCount: Int,
    val systemLoad: Double
)
