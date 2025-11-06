package com.example.coptimizer.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.coptimizer.R
import com.example.coptimizer.optimization.OptimizationLog
import java.time.format.DateTimeFormatter

class OptimizationLogAdapter(
    private val onItemClick: (OptimizationLog) -> Unit
) : ListAdapter<OptimizationLog, OptimizationLogAdapter.LogViewHolder>(LogDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_optimization_log, parent, false)
        return LogViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class LogViewHolder(
        itemView: View,
        private val onItemClick: (OptimizationLog) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        
        private val textViewTime: TextView = itemView.findViewById(R.id.textViewTime)
        private val textViewAction: TextView = itemView.findViewById(R.id.textViewAction)
        private val textViewStatus: TextView = itemView.findViewById(R.id.textViewStatus)
        private val textViewType: TextView = itemView.findViewById(R.id.textViewType)

        fun bind(log: OptimizationLog) {
            // Format timestamp
            val formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm")
            textViewTime.text = log.timestamp.format(formatter)
            
            // Set action description
            textViewAction.text = log.description
            
            // Set status with color
            if (log.success) {
                textViewStatus.text = "✓ Success"
                textViewStatus.setTextColor(itemView.context.getColor(android.R.color.holo_green_dark))
            } else {
                textViewStatus.text = "✗ Failed"
                textViewStatus.setTextColor(itemView.context.getColor(android.R.color.holo_red_dark))
            }
            
            // Set optimization type
            textViewType.text = when (log.type) {
                com.example.coptimizer.optimization.OptimizationType.BRIGHTNESS_REDUCTION -> "Brightness"
                com.example.coptimizer.optimization.OptimizationType.WIFI_DISABLE -> "Wi-Fi"
                com.example.coptimizer.optimization.OptimizationType.WIFI_ENABLE -> "Wi-Fi"
                com.example.coptimizer.optimization.OptimizationType.BACKGROUND_APPS_KILL -> "Battery"
                com.example.coptimizer.optimization.OptimizationType.DATA_RESTRICTION -> "Data"
                com.example.coptimizer.optimization.OptimizationType.PERFORMANCE_MODE_ENABLE -> "Performance"
                com.example.coptimizer.optimization.OptimizationType.BATTERY_SAVER_ENABLE -> "Battery Saver"
                com.example.coptimizer.optimization.OptimizationType.AUTOMATION_RESTRICTION -> "Automation Restriction"
                com.example.coptimizer.optimization.OptimizationType.AUTOMATION_QUARANTINE -> "Automation Quarantine"
                com.example.coptimizer.optimization.OptimizationType.AUTOMATION_MONITOR -> "Automation Monitor"
                com.example.coptimizer.optimization.OptimizationType.NETWORK_OPTIMIZATION -> "Network Optimization"
                com.example.coptimizer.optimization.OptimizationType.NETWORK_CONTEXT_OPTIMIZATION -> "🌐 Network Context"
                com.example.coptimizer.optimization.OptimizationType.ADAPTIVE_WORK_SCHEDULING -> "🧩 Smart Scheduling"
                com.example.coptimizer.optimization.OptimizationType.THERMAL_AWARE_PERFORMANCE -> "⚡ Thermal Control"
            }
            
            // Set click listener
            itemView.setOnClickListener { onItemClick(log) }
        }
    }

    class LogDiffCallback : DiffUtil.ItemCallback<OptimizationLog>() {
        override fun areItemsTheSame(oldItem: OptimizationLog, newItem: OptimizationLog): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: OptimizationLog, newItem: OptimizationLog): Boolean {
            return oldItem == newItem
        }
    }
}
