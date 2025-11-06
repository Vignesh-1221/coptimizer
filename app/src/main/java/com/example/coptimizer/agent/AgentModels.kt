package com.example.coptimizer.agent

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "agent_goals",
    indices = [Index(value = ["createdAt"])]
)
data class AgentGoal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val description: String,
    val status: String, // pending | in_progress | completed | cancelled
    val createdAt: String
)

@Entity(
    tableName = "agent_tasks",
    indices = [Index(value = ["goalId"]) , Index(value = ["status"]), Index(value = ["createdAt"])]
)
data class AgentTask(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val goalId: Int,
    val toolName: String,
    val inputJson: String,
    val status: String, // pending | proposed | awaiting_approval | approved | running | succeeded | failed | skipped
    val retries: Int,
    val createdAt: String,
    val updatedAt: String
)

@Entity(
    tableName = "agent_observations",
    indices = [Index(value = ["taskId"]) , Index(value = ["createdAt"])]
)
data class AgentObservation(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val taskId: Int,
    val outputJson: String,
    val success: Int, // 0=false, 1=true
    val costMs: Long,
    val createdAt: String
)


