package com.example.coptimizer

import android.os.Bundle
import android.view.LayoutInflater
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.coptimizer.analytics.*
import com.example.coptimizer.charts.AnalyticsChartManager
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.utils.AutomationStatisticsEngine
import com.example.coptimizer.utils.LogUtils
import com.example.coptimizer.viewmodel.AnalyticsViewModel
import com.example.coptimizer.viewmodel.DetailViewModel
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.ScatterData
import com.github.mikephil.charting.data.ScatterDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import com.example.coptimizer.utils.PermissionsHelper
import com.example.coptimizer.service.HighFrequencySamplingService
import kotlinx.coroutines.Dispatchers
import com.example.coptimizer.utils.DeviceContextUtils

class DetailActivity : AppCompatActivity() {
    
    private lateinit var viewModel: DetailViewModel
    private lateinit var analyticsViewModel: AnalyticsViewModel
    private var automationId: Int = 0
    private var automationName: String = ""
    private var automationType: AutomationType = AutomationType.BRIGHTNESS_CONTROL
    private val freshnessMinutes = 30L // Consider data fresh within the last 30 minutes
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force log to always show up
        android.util.Log.i("DetailActivity", "=== DetailActivity onCreate() called ===")
        LogUtils.d("DetailActivity", "onCreate() called")

        // Get automation details from intent first
        automationId = intent.getIntExtra("automation_id", 0)
        automationName = intent.getStringExtra("automation_name") ?: "Automation"
        automationType = AutomationType.valueOf(intent.getStringExtra("automation_type") ?: "BRIGHTNESS_CONTROL")

        LogUtils.d("DetailActivity", "Intent data - ID: $automationId, Name: $automationName, Type: $automationType")

        // Use a unified dashboard layout with toolbar and inject type-specific content
        setContentView(R.layout.activity_analytics_dashboard)
        setupLayoutForAutomationType()
        setupToolbar()
        LogUtils.d("DetailActivity", "Layout setup completed for type: $automationType")

        // Initialize ViewModels
        val database = AppDatabase.getDatabase(this)
        LogUtils.d("DetailActivity", "Database initialized")
        
        viewModel = ViewModelProvider(this, DetailViewModel.Factory(database))[DetailViewModel::class.java]
        analyticsViewModel = ViewModelProvider(this, AnalyticsViewModel.Factory(database, this))[AnalyticsViewModel::class.java]
        LogUtils.d("DetailActivity", "ViewModels initialized")
        
