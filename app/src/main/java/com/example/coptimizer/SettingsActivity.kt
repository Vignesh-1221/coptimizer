package com.example.coptimizer

import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.coptimizer.optimization.OptimizationConfig
import com.example.coptimizer.utils.Constants
import com.example.coptimizer.utils.LogUtils
import com.example.coptimizer.worker.ContextWorker
import com.example.coptimizer.service.HighFrequencySamplingService
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

/**
 * Centralized settings management activity
 */
class SettingsActivity : AppCompatActivity() {
    
    private lateinit var sharedPreferences: SharedPreferences
    
    // Optimization toggles
    private lateinit var autoBrightnessSwitch: SwitchMaterial
    private lateinit var wifiSaverSwitch: SwitchMaterial
    private lateinit var batteryOptimizerSwitch: SwitchMaterial
    private lateinit var dataSaverSwitch: SwitchMaterial
    private lateinit var performanceModeSwitch: SwitchMaterial
    private lateinit var realOptimizationsSwitch: SwitchMaterial
    private lateinit var testModeSwitch: SwitchMaterial
    
    // Data collection settings
    private lateinit var highFrequencySamplingSwitch: SwitchMaterial
    private lateinit var dataRetentionDaysText: TextInputEditText
    
    // General settings
    private lateinit var debugLoggingSwitch: SwitchMaterial
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sharedPreferences = getSharedPreferences(Constants.PREFS_OPTIMIZATION, MODE_PRIVATE)

        setContentView(R.layout.activity_settings)
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Settings"

