package com.example.coptimizer

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.example.coptimizer.optimization.OptimizationConfig

/**
 * Welcome dialog shown to first-time users
 */
class WelcomeDialog {
    
    companion object {
        private const val PREFS_NAME = "welcome_prefs"
        private const val KEY_WELCOME_SHOWN = "welcome_shown"
        
        /**
         * Check if welcome dialog should be shown
         */
        fun shouldShowWelcome(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return !prefs.getBoolean(KEY_WELCOME_SHOWN, false)
        }
        
        /**
         * Mark welcome dialog as shown
         */
        fun markWelcomeShown(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_WELCOME_SHOWN, true).apply()
        }
        
        /**
         * Show welcome dialog
         */
        fun show(context: Context, onComplete: () -> Unit = {}) {
            val dialog = AlertDialog.Builder(context)
                .setTitle("🎉 Welcome to Agentic Context-Aware Optimizer!")
                .setMessage(buildWelcomeMessage())
                .setPositiveButton("Get Started") { dialog, _ ->
                    markWelcomeShown(context)
                    dialog.dismiss()
                    onComplete()
                }
                .setNeutralButton("View Help") { dialog, _ ->
                    markWelcomeShown(context)
                    dialog.dismiss()
                    val intent = Intent(context, HelpActivity::class.java)
                    context.startActivity(intent)
                    onComplete()
                }
                .setCancelable(false)
                .create()
            
            dialog.show()
            
            // Customize the dialog appearance
            dialog.setOnShowListener {
                val positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                val neutralButton = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                
                positiveButton?.setTextColor(context.getColor(android.R.color.holo_blue_dark))
                neutralButton?.setTextColor(context.getColor(android.R.color.holo_green_dark))
            }
        }
        
        private fun buildWelcomeMessage(): String {
            return """
                🚀 Your intelligent Android optimization companion is ready!
                
                This app monitors your device and automatically optimizes:
                • 🔋 Battery life
                • 📶 Wi-Fi usage  
                • ☀️ Screen brightness
                • 📊 Data consumption
                • ⚡ Performance
                
                🛡️ Safety First:
                • Test mode is enabled by default
                • No changes until you're ready
                • Full control over all optimizations
                
                📱 Next Steps:
                1. Grant permissions for full functionality
                2. Explore the analytics dashboard
                3. Enable real optimizations when ready
                
                Ready to optimize your device?
            """.trimIndent()
        }
    }
}
