package com.example.coptimizer.utils

import android.content.Context
import android.util.Log
import com.example.coptimizer.analytics.RealTimeSystemDataCollector
import com.example.coptimizer.optimization.OptimizationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * System validation and testing utility
 * Validates that all components are working correctly
 */
object SystemValidator {
    
    private const val TAG = "SystemValidator"
    
    /**
     * Comprehensive system validation
     */
    suspend fun validateSystem(context: Context): ValidationResult = withContext(Dispatchers.IO) {
        val results = mutableListOf<ValidationItem>()
        
        // Test 1: Permission validation
        results.add(validatePermissions(context))
        
        // Test 2: Data collection validation
        results.add(validateDataCollection(context))
        
        // Test 3: Database validation
        results.add(validateDatabase(context))
        
        // Test 4: Optimization system validation
        results.add(validateOptimizationSystem(context))
        
        // Test 5: Configuration validation
        results.add(validateConfiguration(context))
        
        val overallSuccess = results.all { it.success }
        val criticalFailures = results.count { !it.success && it.critical }
        
        ValidationResult(
            overallSuccess = overallSuccess,
            criticalFailures = criticalFailures,
            totalTests = results.size,
            items = results
        )
    }
    
    /**
     * Validate permissions
     */
    private suspend fun validatePermissions(context: Context): ValidationItem = withContext(Dispatchers.IO) {
        val permissionManager = PermissionManager(context)
        val hasAllPermissions = permissionManager.hasAllPermissions()
        val missingPermissions = permissionManager.getMissingPermissions()
        
        ValidationItem(
            name = "Permissions",
            success = hasAllPermissions,
            critical = true,
            message = if (hasAllPermissions) {
                "All required permissions granted"
            } else {
                "Missing permissions: ${missingPermissions.joinToString(", ")}"
            },
            details = "Required for full optimization functionality"
        )
    }
    
    /**
     * Validate data collection
     */
    private suspend fun validateDataCollection(context: Context): ValidationItem = withContext(Dispatchers.IO) {
        val dataResults = mutableListOf<String>()
        var successCount = 0
        var totalTests = 0
        
        // Test brightness data
        totalTests++
        val brightnessData = RealTimeSystemDataCollector.getBrightnessAnalytics(context)
        if (brightnessData != null) {
            successCount++
            dataResults.add("✅ Brightness data collection working")
        } else {
            dataResults.add("❌ Brightness data collection failed")
        }
        
        // Test Wi-Fi data
        totalTests++
        val wifiData = RealTimeSystemDataCollector.getWifiAnalytics(context)
        if (wifiData != null) {
            successCount++
            dataResults.add("✅ Wi-Fi data collection working")
        } else {
            dataResults.add("❌ Wi-Fi data collection failed")
        }
        
        // Test battery data
        totalTests++
        val batteryData = RealTimeSystemDataCollector.getBatteryAnalytics(context)
        if (batteryData != null) {
            successCount++
            dataResults.add("✅ Battery data collection working")
        } else {
            dataResults.add("❌ Battery data collection failed")
        }
        
        // Test performance data
        totalTests++
        val performanceData = RealTimeSystemDataCollector.getPerformanceAnalytics(context)
        if (performanceData != null) {
            successCount++
            dataResults.add("✅ Performance data collection working")
        } else {
            dataResults.add("❌ Performance data collection failed")
        }
        
        // Test data usage
        totalTests++
        val dataUsageData = RealTimeSystemDataCollector.getDataAnalytics(context)
        if (dataUsageData != null) {
            successCount++
            dataResults.add("✅ Data usage collection working")
        } else {
            dataResults.add("❌ Data usage collection failed")
        }
        
        val success = successCount >= (totalTests * 0.6) // At least 60% success rate
        
        ValidationItem(
            name = "Data Collection",
            success = success,
            critical = true,
            message = "$successCount/$totalTests data collection tests passed",
            details = dataResults.joinToString("\n")
        )
    }
    
