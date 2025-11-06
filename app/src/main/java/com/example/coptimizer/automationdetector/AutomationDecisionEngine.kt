package com.example.coptimizer.automationdetector

import android.content.Context
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.optimization.OptimizationAction
import com.example.coptimizer.optimization.OptimizationType
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

/**
 * Extension to DecisionEngine that incorporates automation detection data
 * into optimization decisions
 */
class AutomationDecisionEngine(private val context: Context) {
    
    private val database = AppDatabase.getDatabase(context)
    private val repository = AutomationDetectionRepository(database.automationDetectionDao())
    private val scoreCalculator = AutomationScoreCalculator(context)
    
    /**
     * Evaluate automation-based optimization decisions
     */
    suspend fun evaluateAutomationOptimizations(): List<OptimizationAction> = withContext(Dispatchers.IO) {
        try {
            LogUtils.d("AutomationDecisionEngine", "Evaluating automation-based optimizations")
            
            val actions = mutableListOf<OptimizationAction>()
            
            // Get all active (non-whitelisted) automations
            val activeAutomations = repository.getActiveDetectedAutomations()
            
            activeAutomations.collect { automations ->
                for (automation in automations) {
                    val action = evaluateAutomationOptimization(automation)
                    if (action != null) {
                        actions.add(action)
                    }
                }
            }
            
            LogUtils.d("AutomationDecisionEngine", "Generated ${actions.size} automation-based optimizations")
            actions
            
        } catch (e: Exception) {
            LogUtils.e("AutomationDecisionEngine", "Error evaluating automation optimizations", e)
            emptyList()
        }
    }
    
    /**
     * Evaluate optimization for a specific automation
     */
    private suspend fun evaluateAutomationOptimization(automation: DetectedAutomation): OptimizationAction? {
        return when {
            // High impact, high confidence automations
            automation.impactScore > 0.7f && automation.confidenceScore > 0.8f -> {
                createHighImpactOptimization(automation)
            }
            
            // Suspicious automations
            automation.isMarkedSuspicious -> {
                createSuspiciousAutomationOptimization(automation)
            }
            
            // Battery-draining automations
            automation.batteryImpact > 0.6f -> {
                createBatteryOptimization(automation)
            }
            
            // Data-heavy automations
            automation.dataImpact > 0.6f -> {
                createDataOptimization(automation)
            }
            
            // CPU-intensive automations
            automation.cpuImpact > 0.6f -> {
                createCpuOptimization(automation)
            }
            
            // Accessibility service automations
            automation.automationType == DetectedAutomationType.ACCESSIBILITY_DRIVEN -> {
                createAccessibilityOptimization(automation)
            }
            
            // Network-triggered automations
            automation.automationType == DetectedAutomationType.NETWORK_TRIGGERED -> {
                createNetworkOptimization(automation)
            }
            
            else -> null
        }
    }
    
    /**
     * Create optimization for high-impact automations
     */
    private fun createHighImpactOptimization(automation: DetectedAutomation): OptimizationAction {
        return OptimizationAction(
            id = System.currentTimeMillis().toInt(),
            type = OptimizationType.AUTOMATION_RESTRICTION,
            description = "Restrict high-impact automation: ${automation.appName} (${automation.automationType})",
            timestamp = LocalDateTime.now(),
            parameters = mapOf(
                "package_name" to automation.packageName,
                "automation_type" to automation.automationType.name,
                "impact_score" to automation.impactScore,
                "confidence_score" to automation.confidenceScore,
                "reason" to "High impact automation detected"
            ),
            executed = false,
            success = false
        )
    }
    
