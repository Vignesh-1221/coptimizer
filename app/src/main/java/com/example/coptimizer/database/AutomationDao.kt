package com.example.coptimizer.database

import androidx.room.*
import com.example.coptimizer.Automation
import kotlinx.coroutines.flow.Flow

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automations ORDER BY id ASC")
    fun getAllAutomations(): Flow<List<Automation>>
    
    @Query("SELECT * FROM automations WHERE id = :automationId")
    suspend fun getAutomationById(automationId: Int): Automation?
    
    @Insert
    suspend fun insertAutomation(automation: Automation)
    
    @Update
    suspend fun updateAutomation(automation: Automation)
    
    @Delete
    suspend fun deleteAutomation(automation: Automation)
    
    @Query("UPDATE automations SET isActive = :isActive WHERE id = :automationId")
    suspend fun updateAutomationStatus(automationId: Int, isActive: Boolean)
    
    @Query("SELECT COUNT(*) FROM automations")
    suspend fun getAutomationCount(): Int
    
    @Query("SELECT * FROM automations ORDER BY id ASC")
    suspend fun getAllAutomationsSync(): List<Automation>
}