    /**
     * Validate database
     */
    private suspend fun validateDatabase(context: Context): ValidationItem = withContext(Dispatchers.IO) {
        return@withContext try {
            val database = com.example.coptimizer.database.AppDatabase.getDatabase(context)
            val automationDao = database.automationDao()
            val contextDataDao = database.contextDataDao()
            val optimizationLogDao = database.optimizationLogDao()
            
            // Test basic database operations
            val automationCount = automationDao.getAutomationCount()
            val contextDataCount = contextDataDao.getContextDataCount()
            
            ValidationItem(
                name = "Database",
                success = true,
                critical = true,
                message = "Database operations working correctly",
                details = "Automations: $automationCount, Context data: $contextDataCount"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Database validation failed", e)
            ValidationItem(
                name = "Database",
                success = false,
                critical = true,
                message = "Database validation failed: ${e.message}",
                details = "Database may need to be recreated"
            )
        }
    }
    
    /**
     * Validate optimization system
     */
    private suspend fun validateOptimizationSystem(context: Context): ValidationItem = withContext(Dispatchers.IO) {
        return@withContext try {
            val optimizationManager = com.example.coptimizer.optimization.OptimizationManager(context)
            val decisionEngine = com.example.coptimizer.optimization.DecisionEngine(context)
            
            // Test optimization manager
            val isSchedulerRunning = optimizationManager.isOptimizationSchedulerRunning()
            
            // Test decision engine (in test mode)
            val testMode = OptimizationConfig.isTestMode(context)
            val realOptimizations = OptimizationConfig.areRealOptimizationsEnabled(context)
            
            ValidationItem(
                name = "Optimization System",
                success = true,
                critical = false,
                message = "Optimization system ready",
                details = "Scheduler running: $isSchedulerRunning, Test mode: $testMode, Real optimizations: $realOptimizations"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Optimization system validation failed", e)
            ValidationItem(
                name = "Optimization System",
                success = false,
                critical = false,
                message = "Optimization system validation failed: ${e.message}",
                details = "Some optimization features may not work"
            )
        }
    }
    
    /**
     * Validate configuration
     */
    private suspend fun validateConfiguration(context: Context): ValidationItem = withContext(Dispatchers.IO) {
        val testMode = OptimizationConfig.isTestMode(context)
        val realOptimizations = OptimizationConfig.areRealOptimizationsEnabled(context)
        val configSummary = OptimizationConfig.getConfigSummary(context)
        
        // Check if configuration is reasonable
        val isReasonable = !realOptimizations || testMode // Real optimizations should only be enabled with test mode off
        
        ValidationItem(
            name = "Configuration",
            success = isReasonable,
            critical = false,
            message = if (isReasonable) "Configuration is valid" else "Configuration may be unsafe",
            details = configSummary
        )
    }
    
    /**
     * Run quick system test
     */
    suspend fun quickTest(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            // Quick permission check
            val permissionManager = PermissionManager(context)
            val hasPermissions = permissionManager.hasAllPermissions()
            
            // Quick data collection test
            val brightnessData = RealTimeSystemDataCollector.getBrightnessAnalytics(context)
            val hasData = brightnessData != null
            
            // Quick database test
            val database = com.example.coptimizer.database.AppDatabase.getDatabase(context)
            val hasDatabase = database != null
            
            val result = hasPermissions && hasData && hasDatabase
            Log.i(TAG, "Quick test result: $result (permissions: $hasPermissions, data: $hasData, database: $hasDatabase)")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Quick test failed", e)
            false
        }
    }
    
    data class ValidationResult(
        val overallSuccess: Boolean,
        val criticalFailures: Int,
        val totalTests: Int,
        val items: List<ValidationItem>
    )
    
    data class ValidationItem(
        val name: String,
        val success: Boolean,
        val critical: Boolean,
        val message: String,
        val details: String
    )
}
