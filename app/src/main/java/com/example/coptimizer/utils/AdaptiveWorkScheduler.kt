package com.example.coptimizer.utils

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.work.Constraints
import androidx.work.NetworkType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Provides context-aware constraints for WorkManager tasks
 * Makes background jobs intelligent by adapting to device state
 */
object AdaptiveWorkScheduler {
    
    data class WorkConstraints(
        val requiresCharging: Boolean,
        val requiresBatteryNotLow: Boolean,
        val requiresDeviceIdle: Boolean,
        val requiresStorageNotLow: Boolean,
        val requiredNetworkType: NetworkType,
        val temperatureThreshold: Float? = null, // Celsius
        val isUserMoving: Boolean? = null, // null if unknown
        val recommendedDelay: Long = 0L // milliseconds
    )
    
    /**
     * Generate optimal constraints based on current device context
     */
    suspend fun generateOptimalConstraints(context: Context): WorkConstraints = withContext(Dispatchers.IO) {
        try {
            // Check thermal state
            val thermalState = ThermalMonitor.getThermalState(context)
            val isThermalThrottling = thermalState.isThrottling || thermalState.batteryTemperature >= 42f
            
            // Check network quality
            val networkQuality = NetworkQualityDetector.analyzeNetworkQuality(context)
            val isNetworkPoor = networkQuality.quality == NetworkQualityDetector.NetworkQualityLevel.POOR ||
                               networkQuality.quality == NetworkQualityDetector.NetworkQualityLevel.UNSTABLE
            
            // Check battery state
            val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus = context.registerReceiver(null, batteryFilter)
            val isCharging = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) == BatteryManager.BATTERY_STATUS_CHARGING
            val batteryLevel = batteryStatus?.let {
                val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level != -1 && scale != -1) (level * 100 / scale) else -1
            } ?: -1
            val isBatteryLow = batteryLevel in 0..20 && !isCharging
            
            // Check device idle state (if available)
            val isDeviceIdle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                powerManager.isDeviceIdleMode
            } else {
                false
            }
            
            // Determine constraints
            val requiresCharging = if (isThermalThrottling) {
                false // Don't require charging if overheating (unplug charger)
            } else {
                false // Default: don't require charging for most tasks
            }
            
            val requiresBatteryNotLow = !isBatteryLow && batteryLevel > 15
            
            val requiredNetworkType = when {
                isNetworkPoor -> NetworkType.UNMETERED // Only on WiFi when network is poor
                networkQuality.quality == NetworkQualityDetector.NetworkQualityLevel.UNSTABLE -> NetworkType.NOT_REQUIRED // Don't require network if unstable
                else -> NetworkType.NOT_REQUIRED // Flexible for most tasks
            }
            
            val recommendedDelay = when {
                isThermalThrottling -> 30 * 60 * 1000L // 30 minutes if throttling
                isNetworkPoor -> NetworkQualityDetector.getRecommendedSyncDelay(context)
                isBatteryLow && !isCharging -> 15 * 60 * 1000L // 15 minutes if battery low
                else -> 0L
            }
            
            WorkConstraints(
                requiresCharging = requiresCharging,
                requiresBatteryNotLow = requiresBatteryNotLow,
                requiresDeviceIdle = false, // Don't require idle for most optimizations
                requiresStorageNotLow = true,
                requiredNetworkType = requiredNetworkType,
                temperatureThreshold = if (isThermalThrottling) 42f else null,
                recommendedDelay = recommendedDelay
            )
        } catch (e: Exception) {
            android.util.Log.e("AdaptiveWorkScheduler", "Error generating constraints", e)
            // Return safe default constraints
            WorkConstraints(
                requiresCharging = false,
                requiresBatteryNotLow = false,
                requiresDeviceIdle = false,
                requiresStorageNotLow = true,
                requiredNetworkType = NetworkType.NOT_REQUIRED,
                recommendedDelay = 0L
            )
        }
    }
    
    /**
     * Convert WorkConstraints to Android WorkManager Constraints
     */
    fun toWorkManagerConstraints(constraints: WorkConstraints): Constraints {
        return Constraints.Builder()
            .setRequiresCharging(constraints.requiresCharging)
            .setRequiresBatteryNotLow(constraints.requiresBatteryNotLow)
            .setRequiresDeviceIdle(constraints.requiresDeviceIdle)
            .setRequiresStorageNotLow(constraints.requiresStorageNotLow)
            .setRequiredNetworkType(constraints.requiredNetworkType)
            .build()
    }
    
    /**
     * Check if current conditions are suitable for running background work
     */
    suspend fun isSuitableForBackgroundWork(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val thermalState = ThermalMonitor.getThermalState(context)
            val isOverheating = thermalState.isThrottling || thermalState.batteryTemperature >= 45f
            
            val networkQuality = NetworkQualityDetector.analyzeNetworkQuality(context)
            val isNetworkUnstable = networkQuality.quality == NetworkQualityDetector.NetworkQualityLevel.UNSTABLE
            
            // Don't run if overheating or network is completely unstable
            !isOverheating && !isNetworkUnstable
        } catch (e: Exception) {
            android.util.Log.e("AdaptiveWorkScheduler", "Error checking work suitability", e)
            true // Default to allowing work if we can't check
        }
    }
    
    /**
     * Get recommended delay for background work based on context
     */
    suspend fun getRecommendedWorkDelay(context: Context): Long = withContext(Dispatchers.IO) {
        try {
            val constraints = generateOptimalConstraints(context)
            constraints.recommendedDelay
        } catch (e: Exception) {
            0L
        }
    }
}

