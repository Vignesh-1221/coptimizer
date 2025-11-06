package com.example.coptimizer.help

/**
 * Represents a single help item in the help system
 */
data class HelpItem(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val actionText: String? = null
)

/**
 * Represents a section of help items
 */
data class HelpSection(
    val title: String,
    val items: List<HelpItem>
)
