package com.example.coptimizer.utils

import com.example.coptimizer.ContextData
import kotlin.math.*

data class DeviceStatistics(
    // Battery Statistics
    val batteryStats: BatteryStatistics,
    val brightnessStats: BrightnessStatistics,
    val performanceStats: PerformanceStatistics,
    val networkStats: NetworkStatistics,
    val usageStats: UsageStatistics,
    val correlations: CorrelationAnalysis
)

data class BatteryStatistics(
    val currentLevel: Int,
    val averageLevel: Double,
    val minLevel: Int,
    val maxLevel: Int,
    val dischargeRate: Double, // Percentage per hour
    val chargingFrequency: Double, // Times per day
    val temperatureAvg: Double,
    val voltageAvg: Double,
    val healthScore: Double // 0-100 based on various factors
)

data class BrightnessStatistics(
    val currentBrightness: Int,
    val averageBrightness: Double,
    val minBrightness: Int,
    val maxBrightness: Int,
    val autoBrightnessUsage: Double, // Percentage of time auto-brightness is effective
    val optimalBrightness: Int, // Calculated optimal brightness
    val energyEfficiency: Double // How well brightness correlates with battery
)

data class PerformanceStatistics(
    val cpuUsageAvg: Double,
    val cpuUsagePeak: Double,
    val memoryUsageAvg: Double,
    val memoryUsagePeak: Double,
    val performanceScore: Double, // 0-100 based on resource usage
    val thermalState: String // Normal, Warm, Hot
)

data class NetworkStatistics(
    val wifiUsagePercentage: Double,
    val mobileDataUsagePercentage: Double,
    val averageSignalStrength: Double,
    val networkStability: Double, // How often network changes
    val dataEfficiency: Double // Battery impact of network usage
)

data class UsageStatistics(
    val screenOnTimeAvg: Double, // Minutes per day
    val appUsageTime: Double, // Minutes per day
    val usagePattern: String, // Light, Medium, Heavy
    val peakUsageHours: List<Int> // Hours when usage is highest
)

data class CorrelationAnalysis(
    val brightnessBatteryCorrelation: Double, // -1 to 1
    val cpuBatteryCorrelation: Double,
    val networkBatteryCorrelation: Double,
    val screenTimeBatteryCorrelation: Double,
    val temperaturePerformanceCorrelation: Double,
    val insights: List<String> // AI-generated insights
)

object StatisticsEngine {
    
    fun calculateStatistics(data: List<ContextData>): DeviceStatistics {
        if (data.isEmpty()) {
            return createEmptyStatistics()
        }
        
        val sortedData = data.sortedBy { it.timestamp }
        val latest = sortedData.last()
        
        return DeviceStatistics(
            batteryStats = calculateBatteryStatistics(sortedData, latest),
            brightnessStats = calculateBrightnessStatistics(sortedData, latest),
            performanceStats = calculatePerformanceStatistics(sortedData, latest),
            networkStats = calculateNetworkStatistics(sortedData, latest),
            usageStats = calculateUsageStatistics(sortedData, latest),
            correlations = calculateCorrelations(sortedData)
        )
    }
    
    private fun calculateBatteryStatistics(data: List<ContextData>, latest: ContextData): BatteryStatistics {
        val batteryLevels = data.map { it.batteryLevel }.filter { it >= 0 }
        val temperatures = data.map { it.batteryTemperature }.filter { it >= 0 }
        val voltages = data.map { it.batteryVoltage }.filter { it >= 0 }
        val chargingStatuses = data.map { it.chargingStatus }
        
        val dischargeRate = calculateDischargeRate(data)
        val chargingFrequency = calculateChargingFrequency(chargingStatuses)
        val healthScore = calculateBatteryHealthScore(batteryLevels, temperatures, voltages)
        
        return BatteryStatistics(
            currentLevel = latest.batteryLevel,
            averageLevel = batteryLevels.average(),
            minLevel = batteryLevels.minOrNull() ?: 0,
            maxLevel = batteryLevels.maxOrNull() ?: 100,
            dischargeRate = dischargeRate,
            chargingFrequency = chargingFrequency,
            temperatureAvg = temperatures.average(),
            voltageAvg = voltages.average(),
            healthScore = healthScore
        )
    }
    
    private fun calculateBrightnessStatistics(data: List<ContextData>, latest: ContextData): BrightnessStatistics {
        val brightnessLevels = data.map { it.brightness }.filter { it >= 0 }
        val batteryLevels = data.map { it.batteryLevel }.filter { it >= 0 }
        
        val autoBrightnessUsage = calculateAutoBrightnessEffectiveness(data)
        val optimalBrightness = calculateOptimalBrightness(data)
        val energyEfficiency = calculateEnergyEfficiency(brightnessLevels, batteryLevels)
        
        return BrightnessStatistics(
            currentBrightness = latest.brightness,
            averageBrightness = brightnessLevels.average(),
            minBrightness = brightnessLevels.minOrNull() ?: 0,
            maxBrightness = brightnessLevels.maxOrNull() ?: 100,
            autoBrightnessUsage = autoBrightnessUsage,
            optimalBrightness = optimalBrightness,
            energyEfficiency = energyEfficiency
        )
    }
    
