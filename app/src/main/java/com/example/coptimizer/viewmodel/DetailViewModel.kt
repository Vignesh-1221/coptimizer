package com.example.coptimizer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.coptimizer.ContextData
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.repository.AutomationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class DetailViewModel(private val repository: AutomationRepository) : ViewModel() {
    
    private val _contextData = MutableStateFlow<List<ContextData>>(emptyList())
    val contextData: StateFlow<List<ContextData>> = _contextData.asStateFlow()
    
    fun loadContextData(hours: Int = 24) {
        viewModelScope.launch {
            val endTime = LocalDateTime.now()
            val startTime = endTime.minusHours(hours.toLong())
            
            repository.getContextDataInRange(startTime, endTime).collect { data ->
                _contextData.value = data
            }
        }
    }
    
    class Factory(private val database: AppDatabase) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DetailViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return DetailViewModel(AutomationRepository(database)) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
