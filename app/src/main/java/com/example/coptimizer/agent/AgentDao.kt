package com.example.coptimizer.agent

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentDao {
    // Goals
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: AgentGoal): Long

    @Query("SELECT * FROM agent_goals ORDER BY createdAt DESC")
    fun getGoals(): Flow<List<AgentGoal>>

    @Query("UPDATE agent_goals SET status = :status WHERE id = :goalId")
    suspend fun updateGoalStatus(goalId: Int, status: String)

    // Tasks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: AgentTask): Long

    @Update
    suspend fun updateTask(task: AgentTask)

    @Query("SELECT * FROM agent_tasks WHERE status IN ('pending','proposed','awaiting_approval','approved','running') ORDER BY createdAt ASC")
    fun getActiveTasks(): Flow<List<AgentTask>>

    @Query("SELECT * FROM agent_tasks WHERE goalId = :goalId ORDER BY createdAt ASC")
    fun getTasksForGoal(goalId: Int): Flow<List<AgentTask>>

    @Query("SELECT * FROM agent_tasks WHERE status = 'awaiting_approval' ORDER BY createdAt DESC")
    suspend fun getAwaitingApprovalTasks(): List<AgentTask>

    @Query("SELECT * FROM agent_tasks ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentTasks(limit: Int): List<AgentTask>

    @Query("SELECT COUNT(*) FROM agent_tasks WHERE toolName = :toolName AND inputJson = :inputJson AND substr(createdAt,1,16) = substr(:createdAtIso,1,16)")
    suspend fun countSimilarTasksThisMinute(toolName: String, inputJson: String, createdAtIso: String): Int

    @Query("UPDATE agent_tasks SET status = :status, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: Int, status: String, updatedAt: String)

    // Observations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertObservation(observation: AgentObservation): Long

    @Query("SELECT * FROM agent_observations WHERE taskId = :taskId ORDER BY createdAt DESC")
    fun getObservationsForTask(taskId: Int): Flow<List<AgentObservation>>

    // Retention cleanup
    @Query("DELETE FROM agent_goals WHERE createdAt < :cutoff")
    suspend fun deleteOldGoals(cutoff: String)

    @Query("DELETE FROM agent_tasks WHERE createdAt < :cutoff")
    suspend fun deleteOldTasks(cutoff: String)

    @Query("DELETE FROM agent_observations WHERE createdAt < :cutoff")
    suspend fun deleteOldObservations(cutoff: String)

    // Expire approvals older than cutoff (ISO timestamp string)
    @Query("UPDATE agent_tasks SET status = 'skipped', updatedAt = :cutoff WHERE status = 'awaiting_approval' AND createdAt < :cutoff")
    suspend fun expireOldAwaitingApprovals(cutoff: String)
}


