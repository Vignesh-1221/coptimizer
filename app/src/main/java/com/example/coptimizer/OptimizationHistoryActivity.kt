package com.example.coptimizer

import android.os.Bundle
import android.widget.TextView
import android.widget.ScrollView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.coptimizer.adapter.OptimizationLogAdapter
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.optimization.OptimizationLogger
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Activity showing optimization history and timeline
 */
class OptimizationHistoryActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var statsTextView: TextView
    private lateinit var logger: OptimizationLogger
    private lateinit var adapter: OptimizationLogAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_optimization_history)
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Optimization History"

        val container = findViewById<android.widget.LinearLayout>(R.id.content_container)
        val title = TextView(this).apply {
            text = "Optimization History"
            textSize = 24f
            setTextColor(ContextCompat.getColor(this@OptimizationHistoryActivity, R.color.text_primary))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 16)
        }
        container.addView(title)
        
        val statsCard = com.google.android.material.card.MaterialCardView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
            radius = 16f
            cardElevation = 2f
            setCardBackgroundColor(ContextCompat.getColor(this@OptimizationHistoryActivity, R.color.surface_background))
        }
        
        statsTextView = TextView(this).apply {
            text = "Loading statistics..."
            textSize = 14f
            setTextColor(ContextCompat.getColor(this@OptimizationHistoryActivity, R.color.text_secondary))
            setPadding(20, 20, 20, 20)
        }
        statsCard.addView(statsTextView)
        container.addView(statsCard)
        
        recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@OptimizationHistoryActivity)
        }
        container.addView(recyclerView, android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        
        logger = OptimizationLogger(this)
        adapter = OptimizationLogAdapter { log ->
            // Show log details in a dialog
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Optimization Details")
                .setMessage(
                    "Type: ${log.type}\n" +
                    "Description: ${log.description}\n" +
                    "Status: ${if (log.success) "Success" else "Failed"}\n" +
                    "Time: ${log.timestamp.format(java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss"))}" +
                    if (log.errorMessage != null) "\nError: ${log.errorMessage}" else ""
                )
                .setPositiveButton("OK", null)
                .show()
        }
        recyclerView.adapter = adapter
        
        loadOptimizationHistory()
        loadStatistics()
    }
    
    private fun loadOptimizationHistory() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                logger.getAllLogs().collectLatest { logs ->
                    adapter.submitList(logs)
                    LogUtils.d("OptimizationHistoryActivity", "Loaded ${logs.size} optimization logs")
                }
            }
        }
    }
    
    private fun loadStatistics() {
        lifecycleScope.launch {
            try {
                val (successful, failed) = logger.getOptimizationStats()
                val total = successful + failed
                val successRate = if (total > 0) {
                    (successful * 100 / total)
                } else {
                    0
                }
                
                statsTextView.text = buildString {
                    appendLine("Total Optimizations: $total")
                    appendLine("Successful: $successful")
                    appendLine("Failed: $failed")
                    appendLine("Success Rate: $successRate%")
                }
            } catch (e: Exception) {
                LogUtils.e("OptimizationHistoryActivity", "Error loading statistics", e)
                statsTextView.text = "Error loading statistics"
            }
        }
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