    private fun calculatePerformanceStatistics(data: List<ContextData>, latest: ContextData): PerformanceStatistics {
        val cpuUsages = data.map { it.cpuUsage }.filter { it >= 0 }
        val memoryUsages = data.map { it.memoryUsage }.filter { it >= 0 }
        val temperatures = data.map { it.batteryTemperature }.filter { it >= 0 }
        
        val performanceScore = calculatePerformanceScore(cpuUsages, memoryUsages, temperatures)
        val thermalState = determineThermalState(temperatures)
        
        return PerformanceStatistics(
            cpuUsageAvg = cpuUsages.average(),
            cpuUsagePeak = cpuUsages.maxOrNull()?.toDouble() ?: 0.0,
            memoryUsageAvg = memoryUsages.average(),
            memoryUsagePeak = memoryUsages.maxOrNull()?.toDouble() ?: 0.0,
            performanceScore = performanceScore,
            thermalState = thermalState
        )
    }
    
    private fun calculateNetworkStatistics(data: List<ContextData>, latest: ContextData): NetworkStatistics {
        val networkTypes = data.map { it.networkType }
        val signalStrengths = data.map { it.signalStrength }.filter { it >= 0 }
        val wifiStates = data.map { it.wifiState }
        
        val wifiUsagePercentage = wifiStates.count { it }.toDouble() / wifiStates.size * 100
        val mobileDataUsagePercentage = networkTypes.count { it == "Mobile" }.toDouble() / networkTypes.size * 100
        val networkStability = calculateNetworkStability(networkTypes)
        val dataEfficiency = calculateDataEfficiency(data)
        
        return NetworkStatistics(
            wifiUsagePercentage = wifiUsagePercentage,
            mobileDataUsagePercentage = mobileDataUsagePercentage,
            averageSignalStrength = signalStrengths.average(),
            networkStability = networkStability,
            dataEfficiency = dataEfficiency
        )
    }
    
    private fun calculateUsageStatistics(data: List<ContextData>, latest: ContextData): UsageStatistics {
        val screenOnTimes = data.map { it.screenOnTime }
        val appUsageTimes = data.map { it.appForegroundTime }
        
        val screenOnTimeAvg = screenOnTimes.average()
        val appUsageTime = appUsageTimes.average()
        val usagePattern = determineUsagePattern(screenOnTimeAvg, appUsageTime)
        val peakUsageHours = calculatePeakUsageHours(data)
        
        return UsageStatistics(
            screenOnTimeAvg = screenOnTimeAvg,
            appUsageTime = appUsageTime,
            usagePattern = usagePattern,
            peakUsageHours = peakUsageHours
        )
    }
    
    private fun calculateCorrelations(data: List<ContextData>): CorrelationAnalysis {
        val brightnessLevels = data.map { it.brightness.toDouble() }.filter { it >= 0 }
        val batteryLevels = data.map { it.batteryLevel.toDouble() }.filter { it >= 0 }
        val cpuUsages = data.map { it.cpuUsage.toDouble() }.filter { it >= 0 }
        val networkStates = data.map { if (it.wifiState) 1.0 else 0.0 }
        val screenTimes = data.map { it.screenOnTime.toDouble() }
        val temperatures = data.map { it.batteryTemperature.toDouble() }.filter { it >= 0 }
        
        val brightnessBatteryCorrelation = calculateCorrelation(brightnessLevels, batteryLevels)
        val cpuBatteryCorrelation = calculateCorrelation(cpuUsages, batteryLevels)
        val networkBatteryCorrelation = calculateCorrelation(networkStates, batteryLevels)
        val screenTimeBatteryCorrelation = calculateCorrelation(screenTimes, batteryLevels)
        val temperaturePerformanceCorrelation = calculateCorrelation(temperatures, cpuUsages)
        
        val insights = generateInsights(
            brightnessBatteryCorrelation,
            cpuBatteryCorrelation,
            networkBatteryCorrelation,
            screenTimeBatteryCorrelation,
            temperaturePerformanceCorrelation
        )
        
        return CorrelationAnalysis(
            brightnessBatteryCorrelation = brightnessBatteryCorrelation,
            cpuBatteryCorrelation = cpuBatteryCorrelation,
            networkBatteryCorrelation = networkBatteryCorrelation,
            screenTimeBatteryCorrelation = screenTimeBatteryCorrelation,
            temperaturePerformanceCorrelation = temperaturePerformanceCorrelation,
            insights = insights
        )
    }
    
    // Helper functions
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
    
