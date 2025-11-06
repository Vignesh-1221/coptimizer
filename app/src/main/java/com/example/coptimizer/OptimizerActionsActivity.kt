package com.example.coptimizer

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.coptimizer.adapter.OptimizationLogAdapter
import com.example.coptimizer.databinding.ActivityOptimizerActionsBinding
import com.example.coptimizer.optimization.OptimizationManager
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class OptimizerActionsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityOptimizerActionsBinding
    private lateinit var optimizationManager: OptimizationManager
    private lateinit var logAdapter: OptimizationLogAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityOptimizerActionsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Optimizer Actions"
        
        // Set up toolbar menu
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.clear_actions_menu -> {
                    showClearActionsDialog()
                    true
                }
                else -> false
            }
        }
        
        optimizationManager = OptimizationManager(this)
        
        setupRecyclerView()
        observeOptimizationLogs()
        setupStats()
    }
    
    private fun setupRecyclerView() {
        logAdapter = OptimizationLogAdapter { log ->
            // Show detailed log information
            Toast.makeText(this, "Action: ${log.description}\nSuccess: ${log.success}", Toast.LENGTH_LONG).show()
        }
        
        binding.recyclerViewLogs.apply {
            layoutManager = LinearLayoutManager(this@OptimizerActionsActivity)
            adapter = logAdapter
        }
    }
    
    private fun observeOptimizationLogs() {
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                // Get logs from last 7 days
                val since = LocalDateTime.now().minusDays(7)
                optimizationManager.getRecentLogs(since).collect { logs ->
                    logAdapter.submitList(logs)
                    
                    // Update empty state
                    if (logs.isEmpty()) {
                        binding.textViewEmptyState.visibility = android.view.View.VISIBLE
                        binding.recyclerViewLogs.visibility = android.view.View.GONE
                    } else {
                        binding.textViewEmptyState.visibility = android.view.View.GONE
                        binding.recyclerViewLogs.visibility = android.view.View.VISIBLE
                    }
                }
            }
        }
    }
    
    private fun setupStats() {
        lifecycleScope.launch {
            try {
                val (successful, failed) = optimizationManager.getOptimizationStats()
                val total = successful + failed
                val successRate = if (total > 0) (successful * 100 / total) else 0
                
                binding.textViewStats.text = "Total Actions: $total\nSuccessful: $successful\nFailed: $failed\nSuccess Rate: $successRate%"
            } catch (e: Exception) {
                binding.textViewStats.text = "Stats unavailable"
            }
        }
    }
    
    private fun showClearActionsDialog() {
        AlertDialog.Builder(this)
            .setTitle("Clear All Actions")
            .setMessage("Are you sure you want to clear all optimization action logs? This action cannot be undone.")
            .setPositiveButton("Clear") { _, _ ->
                clearAllActions()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun clearAllActions() {
        lifecycleScope.launch {
            try {
                optimizationManager.clearAllLogs()
                Toast.makeText(this@OptimizerActionsActivity, "All optimization actions cleared", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@OptimizerActionsActivity, "Failed to clear actions: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    override fun onCreateOptionsMenu(menu: android.view.Menu?): Boolean {
        menuInflater.inflate(R.menu.optimizer_actions_menu, menu)
        return true
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
