package com.example.coptimizer.automationdetector

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Represents a detected automation running on the device
 */
@Entity(tableName = "detected_automations")
data class DetectedAutomation(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    // Basic identification
    val packageName: String,
    val appName: String,
    val automationType: DetectedAutomationType,
    val source: AutomationSource,
    
    // Detection metadata
    val firstDetected: LocalDateTime,
    val lastDetected: LocalDateTime,
    val detectionCount: Int,
    
    // Scoring and confidence
    val confidenceScore: Float, // 0.0 to 1.0
    val impactScore: Float, // 0.0 to 1.0
    val staticScore: Float, // Manifest-based evidence
    val dynamicScore: Float, // Runtime behavior evidence
    val correlationScore: Float, // System change correlation
    
    // User controls
    val isWhitelisted: Boolean = false,
    val isMarkedSuspicious: Boolean = false,
    val userNotes: String = "",
    
    // Impact estimates (normalized 0-1)
    val batteryImpact: Float = 0f,
    val dataImpact: Float = 0f,
    val cpuImpact: Float = 0f,
    
    // Frequency and timing
    val averageFrequencyHours: Float = 0f,
    val lastRunTime: LocalDateTime? = null,
    val nextExpectedRun: LocalDateTime? = null,
    
    // Evidence summary
    val evidenceCount: Int = 0,
    val hasManifestEvidence: Boolean = false,
    val hasRuntimeEvidence: Boolean = false,
    val hasSystemCorrelation: Boolean = false
)

/**
 * Types of automations we can detect
 */
enum class DetectedAutomationType {
    SCHEDULED_SYNC,           // Regular background sync
    BROADCAST_DRIVEN,         // Responds to system broadcasts
    NETWORK_TRIGGERED,        // Network state changes
    ACCESSIBILITY_DRIVEN,     // Uses accessibility service
    NOTIFICATION_DRIVEN,      // Responds to notifications
    SETTINGS_AUTOMATION,      // Changes system settings
    LOCATION_BASED,           // Location-triggered actions
    TIME_BASED,               // Time-based triggers
    BATTERY_OPTIMIZATION,     // Battery-related automations
    DATA_SAVER,               // Data usage optimizations
    PERFORMANCE_MONITOR,      // Performance monitoring
    UNKNOWN,                  // Cannot determine type
    INFERRED                  // Detected through heuristics
}

/**
 * Source of the automation detection
 */
enum class AutomationSource {
    MANIFEST_ANALYSIS,        // Found in app manifest
    USAGE_STATS,              // Detected via usage statistics
    NETWORK_MONITORING,       // Network activity patterns
    SYSTEM_SETTINGS,          // System setting changes
    PROCESS_MONITORING,       // Process activity patterns
    KNOWN_AUTOMATION_APP,     // Known automation app detected
    ACCESSIBILITY_SERVICE,    // Accessibility service detection
    NOTIFICATION_LISTENER,    // Notification listener service
    INFERRED_CORRELATION,     // Inferred from system changes
    USER_REPORTED             // User manually reported
}

/**
 * Evidence supporting an automation detection
 */
@Entity(tableName = "automation_evidence")
data class AutomationEvidence(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    val automationId: Int,
    val evidenceType: EvidenceType,
    val title: String,
    val description: String,
    val confidence: Float, // 0.0 to 1.0
    val timestamp: LocalDateTime,
    val metadata: String = "", // JSON string for additional data
    val isActive: Boolean = true
)

enum class EvidenceType {
    MANIFEST_RECEIVER,        // BroadcastReceiver in manifest
    MANIFEST_SERVICE,         // Service in manifest
    MANIFEST_PERMISSION,      // Relevant permission
    USAGE_PATTERN,            // Usage statistics pattern
    NETWORK_PATTERN,          // Network usage pattern
    CPU_PATTERN,              // CPU usage pattern
    SETTING_CHANGE,           // System setting change
    PROCESS_ACTIVITY,         // Process activity pattern
    KNOWN_APP,                // Known automation app
    ACCESSIBILITY_SERVICE,    // Accessibility service
    NOTIFICATION_LISTENER,    // Notification listener
    BATTERY_IMPACT,           // Battery usage pattern
    DATA_USAGE,               // Data usage pattern
    TIME_CORRELATION,         // Time-based correlation
    SYSTEM_EVENT              // System event correlation
}

/**
 * Timeline event for an automation
 */
@Entity(tableName = "automation_events")
data class AutomationEvent(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    val automationId: Int,
    val eventType: EventType,
    val timestamp: LocalDateTime,
    val description: String,
    val impact: Float = 0f, // 0.0 to 1.0
    val metadata: String = "" // JSON string for additional data
)

enum class EventType {
    DETECTED,                 // First detection
    RUN_DETECTED,             // Automation run detected
    SETTING_CHANGED,          // System setting changed
    NETWORK_ACTIVITY,         // Network activity
    CPU_SPIKE,                // CPU usage spike
    BATTERY_IMPACT,           // Battery impact
    DATA_USAGE,               // Data usage
    USER_ACTION,              // User took action
    EVIDENCE_ADDED,           // New evidence added
    CONFIDENCE_CHANGED,       // Confidence score changed
    WHITELISTED,              // User whitelisted
    MARKED_SUSPICIOUS         // User marked suspicious
}
