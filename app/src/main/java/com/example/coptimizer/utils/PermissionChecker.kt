package com.example.coptimizer.utils

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log

/**
 * Utility to check and request critical permissions for optimizations
 */
object PermissionChecker {
    
    /**
     * Check if all critical permissions are granted
     */
    fun areAllCriticalPermissionsGranted(context: Context): Boolean {
        return isWriteSettingsGranted(context) && 
               isUsageAccessGranted(context) &&
               isBatteryOptimizationExempt(context)
    }
    
    /**
     * Check if WRITE_SETTINGS permission is granted
     */
    fun isWriteSettingsGranted(context: Context): Boolean = Settings.System.canWrite(context)
    
    /**
     * Check if Usage Access permission is granted
     */
    fun isUsageAccessGranted(context: Context): Boolean {
            val appOpsManager = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
                @Suppress("DEPRECATION")
        val mode = appOpsManager.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName
                )
        return mode == AppOpsManager.MODE_ALLOWED
    }
    
    /**
     * Check if app is exempt from battery optimization
     */
    fun isBatteryOptimizationExempt(context: Context): Boolean {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }
    
    /**
     * Get missing permissions message
     */
    fun getMissingPermissionsMessage(context: Context): String {
        val missing = mutableListOf<String>()
        
        if (!isWriteSettingsGranted(context)) {
            missing.add("Write Settings (for brightness control)")
        }
        if (!isUsageAccessGranted(context)) {
            missing.add("Usage Access (for battery optimization)")
        }
        if (!isBatteryOptimizationExempt(context)) {
            missing.add("Battery Optimization Exception (for background processing)")
        }
        
        return if (missing.isEmpty()) {
            "All critical permissions are granted! ✅"
        } else {
            "Missing permissions:\n${missing.joinToString("\n")}\n\nPlease grant these permissions in Settings > Apps > Coptimizer > Permissions"
        }
    }
    
    /**
     * Open settings to grant WRITE_SETTINGS permission
     */
    fun requestWriteSettingsPermission(context: Context) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
    }
    
    /**
     * Open settings to grant Usage Access permission
     */
    fun requestUsageAccessPermission(context: Context) {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            context.startActivity(intent)
    }
    
    /**
     * Open settings to grant battery optimization exception
     */
    fun requestBatteryOptimizationException(context: Context) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
    }
    
    /**
     * Log current permission status
     */
    fun logPermissionStatus(context: Context) {
        Log.i("PermissionChecker", "=== Permission Status ===")
        Log.i("PermissionChecker", "Write Settings: ${isWriteSettingsGranted(context)}")
        Log.i("PermissionChecker", "Usage Access: ${isUsageAccessGranted(context)}")
        Log.i("PermissionChecker", "Battery Optimization Exempt: ${isBatteryOptimizationExempt(context)}")
        Log.i("PermissionChecker", "All Critical Permissions: ${areAllCriticalPermissionsGranted(context)}")
    }
}
