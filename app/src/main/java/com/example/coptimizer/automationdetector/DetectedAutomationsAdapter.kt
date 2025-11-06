package com.example.coptimizer.automationdetector

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.coptimizer.R
import com.example.coptimizer.databinding.ItemDetectedAutomationBinding
import java.time.format.DateTimeFormatter

/**
 * Adapter for displaying detected automations in a RecyclerView
 */
class DetectedAutomationsAdapter(
    private val onItemClick: (DetectedAutomation) -> Unit
) : ListAdapter<DetectedAutomation, DetectedAutomationsAdapter.AutomationViewHolder>(AutomationDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AutomationViewHolder {
        val binding = ItemDetectedAutomationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AutomationViewHolder(binding, onItemClick)
    }
    
    override fun onBindViewHolder(holder: AutomationViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    class AutomationViewHolder(
        private val binding: ItemDetectedAutomationBinding,
        private val onItemClick: (DetectedAutomation) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(automation: DetectedAutomation) {
            binding.apply {
                automationName.text = automation.appName
                automationPackage.text = automation.packageName
                automationTypeText.text = automation.automationType.name
                automationSourceText.text = automation.source.name
                
                // Format confidence and impact scores
                confidenceScore.text = "${(automation.confidenceScore * 100).toInt()}%"
                impactScore.text = "${(automation.impactScore * 100).toInt()}%"
                
                // Set confidence color
                val confidenceColor = when {
                    automation.confidenceScore >= 0.8f -> ContextCompat.getColor(root.context, R.color.success_color)
                    automation.confidenceScore >= 0.6f -> ContextCompat.getColor(root.context, R.color.warning_color)
                    else -> ContextCompat.getColor(root.context, R.color.error_color)
                }
                confidenceScore.setTextColor(confidenceColor)
                
                // Set impact color
                val impactColor = when {
                    automation.impactScore >= 0.7f -> ContextCompat.getColor(root.context, R.color.error_color)
                    automation.impactScore >= 0.4f -> ContextCompat.getColor(root.context, R.color.warning_color)
                    else -> ContextCompat.getColor(root.context, R.color.success_color)
                }
                impactScore.setTextColor(impactColor)
                
                // Format last detected time
                val formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm")
                lastDetected.text = automation.lastDetected.format(formatter)
                
                // Set detection count
                detectionCount.text = automation.detectionCount.toString()
                
                // Set whitelist status
                whitelistStatus.text = if (automation.isWhitelisted) "Whitelisted" else "Not Whitelisted"
                whitelistStatus.setTextColor(
                    if (automation.isWhitelisted) 
                        ContextCompat.getColor(root.context, R.color.success_color)
                    else 
                        ContextCompat.getColor(root.context, R.color.text_secondary)
                )
                
                // Set suspicious status
                if (automation.isMarkedSuspicious) {
                    suspiciousIndicator.visibility = android.view.View.VISIBLE
                } else {
                    suspiciousIndicator.visibility = android.view.View.GONE
                }
                
                root.setOnClickListener { onItemClick(automation) }
            }
        }
    }
    
    private class AutomationDiffCallback : DiffUtil.ItemCallback<DetectedAutomation>() {
        override fun areItemsTheSame(oldItem: DetectedAutomation, newItem: DetectedAutomation): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: DetectedAutomation, newItem: DetectedAutomation): Boolean {
            return oldItem == newItem
        }
    }
}