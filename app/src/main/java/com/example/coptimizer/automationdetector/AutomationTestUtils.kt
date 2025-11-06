package com.example.coptimizer.automationdetector

import android.content.Context
import android.content.pm.PackageManager
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.Random
import java.util.Locale

/**
 * Developer utilities for testing and debugging automation detection
 */
class AutomationTestUtils(private val context: Context) {
    
    private val database = AppDatabase.getDatabase(context)
    private val repository = AutomationDetectionRepository(database.automationDetectionDao())
    private val detector = AutomationDetector(context, repository)
    private val scoreCalculator = AutomationScoreCalculator(context)
    
    /**
     * Generate test automation data for development and testing
     */
    suspend fun generateTestAutomations(count: Int = 5): List<DetectedAutomation> = withContext(Dispatchers.IO) {
        val testAutomations = mutableListOf<DetectedAutomation>()
        val random = Random()
        
        val testApps = listOf(
            "com.example.tasker" to "Tasker",
            "com.example.macrodroid" to "MacroDroid", 
            "com.example.ifttt" to "IFTTT",
            "com.example.automate" to "Automate",
            "com.example.routine" to "Samsung Routines",
            "com.example.bixby" to "Bixby",
            "com.example.powerautomate" to "Power Automate",
            "com.example.anydo" to "Any.do",
            "com.example.todoist" to "Todoist",
            "com.example.ticktick" to "TickTick"
        )
        
        val automationTypes = DetectedAutomationType.values()
        val sources = AutomationSource.values()
        
        for (i in 0 until count) {
            val (packageName, appName) = testApps[i % testApps.size]
            val automationType = automationTypes[random.nextInt(automationTypes.size)]
            val source = sources[random.nextInt(sources.size)]
            
            val confidence = 0.3f + random.nextFloat() * 0.6f // 0.3-0.9
            val impact = 0.2f + random.nextFloat() * 0.7f // 0.2-0.9
            val staticScore = random.nextFloat()
            val dynamicScore = random.nextFloat()
            val correlationScore = random.nextFloat()
            
            val automation = DetectedAutomation(
                packageName = packageName,
                appName = appName,
                automationType = automationType,
                source = source,
                firstDetected = LocalDateTime.now().minusDays(random.nextInt(30).toLong()),
                lastDetected = LocalDateTime.now().minusHours(random.nextInt(24).toLong()),
                detectionCount = 1 + random.nextInt(10),
                confidenceScore = confidence,
                impactScore = impact,
                staticScore = staticScore,
                dynamicScore = dynamicScore,
                correlationScore = correlationScore,
                isWhitelisted = random.nextBoolean(),
                isMarkedSuspicious = random.nextFloat() < 0.2f, // 20% chance
                userNotes = if (random.nextBoolean()) "Test automation for development" else "",
                batteryImpact = random.nextFloat(),
                dataImpact = random.nextFloat(),
                cpuImpact = random.nextFloat(),
                averageFrequencyHours = 1f + random.nextFloat() * 23f, // 1-24 hours
                lastRunTime = LocalDateTime.now().minusHours(random.nextInt(12).toLong()),
                nextExpectedRun = LocalDateTime.now().plusHours(random.nextInt(12).toLong()),
                evidenceCount = 1 + random.nextInt(5),
                hasManifestEvidence = random.nextBoolean(),
                hasRuntimeEvidence = random.nextBoolean(),
                hasSystemCorrelation = random.nextBoolean()
            )
            
            testAutomations.add(automation)
        }
        
        return@withContext testAutomations
    }
    
