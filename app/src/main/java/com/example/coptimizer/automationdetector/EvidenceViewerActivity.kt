package com.example.coptimizer.automationdetector

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

/**
 * Full-screen activity for viewing detailed evidence list
 */
class EvidenceViewerActivity : AppCompatActivity() {
    
    private lateinit var evidenceRecyclerView: RecyclerView
    private lateinit var repository: AutomationDetectionRepository
    private var automationId: Int = -1
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        automationId = intent.getIntExtra("automation_id", -1)
        val automationName = intent.getStringExtra("automation_name") ?: "Automation"
        
        if (automationId == -1) {
            finish()
            return
        }
        
        // Create simple layout
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
        }
        
        val title = TextView(this).apply {
            text = "Evidence for $automationName"
            textSize = 20f
            setPadding(0, 0, 0, 16)
        }
        container.addView(title)
        
        evidenceRecyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@EvidenceViewerActivity)
        }
        container.addView(evidenceRecyclerView, android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT
        ))
        
        setContentView(container)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Evidence"
        
        // Initialize repository
        val database = AppDatabase.getDatabase(this)
        repository = AutomationDetectionRepository(database.automationDetectionDao())
        
        loadEvidence()
    }
    
    private fun loadEvidence() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    repository.getEvidenceForAutomation(automationId).collectLatest { evidence ->
                        evidenceRecyclerView.adapter = AutomationEvidenceAdapter().apply {
                            submitList(evidence)
                        }
                    }
                } catch (e: Exception) {
                    LogUtils.e("EvidenceViewerActivity", "Error loading evidence", e)
                }
            }
        }
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

