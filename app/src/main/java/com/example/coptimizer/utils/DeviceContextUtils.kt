package com.example.coptimizer.utils

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Debug
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.coptimizer.analytics.RealTimeSystemDataCollector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.RandomAccessFile

object DeviceContextUtils {
    
    suspend fun getBatteryLevel(context: Context): Int = withContext(Dispatchers.IO) {
        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { filter ->
            context.registerReceiver(null, filter)
        }
        
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        
        // Fixed: Prevent division by zero and ensure correct percentage calculation
        if (level != -1 && scale != -1 && scale > 0) {
            (level * 100.0 / scale).toInt().coerceIn(0, 100)
        } else {
            -1
        }
    }
    
    suspend fun getBatteryTemperature(context: Context): Float = withContext(Dispatchers.IO) {
        try {
            val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { filter ->
                context.registerReceiver(null, filter)
            }
            batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)?.div(10f) ?: -1f
        } catch (e: Exception) {
            -1f
        }
    }
    
    suspend fun getBatteryVoltage(context: Context): Float = withContext(Dispatchers.IO) {
        try {
            val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { filter ->
                context.registerReceiver(null, filter)
            }
            // Convert millivolts (EXTRA_VOLTAGE) to volts to match validation expectations
            batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.let { mv ->
                if (mv > 0) mv / 1000f else -1f
            } ?: -1f
        } catch (e: Exception) {
            -1f
        }
    }
    
    suspend fun getChargingStatus(context: Context): String = withContext(Dispatchers.IO) {
        try {
            val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { filter ->
                context.registerReceiver(null, filter)
            }
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            
            when (status) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                BatteryManager.BATTERY_STATUS_FULL -> "Full"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
                else -> "Unknown"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }
    
    suspend fun getBrightness(context: Context): Int = withContext(Dispatchers.IO) {
        try {
            val brightness = Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS
            )
            // Fixed: Use floating-point division to prevent precision loss
            // Convert to percentage (0-100)
            (brightness * 100.0 / 255.0).toInt().coerceIn(0, 100)
        } catch (e: Exception) {
            -1
        }
    }
    
    suspend fun getWifiState(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            // Fixed: Added null safety check for system service
            val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wifiManager?.isWifiEnabled ?: false
        } catch (e: Exception) {
            false
        }
    }
    
    suspend fun getNetworkType(context: Context): String = withContext(Dispatchers.IO) {
        try {
            // Fixed: Added null safety check for system service
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = connectivityManager?.activeNetwork ?: return@withContext "None"
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return@withContext "None"
            
            when {
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WiFi"
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Unknown"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }
    
    suspend fun getSignalStrength(context: Context): Int = withContext(Dispatchers.IO) {
        try {
            // Fixed: Added null safety check for system service
            val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val wifiInfo = wifiManager?.connectionInfo
            if (wifiInfo != null) {
                val rssi = wifiInfo.rssi
                @Suppress("DEPRECATION")
                WifiManager.calculateSignalLevel(rssi, 5) * 20 // Convert to 0-100 scale
            } else {
                -1
            }
        } catch (e: Exception) {
            -1
        }
    }
    
    suspend fun getCpuUsage(): Float = withContext(Dispatchers.IO) {
        try {
            val reader = RandomAccessFile("/proc/stat", "r")
            val load = reader.readLine()
            reader.close()
            
            // Fixed: Added bounds checking to prevent ArrayIndexOutOfBoundsException
            val toks = load.split(" ".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
            if (toks.size < 9) {
                return@withContext -1f // Invalid /proc/stat format
            }
            val idle1 = toks[4].toLong()
            val cpu1 = toks[1].toLong() + toks[2].toLong() + toks[3].toLong() + 
                      toks[5].toLong() + toks[6].toLong() + toks[7].toLong() + toks[8].toLong()
            
            Thread.sleep(100)
            
            val reader2 = RandomAccessFile("/proc/stat", "r")
            val load2 = reader2.readLine()
            reader2.close()
            
            val toks2 = load2.split(" ".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
            if (toks2.size < 9) {
                return@withContext -1f // Invalid /proc/stat format
            }
            val idle2 = toks2[4].toLong()
            val cpu2 = toks2[1].toLong() + toks2[2].toLong() + toks2[3].toLong() + 
                      toks2[5].toLong() + toks2[6].toLong() + toks2[7].toLong() + toks2[8].toLong()
            
            // Fixed: Prevent division by zero
            val totalDiff = ((cpu2 + idle2) - (cpu1 + idle1)).toFloat()
            val cpuUsage = if (totalDiff > 0f) {
                (cpu2 - cpu1).toFloat() / totalDiff * 100
            } else {
                0f // If no change, assume 0% usage
            }
            cpuUsage.coerceIn(0f, 100f)
        } catch (e: Exception) {
            -1f
        }
    }
    
    suspend fun getMemoryUsage(context: Context): Float = withContext(Dispatchers.IO) {
        try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memoryInfo)
            
            val usedMemory = memoryInfo.totalMem - memoryInfo.availMem
            (usedMemory.toFloat() / memoryInfo.totalMem * 100).coerceIn(0f, 100f)
        } catch (e: Exception) {
            -1f
        }
    }
    
    suspend fun getScreenOnTime(context: Context): Long = withContext(Dispatchers.IO) {
        try {
            // Fixed: Better screen-on time calculation
            // Android doesn't provide direct screen-on time API, so we use UsageStatsManager
            // Use the most active single app's foreground time as approximation
            val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager
            
            if (usageStatsManager == null) {
                return@withContext 0L
            }
            
            val endTime = System.currentTimeMillis()
            val startTime = endTime - (24 * 60 * 60 * 1000) // 24 hours ago
            
            val usageStats = usageStatsManager.queryUsageStats(
                android.app.usage.UsageStatsManager.INTERVAL_DAILY,
                startTime,
                endTime
            )
            
            if (usageStats.isEmpty()) {
                return@withContext 0L
            }
            
            // Fixed: Use the app with the longest foreground time
            // Filter out system apps and background services for better accuracy
            val userApps = usageStats.filter { stat ->
                val packageManager = context.packageManager
                try {
                    val appInfo = packageManager.getApplicationInfo(stat.packageName, 0)
                    (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0
                } catch (e: Exception) {
                    false
                }
            }
            
            val sortedStats = (if (userApps.isNotEmpty()) userApps else usageStats).sortedByDescending { it.totalTimeInForeground }
            val topAppTime = sortedStats.firstOrNull()?.totalTimeInForeground ?: 0L
            
            // Use the top app's time directly (most accurate for single-user device)
            val screenTime = topAppTime
            
            android.util.Log.d("DeviceContextUtils", "Screen time: top app=${topAppTime/(1000*60)}min from ${sortedStats.size} apps")
            (screenTime / (1000 * 60)) // Convert to minutes
        } catch (e: Exception) {
            android.util.Log.w("DeviceContextUtils", "Error getting screen on time: ${e.message}", e)
            0L
        }
    }
    
    suspend fun getAppForegroundTime(context: Context): Long = withContext(Dispatchers.IO) {
        try {
            val stats = context.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
            val time = System.currentTimeMillis()
            val usageStats = stats.queryUsageStats(
                android.app.usage.UsageStatsManager.INTERVAL_DAILY,
                time - 24 * 60 * 60 * 1000,
                time
            )
            
            val packageName = context.packageName
            val appStats = usageStats.find { it.packageName == packageName }
            appStats?.totalTimeInForeground?.div(1000 * 60) ?: 0L // Convert to minutes
        } catch (e: Exception) {
            0L
        }
    }

    // Enhanced analytics functions using RealTimeSystemDataCollector
    suspend fun getBrightnessAnalytics(context: Context) = 
        RealTimeSystemDataCollector.getBrightnessAnalytics(context)
    
    suspend fun getWifiAnalytics(context: Context) = 
        RealTimeSystemDataCollector.getWifiAnalytics(context)
    
    suspend fun getBatteryAnalytics(context: Context) = 
        RealTimeSystemDataCollector.getBatteryAnalytics(context)
    
    suspend fun getDataAnalytics(context: Context) = 
        RealTimeSystemDataCollector.getDataAnalytics(context)
    
    suspend fun getPerformanceAnalytics(context: Context) = 
        RealTimeSystemDataCollector.getPerformanceAnalytics(context)

    // Utility function to check if auto-brightness is enabled
    suspend fun isAutoBrightnessEnabled(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val brightnessMode = Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE
            )
            brightnessMode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } catch (e: Exception) {
            false
        }
    }

    // Utility function to get current network generation (4G/5G)
    suspend fun getNetworkGeneration(context: Context): String = withContext(Dispatchers.IO) {
        try {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_PHONE_STATE) 
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                return@withContext "Permission Required"
            }
            
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            when (telephonyManager.dataNetworkType) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G"
                TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_HSPA -> "3G+"
                TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
                TelephonyManager.NETWORK_TYPE_EDGE -> "2G EDGE"
                TelephonyManager.NETWORK_TYPE_GPRS -> "2G GPRS"
                else -> "Unknown"
            }
        } catch (e: SecurityException) {
            "Permission Denied"
        } catch (e: Exception) {
            "Unknown"
        }
    }
}
