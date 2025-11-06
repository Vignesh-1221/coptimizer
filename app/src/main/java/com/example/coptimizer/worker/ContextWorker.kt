package com.example.coptimizer.worker

import android.content.Context
import androidx.work.*
import com.example.coptimizer.ContextData
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.utils.DeviceContextUtils
import com.example.coptimizer.utils.Constants
import com.example.coptimizer.utils.LogUtils
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Validates that sensor data contains real values, not dummy/placeholder data
 */
private fun isValidSensorData(
    batteryLevel: Int,
    brightness: Int,
    batteryTemperature: Float,
    batteryVoltage: Float,
    cpuUsage: Float,
    memoryUsage: Float
): Boolean {
    // Reject invalid battery levels
    if (batteryLevel < Constants.BATTERY_LEVEL_MIN || batteryLevel > Constants.BATTERY_LEVEL_MAX) {
        LogUtils.w("ContextWorker", "Invalid battery level: $batteryLevel")
        return false
    }
    
    // Reject invalid brightness
    if (brightness < Constants.BRIGHTNESS_MIN || brightness > Constants.BRIGHTNESS_MAX) {
        LogUtils.w("ContextWorker", "Invalid brightness: $brightness")
        return false
    }
    
    // Reject impossible battery values (temperature too high/low, voltage invalid)
    if (batteryTemperature < Constants.BATTERY_TEMPERATURE_MIN || batteryTemperature > Constants.BATTERY_TEMPERATURE_MAX) {
        LogUtils.w("ContextWorker", "Invalid battery temperature: $batteryTemperature")
        return false
    }
    
    if (batteryVoltage < Constants.BATTERY_VOLTAGE_MIN || batteryVoltage > Constants.BATTERY_VOLTAGE_MAX) {
        LogUtils.w("ContextWorker", "Invalid battery voltage: $batteryVoltage")
        return false
    }
    
    // Reject invalid CPU/memory usage
    if (cpuUsage < Constants.CPU_USAGE_MIN || cpuUsage > Constants.CPU_USAGE_MAX) {
        LogUtils.w("ContextWorker", "Invalid CPU usage: $cpuUsage")
        return false
    }
    
    if (memoryUsage < Constants.MEMORY_USAGE_MIN || memoryUsage > Constants.MEMORY_USAGE_MAX) {
        LogUtils.w("ContextWorker", "Invalid memory usage: $memoryUsage")
        return false
    }
    
    // All checks passed - data appears valid
    return true
}

class ContextWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        private const val WORK_NAME = Constants.WORK_NAME_CONTEXT_COLLECTION
        // Minimum allowed by WorkManager for periodic work is 15 minutes
        private const val COLLECTION_INTERVAL_MINUTES = Constants.CONTEXT_COLLECTION_INTERVAL_MINUTES
        
        fun startPeriodicWork(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .setRequiresBatteryNotLow(false)
                .build()
            
            val periodicWorkRequest = PeriodicWorkRequestBuilder<ContextWorker>(
                COLLECTION_INTERVAL_MINUTES, TimeUnit.MINUTES
            ).setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.MINUTES)
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicWorkRequest
            )
        }
        
        fun stopPeriodicWork(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
    
    override suspend fun doWork(): Result {
        return try {
            LogUtils.d("ContextWorker", "Starting data collection...")
            
            // Collect comprehensive device context data using the legacy method for ContextData compatibility
            val batteryLevel = DeviceContextUtils.getBatteryLevel(applicationContext)
            val brightness = DeviceContextUtils.getBrightness(applicationContext)
            val wifiState = DeviceContextUtils.getWifiState(applicationContext)
            val batteryTemperature = DeviceContextUtils.getBatteryTemperature(applicationContext)
            val batteryVoltage = DeviceContextUtils.getBatteryVoltage(applicationContext)
            val chargingStatus = DeviceContextUtils.getChargingStatus(applicationContext)
            val networkType = DeviceContextUtils.getNetworkType(applicationContext)
            val signalStrength = DeviceContextUtils.getSignalStrength(applicationContext)
            val cpuUsage = DeviceContextUtils.getCpuUsage()
            val memoryUsage = DeviceContextUtils.getMemoryUsage(applicationContext)
            val screenOnTime = DeviceContextUtils.getScreenOnTime(applicationContext)
            val appForegroundTime = DeviceContextUtils.getAppForegroundTime(applicationContext)
            
            LogUtils.d("ContextWorker", "Collected data: battery=$batteryLevel, brightness=$brightness, wifi=$wifiState, cpu=$cpuUsage")
            
            // Validate sensor data - reject invalid/fake values
            if (!isValidSensorData(batteryLevel, brightness, batteryTemperature, batteryVoltage, cpuUsage, memoryUsage)) {
                LogUtils.w("ContextWorker", "Invalid sensor data detected - rejecting entry")
                return Result.retry() // Retry instead of failure for transient validation issues
            }
            
            // Round timestamp to minute precision to ensure one record per minute
            val now = LocalDateTime.now()
            val roundedTimestamp = now.withSecond(0).withNano(0)
            
            // Check for existing data in this minute to prevent duplicates
            val database = AppDatabase.getDatabase(applicationContext)
            // Convert timestamp to string for minute-level comparison
            val timestampStr = java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(roundedTimestamp)
            val existingCount = database.contextDataDao().existsForMinuteString(timestampStr)
            if (existingCount > 0) {
                LogUtils.d("ContextWorker", "Duplicate detected for minute $roundedTimestamp - skipping insertion")
                return Result.success() // Not a failure, just skip duplicate
            }
            
            // Create comprehensive context data entry - ONLY real sensor data
            val contextData = ContextData(
                timestamp = roundedTimestamp, // Rounded to minute precision
                batteryLevel = batteryLevel,
                brightness = brightness,
                wifiState = wifiState,
                batteryTemperature = batteryTemperature,
                batteryVoltage = batteryVoltage,
                chargingStatus = chargingStatus,
                networkType = networkType,
                signalStrength = signalStrength,
                cpuUsage = cpuUsage,
                memoryUsage = memoryUsage,
                screenOnTime = screenOnTime,
                appForegroundTime = appForegroundTime
            )
            
            // Save to database - OnConflictStrategy.IGNORE will prevent duplicates
            try {
                database.contextDataDao().insertContextData(contextData)
                LogUtils.d("ContextWorker", "Real sensor data inserted for $roundedTimestamp")
            } catch (e: Exception) {
                // Log non-duplicate errors for debugging
                if (e.message?.contains("UNIQUE constraint") != true && e.message?.contains("duplicate") != true) {
                    LogUtils.e("ContextWorker", "Failed to insert data (non-duplicate error): ${e.message}", e)
                }
                // Continue - duplicate prevention already handled
            }
            
            // Clean up old data (keep last N days)
            val cutoffTime = LocalDateTime.now().minusDays(Constants.DATA_RETENTION_DAYS.toLong())
            database.contextDataDao().deleteOldData(cutoffTime)
            
            LogUtils.d("ContextWorker", "Data collection completed successfully")
            return Result.success()
        } catch (e: Exception) {
            LogUtils.e("ContextWorker", "Error in data collection", e)
            // Retry on transient errors, but fail on persistent issues
            return Result.retry()
        }
    }
}
