package com.example.coptimizer.utils

import com.example.coptimizer.*
import kotlin.math.*

object AutomationStatisticsEngine {
    
    fun calculateAutomationMetrics(
        automationType: AutomationType,
        data: List<ContextData>
    ): AutomationMetrics {
        return when (automationType) {
            AutomationType.BRIGHTNESS_CONTROL -> AutomationMetrics(
                brightnessMetrics = calculateBrightnessMetrics(data)
            )
            AutomationType.WIFI_SAVER -> AutomationMetrics(
                wifiMetrics = calculateWifiMetrics(data)
            )
            AutomationType.BATTERY_OPTIMIZER -> AutomationMetrics(
                batteryMetrics = calculateBatteryMetrics(data)
            )
            AutomationType.DATA_SAVER -> AutomationMetrics(
                dataMetrics = calculateDataMetrics(data)
            )
            AutomationType.PERFORMANCE_MODE -> AutomationMetrics(
                performanceMetrics = calculatePerformanceMetrics(data)
            )
        }
    }
    
    private fun calculateBrightnessMetrics(data: List<ContextData>): BrightnessMetrics {
        val brightnessData = data.map { it.brightness }.filter { it >= 0 }
        val batteryData = data.map { it.batteryLevel }.filter { it >= 0 }
        
        val currentBrightness = data.lastOrNull()?.brightness ?: 0
        val batteryCorrelation = calculateCorrelation(
            brightnessData.map { it.toDouble() },
            batteryData.map { it.toDouble() }
        )
        
        val brightnessChanges = data.zipWithNext().count { 
            abs(it.first.brightness - it.second.brightness) > 5 
        }
        val brightnessChangesPerHour = (brightnessChanges.toDouble() / data.size) * 12 // 5-min intervals
        
        val optimalBrightness = findOptimalBrightness(data)
        
        return BrightnessMetrics(
            currentBrightness = currentBrightness,
            ambientLightLevel = -1f, // Would need ambient light sensor
            autoBrightnessEnabled = brightnessChangesPerHour > 2.0,
            batteryCorrelation = batteryCorrelation,
            optimalBrightness = optimalBrightness,
            brightnessChangesPerHour = brightnessChangesPerHour
        )
    }
    
    private fun calculateWifiMetrics(data: List<ContextData>): WifiMetrics {
        val wifiStates = data.map { it.wifiState }
        val networkTypes = data.map { it.networkType }
        val signalStrengths = data.map { it.signalStrength }.filter { it >= 0 }
        
        val wifiUsagePercentage = wifiStates.count { it }.toDouble() / wifiStates.size * 100
        
        val networkSwitches = networkTypes.zipWithNext().count { it.first != it.second }
        val networkSwitchesPerDay = (networkSwitches * 24 * 12) / data.size // Convert to per day
        
        val batterySavings = calculateWifiBatterySavings(data)
        val signalStrengthAvg = signalStrengths.average()
        
        return WifiMetrics(
            wifiUsagePercentage = wifiUsagePercentage,
            networkSwitchesPerDay = networkSwitchesPerDay.toInt(),
            batterySavings = batterySavings,
            signalStrengthAvg = signalStrengthAvg,
            dataUsageWiFi = calculateDataUsage(data, "WiFi"),
            dataUsageMobile = calculateDataUsage(data, "Mobile")
        )
    }
    
    private fun calculateBatteryMetrics(data: List<ContextData>): BatteryMetrics {
        val batteryLevels = data.map { it.batteryLevel }.filter { it >= 0 }
        val temperatures = data.map { it.batteryTemperature }.filter { it >= 0 }
        val voltages = data.map { it.batteryVoltage }.filter { it >= 0 }
        val chargingStatuses = data.map { it.chargingStatus }
        
        val currentLevel = data.lastOrNull()?.batteryLevel ?: 0
        val healthScore = calculateBatteryHealth(batteryLevels, temperatures, voltages)
        val dischargeRate = calculateDischargeRate(data)
        val chargingFrequency = calculateChargingFrequency(chargingStatuses)
        val temperatureAvg = temperatures.average()
        val voltageAvg = voltages.average()
        val estimatedTimeRemaining = calculateTimeRemaining(currentLevel, dischargeRate)
        
        return BatteryMetrics(
            currentLevel = currentLevel,
            healthScore = healthScore,
            dischargeRate = dischargeRate,
            chargingFrequency = chargingFrequency,
            temperatureAvg = temperatureAvg,
            voltageAvg = voltageAvg,
            estimatedTimeRemaining = estimatedTimeRemaining
        )
    }
    
