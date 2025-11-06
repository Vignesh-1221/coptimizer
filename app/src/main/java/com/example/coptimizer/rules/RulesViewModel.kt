package com.example.coptimizer.rules

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.coptimizer.database.AppDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class RulesViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = RuleRepository(database)

    val rules: StateFlow<List<UserRule>> = repository.getAllRules()
        .map { it.sortedByDescending { r -> r.updatedAt } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun addBatteryBelowBrightnessRule(name: String = "Lower brightness when battery low", threshold: Int = 20, target: Int = 30) {
        viewModelScope.launch {
            val trigger = RuleTriggerType.BATTERY_BELOW
            val action = RuleActionType.SET_BRIGHTNESS
            val triggerJson = com.google.gson.Gson().toJson(RuleEngine.BatteryBelowParams(threshold))
            val actionJson = com.google.gson.Gson().toJson(RuleEngine.SetBrightnessParams(target))
            repository.upsert(
                UserRule(
                    name = name,
                    enabled = true,
                    triggerType = trigger,
                    triggerParamsJson = triggerJson,
                    actionType = action,
                    actionParamsJson = actionJson,
                    createdAt = LocalDateTime.now(),
                    updatedAt = LocalDateTime.now()
                )
            )
        }
    }

    fun addNightWifiOffRule(name: String = "Turn off Wi‑Fi at night", startHour: Int = 0, endHour: Int = 6) {
        viewModelScope.launch {
            val triggerJson = com.google.gson.Gson().toJson(RuleEngine.TimeWindowParams(startHour, endHour))
            val actionJson = com.google.gson.Gson().toJson(RuleEngine.ToggleWifiParams(false))
            repository.upsert(
                UserRule(
                    name = name,
                    enabled = true,
                    triggerType = RuleTriggerType.TIME_WINDOW,
                    triggerParamsJson = triggerJson,
                    actionType = RuleActionType.TOGGLE_WIFI,
                    actionParamsJson = actionJson,
                    createdAt = LocalDateTime.now(),
                    updatedAt = LocalDateTime.now()
                )
            )
        }
    }

    fun setEnabled(id: Int, enabled: Boolean) {
        viewModelScope.launch { repository.setEnabled(id, enabled) }
    }

    fun delete(rule: UserRule) {
        viewModelScope.launch { repository.delete(rule) }
    }
}


