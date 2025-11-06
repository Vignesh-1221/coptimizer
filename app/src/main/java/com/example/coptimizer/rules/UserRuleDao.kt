package com.example.coptimizer.rules

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserRuleDao {
    @Query("SELECT * FROM user_rules ORDER BY id DESC")
    fun getAllRules(): Flow<List<UserRule>>

    @Query("SELECT * FROM user_rules WHERE enabled = 1 ORDER BY id DESC")
    fun getEnabledRules(): Flow<List<UserRule>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: UserRule): Long

    @Update
    suspend fun update(rule: UserRule)

    @Delete
    suspend fun delete(rule: UserRule)

    @Query("UPDATE user_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Int, enabled: Boolean)

    @Query("SELECT * FROM user_rules WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): UserRule?
}


