package com.example.coptimizer.automationdetector

import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

/**
 * Repository for managing detected automations and their evidence
 */
class AutomationDetectionRepository(
    private val dao: AutomationDetectionDao
) {
    
    // DetectedAutomation operations
    fun getAllDetectedAutomations(): Flow<List<DetectedAutomation>> {
        return dao.getAllDetectedAutomations()
    }
    
    suspend fun getDetectedAutomationById(id: Int): DetectedAutomation? {
        return dao.getDetectedAutomationById(id)
    }
    
    suspend fun getDetectedAutomationByPackage(packageName: String): DetectedAutomation? {
        return dao.getDetectedAutomationByPackage(packageName)
    }
    
    fun getActiveDetectedAutomations(): Flow<List<DetectedAutomation>> {
        return dao.getActiveDetectedAutomations()
    }
    
    fun getSuspiciousAutomations(): Flow<List<DetectedAutomation>> {
        return dao.getSuspiciousAutomations()
    }
    
    suspend fun insertDetectedAutomation(automation: DetectedAutomation): Long {
        return dao.insertDetectedAutomation(automation)
    }
    
    suspend fun updateDetectedAutomation(automation: DetectedAutomation) {
        dao.updateDetectedAutomation(automation)
    }
    
    suspend fun deleteDetectedAutomation(automation: DetectedAutomation) {
        dao.deleteDetectedAutomation(automation)
    }
    
    suspend fun updateWhitelistStatus(automationId: Int, isWhitelisted: Boolean) {
        dao.updateWhitelistStatus(automationId, isWhitelisted)
    }
    
    suspend fun updateSuspiciousStatus(automationId: Int, isSuspicious: Boolean) {
        dao.updateSuspiciousStatus(automationId, isSuspicious)
    }
    
    suspend fun updateUserNotes(automationId: Int, notes: String) {
        dao.updateUserNotes(automationId, notes)
    }
    
    suspend fun updateLastDetection(automationId: Int, timestamp: LocalDateTime) {
        dao.updateLastDetection(automationId, timestamp)
    }
    
    suspend fun getDetectedAutomationCount(): Int {
        return dao.getDetectedAutomationCount()
    }
    
    suspend fun getActiveAutomationCount(): Int {
        return dao.getActiveAutomationCount()
    }
    
    // AutomationEvidence operations
    fun getEvidenceForAutomation(automationId: Int): Flow<List<AutomationEvidence>> {
        return dao.getEvidenceForAutomation(automationId)
    }
    
    suspend fun getActiveEvidenceForAutomation(automationId: Int): List<AutomationEvidence> {
        return dao.getActiveEvidenceForAutomation(automationId)
    }
    
    suspend fun insertEvidence(evidence: AutomationEvidence): Long {
        return dao.insertEvidence(evidence)
    }
    
    suspend fun updateEvidence(evidence: AutomationEvidence) {
        dao.updateEvidence(evidence)
    }
    
    suspend fun deleteEvidence(evidence: AutomationEvidence) {
        dao.deleteEvidence(evidence)
    }
    
    suspend fun deactivateEvidenceForAutomation(automationId: Int) {
        dao.deactivateEvidenceForAutomation(automationId)
    }
    
    suspend fun getActiveEvidenceCount(automationId: Int): Int {
        return dao.getActiveEvidenceCount(automationId)
    }
    
    // AutomationEvent operations
    fun getEventsForAutomation(automationId: Int): Flow<List<AutomationEvent>> {
        return dao.getEventsForAutomation(automationId)
    }
    
    fun getEventsForAutomationSince(automationId: Int, startTime: LocalDateTime): Flow<List<AutomationEvent>> {
        return dao.getEventsForAutomationSince(automationId, startTime)
    }
    
    suspend fun insertEvent(event: AutomationEvent): Long {
        return dao.insertEvent(event)
    }
    
    fun getEventsByType(eventType: EventType, startTime: LocalDateTime): Flow<List<AutomationEvent>> {
        return dao.getEventsByType(eventType, startTime)
    }
    
    suspend fun getEventCountForAutomation(automationId: Int): Int {
        return dao.getEventCountForAutomation(automationId)
    }
    
    // Statistics and analytics
    suspend fun getAutomationTypeStats(): List<AutomationTypeCount> {
        return dao.getAutomationTypeStats()
    }
    
    suspend fun getAutomationSourceStats(): List<AutomationSourceCount> {
        return dao.getAutomationSourceStats()
    }
    
    suspend fun getAverageConfidence(): Float? {
        return dao.getAverageConfidence()
    }
    
    suspend fun getAverageImpact(): Float? {
        return dao.getAverageImpact()
    }
    
    // Cleanup operations
    suspend fun deleteOldEvents(cutoffTime: LocalDateTime) {
        dao.deleteOldEvents(cutoffTime)
    }
    
    suspend fun deleteOldInactiveEvidence(cutoffTime: LocalDateTime) {
        dao.deleteOldInactiveEvidence(cutoffTime)
    }
    
    // Complex operations
    suspend fun insertOrUpdateDetectedAutomation(automation: DetectedAutomation) {
        val existing = getDetectedAutomationByPackage(automation.packageName)
        
        if (existing == null) {
            insertDetectedAutomation(automation)
        } else {
            // Merge with existing automation
            val merged = existing.copy(
                confidenceScore = maxOf(existing.confidenceScore, automation.confidenceScore),
                impactScore = maxOf(existing.impactScore, automation.impactScore),
                staticScore = maxOf(existing.staticScore, automation.staticScore),
                dynamicScore = maxOf(existing.dynamicScore, automation.dynamicScore),
                correlationScore = maxOf(existing.correlationScore, automation.correlationScore),
                hasManifestEvidence = existing.hasManifestEvidence || automation.hasManifestEvidence,
                hasRuntimeEvidence = existing.hasRuntimeEvidence || automation.hasRuntimeEvidence,
                hasSystemCorrelation = existing.hasSystemCorrelation || automation.hasSystemCorrelation,
                evidenceCount = existing.evidenceCount + automation.evidenceCount,
                detectionCount = existing.detectionCount + 1,
                lastDetected = maxOf(existing.lastDetected, automation.lastDetected),
                averageFrequencyHours = if (automation.averageFrequencyHours > 0) {
                    (existing.averageFrequencyHours + automation.averageFrequencyHours) / 2
                } else existing.averageFrequencyHours
            )
            updateDetectedAutomation(merged)
        }
    }
    
    suspend fun addEvidenceToAutomation(
        automationId: Int,
        evidenceType: EvidenceType,
        title: String,
        description: String,
        confidence: Float,
        metadata: String = ""
    ) {
        val evidence = AutomationEvidence(
            automationId = automationId,
            evidenceType = evidenceType,
            title = title,
            description = description,
            confidence = confidence,
            timestamp = LocalDateTime.now(),
            metadata = metadata
        )
        insertEvidence(evidence)
        
        // Update evidence count
        val automation = getDetectedAutomationById(automationId)
        if (automation != null) {
            val updated = automation.copy(
                evidenceCount = automation.evidenceCount + 1
            )
            updateDetectedAutomation(updated)
        }
    }
    
    suspend fun addEventToAutomation(
        automationId: Int,
        eventType: EventType,
        description: String,
        impact: Float = 0f,
        metadata: String = ""
    ) {
        val event = AutomationEvent(
            automationId = automationId,
            eventType = eventType,
            timestamp = LocalDateTime.now(),
            description = description,
            impact = impact,
            metadata = metadata
        )
        insertEvent(event)
    }
    
    suspend fun getAutomationSummary(): AutomationSummary {
        val totalCount = getDetectedAutomationCount()
        val activeCount = getActiveAutomationCount()
        val avgConfidence = getAverageConfidence() ?: 0f
        val avgImpact = getAverageImpact() ?: 0f
        
        return AutomationSummary(
            totalAutomations = totalCount,
            activeAutomations = activeCount,
            whitelistedAutomations = totalCount - activeCount,
            averageConfidence = avgConfidence,
            averageImpact = avgImpact
        )
    }
    
    suspend fun clearWhitelist() {
        dao.clearWhitelist()
    }
    
    suspend fun clearAllDetectedAutomations() {
        dao.clearAllDetectedAutomations()
    }
}

data class AutomationSummary(
    val totalAutomations: Int,
    val activeAutomations: Int,
    val whitelistedAutomations: Int,
    val averageConfidence: Float,
    val averageImpact: Float
)