    private fun calculateBatteryHealthScore(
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
    
    private fun calculateAutoBrightnessEffectiveness(data: List<ContextData>): Double {
        // This is a simplified calculation - in reality, you'd need ambient light data
        val brightnessChanges = data.zipWithNext().count { 
            abs(it.first.brightness - it.second.brightness) > 10 
        }
        return (brightnessChanges.toDouble() / data.size) * 100
    }
    
    private fun calculateOptimalBrightness(data: List<ContextData>): Int {
        val brightnessBatteryPairs = data.map { 
            Pair(it.brightness, it.batteryLevel) 
        }.filter { it.first >= 0 && it.second >= 0 }
        
        if (brightnessBatteryPairs.isEmpty()) return 50
        
        // Find brightness level that correlates with best battery performance
        val brightnessGroups = brightnessBatteryPairs.groupBy { 
            (it.first / 20) * 20 // Group by 20% increments
        }
        
        val optimalGroup = brightnessGroups.maxByOrNull { (_, pairs) ->
            pairs.map { it.second }.average()
        }
        
        return optimalGroup?.key ?: 50
    }
    
    private fun calculateEnergyEfficiency(brightnessLevels: List<Int>, batteryLevels: List<Int>): Double {
        if (brightnessLevels.size != batteryLevels.size || brightnessLevels.isEmpty()) return 0.0
        
        val correlation = calculateCorrelation(
            brightnessLevels.map { it.toDouble() },
            batteryLevels.map { it.toDouble() }
        )
        
        // Convert correlation to efficiency score (0-100)
        return ((1 - abs(correlation)) * 100).coerceIn(0.0, 100.0)
    }
    
    private fun calculatePerformanceScore(
        cpuUsages: List<Float>,
        memoryUsages: List<Float>,
        temperatures: List<Float>
    ): Double {
        val avgCpu = cpuUsages.average()
        val avgMemory = memoryUsages.average()
        val avgTemp = temperatures.average()
        
        val cpuScore = (100 - avgCpu).coerceAtLeast(0.0)
        val memoryScore = (100 - avgMemory).coerceAtLeast(0.0)
        val tempScore = if (avgTemp < 40) 100.0 else max(0.0, 100 - (avgTemp - 40) * 2)
        
        return (cpuScore + memoryScore + tempScore) / 3.0
    }
    
    private fun determineThermalState(temperatures: List<Float>): String {
        val avgTemp = temperatures.average()
        return when {
            avgTemp < 30 -> "Normal"
            avgTemp < 40 -> "Warm"
            else -> "Hot"
        }
    }
    
    private fun calculateNetworkStability(networkTypes: List<String>): Double {
        val changes = networkTypes.zipWithNext().count { it.first != it.second }
        return (1 - (changes.toDouble() / networkTypes.size)) * 100
    }
    
    private fun calculateDataEfficiency(data: List<ContextData>): Double {
        // Simplified calculation - higher WiFi usage = better efficiency
        val wifiUsage = data.count { it.wifiState }.toDouble() / data.size
        return wifiUsage * 100
    }
    
    private fun determineUsagePattern(screenTime: Double, appTime: Double): String {
        val totalUsage = screenTime + appTime
        return when {
            totalUsage < 60 -> "Light"
            totalUsage < 240 -> "Medium"
            else -> "Heavy"
        }
    }
    
    private fun calculatePeakUsageHours(data: List<ContextData>): List<Int> {
        val hourlyUsage = mutableMapOf<Int, Int>()
        
        data.forEach { item ->
            val hour = item.timestamp.hour
            hourlyUsage[hour] = (hourlyUsage[hour] ?: 0) + 1
        }
        
        return hourlyUsage.toList()
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first }
    }
    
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
    
    private fun generateInsights(
        brightnessBatteryCorrelation: Double,
        cpuBatteryCorrelation: Double,
        networkBatteryCorrelation: Double,
        screenTimeBatteryCorrelation: Double,
        temperaturePerformanceCorrelation: Double
    ): List<String> {
        val insights = mutableListOf<String>()
        
        if (brightnessBatteryCorrelation < -0.5) {
            insights.add("High brightness significantly impacts battery life")
        }
        
        if (cpuBatteryCorrelation < -0.3) {
            insights.add("CPU-intensive tasks drain battery faster")
        }
        
        if (networkBatteryCorrelation < -0.4) {
            insights.add("Mobile data usage consumes more battery than WiFi")
        }
        
        if (screenTimeBatteryCorrelation < -0.6) {
            insights.add("Screen-on time is the primary battery drain factor")
        }
        
        if (temperaturePerformanceCorrelation > 0.5) {
            insights.add("Device temperature affects performance significantly")
        }
        
        if (insights.isEmpty()) {
            insights.add("Device usage patterns are well optimized")
        }
        
        return insights
    }
    
    private fun createEmptyStatistics(): DeviceStatistics {
        return DeviceStatistics(
            batteryStats = BatteryStatistics(0, 0.0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
            brightnessStats = BrightnessStatistics(0, 0.0, 0, 0, 0.0, 0, 0.0),
            performanceStats = PerformanceStatistics(0.0, 0.0, 0.0, 0.0, 0.0, "Unknown"),
            networkStats = NetworkStatistics(0.0, 0.0, 0.0, 0.0, 0.0),
            usageStats = UsageStatistics(0.0, 0.0, "Unknown", emptyList()),
            correlations = CorrelationAnalysis(0.0, 0.0, 0.0, 0.0, 0.0, emptyList())
        )
    }
}