    /**
     * DISABLED: Insert test automation data into the database
     * Only real sensor data is allowed - test data generation disabled
     */
    suspend fun insertTestData(count: Int = 5): Unit = withContext(Dispatchers.IO) {
        android.util.Log.w("AutomationTestUtils", "insertTestData() DISABLED - only real sensor data allowed")
        throw IllegalStateException("Test data generation is disabled. Only real sensor data is allowed.")
        /* DISABLED CODE:
        try {
            val testAutomations = generateTestAutomations(count)
            
            for (automation in testAutomations) {
                // Insert automation and get the generated ID
                val insertedAutomationId = repository.insertDetectedAutomation(automation)
                LogUtils.d("AutomationTestUtils", "Inserted automation with ID: $insertedAutomationId")
                
                // Add some test evidence
                val evidenceTypes = EvidenceType.values()
                val evidenceCount = 1 + Random().nextInt(3)
                
                for (i in 0 until evidenceCount) {
                    val evidenceType = evidenceTypes[Random().nextInt(evidenceTypes.size)]
                    val evidence = AutomationEvidence(
                        automationId = insertedAutomationId.toInt(),
                        evidenceType = evidenceType,
                        title = "Test Evidence ${i + 1}",
                        description = "Generated test evidence for ${evidenceType.name}",
                        confidence = 0.5f + Random().nextFloat() * 0.4f,
                        timestamp = LocalDateTime.now().minusHours(Random().nextInt(24).toLong()),
                        metadata = "{\"test\": true, \"generated\": true}",
                        isActive = true
                    )
                    repository.insertEvidence(evidence)
                }
                
                // Add some test events
                val eventTypes = EventType.values()
                val eventCount = 1 + Random().nextInt(5)
                
                for (i in 0 until eventCount) {
                    val eventType = eventTypes[Random().nextInt(eventTypes.size)]
                    val event = AutomationEvent(
                        automationId = insertedAutomationId.toInt(),
                        eventType = eventType,
                        timestamp = LocalDateTime.now().minusHours(Random().nextInt(48).toLong()),
                        description = "Test event: ${eventType.name}",
                        impact = Random().nextFloat(),
                        metadata = "{\"test\": true, \"generated\": true}"
                    )
                    repository.insertEvent(event)
                }
            }
            
            LogUtils.d("AutomationTestUtils", "Inserted $count test automations with evidence and events")
            
        } catch (e: Exception) {
            LogUtils.e("AutomationTestUtils", "Error inserting test data", e)
            throw e
        }
        */
    }
    
    /**
     * Clear all test data from the database
     */
    suspend fun clearTestData() = withContext(Dispatchers.IO) {
        try {
            // This would require implementing a clear method in the repository
            // For now, we'll just log the action
            LogUtils.d("AutomationTestUtils", "Test data clear requested")
        } catch (e: Exception) {
            LogUtils.e("AutomationTestUtils", "Error clearing test data", e)
            throw e
        }
    }
    
    /**
     * Test the detection system with mock data
     */
    suspend fun testDetectionSystem() = withContext(Dispatchers.IO) {
        try {
            LogUtils.d("AutomationTestUtils", "Starting detection system test")
            
            // Test static analysis
            val staticDetections = detector.performStaticAnalysis()
            LogUtils.d("AutomationTestUtils", "Static analysis found ${staticDetections.size} potential automations")
            
            // Test dynamic analysis
            val dynamicDetections = detector.performDynamicAnalysis()
            LogUtils.d("AutomationTestUtils", "Dynamic analysis found ${dynamicDetections.size} potential automations")
            
            // Test known app detection
            val knownDetections = detector.detectKnownAutomationApps()
            LogUtils.d("AutomationTestUtils", "Known app detection found ${knownDetections.size} automations")
            
            // Test service detection
            val serviceDetections = detector.detectAccessibilityAndNotificationServices()
            LogUtils.d("AutomationTestUtils", "Service detection found ${serviceDetections.size} automations")
            
            LogUtils.d("AutomationTestUtils", "Detection system test completed")
            
        } catch (e: Exception) {
            LogUtils.e("AutomationTestUtils", "Error testing detection system", e)
            throw e
        }
    }
    