    /**
     * Create optimization for suspicious automations
     */
    private fun createSuspiciousAutomationOptimization(automation: DetectedAutomation): OptimizationAction {
        return OptimizationAction(
            id = System.currentTimeMillis().toInt(),
            type = OptimizationType.AUTOMATION_QUARANTINE,
            description = "Quarantine suspicious automation: ${automation.appName}",
            timestamp = LocalDateTime.now(),
            parameters = mapOf(
                "package_name" to automation.packageName,
                "automation_type" to automation.automationType.name,
                "confidence_score" to automation.confidenceScore,
                "reason" to "Suspicious automation marked by user"
            ),
            executed = false,
            success = false
        )
    }
    
    /**
     * Create optimization for battery-draining automations
     */
    private fun createBatteryOptimization(automation: DetectedAutomation): OptimizationAction {
        return OptimizationAction(
            id = System.currentTimeMillis().toInt(),
            type = OptimizationType.BACKGROUND_APPS_KILL,
            description = "Restrict battery-draining automation: ${automation.appName}",
            timestamp = LocalDateTime.now(),
            parameters = mapOf(
                "package_name" to automation.packageName,
                "automation_type" to automation.automationType.name,
                "battery_impact" to automation.batteryImpact,
                "reason" to "High battery impact automation"
            ),
            executed = false,
            success = false
        )
    }
    
    /**
     * Create optimization for data-heavy automations
     */
    private fun createDataOptimization(automation: DetectedAutomation): OptimizationAction {
        return OptimizationAction(
            id = System.currentTimeMillis().toInt(),
            type = OptimizationType.DATA_RESTRICTION,
            description = "Restrict data usage for automation: ${automation.appName}",
            timestamp = LocalDateTime.now(),
            parameters = mapOf(
                "package_name" to automation.packageName,
                "automation_type" to automation.automationType.name,
                "data_impact" to automation.dataImpact,
                "reason" to "High data usage automation"
            ),
            executed = false,
            success = false
        )
    }
    
    /**
     * Create optimization for CPU-intensive automations
     */
    private fun createCpuOptimization(automation: DetectedAutomation): OptimizationAction {
        return OptimizationAction(
            id = System.currentTimeMillis().toInt(),
            type = OptimizationType.PERFORMANCE_MODE_ENABLE,
            description = "Optimize CPU usage for automation: ${automation.appName}",
            timestamp = LocalDateTime.now(),
            parameters = mapOf(
                "package_name" to automation.packageName,
                "automation_type" to automation.automationType.name,
                "cpu_impact" to automation.cpuImpact,
                "reason" to "High CPU usage automation"
            ),
            executed = false,
            success = false
        )
    }
    
    /**
     * Create optimization for accessibility service automations
     */
    private fun createAccessibilityOptimization(automation: DetectedAutomation): OptimizationAction {
        return OptimizationAction(
            id = System.currentTimeMillis().toInt(),
            type = OptimizationType.AUTOMATION_MONITOR,
            description = "Monitor accessibility automation: ${automation.appName}",
            timestamp = LocalDateTime.now(),
            parameters = mapOf(
                "package_name" to automation.packageName,
                "automation_type" to automation.automationType.name,
                "confidence_score" to automation.confidenceScore,
                "reason" to "Accessibility service automation detected"
            ),
            executed = false,
            success = false
        )
    }
    
    /**
     * Create optimization for network-triggered automations
     */
    private fun createNetworkOptimization(automation: DetectedAutomation): OptimizationAction {
        return OptimizationAction(
            id = System.currentTimeMillis().toInt(),
            type = OptimizationType.NETWORK_OPTIMIZATION,
            description = "Optimize network usage for automation: ${automation.appName}",
            timestamp = LocalDateTime.now(),
            parameters = mapOf(
                "package_name" to automation.packageName,
                "automation_type" to automation.automationType.name,
                "data_impact" to automation.dataImpact,
                "reason" to "Network-triggered automation detected"
            ),
            executed = false,
            success = false
        )
    }
    
