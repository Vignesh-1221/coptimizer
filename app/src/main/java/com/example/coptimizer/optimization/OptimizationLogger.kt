package com.example.coptimizer.optimization

import android.content.Context
import androidx.room.*
import com.example.coptimizer.database.AppDatabase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

/**
 * Data class for logging optimization actions
 */
@Entity(tableName = "optimization_logs")
data class OptimizationLog(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val actionId: String,
    val type: OptimizationType,
    val description: String,
    val timestamp: LocalDateTime,
    val success: Boolean,
    val errorMessage: String? = null,
    val parameters: String? = null // JSON string of parameters
)

/**
 * DAO for optimization logs
 */
@Dao
interface OptimizationLogDao {
    @Query("SELECT * FROM optimization_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<OptimizationLog>>
    
    @Query("SELECT * FROM optimization_logs WHERE timestamp >= :since ORDER BY timestamp DESC")
    fun getLogsSince(since: LocalDateTime): Flow<List<OptimizationLog>>
    
    @Insert
    suspend fun insertLog(log: OptimizationLog)
    
    @Query("DELETE FROM optimization_logs WHERE timestamp < :cutoff")
    suspend fun deleteOldLogs(cutoff: LocalDateTime)
    
    @Query("SELECT COUNT(*) FROM optimization_logs WHERE success = 1")
    suspend fun getSuccessfulOptimizationsCount(): Int
    
    @Query("SELECT COUNT(*) FROM optimization_logs WHERE success = 0")
    suspend fun getFailedOptimizationsCount(): Int
    
    @Query("DELETE FROM optimization_logs")
    suspend fun clearAllLogs()
    
    @Query("SELECT COUNT(*) FROM optimization_logs")
    suspend fun getOptimizationLogCount(): Int
    
    @Query("SELECT * FROM optimization_logs ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLogsSync(limit: Int): List<OptimizationLog>
}

/**
 * Logger for optimization actions
 */
class OptimizationLogger(private val context: Context) {
    
    private val database = AppDatabase.getDatabase(context)
    private val logDao = database.optimizationLogDao()
    
    suspend fun logAction(action: OptimizationAction) {
        val log = OptimizationLog(
            actionId = action.id.toString(),
            type = action.type,
            description = action.description,
            timestamp = action.timestamp,
            success = action.success,
            errorMessage = action.errorMessage,
            parameters = action.parameters.toString()
        )
        
        logDao.insertLog(log)
        
        // Clean up old logs (keep only last 30 days)
        val cutoff = LocalDateTime.now().minusDays(30)
        logDao.deleteOldLogs(cutoff)
    }
    
    fun getAllLogs(): Flow<List<OptimizationLog>> = logDao.getAllLogs()
    
    fun getLogsSince(since: LocalDateTime): Flow<List<OptimizationLog>> = logDao.getLogsSince(since)
    
    suspend fun getOptimizationStats(): Pair<Int, Int> {
        val successful = logDao.getSuccessfulOptimizationsCount()
        val failed = logDao.getFailedOptimizationsCount()
        return Pair(successful, failed)
    }
    
    suspend fun clearAllLogs() {
        logDao.clearAllLogs()
    }
}
