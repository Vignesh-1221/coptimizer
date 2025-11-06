package com.example.coptimizer.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Detects network quality and provides context-aware network optimization recommendations
 */
object NetworkQualityDetector {
    
    data class NetworkQuality(
        val signalStrength: Int, // 0-100
        val latency: Long, // milliseconds, -1 if unknown
        val isStable: Boolean,
        val quality: NetworkQualityLevel,
        val recommendation: String
    )
    
    enum class NetworkQualityLevel {
        EXCELLENT,   // Strong signal, low latency
        GOOD,       // Adequate signal, acceptable latency
        FAIR,       // Weak signal or high latency
        POOR,       // Very weak signal or very high latency
        UNSTABLE    // Constantly changing, unreliable
    }
    
    /**
     * Analyze current network quality
     */
    suspend fun analyzeNetworkQuality(context: Context): NetworkQuality = withContext(Dispatchers.IO) {
        try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val activeNetwork = connectivityManager.activeNetwork
            val capabilities = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
            
            if (capabilities == null) {
                return@withContext NetworkQuality(
                    signalStrength = 0,
                    latency = -1,
                    isStable = false,
                    quality = NetworkQualityLevel.POOR,
                    recommendation = "No active network connection"
                )
            }
            
            // Get signal strength
            val signalStrength = getSignalStrength(context, capabilities)
            
            // Measure latency (ping test)
            val latency = measureLatency()
            
            // Determine stability (check if network type changed recently)
            val isStable = isNetworkStable(context, capabilities)
            
            // Determine overall quality
            val quality = determineQuality(signalStrength, latency, isStable)
            
            // Generate recommendation
            val recommendation = generateRecommendation(quality, signalStrength, latency)
            
            NetworkQuality(
                signalStrength = signalStrength,
                latency = latency,
                isStable = isStable,
                quality = quality,
                recommendation = recommendation
            )
        } catch (e: Exception) {
            android.util.Log.e("NetworkQualityDetector", "Error analyzing network quality", e)
            NetworkQuality(
                signalStrength = 0,
                latency = -1,
                isStable = false,
                quality = NetworkQualityLevel.POOR,
                recommendation = "Unable to analyze network quality"
            )
        }
    }
    
    private fun getSignalStrength(context: Context, capabilities: NetworkCapabilities): Int {
        return try {
            when {
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                    val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
                    @Suppress("DEPRECATION")
                    val wifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        wifiManager.connectionInfo
                    } else {
                        wifiManager.connectionInfo
                    }
                    // Convert RSSI to percentage (rough approximation)
                    // RSSI typically ranges from -100 (worst) to -30 (best)
                    val rssi = wifiInfo?.rssi ?: -100
                    ((rssi + 100) * 100 / 70).coerceIn(0, 100)
                }
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                        val signalStrength = telephonyManager.signalStrength
                        // Convert to 0-100 scale
                        signalStrength?.level?.let { 
                            (it * 100 / 4).coerceIn(0, 100) 
                        } ?: 50
                    } else {
                        50 // Default for older Android versions
                    }
                }
                else -> 50 // Default for other network types
            }
        } catch (e: Exception) {
            android.util.Log.e("NetworkQualityDetector", "Error getting signal strength", e)
            50
        }
    }
    
    private suspend fun measureLatency(): Long = withContext(Dispatchers.IO) {
        try {
            // Ping Google DNS (8.8.8.8) or use a lightweight endpoint
            val startTime = System.currentTimeMillis()
            val url = URL("https://www.google.com")
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 3000
            connection.readTimeout = 3000
            connection.requestMethod = "HEAD"
            connection.connect()
            val latency = System.currentTimeMillis() - startTime
            connection.disconnect()
            latency
        } catch (e: Exception) {
            android.util.Log.d("NetworkQualityDetector", "Latency measurement failed: ${e.message}")
            -1L
        }
    }
    
    private fun isNetworkStable(context: Context, currentCapabilities: NetworkCapabilities): Boolean {
        // Simple check: if we have WiFi or cellular with good transport, consider stable
        return currentCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
               currentCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }
    
    private fun determineQuality(signalStrength: Int, latency: Long, isStable: Boolean): NetworkQualityLevel {
        if (!isStable) return NetworkQualityLevel.UNSTABLE
        
        val hasGoodSignal = signalStrength >= 60
        val hasLowLatency = latency > 0 && latency < 200
        
        return when {
            hasGoodSignal && hasLowLatency -> NetworkQualityLevel.EXCELLENT
            (hasGoodSignal || hasLowLatency) && signalStrength >= 40 -> NetworkQualityLevel.GOOD
            signalStrength >= 30 && latency < 500 -> NetworkQualityLevel.FAIR
            else -> NetworkQualityLevel.POOR
        }
    }
    
    private fun generateRecommendation(
        quality: NetworkQualityLevel,
        signalStrength: Int,
        latency: Long
    ): String {
        return when (quality) {
            NetworkQualityLevel.EXCELLENT -> "Network quality is excellent. All syncs can proceed normally."
            NetworkQualityLevel.GOOD -> "Network quality is good. Background syncs can proceed."
            NetworkQualityLevel.FAIR -> "Network quality is fair. Consider delaying heavy syncs until signal improves."
            NetworkQualityLevel.POOR -> "Network quality is poor. Heavy syncs should be delayed to avoid wasting battery and data."
            NetworkQualityLevel.UNSTABLE -> "Network is unstable. All non-critical syncs should be paused."
        }
    }
    
    /**
     * Check if network is suitable for heavy operations (uploads, large downloads)
     */
    suspend fun isSuitableForHeavyOperations(context: Context): Boolean = withContext(Dispatchers.IO) {
        val quality = analyzeNetworkQuality(context)
        quality.quality == NetworkQualityLevel.EXCELLENT || quality.quality == NetworkQualityLevel.GOOD
    }
    
    /**
     * Get recommended sync delay based on network quality
     */
    suspend fun getRecommendedSyncDelay(context: Context): Long = withContext(Dispatchers.IO) {
        val quality = analyzeNetworkQuality(context)
        when (quality.quality) {
            NetworkQualityLevel.EXCELLENT, NetworkQualityLevel.GOOD -> 0L
            NetworkQualityLevel.FAIR -> TimeUnit.MINUTES.toMillis(15)
            NetworkQualityLevel.POOR -> TimeUnit.MINUTES.toMillis(30)
            NetworkQualityLevel.UNSTABLE -> TimeUnit.HOURS.toMillis(1)
        }
    }
}

