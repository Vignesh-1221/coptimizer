package com.example.coptimizer.automationdetector

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * ViewModel for managing automation detection data and operations
 */
class AutomationsViewModel(application: Application) : AndroidViewModel(application) {
    
    private val database = AppDatabase.getDatabase(application)
    private val repository = AutomationDetectionRepository(database.automationDetectionDao())
    private val detector = AutomationDetector(application, repository)
    
    private val _automations = MutableStateFlow<List<DetectedAutomation>>(emptyList())
    val automations: StateFlow<List<DetectedAutomation>> = _automations.asStateFlow()
    
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    
    private val _summary = MutableStateFlow<AutomationSummary?>(null)
    val summary: StateFlow<AutomationSummary?> = _summary.asStateFlow()
    
    init {
        loadAutomations()
        // Initialize database tables if needed
        viewModelScope.launch {
            try {
                // Test database connection
                val count = repository.getDetectedAutomationCount()
                LogUtils.d("AutomationsViewModel", "Database initialized successfully. Current automation count: $count")
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Database initialization error", e)
            }
        }
    }
    
    private fun loadAutomations() {
        viewModelScope.launch {
            try {
                repository.getAllDetectedAutomations().collect { automations ->
                    _automations.value = automations
                    updateSummary()
                }
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error loading automations", e)
            }
        }
    }
    
    fun startDetection() {
        viewModelScope.launch {
            try {
                _isScanning.value = true
                detector.startContinuousDetection()
                
                // Perform a quick initial scan to populate the UI
                performQuickScan()
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error starting detection", e)
                _isScanning.value = false
            }
        }
    }
    
