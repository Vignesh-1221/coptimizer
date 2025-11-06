package com.example.coptimizer.automationdetector

import android.content.Context
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Debug
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * Calculates confidence and impact scores for detected automations
 */
class AutomationScoreCalculator(private val context: Context) {
    
    private val packageManager = context.packageManager
    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    
    /**
     * Calculate comprehensive confidence score for an automation
     */
    suspend fun calculateConfidenceScore(
        automation: DetectedAutomation,
        evidence: List<AutomationEvidence>
    ): Float = withContext(Dispatchers.IO) {
        
        var totalScore = 0f
        var weightSum = 0f
        
        // Static evidence weight: 30%
        val staticWeight = 0.3f
        totalScore += automation.staticScore * staticWeight
        weightSum += staticWeight
        
        // Dynamic evidence weight: 40%
        val dynamicWeight = 0.4f
        totalScore += automation.dynamicScore * dynamicWeight
        weightSum += dynamicWeight
        
        // Correlation evidence weight: 20%
        val correlationWeight = 0.2f
        totalScore += automation.correlationScore * correlationWeight
        weightSum += correlationWeight
        
        // Evidence quality weight: 10%
        val evidenceWeight = 0.1f
        val evidenceQuality = calculateEvidenceQuality(evidence)
        totalScore += evidenceQuality * evidenceWeight
        weightSum += evidenceWeight
        
        // Apply time decay for older detections
        val timeDecay = calculateTimeDecay(automation.firstDetected)
        totalScore *= timeDecay
        
        // Normalize by weight sum
        val finalScore = if (weightSum > 0) totalScore / weightSum else 0f
        
        return@withContext minOf(finalScore, 1.0f)
    }
    
    /**
     * Calculate impact score based on resource usage
     */
    suspend fun calculateImpactScore(
        automation: DetectedAutomation,
        events: List<AutomationEvent>
    ): Float = withContext(Dispatchers.IO) {
        
        var totalImpact = 0f
        var impactCount = 0
        
        // Battery impact (40% weight)
        val batteryImpact = calculateBatteryImpact(automation, events)
        totalImpact += batteryImpact * 0.4f
        impactCount++
        
        // Data impact (30% weight)
        val dataImpact = calculateDataImpact(automation, events)
        totalImpact += dataImpact * 0.3f
        impactCount++
        
        // CPU impact (30% weight)
        val cpuImpact = calculateCpuImpact(automation, events)
        totalImpact += cpuImpact * 0.3f
        impactCount++
        
        // Frequency multiplier (more frequent = higher impact)
        val frequencyMultiplier = calculateFrequencyMultiplier(automation)
        totalImpact *= frequencyMultiplier
        
        return@withContext minOf(totalImpact, 1.0f)
    }
    
    /**
     * Calculate evidence quality score
     */
    private fun calculateEvidenceQuality(evidence: List<AutomationEvidence>): Float {
        if (evidence.isEmpty()) return 0f
        
        var totalQuality = 0f
        var count = 0
        
        for (ev in evidence) {
            if (ev.isActive) {
                val quality = when (ev.evidenceType) {
                    EvidenceType.MANIFEST_RECEIVER -> 0.9f
                    EvidenceType.MANIFEST_SERVICE -> 0.8f
                    EvidenceType.MANIFEST_PERMISSION -> 0.7f
                    EvidenceType.USAGE_PATTERN -> 0.8f
                    EvidenceType.NETWORK_PATTERN -> 0.7f
                    EvidenceType.CPU_PATTERN -> 0.6f
                    EvidenceType.SETTING_CHANGE -> 0.9f
                    EvidenceType.PROCESS_ACTIVITY -> 0.5f
                    EvidenceType.KNOWN_APP -> 0.95f
                    EvidenceType.ACCESSIBILITY_SERVICE -> 0.9f
                    EvidenceType.NOTIFICATION_LISTENER -> 0.8f
                    EvidenceType.BATTERY_IMPACT -> 0.7f
                    EvidenceType.DATA_USAGE -> 0.6f
                    EvidenceType.TIME_CORRELATION -> 0.5f
                    EvidenceType.SYSTEM_EVENT -> 0.6f
                }
                
                totalQuality += quality * ev.confidence
                count++
            }
        }
        
        return if (count > 0) totalQuality / count else 0f
    }
    
