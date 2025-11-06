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
 * Adapter for displaying automation events timeline
 */
class AutomationEventsAdapter : ListAdapter<AutomationEvent, AutomationEventsAdapter.EventViewHolder>(EventDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_automation_event, parent, false)
        return EventViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    class EventViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        
        private val eventIcon: ImageView = itemView.findViewById(R.id.event_icon)
        private val eventDescription: TextView = itemView.findViewById(R.id.event_description)
        private val eventTimestamp: TextView = itemView.findViewById(R.id.event_timestamp)
        private val eventImpact: TextView = itemView.findViewById(R.id.event_impact)
        private val timelineIndicator: View = itemView.findViewById(R.id.timeline_indicator)
        
        fun bind(event: AutomationEvent) {
            eventDescription.text = event.description
            
            // Timestamp
            val formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm:ss")
            eventTimestamp.text = event.timestamp.format(formatter)
            
            // Impact
            if (event.impact > 0) {
                val impactPercent = (event.impact * 100).toInt()
                eventImpact.text = "${impactPercent}% impact"
                eventImpact.visibility = View.VISIBLE
            } else {
                eventImpact.visibility = View.GONE
            }
            
            // Set icon and colors based on event type
            setEventType(event.eventType)
            setImpactColor(event.impact)
        }
        
        private fun setEventType(type: EventType) {
            val (iconRes, colorRes) = when (type) {
                EventType.DETECTED -> R.drawable.ic_detected to R.color.event_detected
                EventType.RUN_DETECTED -> R.drawable.ic_run to R.color.event_run
                EventType.SETTING_CHANGED -> R.drawable.ic_settings to R.color.event_setting
                EventType.NETWORK_ACTIVITY -> R.drawable.ic_network to R.color.event_network
                EventType.CPU_SPIKE -> R.drawable.ic_cpu to R.color.event_cpu
                EventType.BATTERY_IMPACT -> R.drawable.ic_battery to R.color.event_battery
                EventType.DATA_USAGE -> R.drawable.ic_data to R.color.event_data
                EventType.USER_ACTION -> R.drawable.ic_user to R.color.event_user
                EventType.EVIDENCE_ADDED -> R.drawable.ic_evidence to R.color.event_evidence
                EventType.CONFIDENCE_CHANGED -> R.drawable.ic_confidence to R.color.event_confidence
                EventType.WHITELISTED -> R.drawable.ic_whitelist to R.color.event_whitelist
                EventType.MARKED_SUSPICIOUS -> R.drawable.ic_suspicious to R.color.event_suspicious
            }
            
            eventIcon.setImageResource(iconRes)
            eventIcon.setColorFilter(ContextCompat.getColor(itemView.context, colorRes))
            timelineIndicator.setBackgroundColor(ContextCompat.getColor(itemView.context, colorRes))
        }
        
        private fun setImpactColor(impact: Float) {
            val color = when {
                impact >= 0.7f -> ContextCompat.getColor(itemView.context, R.color.impact_high)
                impact >= 0.4f -> ContextCompat.getColor(itemView.context, R.color.impact_medium)
                impact > 0f -> ContextCompat.getColor(itemView.context, R.color.impact_low)
                else -> ContextCompat.getColor(itemView.context, R.color.event_default)
            }
            eventImpact.setTextColor(color)
        }
    }
    
    class EventDiffCallback : DiffUtil.ItemCallback<AutomationEvent>() {
        override fun areItemsTheSame(oldItem: AutomationEvent, newItem: AutomationEvent): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: AutomationEvent, newItem: AutomationEvent): Boolean {
            return oldItem == newItem
        }
    }
}
