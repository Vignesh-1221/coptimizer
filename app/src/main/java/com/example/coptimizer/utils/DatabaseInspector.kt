package com.example.coptimizer.utils

import android.content.Context
import android.util.Log
import com.example.coptimizer.database.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Utility class for inspecting database contents
 */
object DatabaseInspector {
    
    /**
     * Get database statistics
     */
    suspend fun getDatabaseStats(context: Context): DatabaseStats = withContext(Dispatchers.IO) {
        try {
            val database = AppDatabase.getDatabase(context)
            val automationDao = database.automationDao()
            val contextDataDao = database.contextDataDao()
            val optimizationLogDao = database.optimizationLogDao()
            
            // Get counts
            val automationCount = automationDao.getAutomationCount()
            val contextDataCount = contextDataDao.getContextDataCount()
            val optimizationLogCount = optimizationLogDao.getOptimizationLogCount()
            
            // Get recent data
            val recentContextData = contextDataDao.getRecentDataSync(10) // Last 10 records
            val recentOptimizationLogs = optimizationLogDao.getRecentLogsSync(10) // Last 10 records
            
            DatabaseStats(
                automationCount = automationCount,
                contextDataCount = contextDataCount,
                optimizationLogCount = optimizationLogCount,
                recentContextDataCount = recentContextData.size,
                recentOptimizationLogCount = recentOptimizationLogs.size,
                // Fixed: Use context.getDatabasePath() instead of hardcoded path
                databasePath = context.getDatabasePath("coptimizer_database").absolutePath
            )
        } catch (e: Exception) {
            Log.e("DatabaseInspector", "Error getting database stats", e)
            DatabaseStats()
        }
    }
    
    /**
     * Export database contents to string
     */
    suspend fun exportDatabaseContents(context: Context): String = withContext(Dispatchers.IO) {
        try {
            val database = AppDatabase.getDatabase(context)
            val automationDao = database.automationDao()
            val contextDataDao = database.contextDataDao()
            val optimizationLogDao = database.optimizationLogDao()
            
            val sb = StringBuilder()
            sb.appendLine("=== DATABASE EXPORT ===")
            sb.appendLine("Generated: ${java.time.LocalDateTime.now()}")
            sb.appendLine()
            
            // Export automations
            sb.appendLine("--- AUTOMATIONS ---")
            val automations = automationDao.getAllAutomationsSync()
            automations.forEach { automation ->
                sb.appendLine("ID: ${automation.id}, Name: ${automation.name}, Active: ${automation.isActive}, Type: ${automation.type}")
            }
            sb.appendLine("Total: ${automations.size}")
            sb.appendLine()
            
            // Export recent context data
            sb.appendLine("--- RECENT CONTEXT DATA (Last 10) ---")
            val recentContextData = contextDataDao.getRecentDataSync(10)
            recentContextData.forEach { data ->
                sb.appendLine("ID: ${data.id}, Time: ${data.timestamp}, Battery: ${data.batteryLevel}%, Brightness: ${data.brightness}%")
            }
            sb.appendLine("Total: ${recentContextData.size}")
            sb.appendLine()
            
            // Export optimization logs
            sb.appendLine("--- OPTIMIZATION LOGS (Last 10) ---")
            val recentLogs = optimizationLogDao.getRecentLogsSync(10)
            recentLogs.forEach { log ->
                sb.appendLine("ID: ${log.id}, Time: ${log.timestamp}, Type: ${log.type}, Success: ${log.success}, Description: ${log.description}")
            }
            sb.appendLine("Total: ${recentLogs.size}")
            sb.appendLine()
            
            sb.appendLine("=== END EXPORT ===")
            sb.toString()
        } catch (e: Exception) {
            Log.e("DatabaseInspector", "Error exporting database contents", e)
            "Error exporting database: ${e.message}"
        }
    }
    
    /**
     * Log database contents to logcat
     */
    suspend fun logDatabaseContents(context: Context) = withContext(Dispatchers.IO) {
        try {
            val contents = exportDatabaseContents(context)
            Log.i("DatabaseInspector", contents)
        } catch (e: Exception) {
            Log.e("DatabaseInspector", "Error logging database contents", e)
        }
    }
}

/**
 * Data class for database statistics
 */
data class DatabaseStats(
    val automationCount: Int = 0,
    val contextDataCount: Int = 0,
    val optimizationLogCount: Int = 0,
    val recentContextDataCount: Int = 0,
    val recentOptimizationLogCount: Int = 0,
    val databasePath: String = ""
)