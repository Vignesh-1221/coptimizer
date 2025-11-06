package com.example.coptimizer.utils

import android.Manifest
import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Manages all permissions required for real-time optimizations
 */
class PermissionManager(private val context: Context) {
    
    companion object {
        private const val TAG = "PermissionManager"
        
        // Permission request codes
        const val REQUEST_WRITE_SETTINGS = 1001
        const val REQUEST_PACKAGE_USAGE_STATS = 1002
        const val REQUEST_BATTERY_OPTIMIZATION = 1003
        const val REQUEST_SYSTEM_ALERT_WINDOW = 1004
        
        // Base runtime permissions
        private val BASE_RUNTIME_PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CHANGE_WIFI_STATE,
            Manifest.permission.ACCESS_WIFI_STATE,
            Manifest.permission.ACCESS_NETWORK_STATE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.WAKE_LOCK,
            Manifest.permission.KILL_BACKGROUND_PROCESSES
        )
    }
    
    /**
     * Check if all required permissions are granted
     */
    fun hasAllPermissions(): Boolean {
        return hasRuntimePermissions() && 
               hasWriteSettingsPermission() && 
               hasUsageStatsPermission() && 
               hasBatteryOptimizationExemption()
    }
    
    /**
     * Check runtime permissions
     */
    fun hasRuntimePermissions(): Boolean {
        val runtimePermissions = getRuntimePermissions()
        return runtimePermissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Request runtime permissions
     */
    fun requestRuntimePermissions(activity: Activity, requestCode: Int) {
        val runtimePermissions = getRuntimePermissions()
        val missingPermissions = runtimePermissions.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }
        
        if (missingPermissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(activity, missingPermissions.toTypedArray(), requestCode)
        }
    }

    private fun getRuntimePermissions(): Array<String> {
        val list = BASE_RUNTIME_PERMISSIONS.toMutableList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return list.toTypedArray()
    }

    fun hasPostNotificationsPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun requestPostNotificationsPermission(activity: Activity, requestCode: Int = 1005) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!hasPostNotificationsPermission()) {
                ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), requestCode)
            }
        }
    }
    
    /**
     * Check WRITE_SETTINGS permission
     */
    fun hasWriteSettingsPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.System.canWrite(context)
        } else {
            true // Not needed for older versions
        }
    }
    
    /**
     * Request WRITE_SETTINGS permission
     */
    fun requestWriteSettingsPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.System.canWrite(context)) {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                activity.startActivityForResult(intent, REQUEST_WRITE_SETTINGS)
            }
        }
    }
    
    /**
     * Check PACKAGE_USAGE_STATS permission
     */
    fun hasUsageStatsPermission(): Boolean {
        val appOpsManager = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOpsManager.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOpsManager.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }
    
    /**
     * Request PACKAGE_USAGE_STATS permission
     */
    fun requestUsageStatsPermission(activity: Activity) {
        if (!hasUsageStatsPermission()) {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            activity.startActivityForResult(intent, REQUEST_PACKAGE_USAGE_STATS)
        }
    }
    
    /**
     * Check if app is exempt from battery optimization
     */
    fun hasBatteryOptimizationExemption(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true // Not needed for older versions
        }
    }
    
    /**
     * Request battery optimization exemption
     */
    fun requestBatteryOptimizationExemption(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!hasBatteryOptimizationExemption()) {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                activity.startActivityForResult(intent, REQUEST_BATTERY_OPTIMIZATION)
            }
        }
    }
    
    /**
     * Check SYSTEM_ALERT_WINDOW permission
     */
    fun hasSystemAlertWindowPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true // Not needed for older versions
        }
    }
    
    /**
     * Request SYSTEM_ALERT_WINDOW permission
     */
    fun requestSystemAlertWindowPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!hasSystemAlertWindowPermission()) {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                activity.startActivityForResult(intent, REQUEST_SYSTEM_ALERT_WINDOW)
            }
        }
    }
    
    /**
     * Get missing permissions list for user display
     */
    fun getMissingPermissions(): List<String> {
        val missing = mutableListOf<String>()
        
        if (!hasRuntimePermissions()) {
            missing.add("Runtime permissions (Location, Wi-Fi, Network)")
        }
        if (!hasWriteSettingsPermission()) {
            missing.add("Write Settings (for brightness control)")
        }
        if (!hasUsageStatsPermission()) {
            missing.add("Usage Stats (for app monitoring)")
        }
        if (!hasBatteryOptimizationExemption()) {
            missing.add("Battery Optimization Exemption")
        }
        if (!hasSystemAlertWindowPermission()) {
            missing.add("System Alert Window (for notifications)")
        }
        
        return missing
    }
    
    /**
     * Get permission status summary
     */
    fun getPermissionStatus(): Map<String, Boolean> {
        return mapOf(
            "Runtime Permissions" to hasRuntimePermissions(),
            "Write Settings" to hasWriteSettingsPermission(),
            "Usage Stats" to hasUsageStatsPermission(),
            "Battery Optimization Exemption" to hasBatteryOptimizationExemption(),
            "System Alert Window" to hasSystemAlertWindowPermission()
        )
    }
    
    /**
     * Request all missing permissions
     */
    fun requestAllMissingPermissions(activity: Activity) {
        Log.d(TAG, "Requesting all missing permissions...")
        
        // Request runtime permissions first
        requestRuntimePermissions(activity, 1000)
        
        // Then request special permissions
        if (!hasWriteSettingsPermission()) {
            requestWriteSettingsPermission(activity)
        }
        if (!hasUsageStatsPermission()) {
            requestUsageStatsPermission(activity)
        }
        if (!hasBatteryOptimizationExemption()) {
            requestBatteryOptimizationExemption(activity)
        }
        if (!hasSystemAlertWindowPermission()) {
            requestSystemAlertWindowPermission(activity)
        }
    }
    
    /**
     * Check usage access permission (alias for hasUsageStatsPermission)
     */
    fun hasUsageAccessPermission(): Boolean {
        return hasUsageStatsPermission()
    }
    
    /**
     * Check notification access permission
     */
    fun hasNotificationAccessPermission(): Boolean {
        // Check if notification listener service is enabled
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )
        return enabledListeners?.contains(context.packageName) == true
    }
    
    /**
     * Check accessibility services
     */
    fun hasAccessibilityServices(): Boolean {
        val accessibilityEnabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0
        )
        return accessibilityEnabled == 1
    }
}