    /**
     * Get automation-based optimization recommendations
     */
    suspend fun getAutomationRecommendations(): List<AutomationRecommendation> = withContext(Dispatchers.IO) {
        try {
            val recommendations = mutableListOf<AutomationRecommendation>()
            val activeAutomations = repository.getActiveDetectedAutomations()
            
            activeAutomations.collect { automations ->
                for (automation in automations) {
                    val recommendation = generateRecommendation(automation)
                    if (recommendation != null) {
                        recommendations.add(recommendation)
                    }
                }
            }
            
            recommendations
        } catch (e: Exception) {
            LogUtils.e("AutomationDecisionEngine", "Error getting automation recommendations", e)
            emptyList()
        }
    }
    
    /**
     * Generate recommendation for an automation
     */
    private suspend fun generateRecommendation(automation: DetectedAutomation): AutomationRecommendation? {
        val riskScore = scoreCalculator.calculateRiskScore(automation)
        
        return when {
            riskScore > 0.8f -> {
                AutomationRecommendation(
                    automation = automation,
                    priority = RecommendationPriority.HIGH,
                    action = RecommendationAction.RESTRICT,
                    reason = "High risk automation detected",
                    description = "This automation has high impact and may be draining resources"
                )
            }
            
            riskScore > 0.6f -> {
                AutomationRecommendation(
                    automation = automation,
                    priority = RecommendationPriority.MEDIUM,
                    action = RecommendationAction.MONITOR,
                    reason = "Medium risk automation detected",
                    description = "Monitor this automation for resource usage"
                )
            }
            
            automation.isMarkedSuspicious -> {
                AutomationRecommendation(
                    automation = automation,
                    priority = RecommendationPriority.HIGH,
                    action = RecommendationAction.REVIEW,
                    reason = "Suspicious automation marked by user",
                    description = "Review this automation and consider restricting it"
                )
            }
            
            else -> null
        }
    }
    
    /**
     * Check if an automation should be excluded from optimizations
     */
    suspend fun shouldExcludeFromOptimization(packageName: String): Boolean {
        return try {
            val automation = repository.getDetectedAutomationByPackage(packageName)
            automation?.isWhitelisted == true
        } catch (e: Exception) {
            LogUtils.e("AutomationDecisionEngine", "Error checking automation exclusion", e)
            false
        }
    }
    
    /**
     * Get automation impact summary for optimization context
     */
    suspend fun getAutomationImpactSummary(): AutomationImpactSummary {
        return try {
            val summary = repository.getAutomationSummary()
            val typeStats = repository.getAutomationTypeStats()
            val sourceStats = repository.getAutomationSourceStats()
            
            AutomationImpactSummary(
                totalAutomations = summary.totalAutomations,
                activeAutomations = summary.activeAutomations,
                highImpactAutomations = 0, // TODO: Calculate based on impact scores
                averageImpact = summary.averageImpact,
                typeDistribution = typeStats.associate { it.automationType to it.count },
                sourceDistribution = sourceStats.associate { it.source to it.count }
            )
        } catch (e: Exception) {
            LogUtils.e("AutomationDecisionEngine", "Error getting automation impact summary", e)
            AutomationImpactSummary()
        }
    }
}

/**
 * Data classes for automation-based optimization decisions
 */
data class AutomationRecommendation(
    val automation: DetectedAutomation,
    val priority: RecommendationPriority,
    val action: RecommendationAction,
    val reason: String,
    val description: String
)

enum class RecommendationPriority {
    LOW, MEDIUM, HIGH, CRITICAL
}

enum class RecommendationAction {
    MONITOR, RESTRICT, QUARANTINE, REVIEW, WHITELIST
}

data class AutomationImpactSummary(
    val totalAutomations: Int = 0,
    val activeAutomations: Int = 0,
    val highImpactAutomations: Int = 0,
    val averageImpact: Float = 0f,
    val typeDistribution: Map<DetectedAutomationType, Int> = emptyMap(),
    val sourceDistribution: Map<AutomationSource, Int> = emptyMap()
)
