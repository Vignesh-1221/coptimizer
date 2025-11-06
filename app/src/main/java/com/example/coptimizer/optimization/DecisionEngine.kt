package com.example.coptimizer.optimization

import android.content.Context
import android.util.Log
import com.example.coptimizer.analytics.RealTimeSystemDataCollector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

/**
 * Modular Decision Engine that evaluates conditions and decides on optimizations
 * Uses a rules-based system that can be extended with ML models later
 */
class DecisionEngine(private val context: Context) {
    
    private val executor = OptimizationExecutor(context)
    private val logger = OptimizationLogger(context)
    private val sharedPreferences = context.getSharedPreferences("optimization_prefs", Context.MODE_PRIVATE)
    private val ruleEngine = com.example.coptimizer.rules.RuleEngine(context)
    private val mlEngine = com.example.coptimizer.ml.MlInferenceEngine(context)
    
    // Configuration thresholds
    private val brightnessThreshold = 70 // If brightness > 70%
    private val batteryThreshold = 30 // If battery < 30%
    private val targetBrightness = 3 // Reduce to 3%
    // WifiAnalytics.signalLevel uses a 0..5 scale. Treat 0-1 as weak.
    private val wifiSignalLevelWeakMax = 1
    private val batteryDrainThreshold = 5 // If battery drain > 5% in 10 minutes
    private val cpuThreshold = 80 // If CPU > 80%
    private val cpuDurationThreshold = 5 // For more than 5 minutes
    private val dataUsageThresholdMB = 100 // Daily mobile data threshold in MB
    private val minMbpsThreshold = 10 // threshold for poor network quality
    
    /**
     * Evaluate decisions only (for agent proposals) - does not execute
     */
    suspend fun evaluateDecisionsOnly(): List<OptimizationDecision> = withContext(Dispatchers.IO) {
        try {
            // Don't check real optimizations flag here - agent will handle approvals
            val optimizationContext = collectOptimizationContext() ?: return@withContext emptyList()
            val decisions = mutableListOf<OptimizationDecision>()
            val mlOnly = OptimizationConfig.isMlOnlyMode(context)
            if (!mlOnly) {
                if (sharedPreferences.getBoolean("auto_brightness_enabled", true)) {
                    decisions.add(evaluateBrightnessOptimization(optimizationContext))
                }
                if (sharedPreferences.getBoolean("wifi_saver_enabled", true)) {
                    decisions.add(evaluateWifiOptimization(optimizationContext))
                }
                if (sharedPreferences.getBoolean("battery_optimizer_enabled", true)) {
                    decisions.add(evaluateBatteryOptimization(optimizationContext))
                }
                if (sharedPreferences.getBoolean("data_saver_enabled", true)) {
                    decisions.add(evaluateDataOptimization(optimizationContext))
                }
                if (sharedPreferences.getBoolean("performance_mode_enabled", true)) {
                    decisions.add(evaluatePerformanceOptimization(optimizationContext))
                }
                decisions.add(evaluateNetworkQualityOptimization(optimizationContext))
            }
            decisions.filter { it.shouldOptimize && it.action != null }
        } catch (e: Exception) {
            Log.e("DecisionEngine", "Error evaluating decisions", e)
            emptyList()
        }
    }