    /**
     * Calculate time decay factor for older detections
     */
    private fun calculateTimeDecay(firstDetected: LocalDateTime): Float {
        val daysSinceDetection = ChronoUnit.DAYS.between(firstDetected, LocalDateTime.now())
        
        return when {
            daysSinceDetection < 1 -> 1.0f
            daysSinceDetection < 7 -> 0.9f
            daysSinceDetection < 30 -> 0.8f
            daysSinceDetection < 90 -> 0.7f
            else -> 0.6f
        }
    }
    
    /**
     * Calculate battery impact score
     */
    private suspend fun calculateBatteryImpact(
        automation: DetectedAutomation,
        events: List<AutomationEvent>
    ): Float {
        
        // Get battery-related events
        val batteryEvents = events.filter { 
            it.eventType == EventType.BATTERY_IMPACT || 
            it.eventType == EventType.RUN_DETECTED 
        }
        
        if (batteryEvents.isEmpty()) {
            // Estimate based on automation type
            return estimateBatteryImpactByType(automation.automationType)
        }
        
        // Calculate average battery impact from events
        val totalImpact = batteryEvents.sumOf { it.impact.toDouble() }
        val averageImpact = if (batteryEvents.isNotEmpty()) {
            totalImpact / batteryEvents.size
        } else 0.0
        
        // Normalize to 0-1 range
        return minOf(averageImpact.toFloat(), 1.0f)
    }
    
    /**
     * Calculate data impact score
     */
    private suspend fun calculateDataImpact(
        automation: DetectedAutomation,
        events: List<AutomationEvent>
    ): Float {
        
        val dataEvents = events.filter { 
            it.eventType == EventType.DATA_USAGE || 
            it.eventType == EventType.NETWORK_ACTIVITY 
        }
        
        if (dataEvents.isEmpty()) {
            return estimateDataImpactByType(automation.automationType)
        }
        
        val totalImpact = dataEvents.sumOf { it.impact.toDouble() }
        val averageImpact = if (dataEvents.isNotEmpty()) {
            totalImpact / dataEvents.size
        } else 0.0
        
        return minOf(averageImpact.toFloat(), 1.0f)
    }
    
    /**
     * Calculate CPU impact score
     */
    private suspend fun calculateCpuImpact(
        automation: DetectedAutomation,
        events: List<AutomationEvent>
    ): Float {
        
        val cpuEvents = events.filter { 
            it.eventType == EventType.CPU_SPIKE || 
            it.eventType == EventType.RUN_DETECTED 
        }
        
        if (cpuEvents.isEmpty()) {
            return estimateCpuImpactByType(automation.automationType)
        }
        
        val totalImpact = cpuEvents.sumOf { it.impact.toDouble() }
        val averageImpact = if (cpuEvents.isNotEmpty()) {
            totalImpact / cpuEvents.size
        } else 0.0
        
        return minOf(averageImpact.toFloat(), 1.0f)
    }
    
    /**
     * Calculate frequency multiplier for impact scoring
     */
    private fun calculateFrequencyMultiplier(automation: DetectedAutomation): Float {
        val frequencyHours = automation.averageFrequencyHours
        
        return when {
            frequencyHours <= 0 -> 1.0f
            frequencyHours < 1 -> 1.5f // Very frequent
            frequencyHours < 6 -> 1.2f // Frequent
            frequencyHours < 24 -> 1.0f // Daily
            frequencyHours < 168 -> 0.8f // Weekly
            else -> 0.6f // Less frequent
        }
    }
    
    /**
     * Estimate battery impact by automation type
     */
    private fun estimateBatteryImpactByType(type: DetectedAutomationType): Float {
        return when (type) {
            DetectedAutomationType.BATTERY_OPTIMIZATION -> 0.3f
            DetectedAutomationType.SCHEDULED_SYNC -> 0.6f
            DetectedAutomationType.BROADCAST_DRIVEN -> 0.4f
            DetectedAutomationType.NETWORK_TRIGGERED -> 0.7f
            DetectedAutomationType.ACCESSIBILITY_DRIVEN -> 0.8f
            DetectedAutomationType.NOTIFICATION_DRIVEN -> 0.5f
            DetectedAutomationType.SETTINGS_AUTOMATION -> 0.2f
            DetectedAutomationType.LOCATION_BASED -> 0.9f
            DetectedAutomationType.TIME_BASED -> 0.4f
            DetectedAutomationType.DATA_SAVER -> 0.3f
            DetectedAutomationType.PERFORMANCE_MONITOR -> 0.5f
            DetectedAutomationType.UNKNOWN -> 0.5f
            DetectedAutomationType.INFERRED -> 0.3f
        }
    }
    
