package com.example.coptimizer.ml

import android.content.Context
import android.util.Log
import com.example.coptimizer.database.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.*

/**
 * Predictive Analytics Engine
 * Uses machine learning to predict future device behavior and optimize proactively
 */
class PredictiveAnalytics(private val context: Context) {
    
    private val database = AppDatabase.getDatabase(context)
    private val userBehaviorDao = database.userBehaviorDao()
    private val contextDataDao = database.contextDataDao()
    
    companion object {
        private const val TAG = "PredictiveAnalytics"
    }
    
    /**
     * Predict battery drain for the next time period
     */
    suspend fun predictBatteryDrain(
        userId: String,
        timeHorizonMinutes: Int = 60
    ): BatteryPrediction = withContext(Dispatchers.IO) {
        try {
            // Get historical battery data - using existing method
            val historicalData = contextDataDao.getRecentDataSync(7) // Last 7 days
            
            if (historicalData.isEmpty()) {
                return@withContext BatteryPrediction(
                    predictedDrain = 5f, // Default prediction
                    confidence = 0.3f,
                    factors = listOf("Insufficient historical data")
                )
            }
            
            // Analyze patterns
            val currentTime = LocalTime.now().hour
            val timeOfDay = getTimeOfDay(currentTime)
            
            // Get user's typical battery behavior for this time of day
            val typicalBehaviors = userBehaviorDao.getBatteryBehaviors(userId, timeOfDay)
            
            // Calculate base prediction
            val avgHistoricalDrain = historicalData.map { it.batteryLevel.toDouble() }.average()
            val avgUserDrain = typicalBehaviors.map { it.batteryDrain.toDouble() }.average()
            
            // Apply time-based adjustments
            val timeAdjustment = getTimeBasedBatteryAdjustment(currentTime)
            
            // Apply user pattern adjustments
            val userAdjustment = getUserPatternAdjustment(typicalBehaviors)
            
            // Calculate final prediction
            val predictedDrain = (avgHistoricalDrain + avgUserDrain) * timeAdjustment * userAdjustment
            
            // Calculate confidence based on data quality
            val confidence = calculateConfidence(historicalData.size, typicalBehaviors.size)
            
            val factors = mutableListOf<String>()
            if (timeAdjustment != 1.0f) factors.add("Time of day pattern")
            if (userAdjustment != 1.0f) factors.add("User behavior pattern")
            if (historicalData.size > 10) factors.add("Historical data")
            
            Log.d(TAG, "Predicted battery drain: $predictedDrain% in $timeHorizonMinutes minutes (confidence: $confidence)")
            
            BatteryPrediction(
                predictedDrain = predictedDrain.toFloat().coerceIn(1f, 20f),
                confidence = confidence,
                factors = factors
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to predict battery drain", e)
            BatteryPrediction(
                predictedDrain = 5f,
                confidence = 0.1f,
                factors = listOf("Prediction failed: ${e.message}")
            )
        }
    }
    
    /**
     * Predict app usage patterns for the next time period
     */
    suspend fun predictAppUsage(
        userId: String,
        timeOfDay: Int
    ): Map<String, Float> = withContext(Dispatchers.IO) {
        try {
            val behaviors = userBehaviorDao.getBatteryBehaviors(userId, timeOfDay)
            
            if (behaviors.isEmpty()) {
                return@withContext emptyMap()
            }
            
            // Aggregate app usage patterns
            val appUsageMap = mutableMapOf<String, MutableList<Long>>()
            behaviors.forEach { behavior ->
                behavior.appUsage.forEach { (app: String, usage: Long) ->
                    appUsageMap.getOrPut(app) { mutableListOf() }.add(usage)
                }
            }
            
            // Calculate predicted usage (average with trend analysis)
            val predictions = mutableMapOf<String, Float>()
            appUsageMap.forEach { (app, usageList) ->
                val avgUsage = usageList.average()
                val trend = calculateTrend(usageList.map { it.toDouble() })
                val predictedUsage = avgUsage + (trend * usageList.size * 0.1) // Apply trend
                predictions[app] = predictedUsage.toFloat().coerceAtLeast(0f)
            }
            
            // Normalize to percentages
            val totalUsage = predictions.values.sum()
            if (totalUsage > 0) {
                predictions.mapValues { (_, usage) -> usage / totalUsage }
            } else {
                emptyMap()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to predict app usage", e)
            emptyMap()
        }
    }
    
    /**
     * Predict optimal brightness based on ambient light and user patterns
     */
    suspend fun predictOptimalBrightness(
        userId: String,
        ambientLight: Float,
        timeOfDay: Int
    ): BrightnessPrediction = withContext(Dispatchers.IO) {
        try {
            val behaviors = userBehaviorDao.getBrightnessBehaviors(userId, timeOfDay)
            
            if (behaviors.isEmpty()) {
                // Default prediction based on ambient light
                val defaultBrightness = when {
                    ambientLight < 100f -> 30f
                    ambientLight < 500f -> 50f
                    ambientLight < 1000f -> 70f
                    else -> 90f
                }
                return@withContext BrightnessPrediction(
                    predictedBrightness = defaultBrightness,
                    confidence = 0.2f,
                    factors = listOf("Default prediction - no user data")
                )
            }
            
            // Find similar ambient light conditions
            val similarBehaviors = behaviors.filter { 
                kotlin.math.abs(it.ambientLight - ambientLight) < 100f 
            }
            
            val behaviorsToUse = if (similarBehaviors.isNotEmpty()) similarBehaviors else behaviors
            
            // Calculate predicted brightness
            val avgBrightness = behaviorsToUse.map { it.preferredBrightness.toFloat() }.average()
            val avgAdjustment = behaviorsToUse.map { it.userAdjustment.toFloat() }.average()
            
            // Apply ambient light adjustment
            val ambientAdjustment = getAmbientLightAdjustment(ambientLight)
            
            val predictedBrightness = (avgBrightness + avgAdjustment).toFloat() * ambientAdjustment
            
            val confidence = calculateConfidence(behaviorsToUse.size, 0)
            val factors = mutableListOf<String>()
            if (similarBehaviors.isNotEmpty()) factors.add("Similar ambient light conditions")
            factors.add("User brightness preferences")
            factors.add("Time of day pattern")
            
            Log.d(TAG, "Predicted optimal brightness: $predictedBrightness (confidence: $confidence)")
            
            BrightnessPrediction(
                predictedBrightness = predictedBrightness.coerceIn(10f, 100f),
                confidence = confidence,
                factors = factors
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to predict optimal brightness", e)
            BrightnessPrediction(
                predictedBrightness = 50f,
                confidence = 0.1f,
                factors = listOf("Prediction failed: ${e.message}")
            )
        }
    }
    
    /**
     * Predict optimal Wi-Fi state based on location and time
     */
    suspend fun predictOptimalWiFiState(
        userId: String,
        location: String,
        timeOfDay: Int
    ): WiFiPrediction = withContext(Dispatchers.IO) {
        try {
            val behaviors = userBehaviorDao.getWiFiBehaviors(userId, location, timeOfDay)
            
            if (behaviors.isEmpty()) {
                return@withContext WiFiPrediction(
                    shouldEnableWiFi = true, // Default to enabled
                    confidence = 0.2f,
                    factors = listOf("Default prediction - no user data")
                )
            }
            
            // Calculate probability of WiFi being enabled
            val enabledCount = behaviors.count { it.wifiEnabled }
            val totalCount = behaviors.size
            val enableProbability = enabledCount.toFloat() / totalCount
            
            // Consider signal strength
            val avgSignalStrength = behaviors.map { it.signalStrength.toFloat() }.average()
            val signalAdjustment = when {
                avgSignalStrength > 4.0 -> 1.2f // Strong signal, more likely to enable
                avgSignalStrength < 2.0 -> 0.8f // Weak signal, less likely to enable
                else -> 1.0f
            }
            
            val adjustedProbability = (enableProbability * signalAdjustment).coerceIn(0f, 1f)
            val shouldEnableWiFi = adjustedProbability > 0.5f
            
            val confidence = calculateConfidence(totalCount, 0)
            val factors = mutableListOf<String>()
            factors.add("User WiFi usage pattern")
            factors.add("Location-based behavior")
            factors.add("Signal strength: ${avgSignalStrength.toInt()}/5")
            
            Log.d(TAG, "Predicted WiFi state: $shouldEnableWiFi (confidence: $confidence)")
            
            WiFiPrediction(
                shouldEnableWiFi = shouldEnableWiFi,
                confidence = confidence,
                factors = factors
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to predict optimal WiFi state", e)
            WiFiPrediction(
                shouldEnableWiFi = true,
                confidence = 0.1f,
                factors = listOf("Prediction failed: ${e.message}")
            )
        }
    }
    
    /**
     * Predict performance issues before they occur
     */
    suspend fun predictPerformanceIssues(
        userId: String,
        currentCpuUsage: Float,
        currentMemoryUsage: Float
    ): PerformancePrediction = withContext(Dispatchers.IO) {
        try {
            val behaviors = userBehaviorDao.getPerformanceBehaviors(userId)
            
            if (behaviors.isEmpty()) {
                return@withContext PerformancePrediction(
                    predictedIssues = emptyList(),
                    confidence = 0.2f,
                    factors = listOf("No historical performance data")
                )
            }
            
            val issues = mutableListOf<String>()
            val factors = mutableListOf<String>()
            
            // Analyze CPU usage patterns
            val avgCpuUsage = behaviors.map { it.cpuUsage }.average()
            val cpuTrend = calculateTrend(behaviors.map { it.cpuUsage.toDouble() })
            
            if (currentCpuUsage > avgCpuUsage.toFloat() * 1.5f) {
                issues.add("High CPU usage detected")
                factors.add("CPU usage above average")
            }
            
            if (cpuTrend > 0.1) {
                issues.add("CPU usage trending upward")
                factors.add("CPU trend analysis")
            }
            
            // Analyze memory usage patterns
            val avgMemoryUsage = behaviors.map { it.memoryUsage }.average()
            val memoryTrend = calculateTrend(behaviors.map { it.memoryUsage.toDouble() })
            
            if (currentMemoryUsage > avgMemoryUsage.toFloat() * 1.3f) {
                issues.add("High memory usage detected")
                factors.add("Memory usage above average")
            }
            
            if (memoryTrend > 0.1) {
                issues.add("Memory usage trending upward")
                factors.add("Memory trend analysis")
            }
            
            // Analyze user satisfaction patterns
            val avgSatisfaction = behaviors.map { it.userSatisfaction }.average()
            if (avgSatisfaction < 0.6) {
                issues.add("User satisfaction below threshold")
                factors.add("User satisfaction analysis")
            }
            
            val confidence = calculateConfidence(behaviors.size, 0)
            
            Log.d(TAG, "Predicted performance issues: ${issues.size} (confidence: $confidence)")
            
            PerformancePrediction(
                predictedIssues = issues,
                confidence = confidence,
                factors = factors
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to predict performance issues", e)
            PerformancePrediction(
                predictedIssues = emptyList(),
                confidence = 0.1f,
                factors = listOf("Prediction failed: ${e.message}")
            )
        }
    }
    
    // Helper methods
    
    private fun getTimeOfDay(hour: Int): Int {
        return when (hour) {
            in 6..11 -> 0 // Morning
            in 12..17 -> 1 // Afternoon
            in 18..22 -> 2 // Evening
            else -> 3 // Night
        }
    }
    
    private fun getTimeBasedBatteryAdjustment(hour: Int): Float {
        return when (hour) {
            in 6..8 -> 1.2f // Morning - higher usage
            in 9..17 -> 1.0f // Work hours - normal usage
            in 18..22 -> 1.1f // Evening - moderate usage
            else -> 0.8f // Night - lower usage
        }
    }
    
    private fun getUserPatternAdjustment(behaviors: List<UserBatteryBehavior>): Float {
        if (behaviors.isEmpty()) return 1.0f
        
        val avgDrain = behaviors.map { it.batteryDrain }.average()
        return when {
            avgDrain > 5.0 -> 1.2f // Heavy user
            avgDrain < 2.0 -> 0.8f // Light user
            else -> 1.0f // Normal user
        }
    }
    
    private fun getAmbientLightAdjustment(ambientLight: Float): Float {
        return when {
            ambientLight < 100f -> 0.8f // Low light - reduce brightness
            ambientLight > 1000f -> 1.2f // Bright light - increase brightness
            else -> 1.0f // Normal light
        }
    }
    
    private fun calculateTrend(values: List<Double>): Double {
        if (values.size < 2) return 0.0
        
        val n = values.size
        val sumX = (0 until n).sum()
        val sumY = values.sum()
        val sumXY = values.mapIndexed { index, value -> index * value }.sum()
        val sumXX = (0 until n).map { it * it }.sum()
        
        return (n * sumXY - sumX * sumY) / (n * sumXX - sumX * sumX)
    }
    
    private fun calculateConfidence(dataPoints: Int, userDataPoints: Int): Float {
        val dataConfidence = minOf(dataPoints / 10f, 1.0f)
        val userConfidence = minOf(userDataPoints / 5f, 1.0f)
        return (dataConfidence + userConfidence) / 2f
    }
    
    // Data classes for predictions
    
    data class BatteryPrediction(
        val predictedDrain: Float,
        val confidence: Float,
        val factors: List<String>
    )
    
    data class BrightnessPrediction(
        val predictedBrightness: Float,
        val confidence: Float,
        val factors: List<String>
    )
    
    data class WiFiPrediction(
        val shouldEnableWiFi: Boolean,
        val confidence: Float,
        val factors: List<String>
    )
    
    data class PerformancePrediction(
        val predictedIssues: List<String>,
        val confidence: Float,
        val factors: List<String>
    )
}
