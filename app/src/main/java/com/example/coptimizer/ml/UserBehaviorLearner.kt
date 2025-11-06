package com.example.coptimizer.ml

import android.content.Context
import android.util.Log
import com.example.coptimizer.database.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Machine Learning-based User Behavior Learning System
 * Learns from user patterns to provide personalized optimizations
 */
class UserBehaviorLearner(private val context: Context) {
    
    private val database = AppDatabase.getDatabase(context)
    private val userBehaviorDao = database.userBehaviorDao()
    
    companion object {
        private const val TAG = "UserBehaviorLearner"
    }
    
    /**
     * Learn user's brightness preferences based on time of day and ambient light
     */
    suspend fun learnBrightnessPreferences(
        userId: String,
        timeOfDay: Int,
        ambientLight: Float,
        userBrightness: Int,
        userAdjustment: Int
    ) = withContext(Dispatchers.IO) {
        try {
            val behavior = UserBrightnessBehavior(
                userId = userId,
                timeOfDay = timeOfDay,
                ambientLight = ambientLight,
                preferredBrightness = userBrightness,
                userAdjustment = userAdjustment,
                timestamp = LocalDateTime.now()
            )
            
            userBehaviorDao.insertBrightnessBehavior(behavior)
            Log.d(TAG, "Learned brightness preference: $userBrightness at time $timeOfDay with ambient $ambientLight")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to learn brightness preference", e)
        }
    }
    
    /**
     * Learn user's battery usage patterns
     */
    suspend fun learnBatteryUsagePatterns(
        userId: String,
        appUsage: Map<String, Long>,
        batteryDrain: Float,
        timeOfDay: Int
    ) = withContext(Dispatchers.IO) {
        try {
            val behavior = UserBatteryBehavior(
                userId = userId,
                timeOfDay = timeOfDay,
                appUsage = appUsage,
                batteryDrain = batteryDrain,
                timestamp = LocalDateTime.now()
            )
            
            userBehaviorDao.insertBatteryBehavior(behavior)
            Log.d(TAG, "Learned battery pattern: drain $batteryDrain at time $timeOfDay")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to learn battery pattern", e)
        }
    }
    
    /**
     * Learn user's Wi-Fi usage patterns
     */
    suspend fun learnWiFiUsagePatterns(
        userId: String,
        location: String,
        timeOfDay: Int,
        wifiEnabled: Boolean,
        signalStrength: Int
    ) = withContext(Dispatchers.IO) {
        try {
            val behavior = UserWiFiBehavior(
                userId = userId,
                location = location,
                timeOfDay = timeOfDay,
                wifiEnabled = wifiEnabled,
                signalStrength = signalStrength,
                timestamp = LocalDateTime.now()
            )
            
            userBehaviorDao.insertWiFiBehavior(behavior)
            Log.d(TAG, "Learned WiFi pattern: enabled $wifiEnabled at $location, time $timeOfDay")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to learn WiFi pattern", e)
        }
    }
    
    /**
     * Learn user's performance preferences
     */
    suspend fun learnPerformancePreferences(
        userId: String,
        cpuUsage: Float,
        memoryUsage: Float,
        userSatisfaction: Float,
        context: String // "gaming", "working", "browsing", etc.
    ) = withContext(Dispatchers.IO) {
        try {
            val behavior = UserPerformanceBehavior(
                userId = userId,
                context = context,
                cpuUsage = cpuUsage,
                memoryUsage = memoryUsage,
                userSatisfaction = userSatisfaction,
                timestamp = LocalDateTime.now()
            )
            
            userBehaviorDao.insertPerformanceBehavior(behavior)
            Log.d(TAG, "Learned performance preference: satisfaction $userSatisfaction for $context")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to learn performance preference", e)
        }
    }
    
    /**
     * Get personalized brightness threshold based on learned behavior
     */
    suspend fun getPersonalizedBrightnessThreshold(
        userId: String,
        timeOfDay: Int,
        ambientLight: Float
    ): Float = withContext(Dispatchers.IO) {
        try {
            val behaviors = userBehaviorDao.getBrightnessBehaviors(userId, timeOfDay)
            
            if (behaviors.isEmpty()) {
                return@withContext 70f // Default threshold
            }
            
            // Find similar ambient light conditions
            val similarBehaviors = behaviors.filter { 
                kotlin.math.abs(it.ambientLight - ambientLight) < 50f 
            }
            
            if (similarBehaviors.isEmpty()) {
                return@withContext behaviors.map { it.preferredBrightness.toFloat() }.average().toFloat()
            }
            
            // Calculate personalized threshold based on user preferences
            val avgPreferredBrightness = similarBehaviors.map { it.preferredBrightness.toFloat() }.average()
            val avgAdjustment = similarBehaviors.map { it.userAdjustment.toFloat() }.average()
            
            // Adjust threshold based on user's tendency to adjust brightness
            val personalizedThreshold = avgPreferredBrightness.toFloat() + (avgAdjustment.toFloat() * 0.1f)
            
            Log.d(TAG, "Personalized brightness threshold: $personalizedThreshold (default: 70)")
            personalizedThreshold.coerceIn(30f, 90f)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get personalized brightness threshold", e)
            return@withContext 70f
        }
    }
    
