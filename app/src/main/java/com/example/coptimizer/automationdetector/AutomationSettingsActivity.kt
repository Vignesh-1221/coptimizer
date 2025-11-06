package com.example.coptimizer.automationdetector

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.coptimizer.R
import com.example.coptimizer.databinding.ActivityAutomationSettingsBinding
import com.example.coptimizer.utils.LogUtils
import com.example.coptimizer.utils.PermissionManager
import kotlinx.coroutines.launch

/**
 * Settings activity for automation detection configuration
 */
class AutomationSettingsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityAutomationSettingsBinding
    private lateinit var permissionManager: PermissionManager
    private val viewModel: AutomationsViewModel by viewModels()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAutomationSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        permissionManager = PermissionManager(this)
        
        setupToolbar()
        setupClickListeners()
        updatePermissionStatus()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Automation Detection Settings"
    }
    
    private fun setupClickListeners() {
        // Permission buttons
        binding.usageAccessButton.setOnClickListener {
            requestUsageAccessPermission()
        }
        
        binding.notificationAccessButton.setOnClickListener {
            requestNotificationAccessPermission()
        }
        
        binding.writeSettingsButton.setOnClickListener {
            requestWriteSettingsPermission()
        }
        
        binding.accessibilityButton.setOnClickListener {
            openAccessibilitySettings()
        }
        
        // Detection settings
        binding.autoScanToggle.setOnCheckedChangeListener { _, isChecked ->
            saveAutoScanSetting(isChecked)
        }
        
        binding.scanIntervalSeekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                val intervalMinutes = progress + 1 // 1-60 minutes
                binding.scanIntervalText.text = "Scan every $intervalMinutes minutes"
                saveScanIntervalSetting(intervalMinutes)
            }
            
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
        })
        
        binding.confidenceThresholdSeekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                val threshold = progress.toFloat() / 100f // 0.0-1.0
                binding.confidenceThresholdText.text = "Minimum confidence: ${(threshold * 100f).toInt()}%"
                saveConfidenceThresholdSetting(threshold)
            }
            
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
        })
        
        // Advanced settings
        binding.advancedDetectionToggle.setOnCheckedChangeListener { _, isChecked ->
            saveAdvancedDetectionSetting(isChecked)
        }
        
        binding.developerModeToggle.setOnCheckedChangeListener { _, isChecked ->
            saveDeveloperModeSetting(isChecked)
        }
        
        // Action buttons
        binding.testDetectionButton.setOnClickListener {
            testDetection()
        }
        
        binding.clearDataButton.setOnClickListener {
            clearDetectionData()
        }
        
        binding.exportDataButton.setOnClickListener {
            exportDetectionData()
        }
    }
    
    private fun updatePermissionStatus() {
        lifecycleScope.launch {
            try {
                // Check usage access permission
                val hasUsageAccess = permissionManager.hasUsageAccessPermission()
                binding.usageAccessStatus.text = if (hasUsageAccess) "Granted" else "Not granted"
                binding.usageAccessStatus.setTextColor(
                    if (hasUsageAccess) getColor(R.color.success_color) else getColor(R.color.error_color)
                )
                
                // Check notification access permission
                val hasNotificationAccess = permissionManager.hasNotificationAccessPermission()
                binding.notificationAccessStatus.text = if (hasNotificationAccess) "Granted" else "Not granted"
                binding.notificationAccessStatus.setTextColor(
                    if (hasNotificationAccess) getColor(R.color.success_color) else getColor(R.color.error_color)
                )
                
                // Check write settings permission
                val hasWriteSettings = permissionManager.hasWriteSettingsPermission()
                binding.writeSettingsStatus.text = if (hasWriteSettings) "Granted" else "Not granted"
                binding.writeSettingsStatus.setTextColor(
                    if (hasWriteSettings) getColor(R.color.success_color) else getColor(R.color.error_color)
                )
                
                // Check accessibility services
                val hasAccessibilityServices = permissionManager.hasAccessibilityServices()
                binding.accessibilityStatus.text = if (hasAccessibilityServices) "Available" else "Not available"
                binding.accessibilityStatus.setTextColor(
                    if (hasAccessibilityServices) getColor(R.color.success_color) else getColor(R.color.error_color)
                )
                
            } catch (e: Exception) {
                LogUtils.e("AutomationSettingsActivity", "Error checking permission status", e)
            }
        }
    }
    
    private fun requestUsageAccessPermission() {
        try {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            startActivity(intent)
            Toast.makeText(this, "Please grant Usage Access permission", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            LogUtils.e("AutomationSettingsActivity", "Error opening usage access settings", e)
            Toast.makeText(this, "Error opening settings", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun requestNotificationAccessPermission() {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            startActivity(intent)
            Toast.makeText(this, "Please enable notification access for this app", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            LogUtils.e("AutomationSettingsActivity", "Error opening notification access settings", e)
            Toast.makeText(this, "Error opening settings", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun requestWriteSettingsPermission() {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
            Toast.makeText(this, "Please grant Write Settings permission", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            LogUtils.e("AutomationSettingsActivity", "Error opening write settings", e)
            Toast.makeText(this, "Error opening settings", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun openAccessibilitySettings() {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
            Toast.makeText(this, "Accessibility services are optional for deeper detection", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            LogUtils.e("AutomationSettingsActivity", "Error opening accessibility settings", e)
            Toast.makeText(this, "Error opening settings", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun saveAutoScanSetting(enabled: Boolean) {
        val prefs = getSharedPreferences("automation_settings", MODE_PRIVATE)
        prefs.edit().putBoolean("auto_scan_enabled", enabled).apply()
        LogUtils.d("AutomationSettingsActivity", "Auto scan setting saved: $enabled")
    }
    
    private fun saveScanIntervalSetting(intervalMinutes: Int) {
        val prefs = getSharedPreferences("automation_settings", MODE_PRIVATE)
        prefs.edit().putInt("scan_interval_minutes", intervalMinutes).apply()
        LogUtils.d("AutomationSettingsActivity", "Scan interval setting saved: $intervalMinutes minutes")
    }
    
    private fun saveConfidenceThresholdSetting(threshold: Float) {
        val prefs = getSharedPreferences("automation_settings", MODE_PRIVATE)
        prefs.edit().putFloat("confidence_threshold", threshold).apply()
        LogUtils.d("AutomationSettingsActivity", "Confidence threshold setting saved: $threshold")
    }
    
    private fun saveAdvancedDetectionSetting(enabled: Boolean) {
        val prefs = getSharedPreferences("automation_settings", MODE_PRIVATE)
        prefs.edit().putBoolean("advanced_detection_enabled", enabled).apply()
        LogUtils.d("AutomationSettingsActivity", "Advanced detection setting saved: $enabled")
    }
    
    private fun saveDeveloperModeSetting(enabled: Boolean) {
        val prefs = getSharedPreferences("automation_settings", MODE_PRIVATE)
        prefs.edit().putBoolean("developer_mode_enabled", enabled).apply()
        LogUtils.d("AutomationSettingsActivity", "Developer mode setting saved: $enabled")
    }
    
    private fun testDetection() {
        // Delegate to AutomationsViewModel to perform a full scan
        lifecycleScope.launch {
            try {
                Toast.makeText(this@AutomationSettingsActivity, "Starting detection...", Toast.LENGTH_SHORT).show()
                viewModel.performFullScan()
                Toast.makeText(this@AutomationSettingsActivity, "Detection triggered", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                LogUtils.e("AutomationSettingsActivity", "Error during test detection", e)
                Toast.makeText(this@AutomationSettingsActivity, "Detection failed", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun clearDetectionData() {
        lifecycleScope.launch {
            try {
                viewModel.clearTestData()
                Toast.makeText(this@AutomationSettingsActivity, "Detection data cleared", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                LogUtils.e("AutomationSettingsActivity", "Error clearing detection data", e)
                Toast.makeText(this@AutomationSettingsActivity, "Failed to clear data", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun exportDetectionData() {
        lifecycleScope.launch {
            try {
                viewModel.exportAutomations()
                Toast.makeText(this@AutomationSettingsActivity, "Export requested", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                LogUtils.e("AutomationSettingsActivity", "Error exporting detection data", e)
                Toast.makeText(this@AutomationSettingsActivity, "Failed to export data", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.automation_settings_menu, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_reset_settings -> {
                resetSettings()
                true
            }
            R.id.action_help -> {
                showHelp()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun resetSettings() {
        val prefs = getSharedPreferences("automation_settings", MODE_PRIVATE)
        prefs.edit().clear().apply()
        
        // Reset UI to defaults
        binding.autoScanToggle.isChecked = true
        binding.scanIntervalSeekBar.progress = 4 // 5 minutes
        binding.confidenceThresholdSeekBar.progress = 30 // 30%
        binding.advancedDetectionToggle.isChecked = false
        binding.developerModeToggle.isChecked = false
        
        Toast.makeText(this, "Settings reset to defaults", Toast.LENGTH_SHORT).show()
    }
    
    private fun showHelp() {
        try {
            val intent = Intent(this, com.example.coptimizer.HelpActivity::class.java)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open Help", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onResume() {
        super.onResume()
        updatePermissionStatus()
    }
}
