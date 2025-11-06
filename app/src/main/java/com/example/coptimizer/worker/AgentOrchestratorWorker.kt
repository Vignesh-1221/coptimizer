package com.example.coptimizer.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.Constraints
import androidx.work.BackoffPolicy
import com.example.coptimizer.agent.*
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.utils.LogUtils
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class AgentOrchestratorWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val WORK_NAME = "AgentOrchestratorWork"

        fun startPeriodicWork(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .setRequiresBatteryNotLow(false)
                .build()

            val periodic = PeriodicWorkRequestBuilder<AgentOrchestratorWorker>(30, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic
            )
        }
    }

    private val planner = RuleBasedPlanner()
    private val policy = PolicyEngine()
    private val tools = ToolRegistry.from(
        InsightTool(),
        CleanupTool(),
        OptimizerTool(applicationContext)
    )

    override suspend fun doWork(): Result {
        return try {
            val db = AppDatabase.getDatabase(applicationContext)
            val agentDao = db.agentDao()
            val nowIso = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)

            // Expire old approvals (>24h)
            val approvalCutoff = LocalDateTime.now().minusHours(24).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            agentDao.expireOldAwaitingApprovals(approvalCutoff)

            // Ensure a default goal exists (MVP keeps a single implicit goal)
            val goalId = agentDao.insertGoal(
                AgentGoal(description = "Improve device experience", status = "in_progress", createdAt = nowIso)
            ).toInt()

            // Plan tasks
            val tasks = planner.planNextTasks(applicationContext).map { it.copy(goalId = goalId) }
            val insertedTasks = mutableListOf<AgentTask>()
            tasks.forEach { t ->
                // Avoid duplicates within the same minute for identical tool+input
                val exists = agentDao.countSimilarTasksThisMinute(t.toolName, t.inputJson, t.createdAt) > 0
                if (!exists) {
                    val id = agentDao.insertTask(t).toInt()
                    insertedTasks.add(t.copy(id = id))
                }
            }

            // Policy context
            val pcx = policy.buildPolicyContext(applicationContext)

            // Send approvals for newly created awaiting_approval tasks
            insertedTasks.filter { it.status == "awaiting_approval" }.forEach { pending ->
                val description = if (pending.toolName == "OptimizerTool") {
                    try {
                        val obj = org.json.JSONObject(pending.inputJson)
                        obj.optString("description", "Optimizer action")
                    } catch (_: Exception) { "Optimizer action" }
                } else {
                    "Agent proposes to run ${pending.toolName}. Review and approve to execute."
                }
                AgentNotifier.notifyApproval(
                    applicationContext,
                    pending.id,
                    pending.toolName,
                    description
                )
            }

            // Also notify for any existing awaiting_approval tasks (fallback)
            val pendingExisting = agentDao.getAwaitingApprovalTasks()
            pendingExisting.forEach { pending ->
                val description = if (pending.toolName == "OptimizerTool") {
                    try {
                        val obj = org.json.JSONObject(pending.inputJson)
                        obj.optString("description", "Optimizer action")
                    } catch (_: Exception) { "Optimizer action" }
                } else {
                    "Agent proposes to run ${pending.toolName}. Review and approve to execute."
                }
                AgentNotifier.notifyApproval(
                    applicationContext,
                    pending.id,
                    pending.toolName,
                    description
                )
            }

            // Execute read-only tasks always; execute actionable tasks only when approved.
            // Shadow mode does NOT block approved tasks; it only prevents auto-execution without approval.
            val executable = insertedTasks.filter { it.toolName == "InsightTool" || it.status == "approved" }
            for (task in executable) {
                val tool = tools.getTool(task.toolName)
                if (tool == null) {
                    LogUtils.w("AgentOrchestrator", "Unknown tool ${task.toolName}")
                    continue
                }
                // Heavy work allowed?
                if (task.toolName != "InsightTool" && !policy.allowHeavyWork(pcx)) {
                    LogUtils.d("AgentOrchestrator", "Policy blocked heavy task: ${task.toolName}")
                    continue
                }
                // If task requires approval and not approved, skip (already handled by filter)
                val start = System.currentTimeMillis()
                val result = tool.invoke(applicationContext, task.inputJson)
                val cost = System.currentTimeMillis() - start
                agentDao.insertObservation(
                    AgentObservation(
                        taskId = task.id,
                        outputJson = result.outputJson,
                        success = if (result.success) 1 else 0,
                        costMs = cost,
                        createdAt = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                    )
                )
                agentDao.updateTaskStatus(task.id, if (result.success) "succeeded" else "failed", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
            }

            // Record last run timestamp
            try {
                val sp = applicationContext.getSharedPreferences("agent_runtime", Context.MODE_PRIVATE)
                sp.edit().putString("last_run", nowIso).apply()
            } catch (e: Exception) {
                // Log preference save failures for debugging
                LogUtils.w("AgentOrchestrator", "Failed to save last run timestamp: ${e.message}")
            }

            // Retention: keep last 2 days
            val cutoff = LocalDateTime.now().minusDays(2).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            agentDao.deleteOldObservations(cutoff)
            agentDao.deleteOldTasks(cutoff)
            agentDao.deleteOldGoals(cutoff)

            Result.success()
        } catch (e: Exception) {
            LogUtils.e("AgentOrchestrator", "Error in agent loop", e)
            Result.retry()
        }
    }
}