    private fun performQuickScan() {
        viewModelScope.launch {
            try {
                LogUtils.d("AutomationsViewModel", "Performing quick initial scan for real automations...")
                
                // Always perform a fresh scan to detect current automations
                val allDetections = mutableListOf<DetectedAutomation>()
                
                // 1. Detect known automation apps (most reliable)
                val knownDetections = detector.detectKnownAutomationApps()
                allDetections.addAll(knownDetections)
                LogUtils.d("AutomationsViewModel", "Found ${knownDetections.size} known automation apps")
                
                // 2. Detect accessibility services (high confidence)
                val accessibilityDetections = detector.detectAccessibilityAndNotificationServices()
                allDetections.addAll(accessibilityDetections)
                LogUtils.d("AutomationsViewModel", "Found ${accessibilityDetections.size} accessibility/notification services")
                
                // 3. Perform static analysis for automation indicators
                val staticDetections = detector.performStaticAnalysis()
                allDetections.addAll(staticDetections)
                LogUtils.d("AutomationsViewModel", "Found ${staticDetections.size} apps with automation indicators")
                
                // 4. Perform dynamic analysis for usage patterns
                val dynamicDetections = detector.performDynamicAnalysis()
                allDetections.addAll(dynamicDetections)
                LogUtils.d("AutomationsViewModel", "Found ${dynamicDetections.size} apps with automation patterns")
                
                // Merge and deduplicate detections
                val mergedDetections = detector.mergeAndDeduplicateDetections(allDetections)
                LogUtils.d("AutomationsViewModel", "Merged to ${mergedDetections.size} unique automations")
                
                // Clear existing data and insert new detections
                repository.clearAllDetectedAutomations()
                
                // Save to database
                for (detection in mergedDetections) {
                    try {
                        repository.insertDetectedAutomation(detection)
                    } catch (e: Exception) {
                        LogUtils.e("AutomationsViewModel", "Error inserting detection: ${detection.packageName}", e)
                    }
                }
                
                LogUtils.d("AutomationsViewModel", "Quick scan completed - found ${mergedDetections.size} real automations")
                
                // Show results to user
                if (mergedDetections.isNotEmpty()) {
                    android.widget.Toast.makeText(
                        getApplication(),
                        "Found ${mergedDetections.size} automations running on your device!",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                } else {
                    android.widget.Toast.makeText(
                        getApplication(),
                        "No automations detected. Try granting permissions for better detection.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
                
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error during quick scan", e)
                android.widget.Toast.makeText(
                    getApplication(),
                    "Error scanning for automations: ${e.message}",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    
    fun stopDetection() {
        viewModelScope.launch {
            try {
                detector.stopContinuousDetection()
                _isScanning.value = false
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error stopping detection", e)
            }
        }
    }
    
    fun performFullScan() {
        viewModelScope.launch {
            try {
                _isScanning.value = true
                LogUtils.d("AutomationsViewModel", "Starting full scan...")
                
                // Perform all detection strategies
                val staticDetections = detector.performStaticAnalysis()
                LogUtils.d("AutomationsViewModel", "Static analysis found: ${staticDetections.size} detections")
                
                val dynamicDetections = detector.performDynamicAnalysis()
                LogUtils.d("AutomationsViewModel", "Dynamic analysis found: ${dynamicDetections.size} detections")
                
                val knownDetections = detector.detectKnownAutomationApps()
                LogUtils.d("AutomationsViewModel", "Known apps detection found: ${knownDetections.size} detections")
                
                val serviceDetections = detector.detectAccessibilityAndNotificationServices()
                LogUtils.d("AutomationsViewModel", "Service detection found: ${serviceDetections.size} detections")
                
                // Combine all detections
                val allDetections = staticDetections + dynamicDetections + knownDetections + serviceDetections
                
                // Save to database
                for (detection in allDetections) {
                    try {
                        repository.insertDetectedAutomation(detection)
                    } catch (e: Exception) {
                        LogUtils.e("AutomationsViewModel", "Error inserting detection: ${detection.packageName}", e)
                    }
                }
                
                LogUtils.d("AutomationsViewModel", "Full scan completed: ${allDetections.size} detections saved to database")
                
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error during full scan", e)
            } finally {
                _isScanning.value = false
            }
        }
    }
    
    fun generateTestData() {
        // DISABLED: Test data generation not allowed - only real sensor data
        android.util.Log.w("AutomationsViewModel", "Test data generation DISABLED - only real sensor data allowed")
        // Toast removed - ViewModel should not show UI directly
        // Use Activity to show message if needed
        return
        /* DISABLED CODE:
        viewModelScope.launch {
            try {
                _isScanning.value = true
                LogUtils.d("AutomationsViewModel", "Generating simple test automation data...")
                
                // Test database connection first
                try {
                    val count = repository.getDetectedAutomationCount()
                    LogUtils.d("AutomationsViewModel", "Database connection OK. Current count: $count")
                } catch (e: Exception) {
                    LogUtils.e("AutomationsViewModel", "Database connection failed", e)
                    return@launch
                }
                
                // Create simple test data without evidence/events first
                val testAutomations = listOf(
                    DetectedAutomation(
                        packageName = "com.example.tasker",
                        appName = "Tasker",
                        automationType = DetectedAutomationType.BROADCAST_DRIVEN,
                        source = AutomationSource.KNOWN_AUTOMATION_APP,
                        firstDetected = java.time.LocalDateTime.now(),
                        lastDetected = java.time.LocalDateTime.now(),
                        detectionCount = 1,
                        confidenceScore = 0.85f,
                        impactScore = 0.65f,
                        staticScore = 0.9f,
                        dynamicScore = 0.7f,
                        correlationScore = 0.8f,
                        evidenceCount = 1,
                        hasManifestEvidence = true
                    ),
                    DetectedAutomation(
                        packageName = "com.example.ifttt",
                        appName = "IFTTT",
                        automationType = DetectedAutomationType.NETWORK_TRIGGERED,
                        source = AutomationSource.USAGE_STATS,
                        firstDetected = java.time.LocalDateTime.now(),
                        lastDetected = java.time.LocalDateTime.now(),
                        detectionCount = 1,
                        confidenceScore = 0.75f,
                        impactScore = 0.55f,
                        staticScore = 0.8f,
                        dynamicScore = 0.6f,
                        correlationScore = 0.7f,
                        evidenceCount = 1,
                        hasManifestEvidence = true
                    ),
                    DetectedAutomation(
                        packageName = "com.example.macrodroid",
                        appName = "MacroDroid",
                        automationType = DetectedAutomationType.ACCESSIBILITY_DRIVEN,
                        source = AutomationSource.ACCESSIBILITY_SERVICE,
                        firstDetected = java.time.LocalDateTime.now(),
                        lastDetected = java.time.LocalDateTime.now(),
                        detectionCount = 1,
                        confidenceScore = 0.92f,
                        impactScore = 0.78f,
                        staticScore = 0.95f,
                        dynamicScore = 0.85f,
                        correlationScore = 0.9f,
                        evidenceCount = 1,
                        hasManifestEvidence = true
                    )
                )
                
                // Insert each automation
                for (automation in testAutomations) {
                    try {
                        val insertedId = repository.insertDetectedAutomation(automation)
                        LogUtils.d("AutomationsViewModel", "Inserted automation with ID: $insertedId")
                    } catch (e: Exception) {
                        LogUtils.e("AutomationsViewModel", "Error inserting automation: ${automation.packageName}", e)
                    }
                }
                
                LogUtils.d("AutomationsViewModel", "Simple test data generated successfully")
                
                // Show success message
                android.widget.Toast.makeText(
                    getApplication(),
                    "Test data generated successfully! Found ${testAutomations.size} sample automations.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
                
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error generating test data", e)
            } finally {
                _isScanning.value = false
            }
        }
        */
    }
    
    fun exportAutomations() {
        viewModelScope.launch {
            try {
                // Snapshot current list
                val list: List<DetectedAutomation> = repository.getAllDetectedAutomations().first()
                // Build JSON
                val jsonArray = org.json.JSONArray()
                list.forEach { a: DetectedAutomation ->
                    val obj = org.json.JSONObject().apply {
                        put("id", a.id)
                        put("packageName", a.packageName)
                        put("appName", a.appName)
                        put("automationType", a.automationType.name)
                        put("source", a.source.name)
                        put("firstDetected", a.firstDetected.toString())
                        put("lastDetected", a.lastDetected.toString())
                        put("detectionCount", a.detectionCount)
                        put("confidenceScore", a.confidenceScore)
                        put("impactScore", a.impactScore)
                        put("staticScore", a.staticScore)
                        put("dynamicScore", a.dynamicScore)
                        put("correlationScore", a.correlationScore)
                        put("isWhitelisted", a.isWhitelisted)
                        put("isMarkedSuspicious", a.isMarkedSuspicious)
                        put("userNotes", a.userNotes)
                        put("batteryImpact", a.batteryImpact)
                        put("dataImpact", a.dataImpact)
                        put("cpuImpact", a.cpuImpact)
                        put("averageFrequencyHours", a.averageFrequencyHours)
                        put("lastRunTime", a.lastRunTime?.toString())
                        put("nextExpectedRun", a.nextExpectedRun?.toString())
                        put("evidenceCount", a.evidenceCount)
                        put("hasManifestEvidence", a.hasManifestEvidence)
                        put("hasRuntimeEvidence", a.hasRuntimeEvidence)
                        put("hasSystemCorrelation", a.hasSystemCorrelation)
                    }
                    jsonArray.put(obj)
                }
                val json = org.json.JSONObject().apply {
                    put("exportedAt", java.time.LocalDateTime.now().toString())
                    put("count", list.size)
                    put("items", jsonArray)
                }.toString(2)

                // Write to cache
                val app = getApplication<android.app.Application>()
                val dir = java.io.File(app.cacheDir, "exports").apply { mkdirs() }
                val file = java.io.File(dir, "automations-export.json")
                file.writeText(json)
                LogUtils.d("AutomationsViewModel", "Exported ${list.size} automations to ${file.absolutePath}")
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error exporting automations", e)
            }
        }
    }
    
    fun clearWhitelist() {
        viewModelScope.launch {
            try {
                repository.clearWhitelist()
                loadAutomations()
                LogUtils.d("AutomationsViewModel", "Whitelist cleared")
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error clearing whitelist", e)
            }
        }
    }
    
    fun clearTestData() {
        viewModelScope.launch {
            try {
                _isScanning.value = true
                LogUtils.d("AutomationsViewModel", "Clearing all test data...")
                
                // Clear all detected automations
                repository.clearAllDetectedAutomations()
                
                // Reload the list (should be empty now)
                loadAutomations()
                
                LogUtils.d("AutomationsViewModel", "All test data cleared successfully")
                
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error clearing test data", e)
            } finally {
                _isScanning.value = false
            }
        }
    }
    
    private fun updateSummary() {
        viewModelScope.launch {
            try {
                val summary = repository.getAutomationSummary()
                _summary.value = summary
            } catch (e: Exception) {
                LogUtils.e("AutomationsViewModel", "Error updating summary", e)
            }
        }
    }
}