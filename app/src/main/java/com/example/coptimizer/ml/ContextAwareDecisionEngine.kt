package com.example.coptimizer.ml

import android.content.Context
import android.util.Log
import com.example.coptimizer.optimization.OptimizationAction
import com.example.coptimizer.optimization.OptimizationType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import kotlin.math.abs

/**
 * Context-Aware Decision Engine
 * Uses ML predictions and user behavior to make intelligent optimization decisions
 */
class ContextAwareDecisionEngine(private val context: Context) {
    
    private val userBehaviorLearner = UserBehaviorLearner(context)
    private val predictiveAnalytics = PredictiveAnalytics(context)
    
    companion object {
        private const val TAG = "ContextAwareDecisionEngine"
    }
    
    /**
     * Make intelligent optimization decisions based on context and predictions
     */
    suspend fun makeIntelligentDecision(
        userId: String,
        currentContext: OptimizationContext
    ): List<OptimizationAction> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Making intelligent decision for user: $userId")
            
            val actions = mutableListOf<OptimizationAction>()
            
            // 1. Get personalized thresholds
            val personalizedBrightnessThreshold = userBehaviorLearner.getPersonalizedBrightnessThreshold(
                userId, currentContext.timeOfDay, currentContext.ambientLight
            )
            
            val personalizedBatteryThreshold = userBehaviorLearner.getPersonalizedBatteryThreshold(
                userId, currentContext.timeOfDay
            )
            
            val personalizedWiFiThreshold = userBehaviorLearner.getPersonalizedWiFiThreshold(
                userId, currentContext.location, currentContext.timeOfDay
            )
            
            // 2. Get predictions
            val batteryPrediction = predictiveAnalytics.predictBatteryDrain(userId, 60)
            val brightnessPrediction = predictiveAnalytics.predictOptimalBrightness(
                userId, currentContext.ambientLight, currentContext.timeOfDay
            )
            val wifiPrediction = predictiveAnalytics.predictOptimalWiFiState(
                userId, currentContext.location, currentContext.timeOfDay
            )
            val performancePrediction = predictiveAnalytics.predictPerformanceIssues(
                userId, currentContext.cpuUsage, currentContext.memoryUsage
            )
            
            // 3. Make intelligent decisions based on predictions and context
            
            // Brightness optimization with ML
            val brightnessAction = evaluateIntelligentBrightnessOptimization(
                currentContext, personalizedBrightnessThreshold, brightnessPrediction
            )
            if (brightnessAction != null) actions.add(brightnessAction)
            
            // Wi-Fi optimization with ML
            val wifiAction = evaluateIntelligentWiFiOptimization(
                currentContext, personalizedWiFiThreshold, wifiPrediction
            )
            if (wifiAction != null) actions.add(wifiAction)
            
            // Battery optimization with ML
            val batteryAction = evaluateIntelligentBatteryOptimization(
                currentContext, personalizedBatteryThreshold, batteryPrediction
            )
            if (batteryAction != null) actions.add(batteryAction)
            
            // Performance optimization with ML
            val performanceActions = evaluateIntelligentPerformanceOptimization(
                currentContext, performancePrediction
            )
            actions.addAll(performanceActions)
            
            // Data optimization with ML
            val dataAction = evaluateIntelligentDataOptimization(
                currentContext, userId
            )
            if (dataAction != null) actions.add(dataAction)
            
