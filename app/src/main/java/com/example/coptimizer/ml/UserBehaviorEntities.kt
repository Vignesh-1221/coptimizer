package com.example.coptimizer.ml

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * User behavior entities for machine learning
 */

@Entity(tableName = "user_brightness_behavior")
data class UserBrightnessBehavior(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: String,
    val timeOfDay: Int, // 0=morning, 1=afternoon, 2=evening, 3=night
    val ambientLight: Float,
    val preferredBrightness: Int,
    val userAdjustment: Int, // How much user adjusted brightness
    val timestamp: LocalDateTime
)

@Entity(tableName = "user_battery_behavior")
data class UserBatteryBehavior(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: String,
    val timeOfDay: Int,
    val appUsage: Map<String, Long>, // App package name -> usage time
    val batteryDrain: Float, // Battery drain rate
    val timestamp: LocalDateTime
)

@Entity(tableName = "user_wifi_behavior")
data class UserWiFiBehavior(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: String,
    val location: String,
    val timeOfDay: Int,
    val wifiEnabled: Boolean,
    val signalStrength: Int, // 0-5
    val timestamp: LocalDateTime
)

@Entity(tableName = "user_performance_behavior")
data class UserPerformanceBehavior(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: String,
    val context: String, // "gaming", "working", "browsing", etc.
    val cpuUsage: Float,
    val memoryUsage: Float,
    val userSatisfaction: Float, // 0.0 to 1.0
    val timestamp: LocalDateTime
)

@Entity(tableName = "user_feedback")
data class UserFeedback(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: String,
    val actionId: String,
    val satisfaction: Float, // 0.0 to 1.0
    val context: String,
    val timestamp: LocalDateTime
)
