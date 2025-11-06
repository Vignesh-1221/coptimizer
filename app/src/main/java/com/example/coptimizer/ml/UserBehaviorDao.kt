package com.example.coptimizer.ml

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for user behavior data
 */
@Dao
interface UserBehaviorDao {
    
    // Brightness behavior
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBrightnessBehavior(behavior: UserBrightnessBehavior)
    
    @Query("SELECT * FROM user_brightness_behavior WHERE userId = :userId AND timeOfDay = :timeOfDay ORDER BY timestamp DESC")
    suspend fun getBrightnessBehaviors(userId: String, timeOfDay: Int): List<UserBrightnessBehavior>
    
    @Query("SELECT * FROM user_brightness_behavior WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentBrightnessBehaviors(userId: String, limit: Int = 50): List<UserBrightnessBehavior>
    
    // Battery behavior
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatteryBehavior(behavior: UserBatteryBehavior)
    
    @Query("SELECT * FROM user_battery_behavior WHERE userId = :userId AND timeOfDay = :timeOfDay ORDER BY timestamp DESC")
    suspend fun getBatteryBehaviors(userId: String, timeOfDay: Int): List<UserBatteryBehavior>
    
    @Query("SELECT * FROM user_battery_behavior WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentBatteryBehaviors(userId: String, limit: Int = 50): List<UserBatteryBehavior>
    
    // Wi-Fi behavior
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWiFiBehavior(behavior: UserWiFiBehavior)
    
    @Query("SELECT * FROM user_wifi_behavior WHERE userId = :userId AND location = :location AND timeOfDay = :timeOfDay ORDER BY timestamp DESC")
    suspend fun getWiFiBehaviors(userId: String, location: String, timeOfDay: Int): List<UserWiFiBehavior>
    
    @Query("SELECT * FROM user_wifi_behavior WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentWiFiBehaviors(userId: String, limit: Int = 50): List<UserWiFiBehavior>
    
    // Performance behavior
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPerformanceBehavior(behavior: UserPerformanceBehavior)
    
    @Query("SELECT * FROM user_performance_behavior WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getPerformanceBehaviors(userId: String, limit: Int = 50): List<UserPerformanceBehavior>
    
    @Query("SELECT * FROM user_performance_behavior WHERE userId = :userId AND context = :context ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getPerformanceBehaviorsByContext(userId: String, context: String, limit: Int = 20): List<UserPerformanceBehavior>
    
    // User feedback
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: UserFeedback)
    
    @Query("SELECT * FROM user_feedback WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentFeedback(userId: String, limit: Int = 50): List<UserFeedback>
    
    @Query("SELECT AVG(satisfaction) FROM user_feedback WHERE userId = :userId AND context = :context")
    suspend fun getAverageSatisfaction(userId: String, context: String): Float?
    
    // Analytics queries
    @Query("SELECT COUNT(*) FROM user_brightness_behavior WHERE userId = :userId")
    suspend fun getBrightnessBehaviorCount(userId: String): Int
    
    @Query("SELECT COUNT(*) FROM user_battery_behavior WHERE userId = :userId")
    suspend fun getBatteryBehaviorCount(userId: String): Int
    
    @Query("SELECT COUNT(*) FROM user_wifi_behavior WHERE userId = :userId")
    suspend fun getWiFiBehaviorCount(userId: String): Int
    
    @Query("SELECT COUNT(*) FROM user_performance_behavior WHERE userId = :userId")
    suspend fun getPerformanceBehaviorCount(userId: String): Int
    
    @Query("SELECT COUNT(*) FROM user_feedback WHERE userId = :userId")
    suspend fun getFeedbackCount(userId: String): Int
    
    // Data cleanup
    @Query("DELETE FROM user_brightness_behavior WHERE timestamp < :cutoffDate")
    suspend fun deleteOldBrightnessBehaviors(cutoffDate: java.time.LocalDateTime)
    
    @Query("DELETE FROM user_battery_behavior WHERE timestamp < :cutoffDate")
    suspend fun deleteOldBatteryBehaviors(cutoffDate: java.time.LocalDateTime)
    
    @Query("DELETE FROM user_wifi_behavior WHERE timestamp < :cutoffDate")
    suspend fun deleteOldWiFiBehaviors(cutoffDate: java.time.LocalDateTime)
    
    @Query("DELETE FROM user_performance_behavior WHERE timestamp < :cutoffDate")
    suspend fun deleteOldPerformanceBehaviors(cutoffDate: java.time.LocalDateTime)
    
    @Query("DELETE FROM user_feedback WHERE timestamp < :cutoffDate")
    suspend fun deleteOldFeedback(cutoffDate: java.time.LocalDateTime)
    
    // User behavior insights
    @Query("""
        SELECT 
            AVG(preferredBrightness) as avgBrightness,
            AVG(userAdjustment) as avgAdjustment,
            COUNT(*) as behaviorCount
        FROM user_brightness_behavior 
        WHERE userId = :userId AND timeOfDay = :timeOfDay
    """)
    suspend fun getBrightnessInsights(userId: String, timeOfDay: Int): BrightnessInsights?
    
    @Query("""
        SELECT 
            AVG(batteryDrain) as avgDrain,
            COUNT(*) as behaviorCount
        FROM user_battery_behavior 
        WHERE userId = :userId AND timeOfDay = :timeOfDay
    """)
    suspend fun getBatteryInsights(userId: String, timeOfDay: Int): BatteryInsights?
    
    @Query("""
        SELECT 
            AVG(CASE WHEN wifiEnabled THEN 1.0 ELSE 0.0 END) as wifiEnableRate,
            AVG(signalStrength) as avgSignalStrength,
            COUNT(*) as behaviorCount
        FROM user_wifi_behavior 
        WHERE userId = :userId AND location = :location AND timeOfDay = :timeOfDay
    """)
    suspend fun getWiFiInsights(userId: String, location: String, timeOfDay: Int): WiFiInsights?
    
    @Query("""
        SELECT 
            AVG(cpuUsage) as avgCpuUsage,
            AVG(memoryUsage) as avgMemoryUsage,
            AVG(userSatisfaction) as avgSatisfaction,
            COUNT(*) as behaviorCount
        FROM user_performance_behavior 
        WHERE userId = :userId AND context = :context
    """)
    suspend fun getPerformanceInsights(userId: String, context: String): PerformanceInsights?
}

// Data classes for insights
data class BrightnessInsights(
    val avgBrightness: Float,
    val avgAdjustment: Float,
    val behaviorCount: Int
)

data class BatteryInsights(
    val avgDrain: Float,
    val behaviorCount: Int
)

data class WiFiInsights(
    val wifiEnableRate: Float,
    val avgSignalStrength: Float,
    val behaviorCount: Int
)

data class PerformanceInsights(
    val avgCpuUsage: Float,
    val avgMemoryUsage: Float,
    val avgSatisfaction: Float,
    val behaviorCount: Int
)