    /**
     * Main decision evaluation method - called every 15 minutes via WorkManager
     */
    suspend fun evaluateAndOptimize(): List<OptimizationAction> = withContext(Dispatchers.IO) {
        try {
            Log.d("DecisionEngine", "Starting optimization evaluation...")
            
            // If agent is active, skip direct execution - agent will handle approvals
            val agentActive = try {
                val sp = context.getSharedPreferences("agent_prefs", Context.MODE_PRIVATE)
                sp.contains("shadow_mode") // Agent is active if config exists
            } catch (_: Exception) { false }
            
            if (agentActive) {
                Log.d("DecisionEngine", "Agent mode active - skipping direct execution (agent will propose via approval)")
                return@withContext emptyList()
            }
            
            // Check if real optimizations are enabled
            if (!OptimizationConfig.areRealOptimizationsEnabled(context)) {
                Log.d("DecisionEngine", "Skipping optimization - real optimizations disabled")
                return@withContext emptyList()
            }
            // Collect current analytics data
            val optimizationContext = collectOptimizationContext()
            
            // If we don't have full analytics data, we'll still evaluate user rules using
            // available sensors so simple rules can run immediately.
            if (optimizationContext == null) {
                Log.d("DecisionEngine", "Partial analytics only - evaluating user rules via sensors")
                val executedActions = mutableListOf<OptimizationAction>()
                val ruleActions = try { ruleEngine.evaluateWithSensors() } catch (e: Exception) { Log.e("DecisionEngine", "Rule sensor eval failed", e); emptyList() }
                ruleActions.forEach { action ->
                    val executed = executor.executeAction(action)
                    executedActions.add(executed)
                    logger.logAction(executed)
                }
                return@withContext executedActions
            }
            
            val decisions = mutableListOf<OptimizationDecision>()
            val mlOnly = OptimizationConfig.isMlOnlyMode(context)
            if (!mlOnly) {
                // Evaluate built-in heuristics only when not in ML-only mode
                if (sharedPreferences.getBoolean("auto_brightness_enabled", true)) {
                    decisions.add(evaluateBrightnessOptimization(optimizationContext))
                }
                if (sharedPreferences.getBoolean("wifi_saver_enabled", true)) {
                    decisions.add(evaluateWifiOptimization(optimizationContext))
                }
                if (sharedPreferences.getBoolean("battery_optimizer_enabled", true)) {
                    decisions.add(evaluateBatteryOptimization(optimizationContext))
                }
                if (sharedPreferences.getBoolean("data_saver_enabled", true)) {
                    decisions.add(evaluateDataOptimization(optimizationContext))
                }
                if (sharedPreferences.getBoolean("performance_mode_enabled", true)) {
                    decisions.add(evaluatePerformanceOptimization(optimizationContext))
                }
                decisions.add(evaluateNetworkQualityOptimization(optimizationContext))
            }
            
            // Execute optimizations (built-in)
            val executedActions = mutableListOf<OptimizationAction>()
            decisions.forEach { decision ->
                if (decision.shouldOptimize && decision.action != null) {
                    val executedAction = executor.executeAction(decision.action)
                    executedActions.add(executedAction)
                    
                    // Log the action
                    logger.logAction(executedAction)
                    
                    Log.i("DecisionEngine", "Executed optimization: ${decision.action.type} - ${decision.reason}")
                    // Update cooldown marks on successful execution
                    if (executedAction.success && executedAction.type == OptimizationType.WIFI_DISABLE) {
                        sharedPreferences.edit().putLong("last_wifi_disable_ms", System.currentTimeMillis()).apply()
                    }
                }
            }
            
            if (!mlOnly) {
                // Evaluate user-defined rules only when not in ML-only mode
                try {
                    val ruleActions = ruleEngine.evaluate(optimizationContext)
                    ruleActions.forEach { action ->
                        val executed = executor.executeAction(action)
                        executedActions.add(executed)
                        logger.logAction(executed)
                        Log.i("DecisionEngine", "Executed rule action: ${action.type} - ${action.description}")
                    }
                } catch (e: Exception) {
                    Log.e("DecisionEngine", "Error evaluating user rules", e)
                }
            }

            // ML-driven decisions and insights (non-blocking safety)
            try {
                // Online update from current analytics
                mlEngine.updateBrightnessModel(
                    optimizationContext.brightnessAnalytics,
                    optimizationContext.batteryAnalytics,
                    optimizationContext.performanceAnalytics
                )
                // Predict brightness target
                val bp = mlEngine.predictBrightnessTarget(
                    optimizationContext.brightnessAnalytics,
                    optimizationContext.batteryAnalytics,
                    optimizationContext.performanceAnalytics
                )
                if (bp.confidence >= 0.5f && OptimizationConfig.isBrightnessOptimizationEnabled(this@DecisionEngine.context)) {
                    val current = optimizationContext.brightnessAnalytics.currentBrightness
                    val battery = optimizationContext.batteryAnalytics.currentLevel
                    // Respect user preference: only reduce brightness automatically when battery is low
                    if (battery < batteryThreshold && bp.targetPercent in 1..100 && bp.targetPercent < current) {
                        val action = executor.createAction(
                            type = OptimizationType.BRIGHTNESS_REDUCTION,
                            description = "ML-optimized brightness to ${bp.targetPercent}% (low battery)",
                            parameters = mapOf("target_brightness" to bp.targetPercent, "original_brightness" to current, "battery_level" to battery)
                        )
                        val executed = executor.executeAction(action)
                        executedActions.add(executed)
                        logger.logAction(executed)
                    }
                }

                // Wi‑Fi decision
                val wd = mlEngine.predictWifiDisable(
                    optimizationContext.wifiAnalytics,
                    optimizationContext.dataAnalytics,
                    optimizationContext.batteryAnalytics
                )
                if (wd.disable && wd.probability >= 0.7f) {
                    val level = optimizationContext.wifiAnalytics.signalLevel
                    if (optimizationContext.wifiAnalytics.wifiEnabled && level <= wifiSignalLevelWeakMax && allowWifiDisableByCooldown()) {
                        val action = executor.createAction(
                            type = OptimizationType.WIFI_DISABLE,
                            description = "ML-optimized Wi‑Fi disable (confidence: ${(wd.probability * 100).toInt()}%)",
                            parameters = mapOf("signal_level" to level)
                        )
                        val executed = executor.executeAction(action)
                        executedActions.add(executed)
                        logger.logAction(executed)
                        if (executed.success) sharedPreferences.edit().putLong("last_wifi_disable_ms", System.currentTimeMillis()).apply()
                    }
                }
            } catch (e: Exception) {
                Log.e("DecisionEngine", "ML inference error", e)
            }
            
            Log.d("DecisionEngine", "Optimization evaluation completed. Executed ${executedActions.size} actions.")
            executedActions
        } catch (e: Exception) {
            Log.e("DecisionEngine", "Error during optimization evaluation", e)
            emptyList()
        }
    }

