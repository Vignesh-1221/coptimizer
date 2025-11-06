package com.example.coptimizer.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.coptimizer.Automation
import com.example.coptimizer.databinding.ItemAutomationBinding

class AutomationAdapter(
    private val onItemClick: (Automation) -> Unit
) : ListAdapter<Automation, AutomationAdapter.AutomationViewHolder>(AutomationDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AutomationViewHolder {
        val binding = ItemAutomationBinding.inflate(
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
        private val binding: ItemAutomationBinding,
        private val onItemClick: (Automation) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(automation: Automation) {
            binding.apply {
                automationName.text = automation.name
                automationDescription.text = automation.description
                // Removed "Active" status text - hide the status view
                automationStatus.visibility = android.view.View.GONE
                
                root.setOnClickListener { onItemClick(automation) }
            }
        }
    }
    
    private class AutomationDiffCallback : DiffUtil.ItemCallback<Automation>() {
        override fun areItemsTheSame(oldItem: Automation, newItem: Automation): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: Automation, newItem: Automation): Boolean {
            return oldItem == newItem
        }
    }
}
