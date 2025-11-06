package com.example.coptimizer.utils

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Monitors device thermal state and provides proactive thermal management
 */
object ThermalMonitor {
    
    data class ThermalState(
        val batteryTemperature: Float, // Celsius
        val cpuTemperature: Float? = null, // Celsius, may be null if unavailable
        val thermalStatus: String,
        val isThrottling: Boolean,
        val recommendation: String,
        val suggestedActions: List<String>
    )
    
    private const val SOFT_THRESHOLD_TEMP = 42f // Celsius
    private const val WARNING_THRESHOLD_TEMP = 45f // Celsius
    private const val CRITICAL_THRESHOLD_TEMP = 50f // Celsius
    
    /**
     * Get current thermal state
     */
    suspend fun getThermalState(context: Context): ThermalState = withContext(Dispatchers.IO) {
        try {
            val batteryTemp = getBatteryTemperature(context)
            val cpuTemp = getCpuTemperature(context)
            val thermalStatus = getSystemThermalStatus(context)
            val isThrottling = isThrottling(context, batteryTemp, cpuTemp)
            
            val (recommendation, actions) = generateRecommendations(
                batteryTemp,
                cpuTemp,
                thermalStatus,
                isThrottling
            )
            
            ThermalState(
                batteryTemperature = batteryTemp,
                cpuTemperature = cpuTemp,
                thermalStatus = thermalStatus,
                isThrottling = isThrottling,
                recommendation = recommendation,
                suggestedActions = actions
            )
        } catch (e: Exception) {
            android.util.Log.e("ThermalMonitor", "Error getting thermal state", e)
            ThermalState(
                batteryTemperature = 0f,
                thermalStatus = "Unknown",
                isThrottling = false,
                recommendation = "Unable to read thermal state",
                suggestedActions = emptyList()
            )
        }
    }
    
    private fun getBatteryTemperature(context: Context): Float {
        return try {
            val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus = context.registerReceiver(null, batteryFilter)
            val temp = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (temp != -1) temp / 10f else 0f
        } catch (e: Exception) {
            android.util.Log.e("ThermalMonitor", "Error getting battery temperature", e)
            0f
        }
    }
    
    private fun getCpuTemperature(context: Context): Float? {
        return try {
            // Try to read from /sys/class/thermal/thermal_zone0/temp
            // This requires root or specific permissions on some devices
            val process = Runtime.getRuntime().exec("cat /sys/class/thermal/thermal_zone0/temp")
            val reader = process.inputStream.bufferedReader()
            val tempString = reader.readLine()
            reader.close()
            process.waitFor()
            
            if (tempString != null && tempString.isNotBlank()) {
                tempString.trim().toFloatOrNull()?.div(1000f) // Convert from millidegrees
            } else {
                null
            }
        } catch (e: Exception) {
            // This is expected on most devices without root
            android.util.Log.d("ThermalMonitor", "CPU temperature not available (requires root): ${e.message}")
            null
        }
    }
    
    private fun getSystemThermalStatus(context: Context): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                when (powerManager.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> "Normal"
                    PowerManager.THERMAL_STATUS_LIGHT -> "Light Throttling"
                    PowerManager.THERMAL_STATUS_MODERATE -> "Moderate Throttling"
                    PowerManager.THERMAL_STATUS_SEVERE -> "Severe Throttling"
                    PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                    PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                    else -> "Unknown"
                }
            } else {
                "Not Available"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }
    
    private fun isThrottling(context: Context, batteryTemp: Float, cpuTemp: Float?): Boolean {
        val systemStatus = getSystemThermalStatus(context)
        val isSystemThrottling = systemStatus.contains("Throttling", ignoreCase = true) ||
                                 systemStatus.contains("Severe", ignoreCase = true) ||
                                 systemStatus.contains("Critical", ignoreCase = true)
        
        val isTempThrottling = batteryTemp >= WARNING_THRESHOLD_TEMP ||
                               (cpuTemp != null && cpuTemp >= WARNING_THRESHOLD_TEMP)
        
        return isSystemThrottling || isTempThrottling
    }
    
    private fun generateRecommendations(
        batteryTemp: Float,
        cpuTemp: Float?,
        thermalStatus: String,
        isThrottling: Boolean
    ): Pair<String, List<String>> {
        val maxTemp = listOfNotNull(batteryTemp, cpuTemp).maxOrNull() ?: batteryTemp
        val actions = mutableListOf<String>()
        var recommendation = ""
        
        when {
            maxTemp >= CRITICAL_THRESHOLD_TEMP || thermalStatus.contains("Critical", ignoreCase = true) -> {
                recommendation = "⚠️ Critical temperature detected! Immediate action required."
                actions.add("Reduce screen brightness to minimum")
                actions.add("Close heavy apps")
                actions.add("Unplug charger if connected")
                actions.add("Reduce background task frequency")
            }
            maxTemp >= WARNING_THRESHOLD_TEMP || isThrottling -> {
                recommendation = "⚠️ High temperature detected. Device may throttle performance."
                actions.add("Reduce screen brightness")
                actions.add("Unplug charger if connected")
                actions.add("Reduce background task frequency")
                actions.add("Pause heavy syncs")
            }
            maxTemp >= SOFT_THRESHOLD_TEMP -> {
                recommendation = "Temperature is rising. Proactive optimization recommended."
                actions.add("Reduce background task frequency")
                actions.add("Lower screen brightness slightly")
                actions.add("Consider unplugging charger")
            }
            else -> {
                recommendation = "Temperature is normal. All systems operating optimally."
                actions.add("No action needed")
            }
        }
        
        return Pair(recommendation, actions)
    }
    
    /**
     * Check if device temperature is above soft threshold
     */
    suspend fun isAboveSoftThreshold(context: Context): Boolean = withContext(Dispatchers.IO) {
        val state = getThermalState(context)
        state.batteryTemperature >= SOFT_THRESHOLD_TEMP ||
        (state.cpuTemperature != null && state.cpuTemperature >= SOFT_THRESHOLD_TEMP)
    }
    
    /**
     * Get recommended refresh rate reduction (Android 12+)
     * Returns recommended refresh rate in Hz, or null if no change needed
     */
    suspend fun getRecommendedRefreshRate(context: Context): Int? = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val state = getThermalState(context)
                if (state.isThrottling || state.batteryTemperature >= WARNING_THRESHOLD_TEMP) {
                    60 // Reduce to 60Hz if high refresh rate available
                } else {
                    null // No change needed
                }
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}