        setupAnalyticsDashboard()
        ensureRuntimePermissions()
        // Start high-frequency sampling to persist fresh context data while dashboard is open
        try {
            val permissionManager = com.example.coptimizer.utils.PermissionManager(this)
            if (permissionManager.hasPostNotificationsPermission()) {
                HighFrequencySamplingService.start(this, 2L)
                android.util.Log.i("DetailActivity", "High-frequency sampling started (2 min interval)")
            } else {
                android.util.Log.w("DetailActivity", "Notification permission missing; skipping sampling service start")
            }
        } catch (e: Exception) {
            android.util.Log.w("DetailActivity", "Could not start sampling service: ${e.message}")
        }
        // Capture and persist one immediate context sample so dashboards have data instantly
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val database = AppDatabase.getDatabase(this@DetailActivity)
                val now = java.time.LocalDateTime.now()
                val contextData = com.example.coptimizer.ContextData(
                    timestamp = now.withSecond(0).withNano(0),
                    batteryLevel = DeviceContextUtils.getBatteryLevel(this@DetailActivity),
                    brightness = DeviceContextUtils.getBrightness(this@DetailActivity),
                    wifiState = DeviceContextUtils.getWifiState(this@DetailActivity),
                    batteryTemperature = DeviceContextUtils.getBatteryTemperature(this@DetailActivity),
                    batteryVoltage = DeviceContextUtils.getBatteryVoltage(this@DetailActivity),
                    chargingStatus = DeviceContextUtils.getChargingStatus(this@DetailActivity),
                    networkType = DeviceContextUtils.getNetworkType(this@DetailActivity),
                    signalStrength = DeviceContextUtils.getSignalStrength(this@DetailActivity),
                    cpuUsage = DeviceContextUtils.getCpuUsage(),
                    memoryUsage = DeviceContextUtils.getMemoryUsage(this@DetailActivity),
                    screenOnTime = DeviceContextUtils.getScreenOnTime(this@DetailActivity),
                    appForegroundTime = DeviceContextUtils.getAppForegroundTime(this@DetailActivity)
                )
                try {
                    database.contextDataDao().insertContextData(contextData)
                    android.util.Log.i("DetailActivity", "Inserted immediate context sample")
                } catch (_: Exception) {
                    // Duplicate guard in DAO prevents crash
                }
            } catch (e: Exception) {
                android.util.Log.w("DetailActivity", "Failed to insert immediate context sample: ${e.message}")
            }
        }
        observeAnalyticsData()
        
        // Start real-time data collection immediately
        lifecycleScope.launch {
            android.util.Log.d("DetailActivity", "Starting immediate data collection for $automationType")
            analyticsViewModel.updateAnalyticsForType(automationType)
            analyticsViewModel.updateAllAnalytics()
            analyticsViewModel.refreshExistingData()
            // Ensure charts are visible even when data is still loading
            kotlinx.coroutines.delay(150)
            forceChartRendering()
        }
    }

    private fun ensureRuntimePermissions() {
        // Usage access for screen time, app usage stats, and some performance metrics
        if (!PermissionsHelper.hasUsageStatsPermission(this)) {
            android.util.Log.w("DetailActivity", "Usage stats permission missing - launching settings")
            PermissionsHelper.launchUsageAccessSettings(this)
        }
        // Write settings for brightness mode/state reads on some OEMs
        if (!PermissionsHelper.hasWriteSettings(this)) {
            android.util.Log.w("DetailActivity", "Write settings permission missing - launching settings")
            PermissionsHelper.launchWriteSettings(this)
        }
        // Phone state for network generation labeling (optional)
        if (!PermissionsHelper.hasPhoneState(this)) {
            android.util.Log.w("DetailActivity", "READ_PHONE_STATE not granted; proceeding without it")
        }
    }
    
    private fun setupToolbar() {
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = automationName
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }
    
    private fun setupLayoutForAutomationType() {
        val container = findViewById<android.view.ViewGroup>(R.id.content_container)
        val inflater = LayoutInflater.from(this)
        when (automationType) {
            AutomationType.BRIGHTNESS_CONTROL -> {
                inflater.inflate(R.layout.analytics_dashboard_brightness, container, true)
            }
            AutomationType.WIFI_SAVER -> {
                inflater.inflate(R.layout.analytics_dashboard_wifi, container, true)
            }
            AutomationType.BATTERY_OPTIMIZER -> {
                inflater.inflate(R.layout.analytics_dashboard_battery, container, true)
            }
            AutomationType.DATA_SAVER -> {
                inflater.inflate(R.layout.analytics_dashboard_data, container, true)
            }
            AutomationType.PERFORMANCE_MODE -> {
                inflater.inflate(R.layout.analytics_dashboard_performance, container, true)
            }
        }
    }
    
    private fun setupAnalyticsDashboard() {
        // Dashboard setup is handled by the specific layout files
        // Charts will be configured when data is received
    }
    
    private fun observeAnalyticsData() {
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                android.util.Log.d("DetailActivity", "Starting to observe analytics data for type: $automationType")
                
                when (automationType) {
                    AutomationType.BRIGHTNESS_CONTROL -> {
                        android.util.Log.d("DetailActivity", "Observing brightness analytics...")
                        launch { observeBrightnessAnalytics() }
                    }
                    AutomationType.WIFI_SAVER -> {
                        android.util.Log.d("DetailActivity", "Observing WiFi analytics...")
                        launch { observeWifiAnalytics() }
                    }
                    AutomationType.BATTERY_OPTIMIZER -> {
                        android.util.Log.d("DetailActivity", "Observing battery analytics...")
                        launch { observeBatteryAnalytics() }
                    }
                    AutomationType.DATA_SAVER -> {
                        android.util.Log.d("DetailActivity", "Observing data analytics...")
                        launch { observeDataAnalytics() }
                    }
                    AutomationType.PERFORMANCE_MODE -> {
                        android.util.Log.d("DetailActivity", "Observing performance analytics...")
                        launch { observePerformanceAnalytics() }
                    }
                }
                
                // Observe last updated time
                launch {
                    analyticsViewModel.lastUpdated.collect { timestamp ->
                        timestamp?.let {
                            findViewById<android.widget.TextView>(R.id.lastUpdatedText)?.text = 
                                "Last updated: ${it.format(DateTimeFormatter.ofPattern("HH:mm:ss"))}"
                            android.util.Log.d("DetailActivity", "Last updated time: $timestamp")
                        }
                    }
                }

                // Proactive refresh while screen is visible to keep charts live
                launch {
                    while (true) {
                        try {
                            android.util.Log.d("DetailActivity", "Proactive refresh tick for $automationType")
                            analyticsViewModel.updateAnalyticsForType(automationType)
                        } catch (e: Exception) {
                            android.util.Log.w("DetailActivity", "Refresh tick failed: ${e.message}")
                        }
                        kotlinx.coroutines.delay(10_000) // every 10s while visible
                    }
                }
            }
        }
    }
    
    private suspend fun observeBrightnessAnalytics() {
        android.util.Log.d("DetailActivity", "Starting to observe brightness analytics...")
        
        analyticsViewModel.brightnessAnalytics.collect { analytics ->
            android.util.Log.d("DetailActivity", "Received brightness analytics: ${analytics != null}")
            analytics?.let { 
                android.util.Log.d("DetailActivity", "Updating brightness UI with data: brightness=${it.currentBrightness}, battery=${it.batteryLevel}")
                updateBrightnessUI(it) 
                // Ensure chart renders immediately even before history populates
                updateBrightnessCharts(listOf(it))
            }
        }
        
        analyticsViewModel.brightnessHistory.collect { history ->
            android.util.Log.d("DetailActivity", "Received brightness history with ${history.size} data points")
            updateBrightnessCharts(history)
        }
    }
    
    private suspend fun observeWifiAnalytics() {
        android.util.Log.d("DetailActivity", "Starting to observe WiFi analytics...")
        
        analyticsViewModel.wifiAnalytics.collect { analytics ->
            android.util.Log.d("DetailActivity", "Received WiFi analytics: ${analytics != null}")
            analytics?.let { 
                android.util.Log.d("DetailActivity", "Updating WiFi UI with data: connected=${it.isWifiConnected}, signal=${it.signalStrength}")
                updateWifiUI(it) 
                // Render immediately with latest reading
                updateWifiCharts(listOf(it))
            } ?: android.util.Log.w("DetailActivity", "WiFi analytics is null")
        }
        
        analyticsViewModel.wifiHistory.collect { history ->
            android.util.Log.d("DetailActivity", "Received WiFi history with ${history.size} data points")
            updateWifiCharts(history)
        }
    }
    
    private suspend fun observeBatteryAnalytics() {
        android.util.Log.d("DetailActivity", "Starting to observe battery analytics...")
        
        analyticsViewModel.batteryAnalytics.collect { analytics ->
            android.util.Log.d("DetailActivity", "Received battery analytics: ${analytics != null}")
            analytics?.let { 
                android.util.Log.d("DetailActivity", "Updating battery UI with data: level=${it.currentLevel}, temp=${it.temperature}")
                updateBatteryUI(it) 
                // Render immediately with latest reading
                updateBatteryCharts(listOf(it))
            }
        }
        
        analyticsViewModel.batteryHistory.collect { history ->
            android.util.Log.d("DetailActivity", "Received battery history with ${history.size} data points")
            updateBatteryCharts(history)
        }
    }
    
    private suspend fun observeDataAnalytics() {
        android.util.Log.d("DetailActivity", "Starting to observe data analytics...")
        
        analyticsViewModel.dataAnalytics.collect { analytics ->
            android.util.Log.d("DetailActivity", "Received data analytics: ${analytics != null}")
            analytics?.let { 
                android.util.Log.d("DetailActivity", "Updating data UI with data: total=${it.totalDataUsage}, wifi=${it.wifiDataUsage}")
                updateDataUI(it) 
                // Render immediately with latest reading
                updateDataCharts(listOf(it))
            }
        }
        
        analyticsViewModel.dataHistory.collect { history ->
            android.util.Log.d("DetailActivity", "Received data history with ${history.size} data points")
            updateDataCharts(history)
        }
    }
    
    private suspend fun observePerformanceAnalytics() {
        android.util.Log.d("DetailActivity", "Starting to observe performance analytics...")
        
        analyticsViewModel.performanceAnalytics.collect { analytics ->
            android.util.Log.d("DetailActivity", "Received performance analytics: ${analytics != null}")
            analytics?.let { 
                android.util.Log.d("DetailActivity", "Updating performance UI with data: cpu=${it.cpuUsage}, memory=${it.memoryUsage}")
                updatePerformanceUI(it) 
                // Render immediately with latest reading
                updatePerformanceCharts(listOf(it))
            } ?: android.util.Log.w("DetailActivity", "Performance analytics is null")
        }
        
        analyticsViewModel.performanceHistory.collect { history ->
            android.util.Log.d("DetailActivity", "Received performance history with ${history.size} data points")
            updatePerformanceCharts(history)
        }
    }
    
    // UI Update Methods for Real-Time Analytics
    private fun updateBrightnessUI(analytics: BrightnessAnalytics) {
        findViewById<android.widget.TextView>(R.id.currentBrightnessText)?.text = "${analytics.currentBrightness}%"
        findViewById<android.widget.TextView>(R.id.batteryLevelText)?.text = "${analytics.batteryLevel}%"
        findViewById<android.widget.TextView>(R.id.autoModeText)?.text = if (analytics.autoBrightnessEnabled) "ON" else "OFF"
        // Screen time is in minutes - format as hours and minutes
        val hours = analytics.screenOnTime / 60
        val minutes = analytics.screenOnTime % 60
        findViewById<android.widget.TextView>(R.id.screenOnTimeText)?.text = if (hours > 0) {
            "${hours}h ${minutes}m"
        } else {
            "${minutes}m"
        }
        
        // Update insights
        findViewById<android.widget.TextView>(R.id.brightnessInsightsText)?.text = analyticsViewModel.getBrightnessInsights()
    }
    
    private fun updateWifiUI(analytics: WifiAnalytics) {
        android.util.Log.d("DetailActivity", "Updating WiFi UI with data: connected=${analytics.isWifiConnected}, signal=${analytics.signalStrength}")
        
        findViewById<android.widget.TextView>(R.id.wifiStatusText)?.let { view ->
            view.text = if (analytics.isWifiConnected) "Connected" else "Disconnected"
            android.util.Log.d("DetailActivity", "Updated WiFi status text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "WiFi status text view not found")
        
        findViewById<android.widget.TextView>(R.id.signalStrengthText)?.let { view ->
            view.text = "${analytics.signalStrength} dBm"
            android.util.Log.d("DetailActivity", "Updated signal strength text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "Signal strength text view not found")
        
        findViewById<android.widget.TextView>(R.id.linkSpeedText)?.let { view ->
            // Show link speed: if 0 or invalid, show "N/A", otherwise show Mbps
            val linkSpeedText = if (analytics.linkSpeed > 0 && analytics.linkSpeed < 10000) {
                "${analytics.linkSpeed} Mbps"
            } else {
                "N/A"
            }
            view.text = linkSpeedText
            android.util.Log.d("DetailActivity", "Updated link speed text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "Link speed text view not found")
        
        findViewById<android.widget.TextView>(R.id.batterySavingsText)?.let { view ->
            view.text = "${String.format(Locale.US, "%.1f", analytics.batterySavings)}%"
            android.util.Log.d("DetailActivity", "Updated battery savings text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "Battery savings text view not found")
        
        // Update network switching statistics
        findViewById<android.widget.TextView>(R.id.networkSwitchesText)?.let { view ->
            view.text = "${analytics.networkSwitches}/day"
            android.util.Log.d("DetailActivity", "Updated network switches text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "Network switches text view not found")
        
        findViewById<android.widget.TextView>(R.id.wifiUsageText)?.let { view ->
            view.text = "${String.format(Locale.US, "%.0f", analytics.wifiUsage)}%"
            android.util.Log.d("DetailActivity", "Updated WiFi usage text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "WiFi usage text view not found")
        
        // Update insights
        findViewById<android.widget.TextView>(R.id.wifiInsightsText)?.text = analyticsViewModel.getWifiInsights()
    }
    
    private fun updateBatteryUI(analytics: BatteryAnalytics) {
        findViewById<android.widget.TextView>(R.id.batteryLevelText)?.text = "${analytics.currentLevel}%"
        findViewById<android.widget.TextView>(R.id.temperatureText)?.text = "${String.format(Locale.US, "%.1f", analytics.temperature)}°C"
        findViewById<android.widget.TextView>(R.id.healthText)?.text = analytics.health
        // Charging rate: if charging, show rate in A; if discharging, show rate in mA
        val chargingRateText = if (analytics.isCharging && analytics.chargingRate > 0) {
            "${String.format(Locale.US, "%.2f", analytics.chargingRate)}A"
        } else if (!analytics.isCharging && analytics.dischargingRate > 0) {
            "${String.format(Locale.US, "%.0f", analytics.dischargingRate)}mA"
        } else {
            "N/A"
        }
        findViewById<android.widget.TextView>(R.id.chargingRateText)?.text = chargingRateText
        findViewById<android.widget.TextView>(R.id.timeRemainingText)?.text = analytics.estimatedTimeRemaining
        
        // Update insights
        findViewById<android.widget.TextView>(R.id.batteryInsightsText)?.text = analyticsViewModel.getBatteryInsights()
    }
    
    private fun updateDataUI(analytics: DataAnalytics) {
        // Format data usage with appropriate units (bytes to MB/GB)
        fun formatDataUsage(bytes: Long): String {
            val mb = bytes / (1024 * 1024)
            val gb = mb / 1024
            return when {
                gb > 0 -> String.format(Locale.US, "%.2f GB", gb + (mb % 1024) / 1024f)
                mb > 0 -> String.format(Locale.US, "%.1f MB", mb.toFloat())
                else -> "${bytes / 1024} KB"
            }
        }
        
        findViewById<android.widget.TextView>(R.id.totalDataText)?.text = formatDataUsage(analytics.totalDataUsage)
        findViewById<android.widget.TextView>(R.id.wifiDataText)?.text = formatDataUsage(analytics.wifiDataUsage)
        findViewById<android.widget.TextView>(R.id.mobileDataText)?.text = formatDataUsage(analytics.mobileDataUsage)
        findViewById<android.widget.TextView>(R.id.backgroundDataText)?.text = formatDataUsage(analytics.backgroundDataUsage)
        findViewById<android.widget.TextView>(R.id.foregroundDataText)?.text = formatDataUsage(analytics.foregroundDataUsage)
        
        val efficiency = if (analytics.totalDataUsage > 0) {
            (analytics.wifiDataUsage * 100 / analytics.totalDataUsage).toInt()
        } else 0
        findViewById<android.widget.TextView>(R.id.efficiencyText)?.text = "${efficiency}%"
        
        // Update insights
        findViewById<android.widget.TextView>(R.id.dataInsightsText)?.text = analyticsViewModel.getDataInsights()
    }
    
    private fun updatePerformanceUI(analytics: PerformanceAnalytics) {
        android.util.Log.d("DetailActivity", "Updating performance UI with data: CPU=${analytics.cpuUsage}, Memory=${analytics.memoryUsage}")
        
        findViewById<android.widget.TextView>(R.id.cpuUsageText)?.let { view ->
            view.text = "${String.format(Locale.US, "%.0f", analytics.cpuUsage)}%"
            android.util.Log.d("DetailActivity", "Updated CPU usage text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "CPU usage text view not found")
        
        findViewById<android.widget.TextView>(R.id.memoryUsageText)?.let { view ->
            view.text = "${String.format(Locale.US, "%.0f", analytics.memoryUsage)}%"
            android.util.Log.d("DetailActivity", "Updated memory usage text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "Memory usage text view not found")
        
        findViewById<android.widget.TextView>(R.id.thermalStateText)?.let { view ->
            view.text = analytics.thermalState
            android.util.Log.d("DetailActivity", "Updated thermal state text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "Thermal state text view not found")
        
        findViewById<android.widget.TextView>(R.id.performanceScoreText)?.let { view ->
            view.text = "${String.format(Locale.US, "%.0f", analytics.performanceVsBatteryScore)}/100"
            android.util.Log.d("DetailActivity", "Updated performance score text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "Performance score text view not found")
        
        findViewById<android.widget.TextView>(R.id.launchTimeText)?.let { view ->
            view.text = "${String.format(Locale.US, "%.1f", analytics.averageAppLaunchTime / 1000)}s"
            android.util.Log.d("DetailActivity", "Updated launch time text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "Launch time text view not found")
        
        findViewById<android.widget.TextView>(R.id.systemLoadText)?.let { view ->
            view.text = "${String.format(Locale.US, "%.0f", (analytics.cpuUsage + analytics.memoryUsage) / 2)}%"
            android.util.Log.d("DetailActivity", "Updated system load text: ${view.text}")
        } ?: android.util.Log.w("DetailActivity", "System load text view not found")
        
        // Update insights
        findViewById<android.widget.TextView>(R.id.performanceInsightsText)?.text = analyticsViewModel.getPerformanceInsights()
    }
    
    // Chart Update Methods
    private fun updateBrightnessCharts(history: List<BrightnessAnalytics>) {
        android.util.Log.d("DetailActivity", "updateBrightnessCharts called with ${history.size} data points")
        try {
            val now = java.time.LocalDateTime.now()
            val recentHistory = history.filter { it.timestamp.isAfter(now.minusHours(24)) }
            val timelineChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.brightnessTimelineChart)
            val correlationChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.brightnessCorrelationChart)
            if (recentHistory.isEmpty()) {
                // Try rendering with the latest in-memory reading if available
                val fallback = analyticsViewModel.brightnessAnalytics.value?.let { listOf(it) } ?: emptyList()
                timelineChart?.let { AnalyticsChartManager.setupBrightnessChart(it, fallback) }
                correlationChart?.let { AnalyticsChartManager.setupBrightnessBatteryCorrelationChart(it, fallback) }
                return
            }

            timelineChart?.let { AnalyticsChartManager.setupBrightnessChart(it, recentHistory) }
            correlationChart?.let { AnalyticsChartManager.setupBrightnessBatteryCorrelationChart(it, recentHistory) }
        } catch (e: Exception) {
            android.util.Log.e("DetailActivity", "Error updating brightness charts", e)
        }
    }
    
    private fun updateWifiCharts(history: List<WifiAnalytics>) {
        try {
            android.util.Log.d("DetailActivity", "updateWifiCharts called with ${history.size} data points")
            val now = java.time.LocalDateTime.now()
            val recentHistory = history.filter { it.timestamp.isAfter(now.minusHours(24)) }
            val signalChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.wifiSignalChart)
            val dataUsageChart = findViewById<com.github.mikephil.charting.charts.PieChart>(R.id.wifiDataUsageChart)
            if (recentHistory.isEmpty()) {
                // Line chart empty layout
                signalChart?.let { AnalyticsChartManager.setupWifiSignalChart(it, emptyList()) }
                // Pie chart empty layout
                dataUsageChart?.let { chart ->
                    val emptyDataSet = com.github.mikephil.charting.data.PieDataSet(emptyList(), "Data Usage Breakdown").apply {
                        colors = listOf(0xFF2196F3.toInt(), 0xFFFFC107.toInt(), 0xFFF44336.toInt(), 0xFF9C27B0.toInt())
                        valueTextSize = 12f
                        valueTextColor = android.graphics.Color.WHITE
                    }
                    chart.data = com.github.mikephil.charting.data.PieData(emptyDataSet)
                    chart.description.text = "Data Usage by Type"
                    chart.setUsePercentValues(false)
                    chart.setDrawHoleEnabled(true)
                    chart.setHoleColor(android.graphics.Color.TRANSPARENT)
                    chart.invalidate()
                }
                return
            }

            signalChart?.let { AnalyticsChartManager.setupWifiSignalChart(it, recentHistory) }
            dataUsageChart?.let { chart ->
                // Use most recent data point if available, else render empty
                val currentData = recentHistory.maxByOrNull { it.timestamp }
                if (currentData != null) AnalyticsChartManager.setupWifiDataUsageChart(chart, currentData.wifiDataUsage, currentData.mobileDataUsage)
            }
        } catch (e: Exception) {
            android.util.Log.e("DetailActivity", "Error updating WiFi charts", e)
        }
    }
    
    private fun updateBatteryCharts(history: List<BatteryAnalytics>) {
        try {
            android.util.Log.d("DetailActivity", "updateBatteryCharts called with ${history.size} data points")
            val now = java.time.LocalDateTime.now()
            val recentHistory = history.filter { it.timestamp.isAfter(now.minusHours(24)) }
            val levelChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.batteryLevelChart)
            val healthChart = findViewById<com.github.mikephil.charting.charts.BarChart>(R.id.batteryHealthChart)
            if (recentHistory.isEmpty()) {
                // Line chart empty layout
                levelChart?.let { AnalyticsChartManager.setupBatteryLevelChart(it, emptyList()) }
                // Bar chart empty layout
                healthChart?.let { chart ->
                    val emptySet = com.github.mikephil.charting.data.BarDataSet(emptyList(), "Battery Health Metrics")
                    chart.data = com.github.mikephil.charting.data.BarData(emptySet)
                    chart.description.text = "Battery Health Analysis"
                    chart.xAxis.valueFormatter = com.github.mikephil.charting.formatter.IndexAxisValueFormatter(listOf("Overall Health", "Temperature", "Voltage"))
                    chart.xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
                    chart.xAxis.setDrawGridLines(false)
                    chart.axisLeft.axisMaximum = 100f
                    chart.axisLeft.axisMinimum = 0f
                    chart.axisRight.isEnabled = false
                    chart.legend.isEnabled = true
                    chart.invalidate()
                }
                return
            }

            levelChart?.let { AnalyticsChartManager.setupBatteryLevelChart(it, recentHistory) }
            recentHistory.maxByOrNull { it.timestamp }?.let { latestData ->
                healthChart?.let { chart -> AnalyticsChartManager.setupBatteryHealthChart(chart, latestData) }
            }
        } catch (e: Exception) {
            android.util.Log.e("DetailActivity", "Error updating battery charts", e)
        }
    }
    
    private fun updateDataCharts(history: List<DataAnalytics>) {
        try {
            android.util.Log.d("DetailActivity", "updateDataCharts called with ${history.size} data points")
            val now = java.time.LocalDateTime.now()
            val recentHistory = history.filter { it.timestamp.isAfter(now.minusHours(24)) }
            val breakdownChart = findViewById<com.github.mikephil.charting.charts.PieChart>(R.id.dataUsageBreakdownChart)
            val trendChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.dataTrendChart)
            if (recentHistory.isEmpty()) {
                // Pie chart empty layout
                breakdownChart?.let { chart ->
                    val emptyDataSet = com.github.mikephil.charting.data.PieDataSet(emptyList(), "Data Usage Breakdown").apply {
                        colors = listOf(0xFF2196F3.toInt(), 0xFFFFC107.toInt(), 0xFFF44336.toInt(), 0xFF9C27B0.toInt())
                        valueTextSize = 12f
                        valueTextColor = android.graphics.Color.WHITE
                    }
                    chart.data = com.github.mikephil.charting.data.PieData(emptyDataSet)
                    chart.description.text = "Data Usage by Type"
                    chart.setUsePercentValues(false)
                    chart.setDrawHoleEnabled(true)
                    chart.setHoleColor(android.graphics.Color.TRANSPARENT)
                    chart.invalidate()
                }
                // Line chart empty layout
                trendChart?.let { AnalyticsChartManager.setupDataTrendChart(it, emptyList()) }
                return
            }

            recentHistory.maxByOrNull { it.timestamp }?.let { current ->
                breakdownChart?.let { chart -> AnalyticsChartManager.setupDataUsageBreakdownChart(chart, current) }
            }
            trendChart?.let { AnalyticsChartManager.setupDataTrendChart(it, recentHistory) }
        } catch (e: Exception) {
            android.util.Log.e("DetailActivity", "Error updating data charts", e)
        }
    }
    
    private fun updatePerformanceCharts(history: List<PerformanceAnalytics>) {
        try {
            android.util.Log.d("DetailActivity", "updatePerformanceCharts called with ${history.size} data points")
            val now = java.time.LocalDateTime.now()
            val recentHistory = history.filter { it.timestamp.isAfter(now.minusHours(24)) }
            val performanceChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.performanceChart)
            val performanceVsBatteryChart = findViewById<com.github.mikephil.charting.charts.BarChart>(R.id.performanceVsBatteryChart)
            if (recentHistory.isEmpty()) {
                // Line chart empty layout
                performanceChart?.let { AnalyticsChartManager.setupPerformanceChart(it, emptyList()) }
                // Bar chart empty layout
                performanceVsBatteryChart?.let { chart ->
                    val emptySet = com.github.mikephil.charting.data.BarDataSet(emptyList(), "Performance vs Battery")
                    chart.data = com.github.mikephil.charting.data.BarData(emptySet)
                    chart.description.text = "Performance vs Battery Analysis"
                    chart.xAxis.valueFormatter = com.github.mikephil.charting.formatter.IndexAxisValueFormatter(listOf("Score"))
                    chart.xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
                    chart.xAxis.setDrawGridLines(false)
                    chart.axisLeft.axisMaximum = 100f
                    chart.axisLeft.axisMinimum = 0f
                    chart.axisRight.isEnabled = false
                    chart.legend.isEnabled = true
                    chart.invalidate()
                }
                return
            }

            performanceChart?.let { AnalyticsChartManager.setupPerformanceChart(it, recentHistory) }
            recentHistory.maxByOrNull { it.timestamp }?.let { current ->
                performanceVsBatteryChart?.let { chart -> AnalyticsChartManager.setupPerformanceVsBatteryChart(chart, current) }
            }
        } catch (e: Exception) {
            android.util.Log.e("DetailActivity", "Error updating performance charts", e)
        }
    }
    
    private fun forceChartRendering() {
        android.util.Log.d("DetailActivity", "Force rendering charts for type: $automationType")
        
        when (automationType) {
            AutomationType.BRIGHTNESS_CONTROL -> {
                // Force brightness charts to render
                val timelineChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.brightnessTimelineChart)
                val correlationChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.brightnessCorrelationChart)
                
                if (timelineChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering brightness timeline chart")
                    AnalyticsChartManager.setupBrightnessChart(timelineChart, emptyList())
                }
                if (correlationChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering brightness correlation chart")
                    AnalyticsChartManager.setupBrightnessBatteryCorrelationChart(correlationChart, emptyList())
                }
            }
            AutomationType.WIFI_SAVER -> {
                // Force WiFi charts to render
                val signalChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.wifiSignalChart)
                val dataUsageChart = findViewById<com.github.mikephil.charting.charts.PieChart>(R.id.wifiDataUsageChart)
                
                if (signalChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering WiFi signal chart")
                    AnalyticsChartManager.setupWifiSignalChart(signalChart, emptyList())
                }
                if (dataUsageChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering WiFi data usage chart")
                    AnalyticsChartManager.setupWifiDataUsageChart(dataUsageChart, 0L, 0L)
                }
            }
            AutomationType.BATTERY_OPTIMIZER -> {
                // Force battery charts to render with empty data (will be populated by real data)
                val levelChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.batteryLevelChart)
                val healthChart = findViewById<com.github.mikephil.charting.charts.BarChart>(R.id.batteryHealthChart)
                
                if (levelChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering battery level chart")
                    AnalyticsChartManager.setupBatteryLevelChart(levelChart, emptyList())
                }
                if (healthChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering battery health chart")
                    // Use latest real data if available, otherwise empty chart
                    val latestData = analyticsViewModel.batteryAnalytics.value
                    if (latestData != null) {
                        AnalyticsChartManager.setupBatteryHealthChart(healthChart, latestData)
                    } else {
                        // Empty chart - will be populated by real data when available
                        AnalyticsChartManager.setupBatteryHealthChart(healthChart, BatteryAnalytics())
                    }
                }
            }
            AutomationType.DATA_SAVER -> {
                // Force data charts to render with empty data (will be populated by real data)
                val breakdownChart = findViewById<com.github.mikephil.charting.charts.PieChart>(R.id.dataUsageBreakdownChart)
                val trendChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.dataTrendChart)
                
                if (breakdownChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering data breakdown chart")
                    // Use latest real data if available
                    val latestData = analyticsViewModel.dataAnalytics.value
                    if (latestData != null) {
                        AnalyticsChartManager.setupDataUsageBreakdownChart(breakdownChart, latestData)
                    } else {
                        // Empty chart - will be populated by real data when available
                        AnalyticsChartManager.setupDataUsageBreakdownChart(breakdownChart, DataAnalytics())
                    }
                }
                if (trendChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering data trend chart")
                    AnalyticsChartManager.setupDataTrendChart(trendChart, emptyList())
                }
            }
            AutomationType.PERFORMANCE_MODE -> {
                // Force performance charts to render with empty data (will be populated by real data)
                val performanceChart = findViewById<com.github.mikephil.charting.charts.LineChart>(R.id.performanceChart)
                val performanceVsBatteryChart = findViewById<com.github.mikephil.charting.charts.BarChart>(R.id.performanceVsBatteryChart)
                
                if (performanceChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering performance chart")
                    AnalyticsChartManager.setupPerformanceChart(performanceChart, emptyList())
                }
                if (performanceVsBatteryChart != null) {
                    android.util.Log.d("DetailActivity", "Force rendering performance vs battery chart")
                    // Use latest real data if available
                    val latestData = analyticsViewModel.performanceAnalytics.value
                    if (latestData != null) {
                        AnalyticsChartManager.setupPerformanceVsBatteryChart(performanceVsBatteryChart, latestData)
                    } else {
                        // Empty chart - will be populated by real data when available
                        AnalyticsChartManager.setupPerformanceVsBatteryChart(performanceVsBatteryChart, PerformanceAnalytics())
                    }
                }
            }
        }
    }
    

    override fun onSupportNavigateUp(): Boolean {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            onBackPressedDispatcher.onBackPressed()
        } else {
            @Suppress("DEPRECATION")
            onBackPressed()
        }
        return true
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Stop high-frequency sampling service when DetailActivity is destroyed
        // Only stop if it was started by this activity (not by MainActivity's real optimizations toggle)
        try {
            val realOptimizationsEnabled = com.example.coptimizer.optimization.OptimizationConfig.areRealOptimizationsEnabled(this)
            if (!realOptimizationsEnabled) {
                // Only stop if real optimizations are disabled (meaning MainActivity didn't start it)
                HighFrequencySamplingService.stop(this)
                android.util.Log.i("DetailActivity", "High-frequency sampling service stopped (DetailActivity destroyed)")
            } else {
                android.util.Log.d("DetailActivity", "Keeping high-frequency sampling service running (real optimizations enabled)")
            }
        } catch (e: Exception) {
            android.util.Log.w("DetailActivity", "Error stopping sampling service: ${e.message}")
        }
    }
}