    /**
     * Network Quality Optimization
     * - If mobile < 10 Mbps and Wi‑Fi available -> enable Wi‑Fi
     * - If Wi‑Fi connected but < 10 Mbps and mobile available >= 10 Mbps -> disable Wi‑Fi to prefer mobile
     */
    private fun evaluateNetworkQualityOptimization(context: OptimizationContext): OptimizationDecision {
        return try {
            val quality = com.example.coptimizer.utils.NetworkQualityUtils.getCurrentQuality(context = this.context)

            // Case 1: Poor mobile, Wi‑Fi available -> turn Wi‑Fi on
            if (quality.mobileConnected && (quality.mobileMbps ?: 0) < minMbpsThreshold && !quality.wifiConnected && quality.wifiEnabled) {
                val action = executor.createAction(
                    type = OptimizationType.WIFI_ENABLE,
                    description = "Enabled Wi‑Fi due to poor mobile bandwidth (${quality.mobileMbps ?: 0} Mbps)",
                    parameters = mapOf("mobile_mbps" to (quality.mobileMbps ?: 0))
                )
                return OptimizationDecision(true, action, "Mobile below $minMbpsThreshold Mbps", 0.8f)
            }

            // Case 2: Poor Wi‑Fi, good mobile -> turn Wi‑Fi off
            if (quality.wifiConnected && (quality.wifiMbps ?: 0) in 0 until minMbpsThreshold && quality.mobileMbps != null && quality.mobileMbps >= minMbpsThreshold && allowWifiDisableByCooldown()) {
                val action = executor.createAction(
                    type = OptimizationType.WIFI_DISABLE,
                    description = "Disabled Wi‑Fi due to poor Wi‑Fi bandwidth (${quality.wifiMbps ?: 0} Mbps) and good mobile (${quality.mobileMbps} Mbps)",
                    parameters = mapOf("wifi_mbps" to (quality.wifiMbps ?: 0), "mobile_mbps" to (quality.mobileMbps ?: 0))
                )
                return OptimizationDecision(true, action, "Wi‑Fi below $minMbpsThreshold Mbps, mobile OK", 0.8f)
            }

            OptimizationDecision(false, null, "Network quality optimization not needed", 0.0f)
        } catch (e: Exception) {
            android.util.Log.w("DecisionEngine", "Network quality evaluation error: ${e.message}")
            OptimizationDecision(false, null, "Network quality evaluation error", 0.0f)
        }
    }
    
