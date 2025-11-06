package com.example.coptimizer.automationdetector

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.coptimizer.R
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.databinding.ActivityAutomationDetailBinding
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Detail activity for viewing specific automation information
 */
class AutomationDetailActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityAutomationDetailBinding
    private lateinit var repository: AutomationDetectionRepository
    private var automationId: Int = -1
    private var automation: DetectedAutomation? = null
        set(value) {
            field = value
            value?.let { displayAutomationDetails(it) }
        }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAutomationDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        
        // Get automation ID from intent
        automationId = intent.getIntExtra("automation_id", -1)
        
        if (automationId == -1) {
            Toast.makeText(this, "Invalid automation ID", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        // Initialize repository
        val database = AppDatabase.getDatabase(this)
        repository = AutomationDetectionRepository(database.automationDetectionDao())
        
        loadAutomationDetails()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Automation Details"
    }
    
    private fun loadAutomationDetails() {
        lifecycleScope.launch {
            try {
                automation = repository.getDetectedAutomationById(automationId)
                automation?.let { displayAutomationDetails(it) }
                    ?: run {
                        Toast.makeText(this@AutomationDetailActivity, "Automation not found", Toast.LENGTH_SHORT).show()
                        finish()
                    }
            } catch (e: Exception) {
                LogUtils.e("AutomationDetailActivity", "Error loading automation details", e)
                Toast.makeText(this@AutomationDetailActivity, "Error loading details", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun displayAutomationDetails(automation: DetectedAutomation) {
        binding.apply {
            automationName.text = automation.appName
            packageName.text = automation.packageName
            automationType.text = automation.automationType.name
            source.text = automation.source.name
            
            confidenceScore.text = "${(automation.confidenceScore * 100).toInt()}%"
            impactScore.text = "${(automation.impactScore * 100).toInt()}%"
            staticScore.text = String.format(Locale.US, "%.2f", automation.staticScore)
            dynamicScore.text = String.format(Locale.US, "%.2f", automation.dynamicScore)
            correlationScore.text = String.format(Locale.US, "%.2f", automation.correlationScore)
            
            detectionCount.text = automation.detectionCount.toString()
            evidenceCount.text = automation.evidenceCount.toString()
            
            firstDetected.text = automation.firstDetected.toString()
            lastDetected.text = automation.lastDetected.toString()
            
            whitelistStatus.text = if (automation.isWhitelisted) "Whitelisted" else "Not Whitelisted"
            suspiciousStatus.text = if (automation.isMarkedSuspicious) "Suspicious" else "Normal"
            
            userNotes.text = automation.userNotes ?: "No notes"
            
            // Battery, data, CPU impact
            batteryImpact.text = "${(automation.batteryImpact * 100).toInt()}%"
            dataImpact.text = "${(automation.dataImpact * 100).toInt()}%"
            cpuImpact.text = "${(automation.cpuImpact * 100).toInt()}%"
            
            // Frequency and timing
            averageFrequency.text = String.format(Locale.US, "%.1f hours", automation.averageFrequencyHours)
            lastRunTime.text = automation.lastRunTime?.toString() ?: "Unknown"
            nextExpectedRun.text = automation.nextExpectedRun?.toString() ?: "Unknown"
            
            // Evidence indicators
            manifestEvidence.text = if (automation.hasManifestEvidence) "Yes" else "No"
            runtimeEvidence.text = if (automation.hasRuntimeEvidence) "Yes" else "No"
            systemCorrelation.text = if (automation.hasSystemCorrelation) "Yes" else "No"
        }
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.automation_detail_menu, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_toggle_whitelist -> {
                toggleWhitelist()
                true
            }
            R.id.action_mark_suspicious -> {
                markSuspicious()
                true
            }
            R.id.action_view_evidence -> {
                viewEvidence()
                true
            }
            R.id.action_edit_notes -> {
                editNotes()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun toggleWhitelist() {
        automation?.let { automation ->
            lifecycleScope.launch {
                try {
                    val updatedAutomation = automation.copy(isWhitelisted = !automation.isWhitelisted)
                    repository.updateDetectedAutomation(updatedAutomation)
                    displayAutomationDetails(updatedAutomation)
                    Toast.makeText(this@AutomationDetailActivity, 
                        if (updatedAutomation.isWhitelisted) "Added to whitelist" else "Removed from whitelist", 
                        Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    LogUtils.e("AutomationDetailActivity", "Error toggling whitelist", e)
                    Toast.makeText(this@AutomationDetailActivity, "Error updating whitelist", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun markSuspicious() {
        automation?.let { automation ->
            lifecycleScope.launch {
                try {
                    val updatedAutomation = automation.copy(isMarkedSuspicious = !automation.isMarkedSuspicious)
                    repository.updateDetectedAutomation(updatedAutomation)
                    displayAutomationDetails(updatedAutomation)
                    Toast.makeText(this@AutomationDetailActivity, 
                        if (updatedAutomation.isMarkedSuspicious) "Marked as suspicious" else "Removed suspicious mark", 
                        Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    LogUtils.e("AutomationDetailActivity", "Error marking suspicious", e)
                    Toast.makeText(this@AutomationDetailActivity, "Error updating status", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun viewEvidence() {
        automation?.let { automation ->
            lifecycleScope.launch {
                try {
                    val evidence = repository.getEvidenceForAutomation(automation.id).first()
                    if (evidence.isEmpty()) {
                        Toast.makeText(this@AutomationDetailActivity, "No evidence available", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    
                    // Directly open full-screen evidence viewer
                    showEvidenceDetails(evidence)
                } catch (e: Exception) {
                    LogUtils.e("AutomationDetailActivity", "Error loading evidence", e)
                    Toast.makeText(this@AutomationDetailActivity, "Error loading evidence", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun showEvidenceDetails(evidence: List<com.example.coptimizer.automationdetector.AutomationEvidence>) {
        val intent = Intent(this, EvidenceViewerActivity::class.java).apply {
            putExtra("automation_id", automationId)
            putExtra("automation_name", automation?.appName ?: "Unknown")
        }
        startActivity(intent)
    }
    
    private fun editNotes() {
        automation?.let { automation ->
            val currentNotes = automation.userNotes ?: ""
            
            val input = android.widget.EditText(this).apply {
                setText(currentNotes)
                hint = "Add notes about this automation..."
                minLines = 3
                maxLines = 5
            }
            
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Edit Notes")
                .setView(input)
                .setPositiveButton("Save") { _, _ ->
                    val newNotes = input.text.toString().trim()
                    lifecycleScope.launch {
                        try {
                            val updatedAutomation = automation.copy(userNotes = newNotes)
                            repository.updateDetectedAutomation(updatedAutomation)
                            this@AutomationDetailActivity.automation = updatedAutomation
                            Toast.makeText(this@AutomationDetailActivity, "Notes saved", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            LogUtils.e("AutomationDetailActivity", "Error saving notes", e)
                            Toast.makeText(this@AutomationDetailActivity, "Error saving notes", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }
}