package com.example.coptimizer.agent

import android.content.Context
import com.example.coptimizer.utils.DeviceContextUtils

data class PolicyContext(
    val batteryLevel: Int,
    val isMetered: Boolean,
    val isCharging: Boolean,
    val hourOfDay: Int
)

class PolicyEngine(
    private val minBatteryPercent: Int = 30,
    private val quietHoursStart: Int = 23,
    private val quietHoursEnd: Int = 7
) {
    suspend fun buildPolicyContext(appContext: Context): PolicyContext {
        val battery = DeviceContextUtils.getBatteryLevel(appContext)
        val isCharging = DeviceContextUtils.getChargingStatus(appContext) == "Charging"
        val networkType = DeviceContextUtils.getNetworkType(appContext)
        val isMetered = networkType != "WiFi" && networkType != "Ethernet"
        val hour = java.time.LocalTime.now().hour
        return PolicyContext(battery, isMetered, isCharging, hour)
    }

    fun allowHeavyWork(pcx: PolicyContext): Boolean {
        if (pcx.batteryLevel < minBatteryPercent) return false
        if (pcx.isMetered) return false
        return true
    }

    fun inQuietHours(pcx: PolicyContext): Boolean {
        return if (quietHoursStart <= quietHoursEnd) {
            pcx.hourOfDay in quietHoursStart until quietHoursEnd
        } else {
            pcx.hourOfDay >= quietHoursStart || pcx.hourOfDay < quietHoursEnd
        }
    }
}


