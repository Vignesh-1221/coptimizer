package com.example.coptimizer.repository

import com.example.coptimizer.Automation
import com.example.coptimizer.ContextData
import com.example.coptimizer.database.AppDatabase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

class AutomationRepository(private val database: AppDatabase) {
    
    // Automation operations
    fun getAllAutomations(): Flow<List<Automation>> {
        return database.automationDao().getAllAutomations()
    }
    
    suspend fun getAutomationById(id: Int): Automation? {
        return database.automationDao().getAutomationById(id)
    }
    
    suspend fun insertAutomation(automation: Automation) {
        database.automationDao().insertAutomation(automation)
    }
    
    suspend fun updateAutomation(automation: Automation) {
        database.automationDao().updateAutomation(automation)
    }
    
    suspend fun deleteAutomation(automation: Automation) {
        database.automationDao().deleteAutomation(automation)
    }
    
    suspend fun updateAutomationStatus(automationId: Int, isActive: Boolean) {
        database.automationDao().updateAutomationStatus(automationId, isActive)
    }
    
    suspend fun getAutomationCount(): Int {
        return database.automationDao().getAutomationCount()
    }
    
    suspend fun seedDefaultsIfEmpty() {
        if (getAutomationCount() > 0) return
        val defaults = listOf(
            com.example.coptimizer.Automation(
                name = "Auto-Brightness Control",
                description = "Reduce brightness when battery is low",
                isActive = true,
                type = com.example.coptimizer.AutomationType.BRIGHTNESS_CONTROL,
                iconResId = com.example.coptimizer.R.drawable.ic_tune
            ),
            com.example.coptimizer.Automation(
                name = "Wi‑Fi Saver",
                description = "Turn off Wi‑Fi when signal is weak",
                isActive = true,
                type = com.example.coptimizer.AutomationType.WIFI_SAVER,
                iconResId = com.example.coptimizer.R.drawable.ic_network
            ),
            com.example.coptimizer.Automation(
                name = "Battery Optimizer",
                description = "Kill background apps when battery drains fast",
                isActive = true,
                type = com.example.coptimizer.AutomationType.BATTERY_OPTIMIZER,
                iconResId = com.example.coptimizer.R.drawable.ic_battery
            ),
            com.example.coptimizer.Automation(
                name = "Data Saver",
                description = "Restrict background data for heavy apps",
                isActive = true,
                type = com.example.coptimizer.AutomationType.DATA_SAVER,
                iconResId = com.example.coptimizer.R.drawable.ic_data
            ),
            com.example.coptimizer.Automation(
                name = "Performance Mode",
                description = "Enable battery saver when CPU usage is high",
                isActive = true,
                type = com.example.coptimizer.AutomationType.PERFORMANCE_MODE,
                iconResId = com.example.coptimizer.R.drawable.ic_cpu
            )
        )
        defaults.forEach { insertAutomation(it) }
    }
    
    // Context data operations
    fun getAllContextData(): Flow<List<ContextData>> {
        return database.contextDataDao().getAllContextData()
    }
    
    fun getContextDataByAutomation(automationType: com.example.coptimizer.AutomationType): Flow<List<ContextData>> {
        return database.contextDataDao().getContextDataByAutomation(automationType)
    }
    
    fun getContextDataFromTime(startTime: LocalDateTime): Flow<List<ContextData>> {
        return database.contextDataDao().getContextDataFromTime(startTime)
    }
    
    fun getContextDataInRange(startTime: LocalDateTime, endTime: LocalDateTime): Flow<List<ContextData>> {
        return database.contextDataDao().getContextDataInRange(startTime, endTime)
    }
    
    suspend fun insertContextData(contextData: ContextData) {
        database.contextDataDao().insertContextData(contextData)
    }
    
    suspend fun deleteOldData(cutoffTime: LocalDateTime) {
        database.contextDataDao().deleteOldData(cutoffTime)
    }
}