    /**
     * Estimate data impact by automation type
     */
    private fun estimateDataImpactByType(type: DetectedAutomationType): Float {
        return when (type) {
            DetectedAutomationType.DATA_SAVER -> 0.2f
            DetectedAutomationType.SCHEDULED_SYNC -> 0.8f
            DetectedAutomationType.NETWORK_TRIGGERED -> 0.7f
            DetectedAutomationType.LOCATION_BASED -> 0.6f
            DetectedAutomationType.BROADCAST_DRIVEN -> 0.3f
            DetectedAutomationType.ACCESSIBILITY_DRIVEN -> 0.2f
            DetectedAutomationType.NOTIFICATION_DRIVEN -> 0.4f
            DetectedAutomationType.SETTINGS_AUTOMATION -> 0.1f
            DetectedAutomationType.TIME_BASED -> 0.3f
            DetectedAutomationType.BATTERY_OPTIMIZATION -> 0.2f
            DetectedAutomationType.PERFORMANCE_MONITOR -> 0.3f
            DetectedAutomationType.UNKNOWN -> 0.4f
            DetectedAutomationType.INFERRED -> 0.3f
        }
    }
    
    /**
     * Estimate CPU impact by automation type
     */
    private fun estimateCpuImpactByType(type: DetectedAutomationType): Float {
        return when (type) {
            DetectedAutomationType.PERFORMANCE_MONITOR -> 0.7f
            DetectedAutomationType.ACCESSIBILITY_DRIVEN -> 0.8f
            DetectedAutomationType.SCHEDULED_SYNC -> 0.6f
            DetectedAutomationType.BROADCAST_DRIVEN -> 0.4f
            DetectedAutomationType.NETWORK_TRIGGERED -> 0.5f
            DetectedAutomationType.NOTIFICATION_DRIVEN -> 0.3f
            DetectedAutomationType.SETTINGS_AUTOMATION -> 0.2f
            DetectedAutomationType.LOCATION_BASED -> 0.6f
            DetectedAutomationType.TIME_BASED -> 0.3f
            DetectedAutomationType.BATTERY_OPTIMIZATION -> 0.3f
            DetectedAutomationType.DATA_SAVER -> 0.2f
            DetectedAutomationType.UNKNOWN -> 0.4f
            DetectedAutomationType.INFERRED -> 0.3f
        }
    }
    
    /**
     * Calculate risk score for an automation
     */
    fun calculateRiskScore(automation: DetectedAutomation): Float {
        var riskScore = 0f
        
        // High impact = higher risk
        riskScore += automation.impactScore * 0.4f
        
        // High frequency = higher risk
        val frequencyRisk = when {
            automation.averageFrequencyHours < 1 -> 0.8f
            automation.averageFrequencyHours < 6 -> 0.6f
            automation.averageFrequencyHours < 24 -> 0.4f
            else -> 0.2f
        }
        riskScore += frequencyRisk * 0.3f
        
        // Unknown type = higher risk
        val typeRisk = when (automation.automationType) {
            DetectedAutomationType.UNKNOWN -> 0.8f
            DetectedAutomationType.INFERRED -> 0.6f
            DetectedAutomationType.ACCESSIBILITY_DRIVEN -> 0.7f
            DetectedAutomationType.LOCATION_BASED -> 0.6f
            else -> 0.3f
        }
        riskScore += typeRisk * 0.3f
        
        return minOf(riskScore, 1.0f)
    }
    
    /**
     * Get confidence breakdown for UI display
     */
    fun getConfidenceBreakdown(automation: DetectedAutomation): Map<String, Float> {
        return mapOf(
            "Static Evidence" to automation.staticScore,
            "Dynamic Behavior" to automation.dynamicScore,
            "System Correlation" to automation.correlationScore,
            "Overall Confidence" to automation.confidenceScore
        )
    }
    
    /**
     * Get impact breakdown for UI display
     */
    fun getImpactBreakdown(automation: DetectedAutomation): Map<String, Float> {
        return mapOf(
            "Battery Impact" to automation.batteryImpact,
            "Data Usage" to automation.dataImpact,
            "CPU Usage" to automation.cpuImpact,
            "Overall Impact" to automation.impactScore
        )
    }
}
