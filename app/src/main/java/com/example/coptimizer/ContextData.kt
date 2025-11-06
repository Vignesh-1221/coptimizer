package com.example.coptimizer

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(
    tableName = "context_data",
    indices = [Index(value = ["timestamp"], unique = true)] // Enforce unique timestamp per minute
)
data class ContextData(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val timestamp: LocalDateTime, // Must be unique - one record per minute only
    val batteryLevel: Int,                    // Battery percentage (0-100)
    val brightness: Int,                      // Screen brightness (0-100)
    val wifiState: Boolean,                   // WiFi on/off status
    val batteryTemperature: Float,            // Battery temperature in Celsius
    val batteryVoltage: Float,                // Battery voltage in mV
    val chargingStatus: String,               // Charging status (Charging, Discharging, Full, Not Charging)
    val networkType: String,                  // Network type (WiFi, Mobile, None)
    val signalStrength: Int,                  // Signal strength (0-100)
    val cpuUsage: Float,                      // CPU usage percentage
    val memoryUsage: Float,                   // Memory usage percentage
    val screenOnTime: Long,                   // Screen on time in minutes
    val appForegroundTime: Long,              // App foreground time in minutes
    val automationType: AutomationType? = null
)