    /**
     * Get personalized battery threshold based on learned behavior
     */
    suspend fun getPersonalizedBatteryThreshold(
        userId: String,
        timeOfDay: Int
    ): Float = withContext(Dispatchers.IO) {
        try {
            val behaviors = userBehaviorDao.getBatteryBehaviors(userId, timeOfDay)
            
            if (behaviors.isEmpty()) {
                return@withContext 20f // Default threshold
            }
            
            // Calculate average battery drain rate
            val avgDrainRate = behaviors.map { it.batteryDrain }.average()
            
            // Adjust threshold based on user's typical battery usage
            val personalizedThreshold = when {
                avgDrainRate > 5.0 -> 25f // User drains battery fast, be more conservative
                avgDrainRate < 2.0 -> 15f // User conserves battery, can be more aggressive
                else -> 20f // Default
            }
            
            Log.d(TAG, "Personalized battery threshold: $personalizedThreshold (default: 20)")
            personalizedThreshold.coerceIn(10f, 30f)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get personalized battery threshold", e)
            return@withContext 20f
        }
    }
    
    /**
     * Get personalized Wi-Fi threshold based on learned behavior
     */
    suspend fun getPersonalizedWiFiThreshold(
        userId: String,
        location: String,
        timeOfDay: Int
    ): Float = withContext(Dispatchers.IO) {
        try {
            val behaviors = userBehaviorDao.getWiFiBehaviors(userId, location, timeOfDay)
            
            if (behaviors.isEmpty()) {
                return@withContext 30f // Default threshold
            }
            
            // Calculate average signal strength when user enables/disables WiFi
            val enabledBehaviors = behaviors.filter { it.wifiEnabled }
            val disabledBehaviors = behaviors.filter { !it.wifiEnabled }
            
            if (enabledBehaviors.isEmpty() || disabledBehaviors.isEmpty()) {
                return@withContext 30f
            }
            
            val avgEnabledSignal = enabledBehaviors.map { it.signalStrength.toFloat() }.average()
            val avgDisabledSignal = disabledBehaviors.map { it.signalStrength.toFloat() }.average()
            
            // Set threshold between enabled and disabled signal strengths
            val personalizedThreshold = (avgEnabledSignal + avgDisabledSignal).toFloat() / 2f
            
            Log.d(TAG, "Personalized WiFi threshold: $personalizedThreshold (default: 30)")
            personalizedThreshold.coerceIn(20f, 40f)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get personalized WiFi threshold", e)
            return@withContext 30f
        }
    }
    
    /**
     * Get user's typical app usage pattern for time of day
     */
    suspend fun getTypicalAppUsage(
        userId: String,
        timeOfDay: Int
    ): Map<String, Float> = withContext(Dispatchers.IO) {
        try {
            val behaviors = userBehaviorDao.getBatteryBehaviors(userId, timeOfDay)
            
            if (behaviors.isEmpty()) {
                return@withContext emptyMap()
            }
            
            // Aggregate app usage across all behaviors
            val appUsageMap = mutableMapOf<String, Long>()
            behaviors.forEach { behavior ->
                behavior.appUsage.forEach { (app: String, usage: Long) ->
                    appUsageMap[app] = appUsageMap.getOrDefault(app, 0L) + usage
                }
            }
            
            // Convert to percentages
            val totalUsage = appUsageMap.values.sum()
            if (totalUsage == 0L) {
                return@withContext emptyMap()
            }
            
            appUsageMap.mapValues { (_, usage) -> usage.toFloat() / totalUsage }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get typical app usage", e)
            return@withContext emptyMap()
        }
    }
    
    /**
     * Record user feedback on optimization actions
     */
    suspend fun recordUserFeedback(
        userId: String,
        actionId: String,
        satisfaction: Float, // 0.0 to 1.0
        context: String
    ) = withContext(Dispatchers.IO) {
        try {
            val feedback = UserFeedback(
                userId = userId,
                actionId = actionId,
                satisfaction = satisfaction,
                context = context,
                timestamp = LocalDateTime.now()
            )
            
            userBehaviorDao.insertFeedback(feedback)
            Log.d(TAG, "Recorded user feedback: satisfaction $satisfaction for action $actionId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to record user feedback", e)
        }
    }
}
