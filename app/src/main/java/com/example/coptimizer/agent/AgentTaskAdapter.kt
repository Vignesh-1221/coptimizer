package com.example.coptimizer.agent

import android.graphics.Typeface
import androidx.core.content.ContextCompat
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AgentTaskAdapter : RecyclerView.Adapter<AgentTaskAdapter.VH>() {
    data class Row(val id: Int, val status: String, val tool: String, val time: String, val details: String = "")

    private val rows = mutableListOf<Row>()
    var highlightedTaskId: Int? = null

    fun submit(newRows: List<Row>) {
        rows.clear()
        rows.addAll(newRows)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val container = LinearLayout(parent.context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        val primary = ContextCompat.getColor(parent.context, com.example.coptimizer.R.color.text_primary)
        val secondary = ContextCompat.getColor(parent.context, com.example.coptimizer.R.color.text_secondary)
        val line1 = TextView(parent.context).apply {
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(primary)
        }
        val line2 = TextView(parent.context).apply {
            textSize = 13f
            // Use primary text color for better readability per design feedback
            setTextColor(primary)
        }
        container.addView(line1)
        container.addView(line2)
        return VH(container, line1, line2)
    }

    override fun getItemCount(): Int = rows.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = rows[position]
        val toolDisplay = when (r.tool) {
            "InsightTool" -> "Device Check"
            "OptimizerTool" -> "Optimization"
            "CleanupTool" -> "Cleanup"
            else -> r.tool
        }
        holder.line1.text = "#${r.id}  [${r.status}]  $toolDisplay"
        holder.line2.text = if (r.details.isNotEmpty()) r.details else r.time
        val isHighlight = highlightedTaskId == r.id
        holder.container.alpha = if (isHighlight) 1.0f else 0.9f
        holder.container.setBackgroundColor(
            if (isHighlight) 0x22_00FF00 else 0x00_000000
        )
    }

    class VH(
        val container: LinearLayout,
        val line1: TextView,
        val line2: TextView
    ) : RecyclerView.ViewHolder(container)
}


