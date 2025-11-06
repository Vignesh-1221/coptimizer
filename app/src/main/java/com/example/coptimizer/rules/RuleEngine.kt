package com.example.coptimizer.rules

import android.content.Context
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.optimization.OptimizationAction
import com.example.coptimizer.optimization.OptimizationExecutor
import com.example.coptimizer.optimization.OptimizationType
import com.example.coptimizer.optimization.OptimizationContext
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.Duration

class RuleEngine(private val context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val repository = RuleRepository(database)
    private val gson = Gson()
    private val executor = OptimizationExecutor(context)

    suspend fun evaluate(contextData: OptimizationContext): List<OptimizationAction> = withContext(Dispatchers.IO) {
        val actions = mutableListOf<OptimizationAction>()
        val rules = repository.getEnabledRules().first()

        rules.forEach { rule ->
            if (evaluateTrigger(rule, contextData)) {
                buildAction(rule, contextData)?.let { actions.add(it) }
            }
        }
        actions
    }

    /**
     * Evaluate rules using whatever sensors are available. This allows rules like
     * BATTERY_BELOW, WIFI_CONNECTED, TIME_WINDOW to work even if full analytics
     * context isn't available for all domains.
     */
    suspend fun evaluateWithSensors(): List<OptimizationAction> = withContext(Dispatchers.IO) {
        val actions = mutableListOf<OptimizationAction>()
        val rules = repository.getEnabledRules().first()

        // Pull lightweight sensors (nullable)
        val brightness = com.example.coptimizer.analytics.RealTimeSystemDataCollector.getBrightnessAnalytics(context)
        val battery = com.example.coptimizer.analytics.RealTimeSystemDataCollector.getBatteryAnalytics(context)
        val wifi = com.example.coptimizer.analytics.RealTimeSystemDataCollector.getWifiAnalytics(context)
        val perf = com.example.coptimizer.analytics.RealTimeSystemDataCollector.getPerformanceAnalytics(context)
        val data = com.example.coptimizer.analytics.RealTimeSystemDataCollector.getDataAnalytics(context)

        // Build a permissive context with fallbacks for fields we might not have
        val ctx = OptimizationContext(
            brightnessAnalytics = brightness ?: com.example.coptimizer.analytics.BrightnessAnalytics(),
            wifiAnalytics = wifi ?: com.example.coptimizer.analytics.WifiAnalytics(),
            batteryAnalytics = battery ?: com.example.coptimizer.analytics.BatteryAnalytics(),
            dataAnalytics = data ?: com.example.coptimizer.analytics.DataAnalytics(),
            performanceAnalytics = perf ?: com.example.coptimizer.analytics.PerformanceAnalytics()
        )

        rules.forEach { rule ->
            // Only evaluate a trigger if we have the minimum data for it
            val hasMinimum = when (rule.triggerType) {
                RuleTriggerType.TIME_WINDOW -> true
                RuleTriggerType.BATTERY_BELOW -> battery != null && isFresh(battery.timestamp)
                RuleTriggerType.WIFI_CONNECTED -> wifi != null && isFresh(wifi.timestamp)
                RuleTriggerType.SCREEN_OFF -> brightness != null && isFresh(brightness.timestamp)
                RuleTriggerType.CHARGING_STATE -> battery != null && isFresh(battery.timestamp)
            }
            if (!hasMinimum) return@forEach

            if (evaluateTrigger(rule, ctx)) {
                buildAction(rule, ctx)?.let { action ->
                    // Final plausibility/real-time guardrails per action type
                    val allow = when (action.type) {
                        OptimizationType.BRIGHTNESS_REDUCTION -> brightness != null && brightness.currentBrightness in 1..100
                        OptimizationType.WIFI_DISABLE -> wifi != null && wifi.wifiEnabled
                        OptimizationType.WIFI_ENABLE -> wifi != null && !wifi.wifiEnabled
                        OptimizationType.BACKGROUND_APPS_KILL -> true
                        OptimizationType.DATA_RESTRICTION -> data != null && data.mobileDataUsage > 0
                        OptimizationType.PERFORMANCE_MODE_ENABLE, OptimizationType.BATTERY_SAVER_ENABLE -> true
                        OptimizationType.AUTOMATION_RESTRICTION, OptimizationType.AUTOMATION_QUARANTINE, OptimizationType.AUTOMATION_MONITOR, OptimizationType.NETWORK_OPTIMIZATION -> true
                        OptimizationType.NETWORK_CONTEXT_OPTIMIZATION, OptimizationType.ADAPTIVE_WORK_SCHEDULING, OptimizationType.THERMAL_AWARE_PERFORMANCE -> true
                    }
                    if (allow) actions.add(action)
                }
            }
        }
        actions
    }

    private fun isFresh(timestamp: LocalDateTime, maxAgeSeconds: Long = 180): Boolean {
        return try {
            Duration.between(timestamp, LocalDateTime.now()).abs().seconds <= maxAgeSeconds
        } catch (e: Exception) {
            false
        }
    }

    private fun evaluateTrigger(rule: UserRule, contextData: OptimizationContext): Boolean {
        return when (rule.triggerType) {
            RuleTriggerType.TIME_WINDOW -> {
                val params = gson.fromJson(rule.triggerParamsJson, TimeWindowParams::class.java)
                val hour = LocalDateTime.now().hour
                val start = params.startHour.coerceIn(0, 23)
                val end = params.endHour.coerceIn(0, 23)
                if (start <= end) hour in start..end else (hour >= start || hour <= end)
            }
            RuleTriggerType.BATTERY_BELOW -> {
                val params = gson.fromJson(rule.triggerParamsJson, BatteryBelowParams::class.java)
                contextData.batteryAnalytics.currentLevel < params.threshold
            }
            RuleTriggerType.WIFI_CONNECTED -> {
                val params = gson.fromJson(rule.triggerParamsJson, WifiConnectedParams::class.java)
                (contextData.wifiAnalytics.isWifiConnected == params.connected)
            }
            RuleTriggerType.SCREEN_OFF -> {
                // If screen analytics not present, approximate via brightness 0
                contextData.brightnessAnalytics.currentBrightness == 0
            }
            RuleTriggerType.CHARGING_STATE -> {
                val params = gson.fromJson(rule.triggerParamsJson, ChargingStateParams::class.java)
                contextData.batteryAnalytics.isCharging == params.isCharging
            }
        }
    }

    private fun buildAction(rule: UserRule, contextData: OptimizationContext): OptimizationAction? {
        return when (rule.actionType) {
            RuleActionType.SET_BRIGHTNESS -> {
                val params = gson.fromJson(rule.actionParamsJson, SetBrightnessParams::class.java)
                executor.createAction(
                    type = OptimizationType.BRIGHTNESS_REDUCTION,
                    description = "Rule '${rule.name}': set brightness to ${params.targetPercent}%",
                    parameters = mapOf(
                        "target_brightness" to params.targetPercent,
                        "original_brightness" to contextData.brightnessAnalytics.currentBrightness
                    )
                )
            }
            RuleActionType.TOGGLE_WIFI -> {
                val params = gson.fromJson(rule.actionParamsJson, ToggleWifiParams::class.java)
                val desc = if (params.enable) "enable Wi‑Fi" else "disable Wi‑Fi"
                executor.createAction(
                    type = OptimizationType.WIFI_DISABLE,
                    description = "Rule '${rule.name}': $desc",
                    parameters = mapOf("enable" to params.enable)
                )
            }
            RuleActionType.ENABLE_DND -> {
                executor.createAction(
                    type = OptimizationType.PERFORMANCE_MODE_ENABLE,
                    description = "Rule '${rule.name}': enable DND (recommendation)",
                    parameters = emptyMap()
                )
            }
            RuleActionType.SET_TIMEOUT_SECONDS -> {
                val params = gson.fromJson(rule.actionParamsJson, SetTimeoutParams::class.java)
                executor.createAction(
                    type = OptimizationType.PERFORMANCE_MODE_ENABLE,
                    description = "Rule '${rule.name}': set screen timeout to ${params.seconds}s (recommendation)",
                    parameters = mapOf("seconds" to params.seconds)
                )
            }
            RuleActionType.ENABLE_BATTERY_SAVER -> {
                executor.createAction(
                    type = OptimizationType.BATTERY_SAVER_ENABLE,
                    description = "Rule '${rule.name}': enable battery saver",
                    parameters = emptyMap()
                )
            }
        }
    }

    data class TimeWindowParams(val startHour: Int, val endHour: Int)
    data class BatteryBelowParams(val threshold: Int)
    data class WifiConnectedParams(val connected: Boolean)
    data class ChargingStateParams(val isCharging: Boolean)

    data class SetBrightnessParams(val targetPercent: Int)
    data class ToggleWifiParams(val enable: Boolean)
    data class SetTimeoutParams(val seconds: Int)
}


