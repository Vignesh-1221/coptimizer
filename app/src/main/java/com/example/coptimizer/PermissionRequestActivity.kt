package com.example.coptimizer

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.coptimizer.databinding.ActivityPermissionRequestBinding
import com.example.coptimizer.optimization.OptimizationConfig
import com.example.coptimizer.utils.PermissionManager

/**
 * Activity to request all required permissions for real-time optimizations
 */
class PermissionRequestActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityPermissionRequestBinding
    private lateinit var permissionManager: PermissionManager
    private lateinit var sharedPreferences: SharedPreferences
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityPermissionRequestBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Permissions"
        
        permissionManager = PermissionManager(this)
        sharedPreferences = getSharedPreferences("optimization_prefs", MODE_PRIVATE)
        
        setupUI()
        checkPermissions()
    }
    
    private fun setupUI() {
        binding.btnRequestPermissions.setOnClickListener {
            requestAllPermissions()
        }
        
        binding.btnSkipPermissions.setOnClickListener {
            skipPermissions()
        }
        
        binding.btnEnableRealOptimizations.setOnClickListener {
            enableRealOptimizations()
        }
        
        binding.btnTestMode.setOnClickListener {
            enableTestMode()
        }
        
        binding.btnCheckPermissions.setOnClickListener {
            checkPermissions()
        }
    }
    
    private fun checkPermissions() {
        val permissionStatus = permissionManager.getPermissionStatus()
        val missingPermissions = permissionManager.getMissingPermissions()
        
        // Update UI with permission status
        binding.tvPermissionStatus.text = buildString {
            appendLine("Permission Status:")
            permissionStatus.forEach { (permission, granted) ->
                appendLine("• $permission: ${if (granted) "✅ Granted" else "❌ Missing"}")
            }
            
            if (missingPermissions.isNotEmpty()) {
                appendLine("\nMissing Permissions:")
                missingPermissions.forEach { permission ->
                    appendLine("• $permission")
                }
            }
        }
        
        // Update buttons based on permission status
        val hasAllPermissions = permissionManager.hasAllPermissions()
        binding.btnRequestPermissions.isEnabled = !hasAllPermissions
        binding.btnEnableRealOptimizations.isEnabled = hasAllPermissions
        
        // Show configuration status
        val isTestMode = OptimizationConfig.isTestMode(this)
        val realOptimizationsEnabled = OptimizationConfig.areRealOptimizationsEnabled(this)
        
        binding.tvConfigStatus.text = buildString {
            appendLine("Configuration Status:")
            appendLine("• Test Mode: ${if (isTestMode) "✅ Enabled" else "❌ Disabled"}")
            appendLine("• Real Optimizations: ${if (realOptimizationsEnabled) "✅ Enabled" else "❌ Disabled"}")
            appendLine("\nMode: ${OptimizationConfig.getConfigSummary(this@PermissionRequestActivity)}")
        }
        
        Log.d("PermissionRequestActivity", "Permission check completed - hasAll: $hasAllPermissions")
    }
    
    private fun requestAllPermissions() {
        Log.d("PermissionRequestActivity", "Requesting all missing permissions...")
        
        // Request runtime permissions first
        permissionManager.requestRuntimePermissions(this, 1000)
        
        // Then request special permissions
        if (!permissionManager.hasWriteSettingsPermission()) {
            permissionManager.requestWriteSettingsPermission(this)
        }
        if (!permissionManager.hasUsageStatsPermission()) {
            permissionManager.requestUsageStatsPermission(this)
        }
        if (!permissionManager.hasBatteryOptimizationExemption()) {
            permissionManager.requestBatteryOptimizationExemption(this)
        }
        if (!permissionManager.hasSystemAlertWindowPermission()) {
            permissionManager.requestSystemAlertWindowPermission(this)
        }
        
        Toast.makeText(this, "Please grant all requested permissions", Toast.LENGTH_LONG).show()
    }
    
    private fun skipPermissions() {
        Log.d("PermissionRequestActivity", "User skipped permission requests")
        Toast.makeText(this, "Some optimizations may not work without permissions", Toast.LENGTH_LONG).show()
        finish()
    }
    
    private fun enableRealOptimizations() {
        if (!permissionManager.hasAllPermissions()) {
            Toast.makeText(this, "Please grant all permissions first", Toast.LENGTH_SHORT).show()
            return
        }
        
        OptimizationConfig.setTestMode(this, false)
        OptimizationConfig.setRealOptimizationsEnabled(this, true)
        
        Log.i("PermissionRequestActivity", "✅ Real optimizations enabled!")
        Toast.makeText(this, "Real optimizations enabled! The app will now perform actual optimizations.", Toast.LENGTH_LONG).show()
        
        checkPermissions()
    }
    
    private fun enableTestMode() {
        OptimizationConfig.setTestMode(this, true)
        OptimizationConfig.setRealOptimizationsEnabled(this, false)
        
        Log.i("PermissionRequestActivity", "✅ Test mode enabled!")
        Toast.makeText(this, "Test mode enabled! Actions will be logged but not executed.", Toast.LENGTH_LONG).show()
        
        checkPermissions()
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        Log.d("PermissionRequestActivity", "Permission result: requestCode=$requestCode, granted=${grantResults.all { it == android.content.pm.PackageManager.PERMISSION_GRANTED }}")
        
        // Recheck permissions after user response
        checkPermissions()
        
        if (grantResults.all { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) {
            Toast.makeText(this, "Permissions granted!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Some permissions were denied", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        Log.d("PermissionRequestActivity", "Activity result: requestCode=$requestCode, resultCode=$resultCode")
        
        when (requestCode) {
            PermissionManager.REQUEST_WRITE_SETTINGS -> {
                if (permissionManager.hasWriteSettingsPermission()) {
                    Toast.makeText(this, "Write Settings permission granted!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Write Settings permission denied", Toast.LENGTH_SHORT).show()
                }
            }
            PermissionManager.REQUEST_PACKAGE_USAGE_STATS -> {
                if (permissionManager.hasUsageStatsPermission()) {
                    Toast.makeText(this, "Usage Stats permission granted!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Usage Stats permission denied", Toast.LENGTH_SHORT).show()
                }
            }
            PermissionManager.REQUEST_BATTERY_OPTIMIZATION -> {
                if (permissionManager.hasBatteryOptimizationExemption()) {
                    Toast.makeText(this, "Battery optimization exemption granted!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Battery optimization exemption denied", Toast.LENGTH_SHORT).show()
                }
            }
            PermissionManager.REQUEST_SYSTEM_ALERT_WINDOW -> {
                if (permissionManager.hasSystemAlertWindowPermission()) {
                    Toast.makeText(this, "System Alert Window permission granted!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "System Alert Window permission denied", Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        // Recheck permissions after user response
        checkPermissions()
    }
    
    override fun onResume() {
        super.onResume()
        // Recheck permissions when returning from settings
        checkPermissions()
    }
}
