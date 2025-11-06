package com.example.coptimizer

import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.rules.RuleRepository
import com.example.coptimizer.rules.RuleTriggerType
import com.example.coptimizer.rules.RuleActionType
import com.example.coptimizer.rules.UserRule
import com.example.coptimizer.utils.LogUtils
import com.google.android.material.button.MaterialButton
import com.google.gson.Gson
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.Calendar
import java.util.Locale

/**
 * Activity for creating and managing scheduled optimizations (time-based rules)
 */
class ScheduledOptimizationsActivity : AppCompatActivity() {
    
    private lateinit var repository: RuleRepository
    private lateinit var rulesListView: LinearLayout
    private lateinit var addRuleButton: MaterialButton
    
    private val gson = Gson()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val database = AppDatabase.getDatabase(this)
        repository = RuleRepository(database)
        
        setupUI()
        seedDefaultSchedules()
        loadRules()
    }
    
    private fun seedDefaultSchedules() {
        lifecycleScope.launch {
            // Check if we already have schedules (check ALL rules, not just enabled)
            val existingRules = repository.getAllRules().first()
            val timeBasedRules = existingRules.filter { it.triggerType == RuleTriggerType.TIME_WINDOW }
            
            if (timeBasedRules.isEmpty()) {
                // Add 4-5 default schedules
                val defaultSchedules = listOf(
                    UserRule(
                        name = "Night Mode - Reduce Brightness",
                        enabled = true,
                        triggerType = RuleTriggerType.TIME_WINDOW,
                        triggerParamsJson = gson.toJson(mapOf("startHour" to 22, "endHour" to 6)),
                        actionType = RuleActionType.SET_BRIGHTNESS,
                        actionParamsJson = gson.toJson(mapOf("targetPercent" to 30))
                    ),
                    UserRule(
                        name = "Night Mode - Wi-Fi Off",
                        enabled = true,
                        triggerType = RuleTriggerType.TIME_WINDOW,
                        triggerParamsJson = gson.toJson(mapOf("startHour" to 23, "endHour" to 7)),
                        actionType = RuleActionType.TOGGLE_WIFI,
                        actionParamsJson = gson.toJson(mapOf("enable" to false))
                    ),
                    UserRule(
                        name = "Morning Battery Saver",
                        enabled = true,
                        triggerType = RuleTriggerType.TIME_WINDOW,
                        triggerParamsJson = gson.toJson(mapOf("startHour" to 6, "endHour" to 9)),
                        actionType = RuleActionType.ENABLE_BATTERY_SAVER,
                        actionParamsJson = gson.toJson(emptyMap<String, Any>())
                    ),
                    UserRule(
                        name = "Evening Brightness Reduction",
                        enabled = true,
                        triggerType = RuleTriggerType.TIME_WINDOW,
                        triggerParamsJson = gson.toJson(mapOf("startHour" to 18, "endHour" to 22)),
                        actionType = RuleActionType.SET_BRIGHTNESS,
                        actionParamsJson = gson.toJson(mapOf("targetPercent" to 50))
                    ),
                    UserRule(
                        name = "Sleep Mode - Do Not Disturb",
                        enabled = true,
                        triggerType = RuleTriggerType.TIME_WINDOW,
                        triggerParamsJson = gson.toJson(mapOf("startHour" to 0, "endHour" to 7)),
                        actionType = RuleActionType.ENABLE_DND,
                        actionParamsJson = gson.toJson(emptyMap<String, Any>())
                    )
                )
                
                defaultSchedules.forEach { rule ->
                    repository.upsert(rule)
                }
                LogUtils.d("ScheduledOptimizations", "Added ${defaultSchedules.size} default schedules")
            }
        }
    }
    
    private fun setupUI() {
        setContentView(R.layout.activity_scheduled_optimizations)
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Scheduled Optimizations"

        val container = findViewById<LinearLayout>(R.id.content_container)

        val title = TextView(this).apply {
            text = "Scheduled Optimizations"
            textSize = 24f
            setTextColor(ContextCompat.getColor(this@ScheduledOptimizationsActivity, R.color.text_primary))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 8)
        }
        container.addView(title)

        val description = TextView(this).apply {
            text = "Create time-based automation rules that run automatically"
            textSize = 14f
            setTextColor(ContextCompat.getColor(this@ScheduledOptimizationsActivity, R.color.text_secondary))
            setPadding(0, 0, 0, 24)
        }
        container.addView(description)

        addRuleButton = MaterialButton(this).apply {
            text = "+ Add Scheduled Rule"
            setOnClickListener { showAddRuleDialog() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 24
            }
        }
        container.addView(addRuleButton)
        
        rulesListView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        container.addView(rulesListView)

    }
    
    private fun loadRules() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Fixed: Use getAllRules() instead of getEnabledRules() to show all schedules
                // Schedules should only disappear when deleted, not when disabled
                repository.getAllRules().collectLatest { rules ->
                    rulesListView.removeAllViews()
                    
                    val timeBasedRules = rules.filter { it.triggerType == RuleTriggerType.TIME_WINDOW }
                    
                    if (timeBasedRules.isEmpty()) {
                        val emptyText = TextView(this@ScheduledOptimizationsActivity).apply {
                            text = "No scheduled rules yet.\nTap 'Add Scheduled Rule' to create one."
                            textSize = 14f
                            setTextColor(android.graphics.Color.GRAY)
                            gravity = android.view.Gravity.CENTER
                            setPadding(0, 32, 0, 32)
                        }
                        rulesListView.addView(emptyText)
                    } else {
                        timeBasedRules.forEach { rule ->
                            rulesListView.addView(createRuleView(rule))
                        }
                    }
                }
            }
        }
    }
    
    private fun createRuleView(rule: UserRule): LinearLayout {
        val ruleCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
            setBackgroundResource(android.R.drawable.dialog_holo_light_frame)
            // Fixed: Visual indication when rule is disabled
            alpha = if (rule.enabled) 1.0f else 0.6f
        }
        
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 16
        }
        
        val nameView = TextView(this).apply {
            text = rule.name
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            // Fixed: Show disabled status in name
            text = if (rule.enabled) rule.name else "${rule.name} (Disabled)"
        }
        ruleCard.addView(nameView)
        
        val triggerParams = gson.fromJson(rule.triggerParamsJson, Map::class.java) as? Map<*, *>
        val startHour = triggerParams?.get("startHour") as? Double ?: 0.0
        val endHour = triggerParams?.get("endHour") as? Double ?: 0.0
        
        val actionParams = gson.fromJson(rule.actionParamsJson, Map::class.java) as? Map<*, *>
        val actionDesc = when (rule.actionType) {
            RuleActionType.SET_BRIGHTNESS -> {
                val target = actionParams?.get("targetPercent") as? Double ?: 0.0
                "Set brightness to ${target.toInt()}%"
            }
            RuleActionType.TOGGLE_WIFI -> {
                val enable = actionParams?.get("enable") as? Boolean ?: false
                if (enable) "Enable Wi-Fi" else "Disable Wi-Fi"
            }
            RuleActionType.ENABLE_BATTERY_SAVER -> "Enable Battery Saver"
            RuleActionType.ENABLE_DND -> "Enable Do Not Disturb"
            RuleActionType.SET_TIMEOUT_SECONDS -> {
                val seconds = actionParams?.get("seconds") as? Double ?: 0.0
                "Set screen timeout to ${seconds.toInt()}s"
            }
        }
        
        val descView = TextView(this).apply {
            text = "Time: ${startHour.toInt()}:00 - ${endHour.toInt()}:00\nAction: $actionDesc"
            textSize = 14f
            setPadding(0, 8, 0, 8)
        }
        ruleCard.addView(descView)
        
        val toggle = Switch(this).apply {
            isChecked = rule.enabled
            setOnCheckedChangeListener { _, isChecked ->
                lifecycleScope.launch {
                    repository.setEnabled(rule.id, isChecked)
                }
            }
        }
        ruleCard.addView(toggle)
        
        val deleteButton = Button(this).apply {
            text = "Delete"
            setOnClickListener {
                lifecycleScope.launch {
                    repository.delete(rule)
                    Toast.makeText(this@ScheduledOptimizationsActivity, "Rule deleted", Toast.LENGTH_SHORT).show()
                }
            }
        }
        ruleCard.addView(deleteButton)
        
        return ruleCard
    }
    
    private fun showAddRuleDialog() {
        val nameInput = EditText(this).apply {
            hint = "Rule name (e.g., Night Mode)"
        }
        
        var startHour = 0
        var endHour = 0
        
        val startTimeInput = EditText(this).apply {
            hint = "Start time (tap to set)"
            isFocusable = false
            setOnClickListener { 
                showTimePicker(true) { hour -> 
                    startHour = hour
                    setText(String.format(Locale.US, "%02d:00", hour))
                }
            }
        }
        val endTimeInput = EditText(this).apply {
            hint = "End time (tap to set)"
            isFocusable = false
            setOnClickListener { 
                showTimePicker(false) { hour -> 
                    endHour = hour
                    setText(String.format(Locale.US, "%02d:00", hour))
                }
            }
        }
        
        val actionSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@ScheduledOptimizationsActivity, android.R.layout.simple_spinner_item, 
                arrayOf("Reduce Brightness", "Disable Wi-Fi", "Enable Battery Saver"))
        }
        
        val brightnessInput = EditText(this).apply {
            hint = "Target brightness (0-100)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            visibility = android.view.View.GONE
        }
        
        actionSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                brightnessInput.visibility = if (position == 0) android.view.View.VISIBLE else android.view.View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        container.addView(nameInput)
        container.addView(startTimeInput)
        container.addView(endTimeInput)
        container.addView(actionSpinner)
        container.addView(brightnessInput)
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Create Scheduled Rule")
            .setView(container)
            .setPositiveButton("Create") { _, _ ->
                val name = nameInput.text.toString().trim()
                
                if (name.isEmpty() || startHour == 0 && endHour == 0) {
                    Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                
                val actionType = when (actionSpinner.selectedItemPosition) {
                    0 -> RuleActionType.SET_BRIGHTNESS
                    1 -> RuleActionType.TOGGLE_WIFI
                    2 -> RuleActionType.ENABLE_BATTERY_SAVER
                    else -> RuleActionType.SET_BRIGHTNESS
                }
                
                val actionParams = when (actionType) {
                    RuleActionType.SET_BRIGHTNESS -> {
                        val brightness = brightnessInput.text.toString().toIntOrNull() ?: 30
                        gson.toJson(mapOf("targetPercent" to brightness))
                    }
                    RuleActionType.TOGGLE_WIFI -> gson.toJson(mapOf("enable" to false))
                    else -> gson.toJson(emptyMap<String, Any>())
                }
                
                val triggerParams = gson.toJson(mapOf("startHour" to startHour, "endHour" to endHour))
                
                val rule = UserRule(
                    name = name,
                    enabled = true,
                    triggerType = RuleTriggerType.TIME_WINDOW,
                    triggerParamsJson = triggerParams,
                    actionType = actionType,
                    actionParamsJson = actionParams
                )
                
                lifecycleScope.launch {
                    repository.upsert(rule)
                    Toast.makeText(this@ScheduledOptimizationsActivity, "Rule created", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showTimePicker(isStart: Boolean, callback: (Int) -> Unit) {
        val calendar = Calendar.getInstance()
        TimePickerDialog(this, { _, hour, _ ->
            callback(hour)
        }, calendar.get(Calendar.HOUR_OF_DAY), 0, true).show()
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