    /**
     * Collect all analytics data needed for decision making
     */
    private suspend fun collectOptimizationContext(): OptimizationContext? = withContext(Dispatchers.IO) {
        val brightnessAnalytics = RealTimeSystemDataCollector.getBrightnessAnalytics(context)
        val wifiAnalytics = RealTimeSystemDataCollector.getWifiAnalytics(context)
        val batteryAnalytics = RealTimeSystemDataCollector.getBatteryAnalytics(context)
        val dataAnalytics = RealTimeSystemDataCollector.getDataAnalytics(context)
        val performanceAnalytics = RealTimeSystemDataCollector.getPerformanceAnalytics(context)
        
        // Only return context if we have real data for all analytics
        if (brightnessAnalytics != null && wifiAnalytics != null && 
            batteryAnalytics != null && dataAnalytics != null && performanceAnalytics != null) {
            
            // Additional validation: Check if any analytics contain suspicious dummy values
            val hasRealData = validateRealData(brightnessAnalytics, wifiAnalytics, batteryAnalytics, dataAnalytics, performanceAnalytics)
            
            if (hasRealData) {
                OptimizationContext(
                    brightnessAnalytics = brightnessAnalytics,
                    wifiAnalytics = wifiAnalytics,
                    batteryAnalytics = batteryAnalytics,
                    dataAnalytics = dataAnalytics,
                    performanceAnalytics = performanceAnalytics
                )
            } else {
                Log.w("DecisionEngine", "Analytics data appears to be dummy/sample data - skipping optimization")
                null
            }
        } else {
            val missingData = mutableListOf<String>()
            if (brightnessAnalytics == null) missingData.add("brightness")
            if (wifiAnalytics == null) missingData.add("wifi")
            if (batteryAnalytics == null) missingData.add("battery")
            if (dataAnalytics == null) missingData.add("data")
            if (performanceAnalytics == null) missingData.add("performance")
            
            Log.w("DecisionEngine", "Missing real analytics data for: ${missingData.joinToString(", ")} - skipping optimization")
            null
        }
    }
    
    /**
     * Validate that analytics data contains real values, not dummy/sample data
     */
    private fun validateRealData(
        brightnessAnalytics: com.example.coptimizer.analytics.BrightnessAnalytics,
        wifiAnalytics: com.example.coptimizer.analytics.WifiAnalytics,
        batteryAnalytics: com.example.coptimizer.analytics.BatteryAnalytics,
        dataAnalytics: com.example.coptimizer.analytics.DataAnalytics,
        performanceAnalytics: com.example.coptimizer.analytics.PerformanceAnalytics
    ): Boolean {
        // Check for suspicious patterns that indicate dummy data
        val suspiciousPatterns = listOf(
            // Check for exact round numbers that might be dummy
            brightnessAnalytics.currentBrightness == 50,
            brightnessAnalytics.currentBrightness == 100,
            batteryAnalytics.currentLevel == 50,
            batteryAnalytics.currentLevel == 100,
            performanceAnalytics.cpuUsage == 45.5f, // This was a known dummy value
            performanceAnalytics.cpuUsage == 0f,
            performanceAnalytics.cpuUsage == 100f,
            wifiAnalytics.signalLevel == 3, // Common dummy value
            dataAnalytics.mobileDataUsage == 0L, // No data usage might be suspicious
            performanceAnalytics.memoryUsage == 0f // No memory usage is suspicious
        )
        
        // Check for impossible or suspicious values
        val impossibleValues = listOf(
            batteryAnalytics.currentLevel < 0 || batteryAnalytics.currentLevel > 100,
            brightnessAnalytics.currentBrightness < 0 || brightnessAnalytics.currentBrightness > 100,
            performanceAnalytics.cpuUsage < 0 || performanceAnalytics.cpuUsage > 100,
            performanceAnalytics.memoryUsage < 0 || performanceAnalytics.memoryUsage > 100,
            wifiAnalytics.signalLevel < 0 || wifiAnalytics.signalLevel > 5,
            batteryAnalytics.temperature < -50 || batteryAnalytics.temperature > 100,
            batteryAnalytics.voltage < 0 || batteryAnalytics.voltage > 20
        )
        
        val suspiciousCount = suspiciousPatterns.count { it }
        val impossibleCount = impossibleValues.count { it }
        
        // If any impossible values or more than 3 suspicious patterns, likely dummy data
        val isRealData = impossibleCount == 0 && suspiciousCount <= 3
        
        Log.d("DecisionEngine", "Data validation: $suspiciousCount suspicious patterns, $impossibleCount impossible values. Real data: $isRealData")
        
        return isRealData
    }
    
