package com.example.coptimizer.automationdetector

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.coptimizer.R
import java.time.format.DateTimeFormatter

/**
 * Adapter for displaying automation evidence
 */
class AutomationEvidenceAdapter : ListAdapter<AutomationEvidence, AutomationEvidenceAdapter.EvidenceViewHolder>(EvidenceDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EvidenceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_automation_evidence, parent, false)
        return EvidenceViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: EvidenceViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    class EvidenceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        
        private val evidenceIcon: ImageView = itemView.findViewById(R.id.evidence_icon)
        private val evidenceTitle: TextView = itemView.findViewById(R.id.evidence_title)
        private val evidenceDescription: TextView = itemView.findViewById(R.id.evidence_description)
        private val evidenceConfidence: TextView = itemView.findViewById(R.id.evidence_confidence)
        private val evidenceTimestamp: TextView = itemView.findViewById(R.id.evidence_timestamp)
        private val evidenceStatus: View = itemView.findViewById(R.id.evidence_status)
        
        fun bind(evidence: AutomationEvidence) {
            evidenceTitle.text = evidence.title
            evidenceDescription.text = evidence.description
            
            // Confidence
            val confidencePercent = (evidence.confidence * 100).toInt()
            evidenceConfidence.text = "${confidencePercent}%"
            
            // Timestamp
            val formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm")
            evidenceTimestamp.text = evidence.timestamp.format(formatter)
            
            // Status indicator
            evidenceStatus.visibility = if (evidence.isActive) View.VISIBLE else View.GONE
            
            // Set icon and colors based on evidence type
            setEvidenceType(evidence.evidenceType)
            setConfidenceColor(evidence.confidence)
        }
        
        private fun setEvidenceType(type: EvidenceType) {
            val (iconRes, colorRes) = when (type) {
                EvidenceType.MANIFEST_RECEIVER -> R.drawable.ic_receiver to R.color.evidence_manifest
                EvidenceType.MANIFEST_SERVICE -> R.drawable.ic_service to R.color.evidence_manifest
                EvidenceType.MANIFEST_PERMISSION -> R.drawable.ic_permission to R.color.evidence_manifest
                EvidenceType.USAGE_PATTERN -> R.drawable.ic_usage to R.color.evidence_dynamic
                EvidenceType.NETWORK_PATTERN -> R.drawable.ic_network to R.color.evidence_dynamic
                EvidenceType.CPU_PATTERN -> R.drawable.ic_cpu to R.color.evidence_dynamic
                EvidenceType.SETTING_CHANGE -> R.drawable.ic_settings to R.color.evidence_correlation
                EvidenceType.PROCESS_ACTIVITY -> R.drawable.ic_process to R.color.evidence_dynamic
                EvidenceType.KNOWN_APP -> R.drawable.ic_known_app to R.color.evidence_known
                EvidenceType.ACCESSIBILITY_SERVICE -> R.drawable.ic_accessibility to R.color.evidence_manifest
                EvidenceType.NOTIFICATION_LISTENER -> R.drawable.ic_notification to R.color.evidence_manifest
                EvidenceType.BATTERY_IMPACT -> R.drawable.ic_battery to R.color.evidence_impact
                EvidenceType.DATA_USAGE -> R.drawable.ic_data to R.color.evidence_impact
                EvidenceType.TIME_CORRELATION -> R.drawable.ic_time to R.color.evidence_correlation
                EvidenceType.SYSTEM_EVENT -> R.drawable.ic_system to R.color.evidence_correlation
            }
            
            evidenceIcon.setImageResource(iconRes)
            evidenceIcon.setColorFilter(ContextCompat.getColor(itemView.context, colorRes))
        }
        
        private fun setConfidenceColor(confidence: Float) {
            val color = when {
                confidence >= 0.8f -> ContextCompat.getColor(itemView.context, R.color.confidence_high)
                confidence >= 0.6f -> ContextCompat.getColor(itemView.context, R.color.confidence_medium)
                else -> ContextCompat.getColor(itemView.context, R.color.confidence_low)
            }
            evidenceConfidence.setTextColor(color)
        }
    }
    
    class EvidenceDiffCallback : DiffUtil.ItemCallback<AutomationEvidence>() {
        override fun areItemsTheSame(oldItem: AutomationEvidence, newItem: AutomationEvidence): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: AutomationEvidence, newItem: AutomationEvidence): Boolean {
            return oldItem == newItem
        }
    }
}
