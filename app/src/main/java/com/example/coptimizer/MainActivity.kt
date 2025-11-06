package com.example.coptimizer

import android.widget.LinearLayout
import android.widget.TextView
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.coptimizer.adapter.AutomationAdapter
import com.example.coptimizer.analytics.RealTimeSystemDataCollector
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.databinding.ActivityMainBinding
import com.example.coptimizer.optimization.OptimizationManager
import com.example.coptimizer.optimization.OptimizationConfig
import com.example.coptimizer.utils.PermissionChecker
import com.example.coptimizer.utils.PermissionManager
import com.example.coptimizer.utils.ErrorHandler
import com.example.coptimizer.viewmodel.MainViewModel
import com.example.coptimizer.service.HighFrequencySamplingService
import com.google.android.material.navigation.NavigationView
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.example.coptimizer.worker.AgentOrchestratorWorker
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var automationAdapter: AutomationAdapter
    private lateinit var viewModel: MainViewModel
    private lateinit var optimizationManager: OptimizationManager
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var drawerToggle: ActionBarDrawerToggle
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Force log to always show up
        android.util.Log.i("MainActivity", "=== MainActivity onCreate() called ===")
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Home"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        // Setup Navigation Drawer
        drawerToggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            binding.toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(drawerToggle)
        drawerToggle.syncState()
        
        binding.navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_home -> {
                    // Already on home, just close drawer
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_optimizer_actions -> {
                    startActivity(Intent(this, OptimizerActionsActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_quick_wins -> {
                    startActivity(Intent(this, com.example.coptimizer.quickwins.QuickWinsActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_automation_detection -> {
                    startActivity(Intent(this, com.example.coptimizer.automationdetector.AutomationsActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_rules -> {
                    startActivity(Intent(this, com.example.coptimizer.rules.RulesActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_optimization_history -> {
                    startActivity(Intent(this, OptimizationHistoryActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_scheduled_optimizations -> {
                    startActivity(Intent(this, ScheduledOptimizationsActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_agent_history -> {
                    startActivity(Intent(this, com.example.coptimizer.agent.AgentHistoryActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_permissions -> {
                    startActivity(Intent(this, PermissionRequestActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_export_data -> {
                    startActivity(Intent(this, ExportDataActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_debug -> {
                    startActivity(Intent(this, DebugActivity::class.java))
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_run_agent_now -> {
                    try {
                        val req = OneTimeWorkRequestBuilder<AgentOrchestratorWorker>()
                            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                            .build()
                        WorkManager.getInstance(this).enqueue(req)
                        Toast.makeText(this, "Agent run enqueued", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "Failed to enqueue agent", e)
                        Toast.makeText(this, "Failed to run agent: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                else -> false
            }
        }
        
        // Check and request permissions for real-time data collection
        checkPermissions()
        
        // Log permission status for debugging
        PermissionChecker.logPermissionStatus(this)
        
        try {
            // Initialize ViewModel
            android.util.Log.i("MainActivity", "Initializing database...")
            val database = AppDatabase.getDatabase(this)
            android.util.Log.i("MainActivity", "Database initialized successfully")
            
            android.util.Log.i("MainActivity", "Initializing ViewModel...")
            viewModel = ViewModelProvider(this, MainViewModel.Factory(database))[MainViewModel::class.java]
            android.util.Log.i("MainActivity", "ViewModel initialized successfully")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Database initialization failed in MainActivity", e)
            // Try to recreate the database
            try {
                AppDatabase.forceRecreateDatabase(this)
                val database = AppDatabase.getDatabase(this)
                viewModel = ViewModelProvider(this, MainViewModel.Factory(database))[MainViewModel::class.java]
                android.util.Log.i("MainActivity", "Database recreated and ViewModel initialized successfully")
                ErrorHandler.logSuccess(this, "Database recovered successfully")
            } catch (e2: Exception) {
                android.util.Log.e("MainActivity", "Failed to recreate database", e2)
                ErrorHandler.handleDatabaseError(this, e2)
                return
            }
        }
        
        try {
            
            // Initialize optimization manager and preferences
            android.util.Log.i("MainActivity", "Initializing optimization manager...")
            optimizationManager = OptimizationManager(this)
            sharedPreferences = getSharedPreferences("optimization_prefs", MODE_PRIVATE)
            android.util.Log.i("MainActivity", "Optimization manager initialized successfully")
            
            android.util.Log.i("MainActivity", "Setting up UI components...")
        setupRecyclerView()
        setupOptimizationToggles()
        setupCardClickListeners()
        updatePermissionStatus()
        observeAutomations()
        startStatsUpdates()
            android.util.Log.i("MainActivity", "UI components set up successfully")
            
        // Note: Emergency stop removed for development - optimizations can now run when enabled
        android.util.Log.i("MainActivity", "✅ Optimization system ready for testing")
        
        // Note: Optimization scheduler will be started when user enables real optimizations
        android.util.Log.i("MainActivity", "Optimization scheduler ready (will start when user enables real optimizations)")
        
        // Show welcome dialog for first-time users
        if (WelcomeDialog.shouldShowWelcome(this)) {
            WelcomeDialog.show(this) {
                android.util.Log.i("MainActivity", "Welcome dialog completed")
            }
        }
            
            android.util.Log.i("MainActivity", "MainActivity initialization completed successfully")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error during MainActivity initialization", e)
            ErrorHandler.handleError(this, e, "Error initializing app. Some features may not work properly.")
            // Don't crash the app, just show error and continue
        }
    }
    
    private fun checkPermissions() {
        val permissionManager = PermissionManager(this)
        if (!permissionManager.hasAllPermissions()) {
            val missingPermissions = permissionManager.getMissingPermissions()
            val message = "Missing permissions: ${missingPermissions.joinToString(", ")}"
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            
            // Log permission status
            android.util.Log.w("MainActivity", "Missing permissions: $missingPermissions")
        } else {
            android.util.Log.i("MainActivity", "All permissions granted")
        }
    }
    
    override fun onResume() {
        super.onResume()
        // Check permissions again when returning to the app
        val permissionManager = PermissionManager(this)
        if (!permissionManager.hasAllPermissions()) {
            val missingPermissions = permissionManager.getMissingPermissions()
            val message = "Missing permissions: ${missingPermissions.joinToString(", ")}"
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
        
        // Update permission status display
        updatePermissionStatus()
    }
    
    private fun setupRecyclerView() {
        automationAdapter = AutomationAdapter { automation ->
            // Navigate to detail screen
            val intent = Intent(this, DetailActivity::class.java).apply {
                putExtra("automation_id", automation.id)
                putExtra("automation_name", automation.name)
                putExtra("automation_type", automation.type.name)
            }
            startActivity(intent)
        }
        
        binding.recyclerViewAutomations.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = automationAdapter
        }
    }
    
    private fun startStatsUpdates() {
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    updateStats()
                    delay(5000) // Update every 5 seconds
                }
            }
        }
    }
    
    private suspend fun updateStats() {
        try {
            // Update battery
            val batteryData = RealTimeSystemDataCollector.getBatteryAnalytics(this@MainActivity)
            batteryData?.let {
                binding.textBatteryLevel.text = "${it.currentLevel}%"
            } ?: run {
                binding.textBatteryLevel.text = "--"
            }
            
            // Update brightness
            val brightnessData = RealTimeSystemDataCollector.getBrightnessAnalytics(this@MainActivity)
            brightnessData?.let {
                binding.textBrightnessLevel.text = "${it.currentBrightness}%"
            } ?: run {
                binding.textBrightnessLevel.text = "--"
            }
            
            // Update Scheduled Optimizations - show count of ALL schedules (enabled + disabled)
            val database = AppDatabase.getDatabase(this@MainActivity)
            val ruleRepository = com.example.coptimizer.rules.RuleRepository(database)
            val allRules = ruleRepository.getAllRules().first()
            val scheduledCount = allRules.count { it.triggerType == com.example.coptimizer.rules.RuleTriggerType.TIME_WINDOW }
            binding.textWifiStatus.text = "$scheduledCount"
            
            // Update Optimization Actions - show total count of actions
            val optimizationManager = OptimizationManager(this@MainActivity)
            val (successful, failed) = optimizationManager.getOptimizationStats()
            val totalActions = successful + failed
            binding.textPerformanceStatus.text = "$totalActions"
            
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error updating stats", e)
        }
    }
    
    private fun updatePermissionStatus() {
        val permissionManager = PermissionManager(this)
        val permissionStatus = permissionManager.getPermissionStatus()
        val isTestMode = OptimizationConfig.isTestMode(this)
        val realOptimizationsEnabled = OptimizationConfig.areRealOptimizationsEnabled(this)
        
        // Clear and rebuild permission status items
        binding.permissionStatusContainer.removeAllViews()
        permissionStatus.forEach { (permission, granted) ->
            val itemView = createPermissionStatusItem(permission, granted)
            binding.permissionStatusContainer.addView(itemView)
        }
        
        // Clear and rebuild configuration items
        binding.configStatusContainer.removeAllViews()
        
        // Test Mode
        val testModeItem = createConfigStatusItem("Test Mode", isTestMode)
        binding.configStatusContainer.addView(testModeItem)
        
        // Real Optimizations
        val realOptItem = createConfigStatusItem("Real Optimizations", realOptimizationsEnabled)
        binding.configStatusContainer.addView(realOptItem)
    }
    
    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
    
    private fun createPermissionStatusItem(permissionName: String, granted: Boolean): android.view.View {
        // Create a modern card container with white background and subtle border
        val cardView = com.google.android.material.card.MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12.dpToPx()
            }
            radius = 12.dpToPx().toFloat()
            cardElevation = 0f
            setCardBackgroundColor(getColor(R.color.surface_background))
            strokeWidth = 1.dpToPx()
            strokeColor = getColor(R.color.text_tertiary)
        }
        
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
        }
        
        // Permission name
        val permissionText = TextView(this).apply {
            text = permissionName
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(getColor(R.color.text_primary))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
            }
        }
        
        // Status chip
        val statusChip = com.google.android.material.card.MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            radius = 12.dpToPx().toFloat()
            cardElevation = 0f
            setCardBackgroundColor(
                if (granted) getColor(R.color.status_granted) 
                else resources.getColor(android.R.color.transparent, theme)
            )
            strokeWidth = if (granted) 0 else 1.dpToPx()
            strokeColor = getColor(R.color.status_inactive)
        }
        
        val statusText = TextView(this).apply {
            text = if (granted) "Granted" else "Not Granted"
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(
                if (granted) getColor(R.color.white) 
                else getColor(R.color.status_inactive)
            )
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(12.dpToPx(), 6.dpToPx(), 12.dpToPx(), 6.dpToPx())
        }
        
        statusChip.addView(statusText)
        container.addView(permissionText)
        container.addView(statusChip)
        cardView.addView(container)
        
        return cardView
    }
    
    private fun createConfigStatusItem(configName: String, enabled: Boolean): android.view.View {
        // Create a modern card container with white background and subtle border
        val cardView = com.google.android.material.card.MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12.dpToPx()
            }
            radius = 12.dpToPx().toFloat()
            cardElevation = 0f
            setCardBackgroundColor(getColor(R.color.surface_background))
            strokeWidth = 1.dpToPx()
            strokeColor = getColor(R.color.text_tertiary)
        }
        
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
        }
        
        // Config name
        val configText = TextView(this).apply {
            text = configName
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(getColor(R.color.text_primary))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
            }
        }
        
        // Status chip
        val statusChip = com.google.android.material.card.MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            radius = 12.dpToPx().toFloat()
            cardElevation = 0f
            setCardBackgroundColor(
                if (enabled) getColor(R.color.status_active) 
                else resources.getColor(android.R.color.transparent, theme)
            )
            strokeWidth = if (enabled) 0 else 1.dpToPx()
            strokeColor = getColor(R.color.status_inactive)
        }
        
        val statusText = TextView(this).apply {
            text = if (enabled) "Enabled" else "Disabled"
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(
                if (enabled) getColor(R.color.white) 
                else getColor(R.color.status_inactive)
            )
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(12.dpToPx(), 6.dpToPx(), 12.dpToPx(), 6.dpToPx())
        }
        
        statusChip.addView(statusText)
        container.addView(configText)
        container.addView(statusChip)
        cardView.addView(container)
        
        return cardView
    }
    
    private fun observeAutomations() {
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                viewModel.automations.collect { automations ->
                    automationAdapter.submitList(automations)
                }
            }
        }
    }
    
    private fun setupCardClickListeners() {
        // WiFi card (now "Scheduled Optimizations") -> ScheduledOptimizationsActivity
        // Find the MaterialCardView parent by traversing up the view hierarchy
        var parent = binding.textWifiStatus.parent
        while (parent != null && parent !is com.google.android.material.card.MaterialCardView) {
            parent = parent.parent
        }
        (parent as? com.google.android.material.card.MaterialCardView)?.setOnClickListener {
            startActivity(Intent(this, ScheduledOptimizationsActivity::class.java))
        }
        
        // Performance card (now "Optimization Actions") -> OptimizerActionsActivity
        parent = binding.textPerformanceStatus.parent
        while (parent != null && parent !is com.google.android.material.card.MaterialCardView) {
            parent = parent.parent
        }
        (parent as? com.google.android.material.card.MaterialCardView)?.setOnClickListener {
            startActivity(Intent(this, OptimizerActionsActivity::class.java))
        }
    }
    
    private fun setupOptimizationToggles() {
        // Load saved toggle states and update button appearances
        updateToggleButton(binding.buttonAutoBrightness, OptimizationConfig.isBrightnessOptimizationEnabled(this))
        updateToggleButton(binding.buttonWifiSaver, sharedPreferences.getBoolean("wifi_saver_enabled", true))
        updateToggleButton(binding.buttonBatteryOptimizer, sharedPreferences.getBoolean("battery_optimizer_enabled", true))
        updateToggleButton(binding.buttonDataSaver, sharedPreferences.getBoolean("data_saver_enabled", true))
        updateToggleButton(binding.buttonPerformanceMode, sharedPreferences.getBoolean("performance_mode_enabled", true))
        updateToggleButton(binding.buttonRealOptimizations, OptimizationConfig.areRealOptimizationsEnabled(this))
        
        // Set up button click listeners
        binding.buttonAutoBrightness.setOnClickListener {
            val newState = !OptimizationConfig.isBrightnessOptimizationEnabled(this)
            updateToggleButton(binding.buttonAutoBrightness, newState)
            OptimizationConfig.setBrightnessOptimizationEnabled(this, newState)

            if (newState) {
                // Ensure we have permission to modify system brightness
                val permissionManager = PermissionManager(this)
                if (!permissionManager.hasWriteSettingsPermission()) {
                    permissionManager.requestWriteSettingsPermission(this)
                    Toast.makeText(this, "Grant 'Modify system settings' for brightness control", Toast.LENGTH_LONG).show()
                }
            }

            Toast.makeText(this, "Auto-Brightness Control ${if (newState) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        
        binding.buttonWifiSaver.setOnClickListener {
            val newState = !sharedPreferences.getBoolean("wifi_saver_enabled", true)
            updateToggleButton(binding.buttonWifiSaver, newState)
            sharedPreferences.edit().putBoolean("wifi_saver_enabled", newState).apply()
            Toast.makeText(this, "Wi-Fi Saver ${if (newState) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        
        binding.buttonBatteryOptimizer.setOnClickListener {
            val newState = !sharedPreferences.getBoolean("battery_optimizer_enabled", true)
            updateToggleButton(binding.buttonBatteryOptimizer, newState)
            sharedPreferences.edit().putBoolean("battery_optimizer_enabled", newState).apply()
            Toast.makeText(this, "Battery Optimizer ${if (newState) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        
        binding.buttonDataSaver.setOnClickListener {
            val newState = !sharedPreferences.getBoolean("data_saver_enabled", true)
            updateToggleButton(binding.buttonDataSaver, newState)
            sharedPreferences.edit().putBoolean("data_saver_enabled", newState).apply()
            Toast.makeText(this, "Data Saver ${if (newState) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        
        binding.buttonPerformanceMode.setOnClickListener {
            val newState = !sharedPreferences.getBoolean("performance_mode_enabled", true)
            updateToggleButton(binding.buttonPerformanceMode, newState)
            sharedPreferences.edit().putBoolean("performance_mode_enabled", newState).apply()
            Toast.makeText(this, "Performance Mode ${if (newState) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
        }
        
        // Real Optimizations button
        binding.buttonRealOptimizations.setOnClickListener {
            val newState = !OptimizationConfig.areRealOptimizationsEnabled(this)
            updateToggleButton(binding.buttonRealOptimizations, newState)
            OptimizationConfig.setRealOptimizationsEnabled(this, newState)
            
            if (newState) {
                // Ensure we are not in test mode; otherwise actions won't execute
                OptimizationConfig.setTestMode(this, false)
                // If brightness optimization is disabled, inform the user
                if (!OptimizationConfig.isBrightnessOptimizationEnabled(this)) {
                    Toast.makeText(this, "Enable Auto-Brightness Control to allow brightness reductions", Toast.LENGTH_LONG).show()
                }
                // Start optimization scheduler when real optimizations are enabled
                try {
                    // Ensure notification permission for foreground service (Android 13+)
                    val permissionManager = PermissionManager(this)
                    if (!permissionManager.hasPostNotificationsPermission()) {
                        permissionManager.requestPostNotificationsPermission(this)
                        Toast.makeText(this, "Please grant notification permission, then enable again.", Toast.LENGTH_LONG).show()
                        return@setOnClickListener
                    }
                    optimizationManager.startOptimizationScheduler()
                    android.util.Log.i("MainActivity", "✅ Optimization scheduler started")
                    Toast.makeText(this, "⚠️ Real optimizations enabled - optimization scheduler started!", Toast.LENGTH_LONG).show()
                    // Start high-frequency sampling service (2-minute interval)
                    HighFrequencySamplingService.start(this, 2L)
                    android.util.Log.i("MainActivity", "✅ High-frequency sampling service started (2 min)")
                    // Kick an immediate evaluation so user sees effects quickly
                    lifecycleScope.launch {
                        val actions = optimizationManager.runOptimizationNow()
                        android.util.Log.i("MainActivity", "Immediate optimization run executed ${actions.size} actions")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "Failed to start optimization scheduler", e)
                    ErrorHandler.handleWorkManagerError(this, e)
                }
            } else {
                // Stop optimization scheduler when real optimizations are disabled
                optimizationManager.stopOptimizationScheduler()
                android.util.Log.i("MainActivity", "⏹️ Optimization scheduler stopped")
                Toast.makeText(this, "Real optimizations disabled - optimization scheduler stopped", Toast.LENGTH_LONG).show()
                // Stop high-frequency sampling service
                HighFrequencySamplingService.stop(this)
                android.util.Log.i("MainActivity", "⏹️ High-frequency sampling service stopped")
            }
        }
    }
    
    private fun updateToggleButton(button: android.widget.TextView, isEnabled: Boolean) {
        button.text = if (isEnabled) "Active" else "Inactive"
        button.isEnabled = true
        val context = button.context
        if (isEnabled) {
            button.setTextColor(context.getColor(R.color.status_active))
            // Update parent card background
            val parent = button.parent
            if (parent is com.google.android.material.card.MaterialCardView) {
                parent.setCardBackgroundColor(context.getColor(R.color.chip_background_active))
            }
        } else {
            button.setTextColor(context.getColor(R.color.status_inactive))
            // Update parent card background
            val parent = button.parent
            if (parent is com.google.android.material.card.MaterialCardView) {
                parent.setCardBackgroundColor(context.getColor(R.color.chip_background_inactive))
            }
        }
    }
    
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                onBackPressedDispatcher.onBackPressed()
            } else {
                @Suppress("DEPRECATION")
                super.onBackPressed()
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Do not stop the scheduler here; it is controlled by the toggle so
        // optimizations can continue running in background.
    }
}