        setupUI()
        loadSettings()
    }
    
    private fun setupUI() {
        val scrollView = findViewById<ScrollView>(R.id.content_scroll)
        val container = findViewById<LinearLayout>(R.id.content_container)
        scrollView.setBackgroundColor(ContextCompat.getColor(this@SettingsActivity, R.color.surface_variant))
        
        // Title
        val title = TextView(this).apply {
            text = "Settings"
            textSize = 24f
            setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_primary))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 24)
        }
        container.addView(title)
        
        // Optimization Settings Section
        addSectionCard(container, "Optimization Settings", listOf(
            Triple("Auto-Brightness Control", "Automatically adjust brightness based on battery level") { SwitchMaterial(this@SettingsActivity).also { autoBrightnessSwitch = it } },
            Triple("Wi-Fi Saver", "Turn off Wi-Fi when signal is weak") { SwitchMaterial(this@SettingsActivity).also { wifiSaverSwitch = it } },
            Triple("Battery Optimizer", "Kill background apps when battery drains fast") { SwitchMaterial(this@SettingsActivity).also { batteryOptimizerSwitch = it } },
            Triple("Data Saver", "Restrict background data for heavy apps") { SwitchMaterial(this@SettingsActivity).also { dataSaverSwitch = it } },
            Triple("Performance Mode", "Enable battery saver when CPU usage is high") { SwitchMaterial(this@SettingsActivity).also { performanceModeSwitch = it } },
            Triple("⚠️ Real Optimizations", "Enable actual system modifications (brightness, Wi-Fi, etc.)") { SwitchMaterial(this@SettingsActivity).also { realOptimizationsSwitch = it } },
            Triple("Test Mode", "Simulate optimizations without making real changes") { SwitchMaterial(this@SettingsActivity).also { testModeSwitch = it } }
        ))
        
        // Data Collection Section
        addSectionCard(container, "Data Collection", listOf(
            Triple("High-Frequency Sampling", "Collect data every 2 minutes (uses more battery)") { SwitchMaterial(this@SettingsActivity).also { highFrequencySamplingSwitch = it } }
        ))
        
        // Data Retention
        val retentionCard = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 16)
            }
            radius = 16f
            cardElevation = 2f
            setCardBackgroundColor(ContextCompat.getColor(this@SettingsActivity, R.color.surface_background))
        }
        
        val retentionCardContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
        }
        
        val retentionHeader = TextView(this).apply {
            text = "Data Retention"
            textSize = 20f
            setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_primary))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 8)
        }
        retentionCardContent.addView(retentionHeader)
        
        val retentionDesc = TextView(this).apply {
            text = "Number of days to retain data"
            textSize = 14f
            setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_secondary))
            setPadding(0, 0, 0, 12)
        }
        retentionCardContent.addView(retentionDesc)
        
        val textInputLayout = TextInputLayout(this).apply {
            hint = "Days"
            boxStrokeWidth = 0
            boxStrokeWidthFocused = 0
        }
        
        dataRetentionDaysText = TextInputEditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(Constants.DATA_RETENTION_DAYS.toString())
        }
        textInputLayout.addView(dataRetentionDaysText)
        retentionCardContent.addView(textInputLayout)
        
        retentionCard.addView(retentionCardContent)
        container.addView(retentionCard)
        
        // General Settings Section
        addSectionCard(container, "General Settings", listOf(
            Triple("Debug Logging", "Enable detailed logging for debugging") { SwitchMaterial(this@SettingsActivity).also { debugLoggingSwitch = it } }
        ))
        
        // Save button
        val saveButton = MaterialButton(this).apply {
            text = "Save Settings"
            setOnClickListener { saveSettings() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 32
            }
        }
        container.addView(saveButton)
        
        // content already part of layout
    }
    
    private fun addSectionCard(parent: LinearLayout, sectionTitle: String, items: List<Triple<String, String, () -> SwitchMaterial>>) {
        val card = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 16)
            }
            radius = 16f
            cardElevation = 2f
            setCardBackgroundColor(ContextCompat.getColor(this@SettingsActivity, R.color.surface_background))
        }
        
        val cardContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
        }
        
        val header = TextView(this).apply {
            text = sectionTitle
            textSize = 20f
            setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_primary))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 16)
        }
        cardContent.addView(header)
        
        items.forEach { (title, description, switchFactory) ->
            val switch = switchFactory()
            val itemContainer = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, 12)
            }
            
            val textContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }
            
            val titleView = TextView(this).apply {
                text = title
                textSize = 16f
                setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_primary))
            }
            textContainer.addView(titleView)
            
            val descView = TextView(this).apply {
                text = description
                textSize = 14f
                setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_secondary))
                setPadding(0, 4, 0, 0)
            }
            textContainer.addView(descView)
            
            itemContainer.addView(textContainer)
            itemContainer.addView(switch)
            cardContent.addView(itemContainer)
        }
        
        card.addView(cardContent)
        parent.addView(card)
    }
    
    private fun addSectionHeader(parent: LinearLayout, title: String) {
        val header = TextView(this).apply {
            text = title
            textSize = 18f
            setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_primary))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 24, 0, 12)
        }
        parent.addView(header)
    }
    
    private fun createSwitch(parent: LinearLayout, title: String, description: String): Switch {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 8)
        }
        
        val titleView = TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_primary))
        }
        container.addView(titleView)
        
        val descView = TextView(this).apply {
            text = description
            textSize = 12f
            setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_secondary))
            setPadding(0, 4, 0, 0)
        }
        container.addView(descView)
        
        val switch = Switch(this)
        container.addView(switch, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = 8
        })
        
        parent.addView(container)
        return switch
    }
    
    private fun createEditText(parent: LinearLayout, label: String, defaultValue: String): EditText {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 8)
        }
        
        val labelView = TextView(this).apply {
            text = label
            textSize = 16f
            setTextColor(ContextCompat.getColor(this@SettingsActivity, R.color.text_primary))
        }
        container.addView(labelView)
        
        val editText = EditText(this).apply {
            hint = defaultValue
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        container.addView(editText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = 8
        })
        
        parent.addView(container)
        return editText
    }
    
    private fun loadSettings() {
        // Optimization settings
        autoBrightnessSwitch.isChecked = OptimizationConfig.isBrightnessOptimizationEnabled(this)
        wifiSaverSwitch.isChecked = sharedPreferences.getBoolean(Constants.PREFS_KEY_WIFI_SAVER_ENABLED, true)
        batteryOptimizerSwitch.isChecked = sharedPreferences.getBoolean(Constants.PREFS_KEY_BATTERY_OPTIMIZER_ENABLED, true)
        dataSaverSwitch.isChecked = sharedPreferences.getBoolean(Constants.PREFS_KEY_DATA_SAVER_ENABLED, true)
        performanceModeSwitch.isChecked = sharedPreferences.getBoolean(Constants.PREFS_KEY_PERFORMANCE_MODE_ENABLED, true)
        realOptimizationsSwitch.isChecked = OptimizationConfig.areRealOptimizationsEnabled(this)
        testModeSwitch.isChecked = OptimizationConfig.isTestMode(this)
        
        // Data collection
        highFrequencySamplingSwitch.isChecked = false // Check if service is running
        dataRetentionDaysText.setText(Constants.DATA_RETENTION_DAYS.toString())
        
        // General
        debugLoggingSwitch.isChecked = BuildConfig.DEBUG_LOGGING
    }
    
    private fun saveSettings() {
        // Save optimization settings
        OptimizationConfig.setBrightnessOptimizationEnabled(this, autoBrightnessSwitch.isChecked)
        sharedPreferences.edit()
            .putBoolean(Constants.PREFS_KEY_WIFI_SAVER_ENABLED, wifiSaverSwitch.isChecked)
            .putBoolean(Constants.PREFS_KEY_BATTERY_OPTIMIZER_ENABLED, batteryOptimizerSwitch.isChecked)
            .putBoolean(Constants.PREFS_KEY_DATA_SAVER_ENABLED, dataSaverSwitch.isChecked)
            .putBoolean(Constants.PREFS_KEY_PERFORMANCE_MODE_ENABLED, performanceModeSwitch.isChecked)
            .apply()
        
        OptimizationConfig.setRealOptimizationsEnabled(this, realOptimizationsSwitch.isChecked)
        OptimizationConfig.setTestMode(this, testModeSwitch.isChecked)
        
        // Handle high-frequency sampling
        if (highFrequencySamplingSwitch.isChecked) {
            HighFrequencySamplingService.start(this, Constants.HIGH_FREQUENCY_SAMPLING_INTERVAL_MINUTES)
        } else {
            HighFrequencySamplingService.stop(this)
        }
        
        // Data retention (note: this would require updating Constants or using a separate pref)
        val retentionDays = dataRetentionDaysText.text.toString().toIntOrNull() ?: Constants.DATA_RETENTION_DAYS
        
        Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
        LogUtils.i("SettingsActivity", "Settings saved")
        
        finish()
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

