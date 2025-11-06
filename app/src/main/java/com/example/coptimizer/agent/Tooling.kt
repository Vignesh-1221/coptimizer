package com.example.coptimizer.agent

import android.content.Context

interface Tool {
    val name: String
    suspend fun invoke(context: Context, inputJson: String): ToolResult
}

data class ToolResult(
    val outputJson: String,
    val success: Boolean,
    val costMs: Long
)

class ToolRegistry(private val tools: Map<String, Tool>) {
    fun getTool(name: String): Tool? = tools[name]

    companion object {
        fun from(vararg tool: Tool): ToolRegistry = ToolRegistry(tool.associateBy { it.name })
    }
}


