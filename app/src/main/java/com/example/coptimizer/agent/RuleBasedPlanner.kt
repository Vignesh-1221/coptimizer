package com.example.coptimizer.agent

import android.content.Context
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.optimization.DecisionEngine
import com.example.coptimizer.utils.LogUtils
import org.json.JSONObject
import java.time.format.DateTimeFormatter

class RuleBasedPlanner {
    suspend fun planNextTasks(appContext: Context): List<AgentTask> {
        val db = AppDatabase.getDatabase(appContext)
        val recent = db.contextDataDao().getRecentDataSync(limit = 1)
        val nowIso = java.time.LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        val tasks = mutableListOf<AgentTask>()

        // Always propose an insight
        tasks.add(
            AgentTask(
                goalId = 0,
                toolName = "InsightTool",
                inputJson = "{}",
                status = "proposed",
                retries = 0,
                createdAt = nowIso,
                updatedAt = nowIso
            )
        )

        // Check optimizer for recommendations (evaluate only, don't execute)
        try {
            val decisionEngine = DecisionEngine(appContext)
            // Use a separate method that only evaluates decisions without executing
            val recommendations = decisionEngine.evaluateDecisionsOnly()
            
            // Convert optimizer recommendations to agent tasks
            recommendations.forEach { decision ->
                if (decision.shouldOptimize && decision.action != null) {
                    val optAction = decision.action!!
                    val paramsObj = JSONObject()
                    optAction.parameters.forEach { (k, v) -> paramsObj.put(k, v) }
                    val inputObj = JSONObject()
                        .put("actionId", optAction.id)
                        .put("actionType", optAction.type.name)
                        .put("description", optAction.description)
                        .put("parametersJson", paramsObj.toString())
                    val inputJson = inputObj.toString()
                    tasks.add(
                        AgentTask(
                            goalId = 0,
                            toolName = "OptimizerTool",
                            inputJson = inputJson,
                            status = "awaiting_approval",
                            retries = 0,
                            createdAt = nowIso,
                            updatedAt = nowIso
                        )
                    )
                    LogUtils.d("RuleBasedPlanner", "Proposed optimizer action: ${optAction.type} - ${optAction.description}")
                }
            }
        } catch (e: Exception) {
            LogUtils.e("RuleBasedPlanner", "Failed to check optimizer recommendations", e)
        }

        // Legacy cleanup rule (keep for now)
        if (recent.isNotEmpty()) {
            val ctx = recent.first()
            val isCharging = ctx.chargingStatus == "Charging"
            val onWifi = ctx.networkType == "WiFi" || ctx.networkType == "Ethernet"
            if (ctx.batteryLevel < 30 && (isCharging || onWifi)) {
                tasks.add(
                    AgentTask(
                        goalId = 0,
                        toolName = "CleanupTool",
                        inputJson = "{\"dryRun\":true}",
                        status = "awaiting_approval",
                        retries = 0,
                        createdAt = nowIso,
                        updatedAt = nowIso
                    )
                )
            }
        }

        return tasks
    }
}


