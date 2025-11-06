package com.example.coptimizer.utils

/**
 * Application-wide constants
 * Centralizes magic numbers and configuration values
 */
object Constants {
    
    // Data Collection Intervals
    const val CONTEXT_COLLECTION_INTERVAL_MINUTES = 15L
    const val HIGH_FREQUENCY_SAMPLING_INTERVAL_MINUTES = 2L
    
    // Data Retention
    const val DATA_RETENTION_DAYS = 7
    
    // Optimization Thresholds
    const val BRIGHTNESS_THRESHOLD = 70 // Percentage
    const val BRIGHTNESS_TARGET = 3 // Percentage
    const val BATTERY_THRESHOLD = 20 // Percentage
    const val BATTERY_DRAIN_THRESHOLD = 5 // Percentage per 10 minutes
    const val CPU_THRESHOLD = 80 // Percentage
    const val CPU_DURATION_THRESHOLD_MINUTES = 5
    const val DATA_USAGE_THRESHOLD_MB = 100 // Daily mobile data threshold
    const val MIN_MBPS_THRESHOLD = 10 // Network quality threshold
    const val WIFI_SIGNAL_LEVEL_WEAK_MAX = 1
    
    // Validation Ranges
    const val BATTERY_LEVEL_MIN = 0
    const val BATTERY_LEVEL_MAX = 100
    const val BRIGHTNESS_MIN = 0
    const val BRIGHTNESS_MAX = 100
    const val BATTERY_TEMPERATURE_MIN = -50f
    const val BATTERY_TEMPERATURE_MAX = 100f
    const val BATTERY_VOLTAGE_MIN = 0f
    const val BATTERY_VOLTAGE_MAX = 20f
    const val CPU_USAGE_MIN = 0f
    const val CPU_USAGE_MAX = 100f
    const val MEMORY_USAGE_MIN = 0f
    const val MEMORY_USAGE_MAX = 100f
    
    // WorkManager Configuration
    const val WORK_BACKOFF_DELAY_MINUTES = 10L
    const val WORK_NAME_CONTEXT_COLLECTION = "context_data_collection"
    const val WORK_NAME_OPTIMIZATION = "optimization_evaluation"
    
    // Notification IDs
    const val NOTIFICATION_ID_HIGH_FREQ_SAMPLING = 1001
    
    // Notification Channels
    const val CHANNEL_ID_HIGH_FREQ_SAMPLING = "high_freq_sampling"
    const val CHANNEL_NAME_HIGH_FREQ_SAMPLING = "High Frequency Sampling"
    
    // SharedPreferences Keys
    const val PREFS_OPTIMIZATION = "optimization_prefs"
    const val PREFS_KEY_WIFI_SAVER_ENABLED = "wifi_saver_enabled"
    const val PREFS_KEY_BATTERY_OPTIMIZER_ENABLED = "battery_optimizer_enabled"
    const val PREFS_KEY_DATA_SAVER_ENABLED = "data_saver_enabled"
    const val PREFS_KEY_PERFORMANCE_MODE_ENABLED = "performance_mode_enabled"
}