    /**
     * Rule 1: Auto-Brightness Control
     * If brightness > 70% and battery < 30%, reduce brightness to 30%
     */
    private fun evaluateBrightnessOptimization(context: OptimizationContext): OptimizationDecision {
        // Respect user preference to keep brightness unchanged
        if (!OptimizationConfig.isBrightnessOptimizationEnabled(this@DecisionEngine.context)) {
            return OptimizationDecision(
                shouldOptimize = false,
                action = null,
                reason = "Brightness optimization disabled by preference",
                confidence = 0.0f
            )
        }
        val brightness = context.brightnessAnalytics.currentBrightness
        val battery = context.batteryAnalytics.currentLevel
        
        return if (brightness > brightnessThreshold && battery < batteryThreshold) {
            val action = executor.createAction(
                type = OptimizationType.BRIGHTNESS_REDUCTION,
                description = "Reduced brightness from $brightness% to $targetBrightness% to save battery",
                parameters = mapOf(
                    "original_brightness" to brightness,
                    "target_brightness" to targetBrightness,
                    "battery_level" to battery
                )
            )
            
            OptimizationDecision(
                shouldOptimize = true,
                action = action,
                reason = "Brightness $brightness% > $brightnessThreshold% and battery $battery% < $batteryThreshold%",
                confidence = 0.9f
            )
        } else {
            OptimizationDecision(
                shouldOptimize = false,
                action = null,
                reason = "Brightness optimization not needed (brightness: $brightness%, battery: $battery%)",
                confidence = 0.0f
            )
        }
    }
    
    /**
     * Rule 2: Wi-Fi Saver
     * If Wi-Fi signal strength < 30% and no active data usage for 30 minutes, turn off Wi-Fi
     */
    private fun evaluateWifiOptimization(context: OptimizationContext): OptimizationDecision {
        val signalLevel = context.wifiAnalytics.signalLevel
        val isWifiConnected = context.wifiAnalytics.isWifiConnected
        val wifiEnabled = context.wifiAnalytics.wifiEnabled
        
        // Weak if level <= 1 on a 0..5 scale
        val isWeak = signalLevel <= wifiSignalLevelWeakMax
        // Check if Wi-Fi is connected but signal is weak
        return if (wifiEnabled && isWifiConnected && isWeak && allowWifiDisableByCooldown()) {
            val action = executor.createAction(
                type = OptimizationType.WIFI_DISABLE,
                description = "Disabled Wi‑Fi due to weak signal (level: $signalLevel/5) to save battery",
                parameters = mapOf(
                    "signal_level" to signalLevel,
                    "weak_max_level" to wifiSignalLevelWeakMax
                )
            )
            
            OptimizationDecision(
                shouldOptimize = true,
                action = action,
                reason = "Wi‑Fi weak (level $signalLevel/5) and cooldown passed",
                confidence = 0.8f
            )
        } else {
            OptimizationDecision(
                shouldOptimize = false,
                action = null,
                reason = "Wi‑Fi optimization not needed (signal: $signalLevel/5, connected: $isWifiConnected)",
                confidence = 0.0f
            )
        }
    }

    private fun allowWifiDisableByCooldown(): Boolean {
        val last = sharedPreferences.getLong("last_wifi_disable_ms", 0L)
        val now = System.currentTimeMillis()
        // 30-minute cooldown between Wi‑Fi disables
        return (now - last) >= 30L * 60L * 1000L
    }
    
