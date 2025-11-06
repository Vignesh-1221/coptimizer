package com.example.coptimizer.agent

import android.content.Context
import com.example.coptimizer.optimization.OptimizationAction
import com.example.coptimizer.optimization.OptimizationExecutor
import org.json.JSONObject

data class OptimizerActionInput(
    val actionId: Int,
    val actionType: String,
    val description: String,
    val parametersJson: String
)

class OptimizerTool(private val appContext: Context) : Tool {
    override val name: String = "OptimizerTool"

    override suspend fun invoke(context: Context, inputJson: String): ToolResult {
        val start = System.currentTimeMillis()
        return try {
            val obj = JSONObject(inputJson)
            val input = OptimizerActionInput(
                actionId = obj.optInt("actionId"),
                actionType = obj.optString("actionType"),
                description = obj.optString("description"),
                parametersJson = obj.optString("parametersJson", "{}")
            )
            val executor = OptimizationExecutor(context)
            // Reconstruct parameters map from JSON string map
            val paramsObj = JSONObject(input.parametersJson.ifBlank { "{}" })
            val params = mutableMapOf<String, Any>()
            paramsObj.keys().forEachRemaining { key ->
                params[key] = paramsObj.get(key)
            }
            
            val optAction = OptimizationAction(
                id = input.actionId,
                type = com.example.coptimizer.optimization.OptimizationType.valueOf(input.actionType),
                description = input.description,
                timestamp = java.time.LocalDateTime.now(),
                parameters = params
            )
            val result = executor.executeAction(optAction)
            val outputJson = JSONObject()
                .put("success", result.success)
                .put("description", result.description)
                .put("errorMessage", result.errorMessage ?: "")
                .toString()
            ToolResult(outputJson, result.success, System.currentTimeMillis() - start)
        } catch (e: Exception) {
            ToolResult("{\"success\":\"false\",\"error\":\"${e.message}\"}", false, System.currentTimeMillis() - start)
        }
    }
}
