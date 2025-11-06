package com.example.coptimizer.agent

import android.content.Context
import com.example.coptimizer.database.AppDatabase
import java.time.format.DateTimeFormatter

class InsightTool : Tool {
    override val name: String = "InsightTool"
    override suspend fun invoke(context: Context, inputJson: String): ToolResult {
        val db = AppDatabase.getDatabase(context)
        val recent = db.contextDataDao().getRecentDataSync(10)
        val summary = if (recent.isEmpty()) {
            mapOf("message" to "No recent context available")
        } else {
            val latest = recent.first()
            mapOf(
                "battery" to latest.batteryLevel,
                "networkType" to latest.networkType,
                "cpuUsage" to latest.cpuUsage,
                "memoryUsage" to latest.memoryUsage
            )
        }
        val json = "{" + summary.entries.joinToString(",") { "\"${it.key}\":\"${it.value}\"" } + "}"
        return ToolResult(outputJson = json, success = true, costMs = 5)
    }
}

class CleanupTool : Tool {
    override val name: String = "CleanupTool"
    override suspend fun invoke(context: Context, inputJson: String): ToolResult {
        // Dry-run: do nothing destructive; just report what would be done
        val nowIso = java.time.LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        val output = "{\"dryRun\":true,\"wouldDelete\":[\"cache\"],\"at\":\"$nowIso\"}"
        return ToolResult(outputJson = output, success = true, costMs = 10)
    }
}


