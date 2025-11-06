package com.example.coptimizer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.utils.DeviceContextUtils
import com.example.coptimizer.ContextData
import com.example.coptimizer.R
import java.time.LocalDateTime

/**
 * Foreground service that samples device context every few minutes (e.g., 2 minutes)
 * for high-frequency mode. This is user-controlled and should be enabled only when desired.
 */
class HighFrequencySamplingService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO)
    private var samplingJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startInForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val intervalMinutes = intent?.getLongExtra(EXTRA_INTERVAL_MINUTES, DEFAULT_INTERVAL_MINUTES)
            ?: DEFAULT_INTERVAL_MINUTES
        startSampling(intervalMinutes)
        return START_STICKY
    }

    override fun onDestroy() {
        samplingJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startInForeground() {
        val channelId = ensureChannel(this)
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("High-frequency analytics active")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .build()
        try {
            startForeground(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Notification permission not granted on Android 13+
            android.util.Log.e("HFService", "Failed to startForeground: ${e.message}")
            stopSelf()
        }
    }

    private fun startSampling(intervalMinutes: Long) {
        samplingJob?.cancel()
        samplingJob = serviceScope.launch {
            val database = AppDatabase.getDatabase(applicationContext)
            while (true) {
                try {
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

                    val now = LocalDateTime.now()
                    val roundedTimestamp = now.withSecond(0).withNano(0) // Round to minute precision to prevent duplicates
                    val contextData = ContextData(
                        timestamp = roundedTimestamp,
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

                    try {
                        database.contextDataDao().insertContextData(contextData)
                    } catch (e: Exception) {
                        // Best-effort insert; duplicates or transient errors can be ignored here
                        // But log for debugging to identify persistent issues
                        if (e.message?.contains("UNIQUE constraint") != true) {
                            android.util.Log.w("HFService", "Failed to insert context data (non-duplicate error): ${e.message}")
                        }
                    }
                } catch (e: Exception) {
                    // Continue loop on errors, but log for debugging
                    android.util.Log.w("HFService", "Error in sampling loop: ${e.message}", e)
                }
                delay(intervalMinutes * 60 * 1000)
            }
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "high_freq_sampling"
        private const val CHANNEL_NAME = "High Frequency Sampling"
        private const val DEFAULT_INTERVAL_MINUTES = 2L
        const val EXTRA_INTERVAL_MINUTES = "extra_interval_minutes"

        fun start(context: Context, intervalMinutes: Long = DEFAULT_INTERVAL_MINUTES) {
            val intent = Intent(context, HighFrequencySamplingService::class.java)
            intent.putExtra(EXTRA_INTERVAL_MINUTES, intervalMinutes)
                context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, HighFrequencySamplingService::class.java)
            context.stopService(intent)
        }

        private fun ensureChannel(context: Context): String {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.let {
                    val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW)
                    it.createNotificationChannel(channel)
            }
            return CHANNEL_ID
        }
    }
}


