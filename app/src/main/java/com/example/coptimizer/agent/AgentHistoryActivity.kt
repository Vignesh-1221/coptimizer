package com.example.coptimizer.agent

import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.example.coptimizer.database.AppDatabase
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class AgentHistoryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(com.example.coptimizer.R.layout.activity_agent_history)
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(com.example.coptimizer.R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Agent History"

        val container = findViewById<LinearLayout>(com.example.coptimizer.R.id.content_container)

        val title = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTextColor(getColor(com.example.coptimizer.R.color.text_primary))
            text = modeTitle()
        }
        val subtitle = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(getColor(com.example.coptimizer.R.color.text_secondary))
            text = lastRunText()
        }

        // Shadow mode toggle
        val modeToggle = androidx.appcompat.widget.SwitchCompat(this).apply {
            text = "Shadow mode (propose only)"
            isChecked = AgentConfig.isShadowMode(this@AgentHistoryActivity)
            setOnCheckedChangeListener { _, checked ->
                AgentConfig.setShadowMode(this@AgentHistoryActivity, checked)
                title.text = modeTitle()
            }
        }

        val recycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@AgentHistoryActivity)
        }
        val adapter = AgentTaskAdapter()
        recycler.adapter = adapter

        container.addView(title, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        container.addView(subtitle, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        container.addView(modeToggle, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        container.addView(recycler, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val dao = AppDatabase.getDatabase(this).agentDao()
        val highlightId = intent.getIntExtra(EXTRA_HIGHLIGHT_TASK_ID, -1)
        adapter.highlightedTaskId = if (highlightId > 0) highlightId else null
        lifecycleScope.launch {
            // Poll recent tasks periodically
            while (true) {
                val tasks = dao.getRecentTasks(200)
                val rows = tasks.map { t ->
                    val details = if (t.toolName == "InsightTool" && t.status == "succeeded") {
                        try {
                            val obs = dao.getObservationsForTask(t.id).first()
                            if (obs.isNotEmpty()) formatInsightDetails(obs.first().outputJson) else ""
                        } catch (_: Exception) { "" }
                    } else if (t.toolName == "OptimizerTool") {
                        try {
                            val obj = org.json.JSONObject(t.inputJson)
                            obj.optString("description", "")
                        } catch (_: Exception) { "" }
                    } else ""
                    AgentTaskAdapter.Row(
                        id = t.id,
                        status = t.status,
                        tool = t.toolName,
                        time = t.createdAt.replace('T', ' '),
                        details = details
                    )
                }
                adapter.submit(rows)
                subtitle.text = lastRunText()
                if (adapter.highlightedTaskId != null) {
                    val idx = rows.indexOfFirst { it.id == adapter.highlightedTaskId }
                    if (idx >= 0) recycler.scrollToPosition(idx)
                }
                kotlinx.coroutines.delay(4000)
            }
        }
    }

    private fun getActionBarSizePx(): Int {
        val tv = TypedValue()
        return if (theme.resolveAttribute(android.R.attr.actionBarSize, tv, true)) {
            TypedValue.complexToDimensionPixelSize(tv.data, resources.displayMetrics)
        } else dp(56)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_HIGHLIGHT_TASK_ID = "extra_highlight_task_id"
    }

    private fun modeTitle(): String {
        return if (AgentConfig.isShadowMode(this)) "Agent history  •  Shadow mode" else "Agent history  •  Execute mode"
    }

    private fun lastRunText(): String {
        return try {
            val sp = getSharedPreferences("agent_runtime", MODE_PRIVATE)
            val ts = sp.getString("last_run", null)
            if (ts == null) "Last run: unknown" else "Last run: ${ts.replace('T', ' ')}"
        } catch (_: Exception) { "Last run: unknown" }
    }

    private fun formatInsightDetails(json: String): String {
        return try {
            val obj = org.json.JSONObject(json)
            val battery = obj.optString("battery", "")
            val network = obj.optString("networkType", "")
            val cpu = obj.optString("cpuUsage", "")
            val memory = obj.optString("memoryUsage", "")
            val parts = mutableListOf<String>()
            if (battery.isNotEmpty()) parts.add("Battery: ${battery}%")
            if (network.isNotEmpty()) parts.add("Network: $network")
            if (cpu.isNotEmpty()) parts.add("CPU: ${cpu}%")
            if (memory.isNotEmpty()) parts.add("Memory: ${memory}%")
            if (parts.isEmpty()) json else parts.joinToString(" • ")
        } catch (_: Exception) { json }
    }
}


