package com.example.coptimizer.automationdetector

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
interface AutomationDetectionDao {
    
    // DetectedAutomation operations
    @Query("SELECT * FROM detected_automations ORDER BY impactScore DESC, confidenceScore DESC")
    fun getAllDetectedAutomations(): Flow<List<DetectedAutomation>>
    
    @Query("SELECT * FROM detected_automations WHERE id = :automationId")
    suspend fun getDetectedAutomationById(automationId: Int): DetectedAutomation?
    
    @Query("SELECT * FROM detected_automations WHERE packageName = :packageName")
    suspend fun getDetectedAutomationByPackage(packageName: String): DetectedAutomation?
    
    @Query("SELECT * FROM detected_automations WHERE isWhitelisted = 0 ORDER BY impactScore DESC")
    fun getActiveDetectedAutomations(): Flow<List<DetectedAutomation>>
    
    @Query("SELECT * FROM detected_automations WHERE isMarkedSuspicious = 1 ORDER BY impactScore DESC")
    fun getSuspiciousAutomations(): Flow<List<DetectedAutomation>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetectedAutomation(automation: DetectedAutomation): Long
    
    @Update
    suspend fun updateDetectedAutomation(automation: DetectedAutomation)
    
    @Delete
    suspend fun deleteDetectedAutomation(automation: DetectedAutomation)
    
    @Query("UPDATE detected_automations SET isWhitelisted = :isWhitelisted WHERE id = :automationId")
    suspend fun updateWhitelistStatus(automationId: Int, isWhitelisted: Boolean)
    
    @Query("UPDATE detected_automations SET isMarkedSuspicious = :isSuspicious WHERE id = :automationId")
    suspend fun updateSuspiciousStatus(automationId: Int, isSuspicious: Boolean)
    
    @Query("UPDATE detected_automations SET userNotes = :notes WHERE id = :automationId")
    suspend fun updateUserNotes(automationId: Int, notes: String)
    
    @Query("UPDATE detected_automations SET isWhitelisted = 0")
    suspend fun clearWhitelist()
    
    @Query("DELETE FROM detected_automations")
    suspend fun clearAllDetectedAutomations()
    
    @Query("UPDATE detected_automations SET lastDetected = :timestamp, detectionCount = detectionCount + 1 WHERE id = :automationId")
    suspend fun updateLastDetection(automationId: Int, timestamp: LocalDateTime)
    
    @Query("SELECT COUNT(*) FROM detected_automations")
    suspend fun getDetectedAutomationCount(): Int
    
    @Query("SELECT COUNT(*) FROM detected_automations WHERE isWhitelisted = 0")
    suspend fun getActiveAutomationCount(): Int
    
    // AutomationEvidence operations
    @Query("SELECT * FROM automation_evidence WHERE automationId = :automationId ORDER BY confidence DESC, timestamp DESC")
    fun getEvidenceForAutomation(automationId: Int): Flow<List<AutomationEvidence>>
    
    @Query("SELECT * FROM automation_evidence WHERE automationId = :automationId AND isActive = 1 ORDER BY confidence DESC")
    suspend fun getActiveEvidenceForAutomation(automationId: Int): List<AutomationEvidence>
    
    @Insert
    suspend fun insertEvidence(evidence: AutomationEvidence): Long
    
    @Update
    suspend fun updateEvidence(evidence: AutomationEvidence)
    
    @Delete
    suspend fun deleteEvidence(evidence: AutomationEvidence)
    
    @Query("UPDATE automation_evidence SET isActive = 0 WHERE automationId = :automationId")
    suspend fun deactivateEvidenceForAutomation(automationId: Int)
    
    @Query("SELECT COUNT(*) FROM automation_evidence WHERE automationId = :automationId AND isActive = 1")
    suspend fun getActiveEvidenceCount(automationId: Int): Int
    
    // AutomationEvent operations
    @Query("SELECT * FROM automation_events WHERE automationId = :automationId ORDER BY timestamp DESC")
    fun getEventsForAutomation(automationId: Int): Flow<List<AutomationEvent>>
    
    @Query("SELECT * FROM automation_events WHERE automationId = :automationId AND timestamp >= :startTime ORDER BY timestamp DESC")
    fun getEventsForAutomationSince(automationId: Int, startTime: LocalDateTime): Flow<List<AutomationEvent>>
    
    @Insert
    suspend fun insertEvent(event: AutomationEvent): Long
    
    @Query("SELECT * FROM automation_events WHERE eventType = :eventType AND timestamp >= :startTime ORDER BY timestamp DESC")
    fun getEventsByType(eventType: EventType, startTime: LocalDateTime): Flow<List<AutomationEvent>>
    
    @Query("SELECT COUNT(*) FROM automation_events WHERE automationId = :automationId")
    suspend fun getEventCountForAutomation(automationId: Int): Int
    
    // Statistics and analytics
    @Query("SELECT automationType, COUNT(*) as count FROM detected_automations GROUP BY automationType")
    suspend fun getAutomationTypeStats(): List<AutomationTypeCount>
    
    @Query("SELECT source, COUNT(*) as count FROM detected_automations GROUP BY source")
    suspend fun getAutomationSourceStats(): List<AutomationSourceCount>
    
    @Query("SELECT AVG(confidenceScore) FROM detected_automations")
    suspend fun getAverageConfidence(): Float?
    
    @Query("SELECT AVG(impactScore) FROM detected_automations")
    suspend fun getAverageImpact(): Float?
    
    // Cleanup operations
    @Query("DELETE FROM automation_events WHERE timestamp < :cutoffTime")
    suspend fun deleteOldEvents(cutoffTime: LocalDateTime)
    
    @Query("DELETE FROM automation_evidence WHERE timestamp < :cutoffTime AND isActive = 0")
    suspend fun deleteOldInactiveEvidence(cutoffTime: LocalDateTime)
}

data class AutomationTypeCount(
    val automationType: DetectedAutomationType,
    val count: Int
)

data class AutomationSourceCount(
    val source: AutomationSource,
    val count: Int
)
