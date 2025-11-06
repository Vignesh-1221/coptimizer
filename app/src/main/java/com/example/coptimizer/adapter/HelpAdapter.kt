package com.example.coptimizer.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.coptimizer.R
import com.example.coptimizer.help.HelpItem
import com.example.coptimizer.help.HelpSection
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

/**
 * Adapter for displaying help sections and items
 */
class HelpAdapter(
    private val onItemClick: (HelpItem) -> Unit
) : ListAdapter<HelpSection, HelpAdapter.SectionViewHolder>(SectionDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SectionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_help_section, parent, false)
        return SectionViewHolder(view, onItemClick)
    }
    
    override fun onBindViewHolder(holder: SectionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    class SectionViewHolder(
        itemView: View,
        private val onItemClick: (HelpItem) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        
        private val sectionTitle: TextView = itemView.findViewById(R.id.textViewSectionTitle)
        private val itemsContainer: ViewGroup = itemView.findViewById(R.id.layoutItemsContainer)
        
        fun bind(section: HelpSection) {
            sectionTitle.text = section.title
            
            // Clear existing items
            itemsContainer.removeAllViews()
            
            // Add each help item
            section.items.forEach { item ->
                val itemView = LayoutInflater.from(itemView.context)
                    .inflate(R.layout.item_help_item, itemsContainer, false)
                
                val itemTitle: TextView = itemView.findViewById(R.id.textViewItemTitle)
                val itemDescription: TextView = itemView.findViewById(R.id.textViewItemDescription)
                val itemIcon: TextView = itemView.findViewById(R.id.textViewItemIcon)
                val actionButton: MaterialButton = itemView.findViewById(R.id.buttonAction)
                val cardView: MaterialCardView = itemView.findViewById(R.id.cardViewItem)
                
                itemTitle.text = item.title
                itemDescription.text = item.description
                itemIcon.text = item.icon
                
                if (item.actionText != null) {
                    actionButton.text = item.actionText
                    actionButton.visibility = View.VISIBLE
                    actionButton.setOnClickListener { onItemClick(item) }
                } else {
                    actionButton.visibility = View.GONE
                }
                
                cardView.setOnClickListener { onItemClick(item) }
                
                itemsContainer.addView(itemView)
            }
        }
    }
    
    class SectionDiffCallback : DiffUtil.ItemCallback<HelpSection>() {
        override fun areItemsTheSame(oldItem: HelpSection, newItem: HelpSection): Boolean {
            return oldItem.title == newItem.title
        }
        
        override fun areContentsTheSame(oldItem: HelpSection, newItem: HelpSection): Boolean {
            return oldItem == newItem
        }
    }
}