    private fun calculateDataMetrics(data: List<ContextData>): DataMetrics {
        val wifiUsage = data.count { it.wifiState }.toDouble() / data.size
        val totalDataUsage = estimateTotalDataUsage(data)
        val wifiDataUsage = (totalDataUsage * wifiUsage).toLong()
        val mobileDataUsage = (totalDataUsage * (1 - wifiUsage)).toLong()
        val dataEfficiency = calculateDataEfficiency(data)
        val backgroundDataUsage = estimateBackgroundDataUsage(data)
        val foregroundDataUsage = totalDataUsage - backgroundDataUsage
        
        return DataMetrics(
            totalDataUsage = totalDataUsage,
            wifiDataUsage = wifiDataUsage,
            mobileDataUsage = mobileDataUsage,
            dataEfficiency = dataEfficiency,
            backgroundDataUsage = backgroundDataUsage,
            foregroundDataUsage = foregroundDataUsage
        )
    }
    
    private fun calculatePerformanceMetrics(data: List<ContextData>): PerformanceMetrics {
        val cpuUsages = data.map { it.cpuUsage }.filter { it >= 0 }
        val memoryUsages = data.map { it.memoryUsage }.filter { it >= 0 }
        val temperatures = data.map { it.batteryTemperature }.filter { it >= 0 }
        
        val cpuUsageAvg = cpuUsages.average()
        val memoryUsageAvg = memoryUsages.average()
        val thermalState = determineThermalState(temperatures.average())
        val appPerformanceScore = calculateAppPerformanceScore(cpuUsages, memoryUsages)
        val backgroundAppsCount = estimateBackgroundAppsCount(data)
        val systemLoad = calculateSystemLoad(cpuUsages, memoryUsages)
        
        return PerformanceMetrics(
            cpuUsageAvg = cpuUsageAvg,
            memoryUsageAvg = memoryUsageAvg,
            thermalState = thermalState,
            appPerformanceScore = appPerformanceScore,
            backgroundAppsCount = backgroundAppsCount,
            systemLoad = systemLoad
        )
    }
    
    // Helper functions
    private fun calculateCorrelation(x: List<Double>, y: List<Double>): Double {
        if (x.size != y.size || x.isEmpty()) return 0.0
        
        val n = x.size
        val sumX = x.sum()
        val sumY = y.sum()
        val sumXY = x.zip(y).sumOf { it.first * it.second }
        val sumX2 = x.sumOf { it * it }
        val sumY2 = y.sumOf { it * it }
        
        val numerator = n * sumXY - sumX * sumY
        val denominator = sqrt((n * sumX2 - sumX * sumX) * (n * sumY2 - sumY * sumY))
        
        return if (denominator == 0.0) 0.0 else numerator / denominator
    }
    
    private fun findOptimalBrightness(data: List<ContextData>): Int {
        val brightnessBatteryPairs = data.map { 
            Pair(it.brightness, it.batteryLevel) 
        }.filter { it.first >= 0 && it.second >= 0 }
        
        if (brightnessBatteryPairs.isEmpty()) return 50
        
        val brightnessGroups = brightnessBatteryPairs.groupBy { 
            (it.first / 20) * 20 // Group by 20% increments
        }
        
        val optimalGroup = brightnessGroups.maxByOrNull { (_, pairs) ->
            pairs.map { it.second }.average()
        }
        
        return optimalGroup?.key ?: 50
    }
    
    private fun calculateWifiBatterySavings(data: List<ContextData>): Double {
        val wifiUsage = data.count { it.wifiState }.toDouble() / data.size
        val mobileUsage = 1.0 - wifiUsage
        
        // WiFi typically uses 20% less battery than mobile data
        val savings = mobileUsage * 0.20
        return savings * 100 // Convert to percentage
    }
    
