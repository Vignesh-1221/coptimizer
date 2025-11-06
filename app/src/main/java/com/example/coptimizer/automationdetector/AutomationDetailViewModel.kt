package com.example.coptimizer.automationdetector

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * ViewModel for the Automation Detail screen
 */
class AutomationDetailViewModel(application: Application) : AndroidViewModel(application) {
    
    private val context = application.applicationContext
    private val database = AppDatabase.getDatabase(context)
    private val repository = AutomationDetectionRepository(database.automationDetectionDao())
    private val scoreCalculator = AutomationScoreCalculator(context)
    
    private val _automation = MutableLiveData<DetectedAutomation?>()
    val automation: LiveData<DetectedAutomation?> = _automation
    
    private val _evidence = MutableLiveData<List<AutomationEvidence>>()
    val evidence: LiveData<List<AutomationEvidence>> = _evidence
    
    private val _events = MutableLiveData<List<AutomationEvent>>()
    val events: LiveData<List<AutomationEvent>> = _events
    
    private val _confidenceBreakdown = MutableLiveData<Map<String, Float>>()
    val confidenceBreakdown: LiveData<Map<String, Float>> = _confidenceBreakdown
    
    private val _impactBreakdown = MutableLiveData<Map<String, Float>>()
    val impactBreakdown: LiveData<Map<String, Float>> = _impactBreakdown
    
    private var currentAutomationId: Int = -1
    
    /**
     * Load automation details
     */
    fun loadAutomation(automationId: Int) {
        currentAutomationId = automationId
        
        viewModelScope.launch {
            try {
                // Load automation
                val automation = repository.getDetectedAutomationById(automationId)
                _automation.value = automation
                
                if (automation != null) {
                    // Load evidence
                    repository.getEvidenceForAutomation(automationId).collect { evidenceList ->
                        _evidence.value = evidenceList
                    }
                    
                    // Load events
                    repository.getEventsForAutomation(automationId).collect { eventsList ->
                        _events.value = eventsList
                    }
                }
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailViewModel", "Failed to load automation", e)
            }
        }
    }
    
    /**
     * Load confidence breakdown
     */
    fun loadConfidenceBreakdown(automation: DetectedAutomation) {
        viewModelScope.launch {
            try {
                val evidence = repository.getActiveEvidenceForAutomation(automation.id)
                val breakdown = scoreCalculator.getConfidenceBreakdown(automation)
                _confidenceBreakdown.value = breakdown
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailViewModel", "Failed to load confidence breakdown", e)
            }
        }
    }
    
    /**
     * Load impact breakdown
     */
    fun loadImpactBreakdown(automation: DetectedAutomation) {
        viewModelScope.launch {
            try {
                val events = _events.value ?: emptyList()
                val breakdown = scoreCalculator.getImpactBreakdown(automation)
                _impactBreakdown.value = breakdown
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailViewModel", "Failed to load impact breakdown", e)
            }
        }
    }
    
    /**
     * Update whitelist status
     */
    fun updateWhitelistStatus(automationId: Int, isWhitelisted: Boolean) {
        viewModelScope.launch {
            try {
                repository.updateWhitelistStatus(automationId, isWhitelisted)
                
                // Add event
                val eventType = if (isWhitelisted) EventType.WHITELISTED else EventType.USER_ACTION
                val description = if (isWhitelisted) "Automation whitelisted by user" else "Automation removed from whitelist"
                repository.addEventToAutomation(automationId, eventType, description)
                
                // Refresh automation
                loadAutomation(automationId)
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailViewModel", "Failed to update whitelist status", e)
                throw e
            }
        }
    }
    
    /**
     * Update suspicious status
     */
    fun updateSuspiciousStatus(automationId: Int, isSuspicious: Boolean) {
        viewModelScope.launch {
            try {
                repository.updateSuspiciousStatus(automationId, isSuspicious)
                
                // Add event
                val eventType = if (isSuspicious) EventType.MARKED_SUSPICIOUS else EventType.USER_ACTION
                val description = if (isSuspicious) "Automation marked as suspicious" else "Automation marked as benign"
                repository.addEventToAutomation(automationId, eventType, description)
                
                // Refresh automation
                loadAutomation(automationId)
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailViewModel", "Failed to update suspicious status", e)
                throw e
            }
        }
    }
    
    /**
     * Update user notes
     */
    fun updateUserNotes(automationId: Int, notes: String) {
        viewModelScope.launch {
            try {
                repository.updateUserNotes(automationId, notes)
                
                // Add event
                val description = if (notes.isNotEmpty()) "User notes added/updated" else "User notes cleared"
                repository.addEventToAutomation(automationId, EventType.USER_ACTION, description)
                
                // Refresh automation
                loadAutomation(automationId)
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailViewModel", "Failed to update user notes", e)
                throw e
            }
        }
    }
    
    /**
     * Delete automation
     */
    fun deleteAutomation() {
        viewModelScope.launch {
            try {
                val automation = _automation.value
                if (automation != null) {
                    repository.deleteDetectedAutomation(automation)
                    LogUtils.d("AutomationDetailViewModel", "Automation deleted: ${automation.packageName}")
                }
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailViewModel", "Failed to delete automation", e)
                throw e
            }
        }
    }
    
