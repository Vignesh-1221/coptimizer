package com.example.coptimizer.agent

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.coptimizer.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.coptimizer.worker.AgentOrchestratorWorker

class AgentApprovalReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1)
        if (taskId <= 0) return
        val action = intent.action ?: return
        val db = AppDatabase.getDatabase(context)
        val dao = db.agentDao()
        val nowIso = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        CoroutineScope(Dispatchers.IO).launch {
            when (action) {
                ACTION_APPROVE -> dao.updateTaskStatus(taskId, "approved", nowIso)
                ACTION_DENY -> dao.updateTaskStatus(taskId, "skipped", nowIso)
            }
            // Trigger the agent immediately to act on the new status
            try {
                val req = OneTimeWorkRequestBuilder<AgentOrchestratorWorker>().build()
                WorkManager.getInstance(context).enqueue(req)
            } catch (_: Exception) {
                // Best-effort: if enqueue fails, periodic run will pick it up
            }
        }
    }

    companion object {
        const val ACTION_APPROVE = "com.example.coptimizer.agent.APPROVE"
        const val ACTION_DENY = "com.example.coptimizer.agent.DENY"
        const val EXTRA_TASK_ID = "taskId"
    }
}


