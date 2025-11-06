package com.example.coptimizer.automationdetector

import android.app.ActivityManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Core automation detection engine that combines multiple detection strategies
 * to identify background automations running on the device.
 */
class AutomationDetector(
    private val context: Context,
    private val repository: AutomationDetectionRepository
) {
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    
    private val _detectionResults = MutableStateFlow<List<DetectedAutomation>>(emptyList())
    val detectionResults: StateFlow<List<DetectedAutomation>> = _detectionResults.asStateFlow()
    
    private val packageManager = context.packageManager
    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    
    // Known automation app package names
    private val knownAutomationApps = setOf(
        "net.dinglisch.android.taskerm", // Tasker
        "com.arlosoft.macrodroid", // MacroDroid
        "ifttt.iftttapp", // IFTTT
        "llamalab.automate", // Automate
        "com.samsung.android.routine", // Samsung Routines
        "com.google.android.apps.home.routines", // Google Home Routines
        "com.bixby.agent", // Bixby
        "com.microsoft.flow", // Microsoft Power Automate
        "com.anydo", // Any.do
        "com.todoist", // Todoist
        "com.ticktick.task" // TickTick
    )
    
    // System broadcast actions that indicate automation
    private val automationBroadcasts = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_PACKAGE_REPLACED,
        // CONNECTIVITY_ACTION deprecated - using NetworkCallback instead for monitoring
        // ConnectivityManager.CONNECTIVITY_ACTION, // Deprecated in API 28+
        Intent.ACTION_BATTERY_CHANGED,
        Intent.ACTION_SCREEN_ON,
        Intent.ACTION_SCREEN_OFF,
        Intent.ACTION_TIME_TICK,
        Intent.ACTION_DATE_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED
    )
    
    /**
     * Start periodic automation detection
     */
    fun startPeriodicDetection(intervalMinutes: Long = 5) {
        scope.launch {
            while (isActive) {
                try {
                    performFullScan()
                    delay(TimeUnit.MINUTES.toMillis(intervalMinutes))
                } catch (e: Exception) {
                    LogUtils.e("AutomationDetector", "Error in periodic detection", e)
                    delay(TimeUnit.MINUTES.toMillis(1)) // Retry after 1 minute on error
                }
            }
        }
    }
    
    /**
     * Perform a full automation scan using all detection strategies
     */
    suspend fun performFullScan() {
        if (_isScanning.value) return
        
        _isScanning.value = true
        try {
            LogUtils.d("AutomationDetector", "Starting full automation scan")
            
            val detectedAutomations = mutableListOf<DetectedAutomation>()
            
            // Strategy A: Static/Manifest analysis
            val staticDetections = performStaticAnalysis()
            detectedAutomations.addAll(staticDetections)
            
            // Strategy B: Dynamic activity signals
            val dynamicDetections = performDynamicAnalysis()
            detectedAutomations.addAll(dynamicDetections)
            
            // Strategy C: Known automation app detection
            val knownDetections = detectKnownAutomationApps()
            detectedAutomations.addAll(knownDetections)
            
            // Strategy D: Accessibility and notification services
            val serviceDetections = detectAccessibilityAndNotificationServices()
            detectedAutomations.addAll(serviceDetections)
            
            // Merge and deduplicate detections
            val mergedDetections = mergeAndDeduplicateDetections(detectedAutomations)
            
            // Save to database
            for (detection in mergedDetections) {
                repository.insertOrUpdateDetectedAutomation(detection)
            }
            
            // Update results
            repository.getAllDetectedAutomations().collect { allDetections ->
                _detectionResults.value = allDetections
            }
            
            LogUtils.d("AutomationDetector", "Scan completed. Found ${mergedDetections.size} automations")
            
        } finally {
            _isScanning.value = false
        }
    }
    
    /**
     * Strategy A: Static/Manifest analysis
     */
    suspend fun performStaticAnalysis(): List<DetectedAutomation> {
        val detections = mutableListOf<DetectedAutomation>()
        
        try {
            val installedPackages = packageManager.getInstalledPackages(PackageManager.GET_RECEIVERS or PackageManager.GET_SERVICES or PackageManager.GET_PERMISSIONS)
            
            for (packageInfo in installedPackages) {
                val packageName = packageInfo.packageName
                val appInfo = packageInfo.applicationInfo
                
                // Skip system apps and our own app
                if (appInfo?.flags?.and(ApplicationInfo.FLAG_SYSTEM) != 0 || packageName == context.packageName) {
                    continue
                }
                
                val staticScore = calculateStaticScore(packageInfo)
                if (staticScore > 0.2f) { // Lower threshold to catch more automations
                    val detection = DetectedAutomation(
                        packageName = packageName,
                        appName = appInfo?.loadLabel(packageManager)?.toString() ?: packageName,
                        automationType = determineAutomationTypeFromManifest(packageInfo),
                        source = AutomationSource.MANIFEST_ANALYSIS,
                        firstDetected = LocalDateTime.now(),
                        lastDetected = LocalDateTime.now(),
                        detectionCount = 1,
                        confidenceScore = staticScore,
                        impactScore = 0.5f, // Default impact, will be refined
                        staticScore = staticScore,
                        dynamicScore = 0f,
                        correlationScore = 0f,
                        hasManifestEvidence = true,
                        evidenceCount = 1
                    )
                    detections.add(detection)
                }
            }
        } catch (e: Exception) {
            LogUtils.e("AutomationDetector", "Error in static analysis", e)
        }
        
        return detections
    }
    
    /**
     * Calculate static score based on manifest analysis
     */
    private fun calculateStaticScore(packageInfo: android.content.pm.PackageInfo): Float {
        var score = 0f
        
        // Check for automation-related permissions
        val permissions = packageInfo.requestedPermissions ?: emptyArray()
        for (permission in permissions) {
            when (permission) {
                android.Manifest.permission.RECEIVE_BOOT_COMPLETED -> score += 0.3f
                android.Manifest.permission.WRITE_SETTINGS -> score += 0.4f
                android.Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS -> score += 0.3f
                android.Manifest.permission.BIND_ACCESSIBILITY_SERVICE -> score += 0.5f
                android.Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE -> score += 0.4f
                android.Manifest.permission.BIND_DEVICE_ADMIN -> score += 0.4f
                android.Manifest.permission.WAKE_LOCK -> score += 0.2f
                android.Manifest.permission.SYSTEM_ALERT_WINDOW -> score += 0.3f
                android.Manifest.permission.REQUEST_COMPANION_RUN_IN_BACKGROUND -> score += 0.2f
                android.Manifest.permission.REQUEST_COMPANION_START_FOREGROUND_SERVICES_FROM_BACKGROUND -> score += 0.2f
                android.Manifest.permission.FOREGROUND_SERVICE -> score += 0.2f
                android.Manifest.permission.SCHEDULE_EXACT_ALARM -> score += 0.3f
                android.Manifest.permission.USE_EXACT_ALARM -> score += 0.3f
            }
        }
        
        // Check for automation-related receivers
        // Note: Intent filters are not directly accessible via PackageInfo
        // We'll rely on permission analysis instead
        val receivers = packageInfo.receivers ?: emptyArray()
        if (receivers.isNotEmpty()) {
            // Having receivers increases automation likelihood
            score += 0.1f
        }
        
        // Check for automation-related services
        val services = packageInfo.services ?: emptyArray()
        for (service in services) {
            if (service.permission?.contains("ACCESSIBILITY") == true ||
                service.permission?.contains("NOTIFICATION") == true ||
                service.permission?.contains("DEVICE_ADMIN") == true) {
                score += 0.2f
            }
        }
        
        return minOf(score, 1.0f)
    }
    
    /**
     * Determine automation type from manifest analysis
     */
    private fun determineAutomationTypeFromManifest(packageInfo: android.content.pm.PackageInfo): DetectedAutomationType {
        val permissions = packageInfo.requestedPermissions ?: emptyArray()
        
        return when {
            permissions.contains(android.Manifest.permission.BIND_ACCESSIBILITY_SERVICE) -> DetectedAutomationType.ACCESSIBILITY_DRIVEN
            permissions.contains(android.Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE) -> DetectedAutomationType.NOTIFICATION_DRIVEN
            permissions.contains(android.Manifest.permission.WRITE_SETTINGS) -> DetectedAutomationType.SETTINGS_AUTOMATION
            permissions.contains(android.Manifest.permission.RECEIVE_BOOT_COMPLETED) -> DetectedAutomationType.BROADCAST_DRIVEN
            else -> DetectedAutomationType.UNKNOWN
        }
    }
    
    /**
     * Strategy B: Dynamic activity signals
     */
    suspend fun performDynamicAnalysis(): List<DetectedAutomation> {
        val detections = mutableListOf<DetectedAutomation>()
        
        try {
            // Analyze usage patterns
            val usageDetections = analyzeUsagePatterns()
            detections.addAll(usageDetections)
            
            // Analyze network patterns
            val networkDetections = analyzeNetworkPatterns()
            detections.addAll(networkDetections)
            
            // Analyze process patterns
            val processDetections = analyzeProcessPatterns()
            detections.addAll(processDetections)
            
        } catch (e: Exception) {
            LogUtils.e("AutomationDetector", "Error in dynamic analysis", e)
        }
        
        return detections
    }
    
    /**
     * Analyze app usage patterns for automation indicators
     */
    private suspend fun analyzeUsagePatterns(): List<DetectedAutomation> {
        val detections = mutableListOf<DetectedAutomation>()
        
        try {
            val endTime = System.currentTimeMillis()
            val startTime = endTime - TimeUnit.DAYS.toMillis(7) // Last 7 days
            
            val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
            val appActivityMap = mutableMapOf<String, MutableList<Long>>()
            
            while (usageEvents.hasNextEvent()) {
                val event = UsageEvents.Event()
                usageEvents.getNextEvent(event)
                
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    event.eventType == UsageEvents.Event.ACTIVITY_PAUSED) {
                    
                    val packageName = event.packageName
                    if (packageName != context.packageName) {
                        appActivityMap.getOrPut(packageName) { mutableListOf() }.add(event.timeStamp)
                    }
                }
            }
            
            // Analyze patterns for each app
            for ((packageName, timestamps) in appActivityMap) {
                if (timestamps.size < 10) continue // Need sufficient data
                
                val patternScore = calculateUsagePatternScore(timestamps)
                if (patternScore > 0.4f) {
                    val appInfo = try {
                        packageManager.getApplicationInfo(packageName, 0)
                    } catch (e: Exception) {
                        continue
                    }
                    
                    val detection = DetectedAutomation(
                        packageName = packageName,
                        appName = appInfo?.loadLabel(packageManager)?.toString() ?: packageName,
                        automationType = DetectedAutomationType.SCHEDULED_SYNC,
                        source = AutomationSource.USAGE_STATS,
                        firstDetected = LocalDateTime.now(),
                        lastDetected = LocalDateTime.now(),
                        detectionCount = 1,
                        confidenceScore = patternScore,
                        impactScore = 0.3f,
                        staticScore = 0f,
                        dynamicScore = patternScore,
                        correlationScore = 0f,
                        hasRuntimeEvidence = true,
                        evidenceCount = 1,
                        averageFrequencyHours = calculateAverageFrequency(timestamps)
                    )
                    detections.add(detection)
                }
            }
            
        } catch (e: Exception) {
            LogUtils.e("AutomationDetector", "Error analyzing usage patterns", e)
        }
        
        return detections
    }
    
    /**
     * Calculate usage pattern score based on regularity
     */
    private fun calculateUsagePatternScore(timestamps: List<Long>): Float {
        if (timestamps.size < 5) return 0f
        
        val sortedTimestamps = timestamps.sorted()
        val intervals = mutableListOf<Long>()
        
        for (i in 1 until sortedTimestamps.size) {
            intervals.add(sortedTimestamps[i] - sortedTimestamps[i-1])
        }
        
        if (intervals.isEmpty()) return 0f
        
        // Calculate coefficient of variation (lower = more regular)
        val mean = intervals.average()
        val variance = intervals.map { (it - mean) * (it - mean) }.average()
        val stdDev = kotlin.math.sqrt(variance)
        val coefficientOfVariation = if (mean > 0) stdDev / mean else 1.0
        
        // Regular patterns have low coefficient of variation
        return maxOf(0f, 1f - coefficientOfVariation.toFloat())
    }
    
    /**
     * Calculate average frequency in hours
     */
    private fun calculateAverageFrequency(timestamps: List<Long>): Float {
        if (timestamps.size < 2) return 0f
        
        val sortedTimestamps = timestamps.sorted()
        val totalTime = sortedTimestamps.last() - sortedTimestamps.first()
        val intervalCount = timestamps.size - 1
        
        return if (intervalCount > 0) {
            (totalTime / intervalCount / (1000 * 60 * 60)).toFloat() // Convert to hours
        } else 0f
    }
    
    /**
     * Analyze network patterns for automation indicators
     */
    private suspend fun analyzeNetworkPatterns(): List<DetectedAutomation> {
        // This would require network stats access which is restricted
        // For now, return empty list but log the limitation
        LogUtils.d("AutomationDetector", "Network pattern analysis requires system-level permissions")
        return emptyList()
    }
    
    /**
     * Analyze process patterns for automation indicators
     */
    private suspend fun analyzeProcessPatterns(): List<DetectedAutomation> {
        val detections = mutableListOf<DetectedAutomation>()
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val runningProcesses = activityManager.runningAppProcesses ?: return emptyList()
                
                for (processInfo in runningProcesses) {
                    val packageName = processInfo.processName
                    if (packageName == context.packageName) continue
                    
                    // Check for suspicious process characteristics
                    // IMPORTANCE_BACKGROUND deprecated in API 34+, use importance property directly
                    val isSuspicious = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        // For API 34+, use the newer approach
                        processInfo.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED &&
                        processInfo.lru > 0 // Recently used background process
                    } else {
                        @Suppress("DEPRECATION")
                        (processInfo.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_BACKGROUND &&
                         processInfo.lru > 0)
                    }
                    
                    if (isSuspicious) {
                        try {
                            val appInfo = packageManager.getApplicationInfo(packageName, 0)
                            
                            val detection = DetectedAutomation(
                                packageName = packageName,
                                appName = appInfo?.loadLabel(packageManager)?.toString() ?: packageName,
                                automationType = DetectedAutomationType.UNKNOWN,
                                source = AutomationSource.PROCESS_MONITORING,
                                firstDetected = LocalDateTime.now(),
                                lastDetected = LocalDateTime.now(),
                                detectionCount = 1,
                                confidenceScore = 0.3f,
                                impactScore = 0.2f,
                                staticScore = 0f,
                                dynamicScore = 0.3f,
                                correlationScore = 0f,
                                hasRuntimeEvidence = true,
                                evidenceCount = 1
                            )
                            detections.add(detection)
                        } catch (e: Exception) {
                            // App not found, skip
                        }
                    }
                }
            }
        } catch (e: Exception) {
            LogUtils.e("AutomationDetector", "Error analyzing process patterns", e)
        }
        
        return detections
    }
    
    /**
     * Strategy C: Detect known automation apps
     */
    suspend fun detectKnownAutomationApps(): List<DetectedAutomation> {
        val detections = mutableListOf<DetectedAutomation>()
        
        try {
            for (packageName in knownAutomationApps) {
                try {
                    val appInfo = packageManager.getApplicationInfo(packageName, 0)
                    
                    val detection = DetectedAutomation(
                        packageName = packageName,
                        appName = appInfo?.loadLabel(packageManager)?.toString() ?: packageName,
                        automationType = DetectedAutomationType.UNKNOWN,
                        source = AutomationSource.KNOWN_AUTOMATION_APP,
                        firstDetected = LocalDateTime.now(),
                        lastDetected = LocalDateTime.now(),
                        detectionCount = 1,
                        confidenceScore = 0.9f, // High confidence for known apps
                        impactScore = 0.7f, // Assume high impact for automation apps
                        staticScore = 0.9f,
                        dynamicScore = 0f,
                        correlationScore = 0f,
                        hasManifestEvidence = true,
                        evidenceCount = 1
                    )
                    detections.add(detection)
                } catch (e: Exception) {
                    // App not installed, skip
                }
            }
        } catch (e: Exception) {
            LogUtils.e("AutomationDetector", "Error detecting known automation apps", e)
        }
        
        return detections
    }
    
    /**
     * Strategy D: Detect accessibility and notification services
     */
    suspend fun detectAccessibilityAndNotificationServices(): List<DetectedAutomation> {
        val detections = mutableListOf<DetectedAutomation>()
        
        try {
            // Check accessibility services
            val accessibilityServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            
            if (!accessibilityServices.isNullOrEmpty()) {
                val services = accessibilityServices.split(":")
                for (service in services) {
                    if (service.isNotEmpty()) {
                        val packageName = service.split("/")[0]
                        if (packageName != context.packageName) {
                            try {
                                val appInfo = packageManager.getApplicationInfo(packageName, 0)
                                
                                val detection = DetectedAutomation(
                                    packageName = packageName,
                                    appName = appInfo?.loadLabel(packageManager)?.toString() ?: packageName,
                                    automationType = DetectedAutomationType.ACCESSIBILITY_DRIVEN,
                                    source = AutomationSource.ACCESSIBILITY_SERVICE,
                                    firstDetected = LocalDateTime.now(),
                                    lastDetected = LocalDateTime.now(),
                                    detectionCount = 1,
                                    confidenceScore = 0.8f,
                                    impactScore = 0.6f,
                                    staticScore = 0.8f,
                                    dynamicScore = 0f,
                                    correlationScore = 0f,
                                    hasManifestEvidence = true,
                                    evidenceCount = 1
                                )
                                detections.add(detection)
                            } catch (e: Exception) {
                                // App not found, skip
                            }
                        }
                    }
                }
            }
            
            // Check notification listener services
            val notificationListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            )
            
            if (!notificationListeners.isNullOrEmpty()) {
                val listeners = notificationListeners.split(":")
                for (listener in listeners) {
                    if (listener.isNotEmpty()) {
                        val packageName = listener.split("/")[0]
                        if (packageName != context.packageName) {
                            try {
                                val appInfo = packageManager.getApplicationInfo(packageName, 0)
                                
                                val detection = DetectedAutomation(
                                    packageName = packageName,
                                    appName = appInfo?.loadLabel(packageManager)?.toString() ?: packageName,
                                    automationType = DetectedAutomationType.NOTIFICATION_DRIVEN,
                                    source = AutomationSource.NOTIFICATION_LISTENER,
                                    firstDetected = LocalDateTime.now(),
                                    lastDetected = LocalDateTime.now(),
                                    detectionCount = 1,
                                    confidenceScore = 0.7f,
                                    impactScore = 0.5f,
                                    staticScore = 0.7f,
                                    dynamicScore = 0f,
                                    correlationScore = 0f,
                                    hasManifestEvidence = true,
                                    evidenceCount = 1
                                )
                                detections.add(detection)
                            } catch (e: Exception) {
                                // App not found, skip
                            }
                        }
                    }
                }
            }
            
        } catch (e: Exception) {
            LogUtils.e("AutomationDetector", "Error detecting services", e)
        }
        
        return detections
    }
    
    /**
     * Merge and deduplicate detections by package name
     */
    suspend fun mergeAndDeduplicateDetections(detections: List<DetectedAutomation>): List<DetectedAutomation> {
        val mergedMap = mutableMapOf<String, DetectedAutomation>()
        
        for (detection in detections) {
            val existing = mergedMap[detection.packageName]
            if (existing == null) {
                mergedMap[detection.packageName] = detection
            } else {
                // Merge with existing detection
                val merged = existing.copy(
                    confidenceScore = maxOf(existing.confidenceScore, detection.confidenceScore),
                    impactScore = maxOf(existing.impactScore, detection.impactScore),
                    staticScore = maxOf(existing.staticScore, detection.staticScore),
                    dynamicScore = maxOf(existing.dynamicScore, detection.dynamicScore),
                    correlationScore = maxOf(existing.correlationScore, detection.correlationScore),
                    hasManifestEvidence = existing.hasManifestEvidence || detection.hasManifestEvidence,
                    hasRuntimeEvidence = existing.hasRuntimeEvidence || detection.hasRuntimeEvidence,
                    hasSystemCorrelation = existing.hasSystemCorrelation || detection.hasSystemCorrelation,
                    evidenceCount = existing.evidenceCount + detection.evidenceCount,
                    detectionCount = existing.detectionCount + detection.detectionCount,
                    lastDetected = maxOf(existing.lastDetected, detection.lastDetected)
                )
                mergedMap[detection.packageName] = merged
            }
        }
        
        return mergedMap.values.toList()
    }
    
    /**
     * Start continuous detection
     */
    suspend fun startContinuousDetection() {
        _isScanning.value = true
        // TODO: Implement continuous detection logic
        LogUtils.d("AutomationDetector", "Continuous detection started")
    }
    
    /**
     * Stop continuous detection
     */
    suspend fun stopContinuousDetection() {
        _isScanning.value = false
        // TODO: Implement stop continuous detection logic
        LogUtils.d("AutomationDetector", "Continuous detection stopped")
    }
    
    /**
     * Stop all detection activities
     */
    fun stop() {
        scope.cancel()
    }
}
