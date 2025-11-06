package com.example.coptimizer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.coptimizer.Automation
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.repository.AutomationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(private val repository: AutomationRepository) : ViewModel() {
    
    private val _automations = MutableStateFlow<List<Automation>>(emptyList())
    val automations: StateFlow<List<Automation>> = _automations.asStateFlow()
    
    init {
        viewModelScope.launch {
            // Seed default automations on first run so the list is tappable
            repository.seedDefaultsIfEmpty()
            loadAutomations()
        }
    }
    
    private suspend fun loadAutomations() {
        repository.getAllAutomations().collect { automations ->
            _automations.value = automations
        }
    }
    
    fun updateAutomationStatus(automationId: Int, isActive: Boolean) {
        viewModelScope.launch {
            repository.updateAutomationStatus(automationId, isActive)
        }
    }
    
    class Factory(private val database: AppDatabase) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MainViewModel(AutomationRepository(database)) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
