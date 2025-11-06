package com.example.coptimizer.rules

import com.example.coptimizer.database.AppDatabase
import kotlinx.coroutines.flow.Flow

class RuleRepository(private val database: AppDatabase) {
    private val dao = database.userRuleDao()

    fun getAllRules(): Flow<List<UserRule>> = dao.getAllRules()
    fun getEnabledRules(): Flow<List<UserRule>> = dao.getEnabledRules()

    suspend fun upsert(rule: UserRule): Int {
        return if (rule.id == 0) dao.insert(rule).toInt() else { dao.update(rule); rule.id }
    }

    suspend fun setEnabled(id: Int, enabled: Boolean) = dao.setEnabled(id, enabled)
    suspend fun delete(rule: UserRule) = dao.delete(rule)
    suspend fun getById(id: Int) = dao.getById(id)
}