    /**
     * Rule 3: Battery Optimizer
     * If battery drain > 5% in 10 minutes, restrict background apps
     */
    private fun evaluateBatteryOptimization(context: OptimizationContext): OptimizationDecision {
        val dischargingRate = context.batteryAnalytics.dischargingRate
        val batteryLevel = context.batteryAnalytics.currentLevel
        val topBatteryApps = context.batteryAnalytics.topBatteryApps
        
        // Estimate if battery drain is high (discharging rate > 5% per 10 minutes)
        val estimatedDrainPer10Min = (dischargingRate / 60) * 10 // Convert mA to % per 10 min
        
        return if (estimatedDrainPer10Min > batteryDrainThreshold && topBatteryApps.isNotEmpty()) {
            val action = executor.createAction(
                type = OptimizationType.BACKGROUND_APPS_KILL,
                description = "Killed background processes for top battery-consuming apps",
                parameters = mapOf(
                    "package_names" to topBatteryApps.take(3), // Top 3 apps
                    "discharging_rate" to dischargingRate,
                    "estimated_drain" to estimatedDrainPer10Min
                )
            )
            
            OptimizationDecision(
                shouldOptimize = true,
                action = action,
                reason = "High battery drain detected: $estimatedDrainPer10Min% per 10 minutes",
                confidence = 0.7f
            )
        } else {
            OptimizationDecision(
                shouldOptimize = false,
                action = null,
                reason = "Battery optimization not needed (drain: $estimatedDrainPer10Min% per 10min)",
                confidence = 0.0f
            )
        }
    }
    
    /**
     * Rule 4: Data Saver
     * If daily mobile data usage exceeds threshold, restrict background data for top apps
     */
    private fun evaluateDataOptimization(context: OptimizationContext): OptimizationDecision {
        val mobileDataUsage = context.dataAnalytics.mobileDataUsage
        val dataPerApp = context.dataAnalytics.dataPerApp
        
        // Convert bytes to MB
        val mobileDataUsageMB = mobileDataUsage / (1024 * 1024)
        
        return if (mobileDataUsageMB > dataUsageThresholdMB && dataPerApp.isNotEmpty()) {
            val topDataApps = dataPerApp.toList()
                .sortedByDescending { it.second }
                .take(3)
                .map { it.first }
            
            val action = executor.createAction(
                type = OptimizationType.DATA_RESTRICTION,
                description = "Restricted background data for top 3 data-consuming apps (${mobileDataUsageMB}MB used)",
                parameters = mapOf(
                    "package_names" to topDataApps,
                    "mobile_data_usage_mb" to mobileDataUsageMB,
                    "threshold_mb" to dataUsageThresholdMB
                )
            )
            
            OptimizationDecision(
                shouldOptimize = true,
                action = action,
                reason = "High mobile data usage: ${mobileDataUsageMB}MB > ${dataUsageThresholdMB}MB",
                confidence = 0.8f
            )
        } else {
            OptimizationDecision(
                shouldOptimize = false,
                action = null,
                reason = "Data optimization not needed (usage: ${mobileDataUsageMB}MB)",
                confidence = 0.0f
            )
        }
    }
    
    /**
     * Rule 5: Performance Mode
     * If CPU > 80% for more than 5 minutes, suggest battery saver mode
     */
    private fun evaluatePerformanceOptimization(context: OptimizationContext): OptimizationDecision {
        val cpuUsage = context.performanceAnalytics.cpuUsage
        val thermalState = context.performanceAnalytics.thermalState
        val memoryUsage = context.performanceAnalytics.memoryUsage
        
        return if (cpuUsage > cpuThreshold || memoryUsage > 85f || thermalState.contains("Throttling")) {
            val action = executor.createAction(
                type = OptimizationType.PERFORMANCE_MODE_ENABLE,
                description = "Recommended battery saver mode due to high resource usage (CPU: ${cpuUsage}%, Memory: ${memoryUsage}%)",
                parameters = mapOf(
                    "cpu_usage" to cpuUsage,
                    "memory_usage" to memoryUsage,
                    "thermal_state" to thermalState
                )
            )
            
            OptimizationDecision(
                shouldOptimize = true,
                action = action,
                reason = "High resource usage detected (CPU: $cpuUsage%, Memory: $memoryUsage%, Thermal: $thermalState)",
                confidence = 0.6f
            )
        } else {
            OptimizationDecision(
                shouldOptimize = false,
                action = null,
                reason = "Performance optimization not needed (CPU: $cpuUsage%, Memory: $memoryUsage%)",
                confidence = 0.0f
            )
        }
    }
    
    
    /**
     * Get optimization statistics
     */
    suspend fun getOptimizationStats(): Pair<Int, Int> {
        return logger.getOptimizationStats()
    }
    
    /**
     * Get recent optimization logs
     */
    fun getRecentLogs(since: LocalDateTime) = logger.getLogsSince(since)
}
