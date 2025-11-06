package com.example.coptimizer

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.coptimizer.adapter.HelpAdapter
import com.example.coptimizer.databinding.ActivityHelpBinding
import com.example.coptimizer.help.HelpItem
import com.example.coptimizer.help.HelpSection

/**
 * Help and User Education Activity
 * Provides comprehensive guidance for using the optimization app
 */
class HelpActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityHelpBinding
    private lateinit var helpAdapter: HelpAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityHelpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Help & User Guide"
        
        setupRecyclerView()
        loadHelpContent()
    }
    
    private fun setupRecyclerView() {
        helpAdapter = HelpAdapter { helpItem ->
            // Handle help item click
            when (helpItem.id) {
                "permissions" -> {
                    val intent = android.content.Intent(this, PermissionRequestActivity::class.java)
                    startActivity(intent)
                }
                "test_mode" -> {
                    Toast.makeText(this, "Test mode is enabled by default for safety", Toast.LENGTH_LONG).show()
                }
                "real_optimizations" -> {
                    Toast.makeText(this, "Enable real optimizations only when you're ready for system modifications", Toast.LENGTH_LONG).show()
                }
                "troubleshooting" -> {
                    val intent = android.content.Intent(this, DebugActivity::class.java)
                    startActivity(intent)
                }
            }
        }
        
        binding.recyclerViewHelp.apply {
            layoutManager = LinearLayoutManager(this@HelpActivity)
            adapter = helpAdapter
        }
    }
    
    private fun loadHelpContent() {
        val helpSections = listOf(
            HelpSection(
                title = "🚀 Getting Started",
                items = listOf(
                    HelpItem(
                        id = "welcome",
                        title = "Welcome to Agentic Context-Aware Optimizer",
                        description = "This app monitors your device and automatically optimizes performance, battery life, and data usage based on real-time conditions.",
                        icon = "🎯"
                    ),
                    HelpItem(
                        id = "permissions",
                        title = "Grant Required Permissions",
                        description = "The app needs several permissions to monitor and optimize your device. Tap to open permission settings.",
                        icon = "🔐",
                        actionText = "Open Permissions"
                    ),
                    HelpItem(
                        id = "first_use",
                        title = "First Time Setup",
                        description = "1. Grant all permissions\n2. Start with Test Mode enabled\n3. Check analytics dashboard\n4. Enable real optimizations when ready",
                        icon = "⚙️"
                    )
                )
            ),
            HelpSection(
                title = "🎛️ Optimization Modes",
                items = listOf(
                    HelpItem(
                        id = "test_mode",
                        title = "Test Mode (Default)",
                        description = "Safe mode that shows what optimizations would be performed without actually changing your device settings. Perfect for learning how the app works.",
                        icon = "🧪"
                    ),
                    HelpItem(
                        id = "demo_mode",
                        title = "Demo Mode",
                        description = "Uses real device data but only logs optimization recommendations. No actual system modifications are made.",
                        icon = "📊"
                    ),
                    HelpItem(
                        id = "real_optimizations",
                        title = "Real Optimizations",
                        description = "Production mode that actually modifies your device settings to optimize performance. Only enable when you're ready!",
                        icon = "⚡"
                    )
                )
            ),
            HelpSection(
                title = "🔧 Optimization Features",
                items = listOf(
                    HelpItem(
                        id = "brightness",
                        title = "Auto-Brightness Control",
                        description = "Automatically reduces screen brightness when battery is low (< 20%) and brightness is high (> 70%) to save battery.",
                        icon = "☀️"
                    ),
                    HelpItem(
                        id = "wifi",
                        title = "Wi-Fi Saver",
                        description = "Disables Wi-Fi when signal strength is weak (< 30%) to prevent battery drain from poor connections.",
                        icon = "📶"
                    ),
                    HelpItem(
                        id = "battery",
                        title = "Battery Optimizer",
                        description = "Kills background processes for apps consuming excessive battery when drain rate is high (> 5% per 10 minutes).",
                        icon = "🔋"
                    ),
                    HelpItem(
                        id = "data",
                        title = "Data Saver",
                        description = "Restricts background data for apps when daily mobile data usage exceeds 100MB to save data costs.",
                        icon = "📊"
                    ),
                    HelpItem(
                        id = "performance",
                        title = "Performance Mode",
                        description = "Recommends battery saver mode when CPU usage is high (> 80%) or memory usage is high (> 85%).",
                        icon = "⚡"
                    )
                )
            ),
            HelpSection(
                title = "📱 How to Use",
                items = listOf(
                    HelpItem(
                        id = "dashboard",
                        title = "Main Dashboard",
                        description = "The main screen shows all optimization toggles and permission status. Enable/disable individual optimizations as needed.",
                        icon = "🏠"
                    ),
                    HelpItem(
                        id = "analytics",
                        title = "Analytics Dashboard",
                        description = "Tap any optimization card to view detailed analytics, charts, and real-time data for that optimization area.",
                        icon = "📈"
                    ),
                    HelpItem(
                        id = "actions",
                        title = "Optimizer Actions",
                        description = "View all optimization actions taken by the app, including timestamps, success/failure status, and details.",
                        icon = "📋"
                    ),
                    HelpItem(
                        id = "debug",
                        title = "Debug Information",
                        description = "Access detailed system information, permission status, and troubleshooting data for developers.",
                        icon = "🔍"
                    )
                )
            ),
            HelpSection(
                title = "🛡️ Safety & Privacy",
                items = listOf(
                    HelpItem(
                        id = "safety",
                        title = "Safety Features",
                        description = "• Test mode prevents accidental changes\n• Individual optimization toggles\n• Permission validation before actions\n• Only affects non-system apps",
                        icon = "🛡️"
                    ),
                    HelpItem(
                        id = "privacy",
                        title = "Privacy Protection",
                        description = "• All data stays on your device\n• No personal information transmitted\n• Automatic data cleanup after 7 days\n• You control all optimizations",
                        icon = "🔒"
                    ),
                    HelpItem(
                        id = "permissions_info",
                        title = "Why Permissions Are Needed",
                        description = "• WRITE_SETTINGS: Change brightness\n• CHANGE_WIFI_STATE: Manage Wi-Fi\n• KILL_BACKGROUND_PROCESSES: Optimize battery\n• PACKAGE_USAGE_STATS: Monitor app usage",
                        icon = "ℹ️"
                    )
                )
            ),
            HelpSection(
                title = "🔧 Troubleshooting",
                items = listOf(
                    HelpItem(
                        id = "troubleshooting",
                        title = "Common Issues",
                        description = "If optimizations aren't working, check:\n• All permissions are granted\n• Real optimizations are enabled\n• Device meets requirements (Android 8.0+)",
                        icon = "🔧",
                        actionText = "Open Debug Screen"
                    ),
                    HelpItem(
                        id = "permissions_help",
                        title = "Permission Problems",
                        description = "Some permissions require manual approval in device settings. The app will guide you through each permission request.",
                        icon = "🔐"
                    ),
                    HelpItem(
                        id = "data_issues",
                        title = "No Real Data",
                        description = "If analytics show sample data, check that permissions are granted and the device is properly configured for data collection.",
                        icon = "📊"
                    )
                )
            ),
            HelpSection(
                title = "📞 Support",
                items = listOf(
                    HelpItem(
                        id = "contact",
                        title = "Need Help?",
                        description = "If you're experiencing issues or have questions, check the debug screen for detailed information about your device and app status.",
                        icon = "📞"
                    ),
                    HelpItem(
                        id = "feedback",
                        title = "Feedback",
                        description = "Your feedback helps us improve the app. Use the debug screen to gather information about any issues you encounter.",
                        icon = "💬"
                    )
                )
            )
        )
        
        helpAdapter.submitList(helpSections)
    }
    
    override fun onSupportNavigateUp(): Boolean {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            onBackPressedDispatcher.onBackPressed()
        } else {
            @Suppress("DEPRECATION")
            onBackPressed()
        }
        return true
    }
}
