package com.example.coptimizer.automationdetector

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.coptimizer.R
import java.util.Locale
import com.example.coptimizer.databinding.ActivityAutomationsBinding
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.launch

/**
 * Main activity for displaying detected automations
 */
class AutomationsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityAutomationsBinding
    private val viewModel: AutomationsViewModel by viewModels()
    private lateinit var adapter: DetectedAutomationsAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Force log to always show up
        android.util.Log.i("AutomationsActivity", "=== AutomationsActivity onCreate() called ===")
        
        binding = ActivityAutomationsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupRecyclerView()
        setupObservers()
        setupClickListeners()
        
        // Start detection if not already running
        try {
            viewModel.startDetection()
            android.util.Log.i("AutomationsActivity", "Detection started successfully")
            
            // Show helpful message for first-time users
            showWelcomeMessage()
            
            // Check permissions for better detection
            checkAndRequestPermissions()
        } catch (e: Exception) {
            android.util.Log.e("AutomationsActivity", "Error starting detection", e)
            android.widget.Toast.makeText(this, "Error starting automation detection: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Detected Automations"
    }
    
    private fun setupRecyclerView() {
        adapter = DetectedAutomationsAdapter { automation ->
            openAutomationDetail(automation)
        }
        
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@AutomationsActivity)
            adapter = this@AutomationsActivity.adapter
        }
    }
    
    private fun setupObservers() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    viewModel.automations.collect { automations ->
                        android.util.Log.d("AutomationsActivity", "Received ${automations.size} automations")
                        adapter.submitList(automations)
                        updateEmptyState(automations.isEmpty())
                    }
                } catch (e: Exception) {
                    android.util.Log.e("AutomationsActivity", "Error observing automations", e)
                    android.widget.Toast.makeText(this@AutomationsActivity, "Error loading automations: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    viewModel.isScanning.collect { isScanning ->
                        binding.swipeRefresh.isRefreshing = isScanning
                        android.util.Log.d("AutomationsActivity", "Scanning state: $isScanning")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("AutomationsActivity", "Error observing scanning state", e)
                }
            }
        }
        
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    viewModel.summary.collect { summary ->
                        android.util.Log.d("AutomationsActivity", "Received summary: $summary")
                        updateSummary(summary)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("AutomationsActivity", "Error observing summary", e)
                }
            }
        }
    }
    
    private fun setupClickListeners() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.performFullScan()
        }
        
        binding.fabScan.setOnClickListener {
            viewModel.performFullScan()
        }
        
        binding.fabSettings.setOnClickListener {
            openSettings()
        }
        
        // Add test data generation button
        binding.emptyStateAction.setOnClickListener {
            checkPermissionsAndGenerateTestData()
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        binding.emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
        
        if (isEmpty) {
            binding.emptyStateTitle.text = "No Automations Detected"
            binding.emptyStateMessage.text = "Scan your device to detect real automations running in the background. The system will check for automation apps, accessibility services, and usage patterns."
            binding.emptyStateAction.text = "Scan Device Now"
            binding.emptyStateAction.setOnClickListener {
                viewModel.performFullScan()
            }
        }
    }
    
    private fun updateSummary(summary: AutomationSummary?) {
        summary?.let {
            binding.summaryCard.visibility = View.VISIBLE
            binding.totalAutomations.text = it.totalAutomations.toString()
            binding.activeAutomations.text = it.activeAutomations.toString()
            binding.whitelistedAutomations.text = it.whitelistedAutomations.toString()
            binding.averageConfidence.text = String.format(Locale.US, "%.1f%%", it.averageConfidence * 100)
            binding.averageImpact.text = String.format(Locale.US, "%.1f%%", it.averageImpact * 100)
        } ?: run {
            binding.summaryCard.visibility = View.GONE
        }
    }
    
    private fun openAutomationDetail(automation: DetectedAutomation) {
        val intent = Intent(this, AutomationDetailActivity::class.java)
        intent.putExtra("automation_id", automation.id)
        startActivity(intent)
    }
    
    private fun openSettings() {
        val intent = Intent(this, AutomationSettingsActivity::class.java)
        startActivity(intent)
    }
    
    private fun checkPermissionsAndGenerateTestData() {
        // Check if we have basic permissions
        val hasUsageStats = android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) != null
        
        if (!hasUsageStats) {
            android.widget.Toast.makeText(this, "Some permissions may be required for full automation detection. Generating test data anyway...", android.widget.Toast.LENGTH_LONG).show()
        }
        
        // Generate test data regardless
        viewModel.generateTestData()
    }
    
    private fun checkAndRequestPermissions() {
        // Check for usage stats permission
        val hasUsageStats = try {
            val usageStatsManager = getSystemService(android.content.Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
            val endTime = System.currentTimeMillis()
            val startTime = endTime - 1000 * 60 * 60 * 24 // 24 hours ago
            val usageStats = usageStatsManager.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
            usageStats.isNotEmpty()
        } catch (e: Exception) {
            false
        }
        
        if (!hasUsageStats) {
            android.widget.Toast.makeText(
                this,
                "Usage Stats permission required for better automation detection. Go to Settings > Apps > Special Access > Usage Access to enable.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
    
    private fun showWelcomeMessage() {
        // Show a helpful message for first-time users
        android.widget.Toast.makeText(
            this,
            "Welcome to Automation Detection! Scanning your device for real automations...",
            android.widget.Toast.LENGTH_LONG
        ).show()
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.automations_menu, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_scan -> {
                viewModel.performFullScan()
                true
            }
            R.id.action_settings -> {
                openSettings()
                true
            }
            R.id.action_export -> {
                exportAutomations()
                true
            }
            R.id.action_clear_whitelist -> {
                clearWhitelist()
                true
            }
            R.id.action_test_data -> {
                generateTestData()
                true
            }
            R.id.action_clear_test_data -> {
                clearTestData()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun exportAutomations() {
        lifecycleScope.launch {
            try {
                viewModel.exportAutomations()
                // Show success message
                LogUtils.d("AutomationsActivity", "Automations exported successfully")
            } catch (e: Exception) {
                LogUtils.e("AutomationsActivity", "Failed to export automations", e)
            }
        }
    }
    
    private fun clearWhitelist() {
        lifecycleScope.launch {
            try {
                viewModel.clearWhitelist()
                LogUtils.d("AutomationsActivity", "Whitelist cleared")
            } catch (e: Exception) {
                LogUtils.e("AutomationsActivity", "Failed to clear whitelist", e)
            }
        }
    }
    
    private fun generateTestData() {
        // Show immediate feedback
        android.widget.Toast.makeText(this, "Starting test data generation...", android.widget.Toast.LENGTH_SHORT).show()
        
        lifecycleScope.launch {
            try {
                viewModel.generateTestData()
                LogUtils.d("AutomationsActivity", "Test data generation requested")
            } catch (e: Exception) {
                LogUtils.e("AutomationsActivity", "Failed to generate test data", e)
                android.widget.Toast.makeText(this@AutomationsActivity, "Error generating test data: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun clearTestData() {
        // Show confirmation dialog
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Clear Test Data")
            .setMessage("Are you sure you want to clear all detected automations? This action cannot be undone.")
            .setPositiveButton("Clear") { _, _ ->
                // Show immediate feedback
                android.widget.Toast.makeText(this, "Clearing test data...", android.widget.Toast.LENGTH_SHORT).show()
                
                lifecycleScope.launch {
                    try {
                        viewModel.clearTestData()
                        LogUtils.d("AutomationsActivity", "Test data clear requested")
                        android.widget.Toast.makeText(this@AutomationsActivity, "Test data cleared successfully", android.widget.Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        LogUtils.e("AutomationsActivity", "Failed to clear test data", e)
                        android.widget.Toast.makeText(this@AutomationsActivity, "Error clearing test data: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        viewModel.stopDetection()
    }
}
