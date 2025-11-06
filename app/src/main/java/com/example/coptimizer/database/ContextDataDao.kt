package com.example.coptimizer.database

import androidx.room.*
import com.example.coptimizer.ContextData
import com.example.coptimizer.AutomationType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
interface ContextDataDao {
    @Query("SELECT * FROM context_data ORDER BY timestamp DESC")
    fun getAllContextData(): Flow<List<ContextData>>
    
    @Query("SELECT * FROM context_data WHERE automationType = :automationType ORDER BY timestamp DESC LIMIT 100")
    fun getContextDataByAutomation(automationType: AutomationType): Flow<List<ContextData>>
    
    @Query("SELECT * FROM context_data WHERE timestamp >= :startTime ORDER BY timestamp ASC")
    fun getContextDataFromTime(startTime: LocalDateTime): Flow<List<ContextData>>
    
    @Query("SELECT * FROM context_data WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp ASC")
    fun getContextDataInRange(startTime: LocalDateTime, endTime: LocalDateTime): Flow<List<ContextData>>
    
    @Insert(onConflict = OnConflictStrategy.IGNORE) // Prevent duplicates on timestamp collision
    suspend fun insertContextData(contextData: ContextData)
    
    // Check if data exists for a given minute (rounded to minute precision)
    // Note: Timestamp is stored as ISO string by Room TypeConverter, we compare minute-level strings
    @Query("SELECT COUNT(*) FROM context_data WHERE substr(timestamp, 1, 16) = substr(:timestampStr, 1, 16)")
    suspend fun existsForMinuteString(timestampStr: String): Int
    
    // Get data for a specific minute (rounded)
    @Query("SELECT * FROM context_data WHERE substr(timestamp, 1, 16) = substr(:timestampStr, 1, 16) LIMIT 1")
    suspend fun getDataForMinuteString(timestampStr: String): ContextData?
    
    @Query("DELETE FROM context_data WHERE timestamp < :cutoffTime")
    suspend fun deleteOldData(cutoffTime: LocalDateTime)
    
    @Query("SELECT COUNT(*) FROM context_data")
    suspend fun getContextDataCount(): Int
    
    @Query("SELECT * FROM context_data ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentDataSync(limit: Int): List<ContextData>
}
