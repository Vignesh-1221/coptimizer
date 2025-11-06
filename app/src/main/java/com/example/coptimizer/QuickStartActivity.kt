package com.example.coptimizer

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.coptimizer.optimization.OptimizationConfig
import com.google.android.material.card.MaterialCardView

/**
 * Quick Start Guide Activity
 * Provides step-by-step guidance for new users
 */
class QuickStartActivity : AppCompatActivity() {
    
    private var currentStep = 0
    private val steps = listOf(
        Step(
            title = "🎯 Welcome!",
            description = "Your intelligent Android optimization companion is ready to help optimize your device's performance, battery life, and data usage.",
            buttonText = "Let's Start",
            showSkip = false
        ),
        Step(
            title = "🔐 Step 1: Grant Permissions",
            description = "The app needs several permissions to monitor and optimize your device. This is essential for full functionality.",
            buttonText = "Grant Permissions",
            showSkip = true
        ),
        Step(
            title = "🧪 Step 2: Test Mode (Safe)",
            description = "Test mode is enabled by default. This shows you what optimizations would be performed without actually changing your device settings.",
            buttonText = "Continue",
            showSkip = true
        ),
        Step(
            title = "📊 Step 3: Explore Analytics",
            description = "Check out the analytics dashboard to see real-time data about your device's battery, brightness, Wi-Fi, and performance.",
            buttonText = "View Analytics",
            showSkip = true
        ),
        Step(
            title = "⚡ Step 4: Enable Real Optimizations",
            description = "When you're ready, enable real optimizations to actually modify your device settings for better performance.",
            buttonText = "Enable Real Optimizations",
            showSkip = true
        ),
        Step(
            title = "🎉 You're All Set!",
            description = "Your optimization system is now active! The app will automatically monitor and optimize your device every 5 minutes.",
            buttonText = "Finish",
            showSkip = false
        )
    )
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quick_start)
        
        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Quick Start Guide"
        
        showCurrentStep()
    }
    
    private fun showCurrentStep() {
        if (currentStep >= steps.size) {
            finish()
            return
        }
        
        val step = steps[currentStep]
        
        findViewById<TextView>(R.id.textViewStepTitle).text = step.title
        findViewById<TextView>(R.id.textViewStepDescription).text = step.description
        findViewById<Button>(R.id.buttonNext).text = step.buttonText
        findViewById<Button>(R.id.buttonSkip).visibility = if (step.showSkip) android.view.View.VISIBLE else android.view.View.GONE
        
        // Update progress
        val progress = ((currentStep + 1) * 100) / steps.size
        findViewById<TextView>(R.id.textViewProgress).text = "Step ${currentStep + 1} of ${steps.size} ($progress%)"
        
        // Handle button clicks
        findViewById<Button>(R.id.buttonNext).setOnClickListener {
            handleStepAction()
        }
        
        findViewById<Button>(R.id.buttonSkip).setOnClickListener {
            currentStep++
            showCurrentStep()
        }
    }
    
    private fun handleStepAction() {
        when (currentStep) {
            0 -> {
                currentStep++
                showCurrentStep()
            }
            1 -> {
                // Open permissions
                val intent = Intent(this, PermissionRequestActivity::class.java)
                startActivity(intent)
                currentStep++
                showCurrentStep()
            }
            2 -> {
                // Continue to next step
                currentStep++
                showCurrentStep()
            }
            3 -> {
                // Go back to main activity to view analytics
                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
                currentStep++
                showCurrentStep()
            }
            4 -> {
                // Enable real optimizations
                OptimizationConfig.setRealOptimizationsEnabled(this, true)
                currentStep++
                showCurrentStep()
            }
            5 -> {
                // Finish
                finish()
            }
        }
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
    
    data class Step(
        val title: String,
        val description: String,
        val buttonText: String,
        val showSkip: Boolean
    )
}