    private fun calculateBatteryHealth(
        batteryLevels: List<Int>,
        temperatures: List<Float>,
        voltages: List<Float>
    ): Double {
        val levelStability = if (batteryLevels.isNotEmpty()) {
            100 - (batteryLevels.maxOrNull()!! - batteryLevels.minOrNull()!!).toDouble()
        } else 0.0
        
        val tempScore = if (temperatures.isNotEmpty()) {
            val avgTemp = temperatures.average()
            when {
                avgTemp < 25 -> 100.0
                avgTemp < 35 -> 80.0
                avgTemp < 45 -> 60.0
                else -> 40.0
            }
        } else 50.0
        
        val voltageScore = if (voltages.isNotEmpty()) {
            val avgVoltage = voltages.average()
            when {
                avgVoltage > 4.0 -> 100.0
                avgVoltage > 3.8 -> 80.0
                avgVoltage > 3.6 -> 60.0
                else -> 40.0
            }
        } else 50.0
        
        return (levelStability + tempScore + voltageScore) / 3.0
    }
    
    private fun calculateDischargeRate(data: List<ContextData>): Double {
        val chargingData = data.filter { it.chargingStatus == "Discharging" }
        if (chargingData.size < 2) return 0.0
        
        val timeDiff = java.time.Duration.between(
            chargingData.first().timestamp,
            chargingData.last().timestamp
        ).toHours().toDouble()
        
        if (timeDiff <= 0) return 0.0
        
        val batteryDiff = chargingData.first().batteryLevel - chargingData.last().batteryLevel
        return abs(batteryDiff / timeDiff)
    }
    
    private fun calculateChargingFrequency(chargingStatuses: List<String>): Double {
        val chargingEvents = chargingStatuses.zipWithNext().count { 
            it.first != "Charging" && it.second == "Charging" 
        }
        return chargingEvents.toDouble()
    }
    
    private fun calculateTimeRemaining(currentLevel: Int, dischargeRate: Double): String {
        if (dischargeRate <= 0) return "Unknown"
        val hoursRemaining = currentLevel / dischargeRate
        return "${hoursRemaining.toInt()}h ${((hoursRemaining - hoursRemaining.toInt()) * 60).toInt()}m"
    }
    
    private fun estimateTotalDataUsage(data: List<ContextData>): Long {
        // Estimate based on network activity and usage patterns
        val networkActivity = data.count { it.networkType != "None" }
        val screenTime = data.map { it.screenOnTime }.average()
        
        // Rough estimation: 1MB per hour of active network usage
        return (networkActivity * screenTime * 1024 * 1024).toLong()
    }
    
    private fun calculateDataUsage(data: List<ContextData>, networkType: String): Long {
        val relevantData = data.filter { 
            when (networkType) {
                "WiFi" -> it.wifiState
                "Mobile" -> it.networkType == "Mobile"
                else -> false
            }
        }
        return estimateTotalDataUsage(relevantData)
    }
    
    private fun calculateDataEfficiency(data: List<ContextData>): Double {
        val wifiUsage = data.count { it.wifiState }.toDouble() / data.size
        return wifiUsage * 100 // WiFi is more efficient
    }
    
    private fun estimateBackgroundDataUsage(data: List<ContextData>): Long {
        // Estimate 30% of total usage is background
        return (estimateTotalDataUsage(data) * 0.3).toLong()
    }
    
    private fun determineThermalState(avgTemp: Double): String {
        return when {
            avgTemp < 30 -> "Normal"
            avgTemp < 40 -> "Warm"
            else -> "Hot"
        }
    }
    
    private fun calculateAppPerformanceScore(cpuUsages: List<Float>, memoryUsages: List<Float>): Double {
        val avgCpu = cpuUsages.average()
        val avgMemory = memoryUsages.average()
        
        val cpuScore = (100 - avgCpu).coerceAtLeast(0.0)
        val memoryScore = (100 - avgMemory).coerceAtLeast(0.0)
        
        return (cpuScore + memoryScore) / 2.0
    }
    
    private fun estimateBackgroundAppsCount(data: List<ContextData>): Int {
        // Estimate based on memory usage patterns
        val avgMemory = data.map { it.memoryUsage }.average()
        return ((avgMemory / 10) * 20).toInt() // Rough estimation
    }
    
    private fun calculateSystemLoad(cpuUsages: List<Float>, memoryUsages: List<Float>): Double {
        val cpuLoad = cpuUsages.average()
        val memoryLoad = memoryUsages.average()
        return (cpuLoad + memoryLoad) / 2.0
    }
}