            Log.d(TAG, "Generated ${actions.size} intelligent optimization actions")
            actions
        } catch (e: Exception) {
            Log.e(TAG, "Failed to make intelligent decision", e)
            emptyList()
        }
    }
    
    /**
     * Intelligent brightness optimization using ML predictions
     */
    private suspend fun evaluateIntelligentBrightnessOptimization(
        context: OptimizationContext,
        personalizedThreshold: Float,
        prediction: PredictiveAnalytics.BrightnessPrediction
    ): OptimizationAction? {
        val currentBrightness = context.brightnessAnalytics.currentBrightness
        val batteryLevel = context.batteryAnalytics.currentLevel
        
        // Use ML prediction to determine optimal brightness
        val shouldOptimize = when {
            // High confidence prediction
            prediction.confidence > 0.7f -> {
                val brightnessDiff = abs(currentBrightness - prediction.predictedBrightness)
                brightnessDiff > 20f && batteryLevel < personalizedThreshold
            }
            // Medium confidence prediction
            prediction.confidence > 0.4f -> {
                currentBrightness > personalizedThreshold && batteryLevel < personalizedThreshold
            }
            // Low confidence - use traditional rules
            else -> {
                currentBrightness > 70f && batteryLevel < 20f
            }
        }
        
        return if (shouldOptimize) {
            val targetBrightness = if (prediction.confidence > 0.5f) {
                prediction.predictedBrightness.toInt()
            } else {
                30 // Default
            }
            
            OptimizationAction(
                id = System.currentTimeMillis().toInt(),
                type = OptimizationType.BRIGHTNESS_REDUCTION,
                description = "ML-optimized brightness adjustment to ${targetBrightness}% (confidence: ${(prediction.confidence * 100).toInt()}%)",
                timestamp = LocalDateTime.now(),
                parameters = mapOf(
                    "original_brightness" to currentBrightness,
                    "target_brightness" to targetBrightness,
                    "battery_level" to batteryLevel,
                    "ml_confidence" to prediction.confidence,
                    "ml_factors" to prediction.factors.joinToString(", ")
                ),
                success = false,
                executed = false
            )
        } else null
    }
    
    /**
     * Intelligent Wi-Fi optimization using ML predictions
     */
    private suspend fun evaluateIntelligentWiFiOptimization(
        context: OptimizationContext,
        personalizedThreshold: Float,
        prediction: PredictiveAnalytics.WiFiPrediction
    ): OptimizationAction? {
        val signalLevel = context.wifiAnalytics.signalLevel
        val isWifiConnected = context.wifiAnalytics.isWifiConnected
        val wifiEnabled = context.wifiAnalytics.wifiEnabled
        
        // Use ML prediction to determine Wi-Fi state
        val shouldOptimize = when {
            // High confidence prediction
            prediction.confidence > 0.7f -> {
                if (prediction.shouldEnableWiFi && !wifiEnabled) {
                    true // Enable Wi-Fi
                } else if (!prediction.shouldEnableWiFi && wifiEnabled && signalLevel < personalizedThreshold) {
                    true // Disable Wi-Fi
                } else false
            }
            // Medium confidence prediction
            prediction.confidence > 0.4f -> {
                wifiEnabled && isWifiConnected && signalLevel < personalizedThreshold
            }
            // Low confidence - use traditional rules
            else -> {
                wifiEnabled && isWifiConnected && signalLevel < 30
            }
        }
        
        return if (shouldOptimize) {
            val enableWifi = prediction.shouldEnableWiFi && !wifiEnabled
            val actionType = if (enableWifi) OptimizationType.WIFI_ENABLE else OptimizationType.WIFI_DISABLE
            val actionDescription = if (enableWifi) {
                "ML-optimized Wi-Fi enable (confidence: ${(prediction.confidence * 100).toInt()}%)"
            } else {
                "ML-optimized Wi-Fi disable (confidence: ${(prediction.confidence * 100).toInt()}%)"
            }
            
            OptimizationAction(
                id = System.currentTimeMillis().toInt(),
                type = actionType,
                description = actionDescription,
                timestamp = LocalDateTime.now(),
                parameters = mapOf(
                    "signal_level" to signalLevel,
                    "ml_confidence" to prediction.confidence,
                    "ml_factors" to prediction.factors.joinToString(", ")
                ),
                success = false,
                executed = false
            )
        } else null
    }
    
    /**
     * Intelligent battery optimization using ML predictions
     */
    private suspend fun evaluateIntelligentBatteryOptimization(
        context: OptimizationContext,
        personalizedThreshold: Float,
        prediction: PredictiveAnalytics.BatteryPrediction
    ): OptimizationAction? {
        val batteryLevel = context.batteryAnalytics.currentLevel
        val topBatteryApps = context.batteryAnalytics.topBatteryApps
        
        // Use ML prediction to determine battery optimization
        val shouldOptimize = when {
            // High confidence prediction of high drain
            prediction.confidence > 0.7f && prediction.predictedDrain > 8f -> {
                batteryLevel < personalizedThreshold && topBatteryApps.isNotEmpty()
            }
            // Medium confidence prediction
            prediction.confidence > 0.4f && prediction.predictedDrain > 5f -> {
                batteryLevel < personalizedThreshold && topBatteryApps.isNotEmpty()
            }
            // Low confidence - use traditional rules
            else -> {
                batteryLevel < 20f && topBatteryApps.isNotEmpty()
            }
        }
        
        return if (shouldOptimize) {
            OptimizationAction(
                id = System.currentTimeMillis().toInt(),
                type = OptimizationType.BACKGROUND_APPS_KILL,
                description = "ML-optimized battery management - predicted drain: ${prediction.predictedDrain.toInt()}% (confidence: ${(prediction.confidence * 100).toInt()}%)",
                timestamp = LocalDateTime.now(),
                parameters = mapOf(
                    "package_names" to topBatteryApps.take(3),
                    "battery_level" to batteryLevel,
                    "predicted_drain" to prediction.predictedDrain,
                    "ml_confidence" to prediction.confidence,
                    "ml_factors" to prediction.factors.joinToString(", ")
                ),
                success = false,
                executed = false
            )
        } else null
    }
    
    /**
     * Intelligent performance optimization using ML predictions
     */
    private suspend fun evaluateIntelligentPerformanceOptimization(
        context: OptimizationContext,
        prediction: PredictiveAnalytics.PerformancePrediction
    ): List<OptimizationAction> {
        val actions = mutableListOf<OptimizationAction>()
        
        // Use ML prediction to determine performance optimizations
        if (prediction.confidence > 0.6f && prediction.predictedIssues.isNotEmpty()) {
            val action = OptimizationAction(
                id = System.currentTimeMillis().toInt(),
                type = OptimizationType.PERFORMANCE_MODE_ENABLE,
                description = "ML-predicted performance optimization - issues: ${prediction.predictedIssues.joinToString(", ")} (confidence: ${(prediction.confidence * 100).toInt()}%)",
                timestamp = LocalDateTime.now(),
                parameters = mapOf(
                    "cpu_usage" to context.cpuUsage,
                    "memory_usage" to context.memoryUsage,
                    "predicted_issues" to prediction.predictedIssues,
                    "ml_confidence" to prediction.confidence,
                    "ml_factors" to prediction.factors.joinToString(", ")
                ),
                success = false,
                executed = false
            )
            actions.add(action)
        }
        
        return actions
    }
    
    /**
     * Intelligent data optimization using ML predictions
     */
    private suspend fun evaluateIntelligentDataOptimization(
        context: OptimizationContext,
        userId: String
    ): OptimizationAction? {
        val mobileDataUsage = context.dataAnalytics.mobileDataUsage
        val dataPerApp = context.dataAnalytics.dataPerApp
        
        // Get user's typical app usage pattern
        val typicalAppUsage = userBehaviorLearner.getTypicalAppUsage(userId, context.timeOfDay)
        
        // Calculate data usage threshold based on user patterns
        val personalizedDataThreshold = if (typicalAppUsage.isNotEmpty()) {
            // User has heavy data usage patterns
            val heavyDataApps = typicalAppUsage.filter { it.value > 0.1f }
            if (heavyDataApps.size > 3) 150f else 100f // MB
        } else {
            100f // Default
        }
        
        val mobileDataUsageMB = mobileDataUsage / (1024 * 1024)
        
        return if (mobileDataUsageMB > personalizedDataThreshold && dataPerApp.isNotEmpty()) {
            val topDataApps = dataPerApp.toList()
                .sortedByDescending { it.second }
                .take(3)
                .map { it.first }
            
            OptimizationAction(
                id = System.currentTimeMillis().toInt(),
                type = OptimizationType.DATA_RESTRICTION,
                description = "ML-optimized data management - personalized threshold: ${personalizedDataThreshold.toInt()}MB (usage: ${mobileDataUsageMB.toInt()}MB)",
                timestamp = LocalDateTime.now(),
                parameters = mapOf(
                    "package_names" to topDataApps,
                    "mobile_data_usage_mb" to mobileDataUsageMB,
                    "personalized_threshold_mb" to personalizedDataThreshold,
                    "typical_app_usage" to typicalAppUsage
                ),
                success = false,
                executed = false
            )
        } else null
    }
    
    /**
     * Record optimization outcome for learning
     */
    suspend fun recordOptimizationOutcome(
        userId: String,
        action: OptimizationAction,
        success: Boolean,
        userSatisfaction: Float? = null
    ) = withContext(Dispatchers.IO) {
        try {
            // Record user feedback if available
            if (userSatisfaction != null) {
                userBehaviorLearner.recordUserFeedback(
                    userId = userId,
                    actionId = action.id.toString(),
                    satisfaction = userSatisfaction,
                    context = action.type.name
                )
            }
            
            Log.d(TAG, "Recorded optimization outcome: ${action.type} - success: $success, satisfaction: $userSatisfaction")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to record optimization outcome", e)
        }
    }
    
    /**
     * Get optimization insights for user
     */
    suspend fun getOptimizationInsights(userId: String): OptimizationInsights = withContext(Dispatchers.IO) {
        try {
            val batteryPrediction = predictiveAnalytics.predictBatteryDrain(userId, 60)
            val performancePrediction = predictiveAnalytics.predictPerformanceIssues(userId, 0f, 0f)
            
            OptimizationInsights(
                batteryHealth = when {
                    batteryPrediction.predictedDrain < 3f -> "Excellent"
                    batteryPrediction.predictedDrain < 5f -> "Good"
                    batteryPrediction.predictedDrain < 8f -> "Fair"
                    else -> "Poor"
                },
                performanceStatus = when {
                    performancePrediction.predictedIssues.isEmpty() -> "Optimal"
                    performancePrediction.predictedIssues.size < 2 -> "Good"
                    else -> "Needs Attention"
                },
                recommendations = generateRecommendations(batteryPrediction, performancePrediction),
                confidence = (batteryPrediction.confidence + performancePrediction.confidence) / 2f
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get optimization insights", e)
            OptimizationInsights(
                batteryHealth = "Unknown",
                performanceStatus = "Unknown",
                recommendations = listOf("Unable to generate insights"),
                confidence = 0f
            )
        }
    }
    
    private fun generateRecommendations(
        batteryPrediction: PredictiveAnalytics.BatteryPrediction,
        performancePrediction: PredictiveAnalytics.PerformancePrediction
    ): List<String> {
        val recommendations = mutableListOf<String>()
        
        if (batteryPrediction.predictedDrain > 5f) {
            recommendations.add("Consider reducing screen brightness to save battery")
        }
        
        if (performancePrediction.predictedIssues.isNotEmpty()) {
            recommendations.add("Close unused apps to improve performance")
        }
        
        if (recommendations.isEmpty()) {
            recommendations.add("Your device is running optimally")
        }
        
        return recommendations
    }
    
    data class OptimizationContext(
        val brightnessAnalytics: com.example.coptimizer.analytics.BrightnessAnalytics,
        val wifiAnalytics: com.example.coptimizer.analytics.WifiAnalytics,
        val batteryAnalytics: com.example.coptimizer.analytics.BatteryAnalytics,
        val dataAnalytics: com.example.coptimizer.analytics.DataAnalytics,
        val performanceAnalytics: com.example.coptimizer.analytics.PerformanceAnalytics,
        val timeOfDay: Int,
        val location: String,
        val ambientLight: Float,
        val cpuUsage: Float,
        val memoryUsage: Float
    )
    
    data class OptimizationInsights(
        val batteryHealth: String,
        val performanceStatus: String,
        val recommendations: List<String>,
        val confidence: Float
    )
}
