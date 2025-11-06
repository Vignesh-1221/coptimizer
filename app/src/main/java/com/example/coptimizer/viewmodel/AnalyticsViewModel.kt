package com.example.coptimizer.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.coptimizer.AutomationType
import com.example.coptimizer.analytics.*
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.repository.AutomationRepository
import com.example.coptimizer.utils.DeviceContextUtils
import com.example.coptimizer.analytics.RealTimeSystemDataCollector
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.Locale

class AnalyticsViewModel(
    private val repository: AutomationRepository,
    private val context: Context
) : ViewModel() {
    private val samplesPer24h = 96 // 24 hours with 15-minute sampling

    // Brightness Analytics
    private val _brightnessAnalytics = MutableStateFlow<BrightnessAnalytics?>(null)
    val brightnessAnalytics: StateFlow<BrightnessAnalytics?> = _brightnessAnalytics.asStateFlow()

    private val _brightnessHistory = MutableStateFlow<List<BrightnessAnalytics>>(emptyList())
    val brightnessHistory: StateFlow<List<BrightnessAnalytics>> = _brightnessHistory.asStateFlow()

    // Wi-Fi Analytics
    private val _wifiAnalytics = MutableStateFlow<WifiAnalytics?>(null)
    val wifiAnalytics: StateFlow<WifiAnalytics?> = _wifiAnalytics.asStateFlow()

    private val _wifiHistory = MutableStateFlow<List<WifiAnalytics>>(emptyList())
    val wifiHistory: StateFlow<List<WifiAnalytics>> = _wifiHistory.asStateFlow()

    // Battery Analytics
    private val _batteryAnalytics = MutableStateFlow<BatteryAnalytics?>(null)
    val batteryAnalytics: StateFlow<BatteryAnalytics?> = _batteryAnalytics.asStateFlow()

    private val _batteryHistory = MutableStateFlow<List<BatteryAnalytics>>(emptyList())
    val batteryHistory: StateFlow<List<BatteryAnalytics>> = _batteryHistory.asStateFlow()

    // Data Analytics
    private val _dataAnalytics = MutableStateFlow<DataAnalytics?>(null)
    val dataAnalytics: StateFlow<DataAnalytics?> = _dataAnalytics.asStateFlow()

    private val _dataHistory = MutableStateFlow<List<DataAnalytics>>(emptyList())
    val dataHistory: StateFlow<List<DataAnalytics>> = _dataHistory.asStateFlow()

    // Performance Analytics
    private val _performanceAnalytics = MutableStateFlow<PerformanceAnalytics?>(null)
    val performanceAnalytics: StateFlow<PerformanceAnalytics?> = _performanceAnalytics.asStateFlow()

    private val _performanceHistory = MutableStateFlow<List<PerformanceAnalytics>>(emptyList())
    val performanceHistory: StateFlow<List<PerformanceAnalytics>> = _performanceHistory.asStateFlow()

    // Last updated timestamp
    private val _lastUpdated = MutableStateFlow<LocalDateTime?>(null)
    val lastUpdated: StateFlow<LocalDateTime?> = _lastUpdated.asStateFlow()

    // Loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    // Error state
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    // Single collection job to prevent multiple concurrent collections
    private var loadDataJob: kotlinx.coroutines.Job? = null

    init {
        loadExistingData()
        startPeriodicUpdates()
        // REMOVED: Sample data emission - Only real sensor data allowed
    }
    
    private fun loadExistingData() {
        // Cancel any existing collection job to prevent multiple concurrent collections
        loadDataJob?.cancel()
        loadDataJob = viewModelScope.launch {
            try {
                android.util.Log.d("AnalyticsViewModel", "Starting to load existing data...")
                
                // Load existing context data from database
                val database = AppDatabase.getDatabase(context)
                
                // Continuously observe last 24h so histories update as inserts arrive
                database.contextDataDao()
                    .getContextDataFromTime(LocalDateTime.now().minusHours(24))
                    .collectLatest { dataList ->
                    android.util.Log.d("AnalyticsViewModel", "Received ${dataList.size} data points from database")
                    
                    if (dataList.isNotEmpty()) {
                        android.util.Log.d("AnalyticsViewModel", "Converting ${dataList.size} data points to analytics...")
                        
                        // Convert to BrightnessAnalytics
                        val brightnessHistory = dataList.map { data ->
                            val clampedBrightness = data.brightness.coerceIn(0, 100)
                            val clampedBattery = data.batteryLevel.coerceIn(0, 100)
                            BrightnessAnalytics(
                                currentBrightness = clampedBrightness,
                                brightnessMode = "Manual", // Default
                                autoBrightnessEnabled = false, // Default
                                batteryLevel = clampedBattery,
                                screenOnTime = data.screenOnTime,
                                isScreenOn = true, // Default
                                timestamp = data.timestamp
                            )
                        }
                        _brightnessHistory.value = brightnessHistory
                        android.util.Log.d("AnalyticsViewModel", "Set brightness history with ${brightnessHistory.size} points")
                        
                        // Convert to WiFiAnalytics (best-effort mapping from ContextData)
                        val wifiHistory = dataList.map { data ->
                            val clampedSignal = data.signalStrength.coerceIn(0, 100)
                            WifiAnalytics(
                                isWifiConnected = data.networkType == "WiFi",
                                wifiEnabled = data.wifiState,
                                isMobileConnected = data.networkType == "Mobile",
                                signalStrength = clampedSignal,
                                signalLevel = (clampedSignal / 20).coerceIn(0, 5),
                                linkSpeed = 0,
                                wifiDataUsage = 0,
                                mobileDataUsage = 0,
                                batteryDrain = 0f,
                                networkSwitches = 0,
                                wifiUsage = 0f,
                                timestamp = data.timestamp
                            )
                        }
                        _wifiHistory.value = wifiHistory
                        
                        // Convert to BatteryAnalytics
                        val batteryHistory = dataList.map { data ->
                            val clampedLevel = data.batteryLevel.coerceIn(0, 100)
                            val clampedTemp = data.batteryTemperature.coerceIn(-50f, 100f)
                            val clampedVolt = data.batteryVoltage.coerceIn(0f, 20f)
                            BatteryAnalytics(
                                currentLevel = clampedLevel,
                                isCharging = data.chargingStatus == "Charging",
                                chargingRate = 0f, // Default
                                dischargingRate = 0f, // Default
                                temperature = clampedTemp,
                                voltage = clampedVolt,
                                health = "Good", // Default
                                estimatedTimeRemaining = "Unknown", // Default
                                topBatteryApps = emptyList(), // Default
                                timestamp = data.timestamp
                            )
                        }
                        _batteryHistory.value = batteryHistory
                        android.util.Log.d("AnalyticsViewModel", "Set battery history with ${batteryHistory.size} points")
                        
                        // Convert to DataAnalytics (best-effort – totals unknown, keep zeros)
                        val dataHistory = dataList.map { data ->
                            DataAnalytics(
                                totalDataUsage = 0,
                                wifiDataUsage = 0,
                                mobileDataUsage = 0,
                                backgroundDataUsage = 0,
                                foregroundDataUsage = 0,
                                dataPerApp = emptyMap(),
                                peakUsageHours = emptyList(),
                                currentNetworkType = data.networkType,
                                timestamp = data.timestamp
                            )
                        }
                        _dataHistory.value = dataHistory
                        
                        // Convert to PerformanceAnalytics
                        val performanceHistory = dataList.map { data ->
                            val clampedCpu = data.cpuUsage.coerceIn(0f, 100f)
                            val clampedMem = data.memoryUsage.coerceIn(0f, 100f)
                            PerformanceAnalytics(
                                cpuUsage = clampedCpu,
                                memoryUsage = clampedMem,
                                totalMemory = 8L * 1024L * 1024L * 1024L, // Default 8GB
                                thermalState = "Normal", // Default
                                foregroundAppCpuUsage = 0f, // Default
                                foregroundAppMemoryUsage = 0f, // Default
                                averageAppLaunchTime = 2000f, // Default
                                performanceVsBatteryScore = 50f, // Default
                                timestamp = data.timestamp
                            )
                        }
                        _performanceHistory.value = performanceHistory
                        android.util.Log.d("AnalyticsViewModel", "Set performance history with ${performanceHistory.size} points")
                        
                android.util.Log.d("AnalyticsViewModel", "Successfully loaded ${dataList.size} existing data points")
                    } else {
                        android.util.Log.w("AnalyticsViewModel", "No existing data found in database")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("AnalyticsViewModel", "Error loading existing data", e)
                _error.value = "Failed to load existing data: ${e.message}"
            }
        }
    }

    private fun startPeriodicUpdates() {
        viewModelScope.launch {
            while (true) {
                updateAllAnalytics()
                kotlinx.coroutines.delay(1 * 60 * 1000) // Update every 1 minute
            }
        }
    }

    fun updateAllAnalytics() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Update brightness analytics
                val brightnessData = RealTimeSystemDataCollector.getBrightnessAnalytics(context)
                _brightnessAnalytics.value = brightnessData
                brightnessData?.let { updateBrightnessHistory(it) }

                // Update Wi-Fi analytics
                val wifiData = RealTimeSystemDataCollector.getWifiAnalytics(context)
                _wifiAnalytics.value = wifiData
                wifiData?.let { updateWifiHistory(it) }

                // Update battery analytics
                val batteryData = RealTimeSystemDataCollector.getBatteryAnalytics(context)
                _batteryAnalytics.value = batteryData
                batteryData?.let { updateBatteryHistory(it) }

                // Update data analytics
                val dataData = RealTimeSystemDataCollector.getDataAnalytics(context)
                _dataAnalytics.value = dataData
                dataData?.let { updateDataHistory(it) }

                // Update performance analytics
                val performanceData = RealTimeSystemDataCollector.getPerformanceAnalytics(context)
                _performanceAnalytics.value = performanceData
                performanceData?.let { updatePerformanceHistory(it) }

                _lastUpdated.value = LocalDateTime.now()
            } catch (e: Exception) {
                android.util.Log.e("AnalyticsViewModel", "Error updating all analytics", e)
                _error.value = "Failed to update analytics: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateAnalyticsForType(automationType: AutomationType) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("AnalyticsViewModel", "Updating analytics for type: $automationType")
                when (automationType) {
                    AutomationType.BRIGHTNESS_CONTROL -> {
                        val data = RealTimeSystemDataCollector.getBrightnessAnalytics(context)
                        android.util.Log.d("AnalyticsViewModel", "Brightness data collected: $data")
                        _brightnessAnalytics.value = data
                        data?.let { updateBrightnessHistory(it) }
                    }
                    AutomationType.WIFI_SAVER -> {
                        val data = RealTimeSystemDataCollector.getWifiAnalytics(context)
                        android.util.Log.d("AnalyticsViewModel", "WiFi data collected: $data")
                        _wifiAnalytics.value = data
                        data?.let { updateWifiHistory(it) }
                    }
                    AutomationType.BATTERY_OPTIMIZER -> {
                        val data = RealTimeSystemDataCollector.getBatteryAnalytics(context)
                        android.util.Log.d("AnalyticsViewModel", "Battery data collected: $data")
                        _batteryAnalytics.value = data
                        data?.let { updateBatteryHistory(it) }
                    }
                    AutomationType.DATA_SAVER -> {
                        val data = RealTimeSystemDataCollector.getDataAnalytics(context)
                        android.util.Log.d("AnalyticsViewModel", "Data analytics collected: $data")
                        _dataAnalytics.value = data
                        data?.let { updateDataHistory(it) }
                    }
                    AutomationType.PERFORMANCE_MODE -> {
                        val data = RealTimeSystemDataCollector.getPerformanceAnalytics(context)
                        android.util.Log.d("AnalyticsViewModel", "Performance data collected: $data")
                        _performanceAnalytics.value = data
                        data?.let { updatePerformanceHistory(it) }
                    }
                }
                _lastUpdated.value = LocalDateTime.now()
                android.util.Log.d("AnalyticsViewModel", "Analytics update completed for $automationType")
            } catch (e: Exception) {
                android.util.Log.e("AnalyticsViewModel", "Error updating analytics for $automationType", e)
                _error.value = "Failed to update $automationType analytics: ${e.message}"
                // REMOVED: Sample data fallback - Missing data is logged, not filled with fake values
                android.util.Log.w("AnalyticsViewModel", "Missing real sensor data for $automationType - logging as missing")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    // REMOVED: emitSampleDataForType() - No dummy data allowed. Missing data is logged, not filled.

    fun refreshExistingData() {
        viewModelScope.launch {
            try {
                android.util.Log.d("AnalyticsViewModel", "Force refreshing existing data...")
                
                // First, let's check the database directly
                val database = AppDatabase.getDatabase(context)
                val totalCount = database.contextDataDao().getContextDataCount()
                android.util.Log.d("AnalyticsViewModel", "Total data entries in database: $totalCount")
                
                loadExistingData()
            } catch (e: Exception) {
                android.util.Log.e("AnalyticsViewModel", "Error refreshing existing data", e)
                e.printStackTrace()
            }
        }
    }

    private fun updateBrightnessHistory(newData: BrightnessAnalytics) {
        val currentHistory = _brightnessHistory.value.toMutableList()
        currentHistory.add(newData)
        // Keep only last 24 hours of data (96 points for 15-minute intervals)
        if (currentHistory.size > samplesPer24h) {
            currentHistory.removeAt(0)
        }
        _brightnessHistory.value = currentHistory
    }

    private fun updateWifiHistory(newData: WifiAnalytics) {
        val currentHistory = _wifiHistory.value.toMutableList()
        currentHistory.add(newData)
        if (currentHistory.size > samplesPer24h) {
            currentHistory.removeAt(0)
        }
        _wifiHistory.value = currentHistory
    }

    private fun updateBatteryHistory(newData: BatteryAnalytics) {
        val currentHistory = _batteryHistory.value.toMutableList()
        currentHistory.add(newData)
        if (currentHistory.size > samplesPer24h) {
            currentHistory.removeAt(0)
        }
        _batteryHistory.value = currentHistory
    }

    private fun updateDataHistory(newData: DataAnalytics) {
        val currentHistory = _dataHistory.value.toMutableList()
        currentHistory.add(newData)
        if (currentHistory.size > samplesPer24h) {
            currentHistory.removeAt(0)
        }
        _dataHistory.value = currentHistory
    }

    private fun updatePerformanceHistory(newData: PerformanceAnalytics) {
        val currentHistory = _performanceHistory.value.toMutableList()
        currentHistory.add(newData)
        if (currentHistory.size > samplesPer24h) {
            currentHistory.removeAt(0)
        }
        _performanceHistory.value = currentHistory
    }

    // Utility functions for insights
    fun getBrightnessInsights(): String {
        val current = _brightnessAnalytics.value ?: return "No data available"
        val history = _brightnessHistory.value

        return buildString {
            append("🔍 Brightness Optimization Insights:\n\n")
            
            if (!current.autoBrightnessEnabled) {
                append("• Consider enabling auto-brightness for better optimization\n")
            }
            
            if (current.batteryLevel < 20 && current.currentBrightness > 50) {
                append("• High brightness with low battery - consider reducing\n")
            }
            
            if (history.size > 10) {
                val avgBrightness = history.takeLast(10).map { it.currentBrightness }.average()
                if (avgBrightness > 80) {
                    append("• Consistently high brightness usage detected\n")
                }
            }
            
            append("\n📊 Current Status:\n")
            append("• Brightness: ${current.currentBrightness}%\n")
            append("• Mode: ${current.brightnessMode}\n")
            append("• Battery: ${current.batteryLevel}%\n")
            append("• Screen time today: ${current.screenOnTime}min")
        }
    }

    fun getWifiInsights(): String {
        val current = _wifiAnalytics.value ?: return "No data available"
        val history = _wifiHistory.value

        return buildString {
            append("📶 Wi-Fi Saver Insights:\n\n")
            
            if (current.signalStrength < -70) {
                append("• Weak Wi-Fi signal detected - may impact battery\n")
            }
            
            if (current.wifiDataUsage > 0 && current.mobileDataUsage > 0) {
                val wifiPercentage = (current.wifiDataUsage * 100) / (current.wifiDataUsage + current.mobileDataUsage)
                append("• Wi-Fi usage: ${wifiPercentage}% of total data\n")
            }
            
            if (current.batteryDrain > 2.0f) {
                append("• High Wi-Fi battery drain detected\n")
            }
            
            append("\n📊 Current Status:\n")
            append("• Wi-Fi: ${if (current.isWifiConnected) "Connected" else "Disconnected"}\n")
            append("• Signal strength: ${current.signalStrength} dBm\n")
            append("• Link speed: ${current.linkSpeed} Mbps\n")
            append("• Battery impact: ${String.format(Locale.US, "%.1f", current.batteryDrain)}%")
        }
    }

    fun getBatteryInsights(): String {
        val current = _batteryAnalytics.value ?: return "No data available"
        val history = _batteryHistory.value

        return buildString {
            append("🔋 Battery Optimizer Insights:\n\n")
            
            when {
                current.temperature > 40 -> append("• Battery temperature is high (${String.format(Locale.US, "%.1f", current.temperature)}°C)\n")
                current.dischargingRate > 10 -> append("• High discharge rate detected\n")
                current.health != "Good" -> append("• Battery health: ${current.health}\n")
                current.currentLevel < 15 -> append("• Low battery level - enable power saving\n")
                else -> append("• Battery status is optimal\n")
            }
            
            if (history.size > 5) {
                val avgDischargingRate = history.takeLast(5).map { it.dischargingRate }.average()
                if (avgDischargingRate > 8) {
                    append("• Consistently high discharge rate\n")
                }
            }
            
            append("\n📊 Current Status:\n")
            append("• Level: ${current.currentLevel}%\n")
            append("• Status: ${if (current.isCharging) "Charging" else "Discharging"}\n")
            append("• Temperature: ${String.format(Locale.US, "%.1f", current.temperature)}°C\n")
            append("• Health: ${current.health}\n")
            append("• ${current.estimatedTimeRemaining}")
        }
    }

    fun getDataInsights(): String {
        val current = _dataAnalytics.value ?: return "No data available"

        return buildString {
            append("📊 Data Saver Insights:\n\n")
            
            val totalMB = current.totalDataUsage / (1024 * 1024)
            val wifiMB = current.wifiDataUsage / (1024 * 1024)
            val mobileMB = current.mobileDataUsage / (1024 * 1024)
            val backgroundMB = current.backgroundDataUsage / (1024 * 1024)
            
            if (mobileMB > wifiMB) {
                append("• High mobile data usage - consider using Wi-Fi more\n")
            }
            
            if (backgroundMB > (totalMB * 0.5)) {
                append("• High background data usage detected\n")
            }
            
            append("\n📊 Current Status:\n")
            append("• Total data: ${totalMB}MB\n")
            append("• Wi-Fi: ${wifiMB}MB\n")
            append("• Mobile: ${mobileMB}MB\n")
            append("• Background: ${backgroundMB}MB\n")
            append("• Network: ${current.currentNetworkType}")
        }
    }

    fun getPerformanceInsights(): String {
        val current = _performanceAnalytics.value ?: return "No data available"

        return buildString {
            append("⚡ Performance Mode Insights:\n\n")
            
            when {
                current.cpuUsage > 80 -> append("• High CPU usage detected\n")
                current.memoryUsage > 85 -> append("• High memory usage detected\n")
                current.thermalState.contains("Throttling") -> append("• Thermal throttling active\n")
                current.performanceVsBatteryScore < 30 -> append("• Poor performance vs battery balance\n")
                else -> append("• System performance is optimal\n")
            }
            
            append("\n📊 Current Status:\n")
            append("• CPU usage: ${String.format(Locale.US, "%.1f", current.cpuUsage)}%\n")
            append("• Memory usage: ${String.format(Locale.US, "%.1f", current.memoryUsage)}%\n")
            append("• Thermal state: ${current.thermalState}\n")
            append("• Performance score: ${String.format(Locale.US, "%.0f", current.performanceVsBatteryScore)}/100\n")
            append("• Avg app launch: ${String.format(Locale.US, "%.0f", current.averageAppLaunchTime)}ms")
        }
    }

    class Factory(
        private val database: AppDatabase,
        private val context: Context
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AnalyticsViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                // Use applicationContext to prevent memory leaks if Activity context is passed
                val appContext = if (context is android.app.Application) context else context.applicationContext
                return AnalyticsViewModel(AutomationRepository(database), appContext) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