    /**
     * Export automation details
     */
    suspend fun exportAutomation() {
        try {
            val automation = _automation.value
            val evidence = _evidence.value ?: emptyList()
            val events = _events.value ?: emptyList()
            
            if (automation == null) {
                throw IllegalStateException("No automation to export")
            }
            
            val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
            val fileName = "automation_${automation.packageName}_$timestamp.csv"
            
            val file = File(context.getExternalFilesDir(null), fileName)
            val writer = FileWriter(file)
            
            // Write automation details
            writer.appendLine("Automation Export")
            writer.appendLine("=================")
            writer.appendLine("Package Name: ${automation.packageName}")
            writer.appendLine("App Name: ${automation.appName}")
            writer.appendLine("Type: ${automation.automationType}")
            writer.appendLine("Source: ${automation.source}")
            writer.appendLine("Confidence: ${automation.confidenceScore}")
            writer.appendLine("Impact: ${automation.impactScore}")
            writer.appendLine("First Detected: ${automation.firstDetected}")
            writer.appendLine("Last Detected: ${automation.lastDetected}")
            writer.appendLine("Evidence Count: ${automation.evidenceCount}")
            writer.appendLine("Whitelisted: ${automation.isWhitelisted}")
            writer.appendLine("Suspicious: ${automation.isMarkedSuspicious}")
            writer.appendLine("User Notes: ${automation.userNotes}")
            writer.appendLine("")
            
            // Write evidence
            writer.appendLine("Evidence")
            writer.appendLine("========")
            writer.appendLine("Type,Title,Description,Confidence,Timestamp,Active")
            for (ev in evidence) {
                writer.appendLine(
                    "${ev.evidenceType}," +
                    "\"${ev.title}\"," +
                    "\"${ev.description}\"," +
                    "${ev.confidence}," +
                    "${ev.timestamp}," +
                    "${ev.isActive}"
                )
            }
            writer.appendLine("")
            
            // Write events
            writer.appendLine("Events")
            writer.appendLine("======")
            writer.appendLine("Type,Description,Timestamp,Impact,Metadata")
            for (event in events) {
                writer.appendLine(
                    "${event.eventType}," +
                    "\"${event.description}\"," +
                    "${event.timestamp}," +
                    "${event.impact}," +
                    "\"${event.metadata}\""
                )
            }
            
            writer.close()
            LogUtils.d("AutomationDetailViewModel", "Automation exported to: ${file.absolutePath}")
            
        } catch (e: Exception) {
            LogUtils.e("AutomationDetailViewModel", "Failed to export automation", e)
            throw e
        }
    }
    
    /**
     * Add new evidence to automation
     */
    fun addEvidence(
        evidenceType: EvidenceType,
        title: String,
        description: String,
        confidence: Float,
        metadata: String = ""
    ) {
        viewModelScope.launch {
            try {
                repository.addEvidenceToAutomation(
                    currentAutomationId,
                    evidenceType,
                    title,
                    description,
                    confidence,
                    metadata
                )
                
                // Add event
                repository.addEventToAutomation(
                    currentAutomationId,
                    EventType.EVIDENCE_ADDED,
                    "New evidence added: $title"
                )
                
                // Refresh data
                loadAutomation(currentAutomationId)
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailViewModel", "Failed to add evidence", e)
                throw e
            }
        }
    }
    
    /**
     * Add new event to automation
     */
    fun addEvent(
        eventType: EventType,
        description: String,
        impact: Float = 0f,
        metadata: String = ""
    ) {
        viewModelScope.launch {
            try {
                repository.addEventToAutomation(
                    currentAutomationId,
                    eventType,
                    description,
                    impact,
                    metadata
                )
                
                // Refresh events
                loadAutomation(currentAutomationId)
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailViewModel", "Failed to add event", e)
                throw e
            }
        }
    }
    
    /**
     * Get risk score for current automation
     */
    fun getRiskScore(): Float {
        val automation = _automation.value
        return if (automation != null) {
            scoreCalculator.calculateRiskScore(automation)
        } else 0f
    }
    
    /**
     * Get automation recommendations
     */
    fun getRecommendations(): List<String> {
        val automation = _automation.value ?: return emptyList()
        val recommendations = mutableListOf<String>()
        
        // High impact recommendations
        if (automation.impactScore > 0.7f) {
            recommendations.add("Consider restricting background data usage")
            recommendations.add("Review battery optimization settings")
        }
        
        // Low confidence recommendations
        if (automation.confidenceScore < 0.5f) {
            recommendations.add("Monitor app behavior for more evidence")
            recommendations.add("Consider manual verification")
        }
        
        // Suspicious automation recommendations
        if (automation.isMarkedSuspicious) {
            recommendations.add("Review app permissions")
            recommendations.add("Consider uninstalling if not needed")
        }
        
        // Accessibility service recommendations
        if (automation.automationType == DetectedAutomationType.ACCESSIBILITY_DRIVEN) {
            recommendations.add("Review accessibility service permissions")
            recommendations.add("Ensure app is trusted")
        }
        
        // Network automation recommendations
        if (automation.automationType == DetectedAutomationType.NETWORK_TRIGGERED) {
            recommendations.add("Monitor data usage patterns")
            recommendations.add("Consider network restrictions")
        }
        
        return recommendations
    }
}
