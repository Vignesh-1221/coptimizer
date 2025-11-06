package com.example.coptimizer.utils

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.coptimizer.R

/**
 * Comprehensive error handling and user feedback system
 */
object ErrorHandler {
    
    private const val TAG = "ErrorHandler"
    
    /**
     * Handle errors with appropriate user feedback
     */
    fun handleError(context: Context, error: Throwable, userMessage: String? = null) {
        Log.e(TAG, "Error occurred: ${error.message}", error)
        
        val message = userMessage ?: getDefaultErrorMessage(error)
        
        // Show toast for immediate feedback
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        
        // Log detailed error for debugging
        Log.e(TAG, "User message: $message", error)
    }
    
    /**
     * Handle errors with dialog for critical issues
     */
    fun handleCriticalError(context: Context, error: Throwable, userMessage: String) {
        Log.e(TAG, "Critical error occurred: ${error.message}", error)
        
        AlertDialog.Builder(context)
            .setTitle("⚠️ Error")
            .setMessage(userMessage)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .setNeutralButton("Get Help") { dialog, _ ->
                dialog.dismiss()
                // Could open help activity here
            }
            .show()
    }
    
    /**
     * Handle permission errors with specific guidance
     */
    fun handlePermissionError(context: Context, permission: String) {
        val message = when (permission) {
            "WRITE_SETTINGS" -> "Permission needed to modify brightness settings. Please grant this permission in device settings."
            "CHANGE_WIFI_STATE" -> "Permission needed to manage Wi-Fi. Please grant this permission."
            "KILL_BACKGROUND_PROCESSES" -> "Permission needed to optimize battery by managing background apps."
            "PACKAGE_USAGE_STATS" -> "Permission needed to monitor app usage. Please enable 'Usage Access' in device settings."
            "ACCESS_FINE_LOCATION" -> "Location permission needed for Wi-Fi optimization. Please grant this permission."
            else -> "Permission needed for optimization features. Please grant the required permissions."
        }
        
        AlertDialog.Builder(context)
            .setTitle("🔐 Permission Required")
            .setMessage(message)
            .setPositiveButton("Open Settings") { dialog, _ ->
                dialog.dismiss()
                // Open app settings
                val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                intent.data = android.net.Uri.parse("package:${context.packageName}")
                context.startActivity(intent)
            }
            .setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }
            .show()
    }
    
    /**
     * Handle data collection errors
     */
    fun handleDataCollectionError(context: Context, dataType: String) {
        val message = when (dataType) {
            "brightness" -> "Unable to read brightness data. Check if auto-brightness is enabled."
            "wifi" -> "Unable to read Wi-Fi data. Check if Wi-Fi is enabled."
            "battery" -> "Unable to read battery data. This may be a device limitation."
            "performance" -> "Unable to read performance data. Some features may not work."
            "data_usage" -> "Unable to read data usage. Grant usage access permission."
            else -> "Unable to collect $dataType data. Some optimizations may not work."
        }
        
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        Log.w(TAG, "Data collection error for $dataType: $message")
    }
    
    /**
     * Handle optimization execution errors
     */
    fun handleOptimizationError(context: Context, optimizationType: String, error: Throwable) {
        val message = when (optimizationType) {
            "BRIGHTNESS_REDUCTION" -> "Failed to adjust brightness. Check if auto-brightness is disabled."
            "WIFI_DISABLE" -> "Failed to manage Wi-Fi. Check permissions and device settings."
            "BACKGROUND_APPS_KILL" -> "Failed to optimize background apps. Some apps may be protected."
            "DATA_RESTRICTION" -> "Failed to restrict data usage. Check app permissions."
            "PERFORMANCE_MODE" -> "Failed to enable performance mode. Check device capabilities."
            else -> "Failed to execute $optimizationType optimization."
        }
        
        handleError(context, error, message)
    }
    
    /**
     * Handle network connectivity errors
     */
    fun handleNetworkError(context: Context) {
        Toast.makeText(context, "Network connectivity issue. Some features may not work properly.", Toast.LENGTH_LONG).show()
        Log.w(TAG, "Network connectivity error")
    }
    
    /**
     * Handle database errors
     */
    fun handleDatabaseError(context: Context, error: Throwable) {
        Log.e(TAG, "Database error: ${error.message}", error)
        
        AlertDialog.Builder(context)
            .setTitle("💾 Database Error")
            .setMessage("There was an issue with data storage. The app will attempt to recover automatically.")
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }
    
    /**
     * Handle WorkManager errors
     */
    fun handleWorkManagerError(context: Context, error: Throwable) {
        Log.e(TAG, "WorkManager error: ${error.message}", error)
        
        Toast.makeText(context, "Background optimization service encountered an issue. Restarting...", Toast.LENGTH_LONG).show()
    }
    
    /**
     * Get default error message based on exception type
     */
    private fun getDefaultErrorMessage(error: Throwable): String {
        return when (error) {
            is SecurityException -> "Permission denied. Please check app permissions."
            is IllegalStateException -> "App is not in the correct state. Please restart the app."
            is UnsupportedOperationException -> "This feature is not supported on your device."
            is OutOfMemoryError -> "Insufficient memory. Please close other apps and try again."
            is RuntimeException -> "An unexpected error occurred. Please try again."
            else -> "An error occurred: ${error.message ?: "Unknown error"}"
        }
    }
    
    /**
     * Log success messages for user feedback
     */
    fun logSuccess(context: Context, message: String) {
        Log.i(TAG, "Success: $message")
        Toast.makeText(context, "✅ $message", Toast.LENGTH_SHORT).show()
    }
    
    /**
     * Log warning messages
     */
    fun logWarning(context: Context, message: String) {
        Log.w(TAG, "Warning: $message")
        Toast.makeText(context, "⚠️ $message", Toast.LENGTH_LONG).show()
    }
    
    /**
     * Log info messages
     */
    fun logInfo(context: Context, message: String) {
        Log.i(TAG, "Info: $message")
        Toast.makeText(context, "ℹ️ $message", Toast.LENGTH_SHORT).show()
    }
}