    /**
     * Test the scoring system
     */
    suspend fun testScoringSystem() = withContext(Dispatchers.IO) {
        try {
            LogUtils.d("AutomationTestUtils", "Starting scoring system test")
            
            val testAutomation = generateTestAutomations(1).first()
            val testEvidence = listOf(
                AutomationEvidence(
                    automationId = testAutomation.id,
                    evidenceType = EvidenceType.MANIFEST_RECEIVER,
                    title = "Test Evidence",
                    description = "Test evidence for scoring",
                    confidence = 0.8f,
                    timestamp = LocalDateTime.now(),
                    isActive = true
                )
            )
            
            val testEvents = listOf(
                AutomationEvent(
                    automationId = testAutomation.id,
                    eventType = EventType.RUN_DETECTED,
                    timestamp = LocalDateTime.now(),
                    description = "Test event",
                    impact = 0.6f
                )
            )
            
            // Test confidence scoring
            val confidenceScore = scoreCalculator.calculateConfidenceScore(testAutomation, testEvidence)
            LogUtils.d("AutomationTestUtils", "Confidence score: $confidenceScore")
            
            // Test impact scoring
            val impactScore = scoreCalculator.calculateImpactScore(testAutomation, testEvents)
            LogUtils.d("AutomationTestUtils", "Impact score: $impactScore")
            
            // Test risk scoring
            val riskScore = scoreCalculator.calculateRiskScore(testAutomation)
            LogUtils.d("AutomationTestUtils", "Risk score: $riskScore")
            
            LogUtils.d("AutomationTestUtils", "Scoring system test completed")
            
        } catch (e: Exception) {
            LogUtils.e("AutomationTestUtils", "Error testing scoring system", e)
            throw e
        }
    }
    
    /**
     * Generate a test report
     */
    suspend fun generateTestReport(): String = withContext(Dispatchers.IO) {
        try {
            val summary = repository.getAutomationSummary()
            val typeStats = repository.getAutomationTypeStats()
            val sourceStats = repository.getAutomationSourceStats()
            
            val report = StringBuilder()
            report.appendLine("=== Automation Detection Test Report ===")
            report.appendLine("Generated: ${LocalDateTime.now()}")
            report.appendLine()
            
            report.appendLine("Summary:")
            report.appendLine("- Total Automations: ${summary.totalAutomations}")
            report.appendLine("- Active Automations: ${summary.activeAutomations}")
            report.appendLine("- Whitelisted: ${summary.whitelistedAutomations}")
            report.appendLine("- Average Confidence: ${String.format(Locale.US, "%.2f", summary.averageConfidence * 100)}%")
            report.appendLine("- Average Impact: ${String.format(Locale.US, "%.2f", summary.averageImpact * 100)}%")
            report.appendLine()
            
            report.appendLine("Type Distribution:")
            for (stat in typeStats) {
                report.appendLine("- ${stat.automationType}: ${stat.count}")
            }
            report.appendLine()
            
            report.appendLine("Source Distribution:")
            for (stat in sourceStats) {
                report.appendLine("- ${stat.source}: ${stat.count}")
            }
            
            return@withContext report.toString()
            
        } catch (e: Exception) {
            LogUtils.e("AutomationTestUtils", "Error generating test report", e)
            return@withContext "Error generating test report: ${e.message}"
        }
    }
    
    /**
     * Check if developer mode is enabled
     */
    fun isDeveloperModeEnabled(): Boolean {
        val prefs = context.getSharedPreferences("automation_settings", Context.MODE_PRIVATE)
        return prefs.getBoolean("developer_mode_enabled", false)
    }
    
    /**
     * Enable/disable developer mode
     */
    fun setDeveloperMode(enabled: Boolean) {
        val prefs = context.getSharedPreferences("automation_settings", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("developer_mode_enabled", enabled).apply()
        LogUtils.d("AutomationTestUtils", "Developer mode ${if (enabled) "enabled" else "disabled"}")
    }
}
