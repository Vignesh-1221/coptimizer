package com.example.coptimizer.charts

import android.content.Context
import android.graphics.Color
import com.example.coptimizer.analytics.*
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import java.time.format.DateTimeFormatter

/**
 * Manages analytics charts for real-time system data visualization
 */
object AnalyticsChartManager {

    // Color scheme for charts
    private val PRIMARY_COLOR = Color.parseColor("#2196F3")
    private val SECONDARY_COLOR = Color.parseColor("#4CAF50")
    private val WARNING_COLOR = Color.parseColor("#FF9800")
    private val DANGER_COLOR = Color.parseColor("#F44336")
    private val ACCENT_COLOR = Color.parseColor("#9C27B0")
    
    // Chart UI colors - using fixed colors for consistency
    private fun getChartBackgroundColor(context: Context?) = Color.parseColor("#FFFFFF") // White background
    private fun getChartTextColor(context: Context?) = Color.parseColor("#0F172A") // Dark text (text_primary)
    private fun getChartGridColor(context: Context?) = Color.parseColor("#000000") // Black grid lines
    private fun getChartAxisTextColor(context: Context?) = Color.parseColor("#64748B") // Medium gray (text_secondary)

    /**
     * Brightness Analytics Charts
     */
    fun setupBrightnessChart(lineChart: LineChart, history: List<BrightnessAnalytics>) {
        val entries = mutableListOf<Entry>()
        val batteryEntries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()

        if (history.isEmpty()) {
            android.util.Log.d("AnalyticsChartManager", "No real sensor data available - rendering empty chart layout")
            val brightnessDataSet = LineDataSet(entries, "Brightness %").apply {
                color = PRIMARY_COLOR
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            val batteryDataSet = LineDataSet(batteryEntries, "Battery %").apply {
                color = SECONDARY_COLOR
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            val lineData = LineData(brightnessDataSet, batteryDataSet)
            configureLineChart(lineChart, lineData, labels, "Brightness & Battery Timeline", lineChart.context)
            return
        }

        history.forEachIndexed { index, data ->
            entries.add(Entry(index.toFloat(), data.currentBrightness.toFloat()))
            batteryEntries.add(Entry(index.toFloat(), data.batteryLevel.toFloat()))
            labels.add(data.timestamp.format(DateTimeFormatter.ofPattern("HH:mm")))
        }

        val brightnessDataSet = LineDataSet(entries, "Brightness %").apply {
            color = PRIMARY_COLOR
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val batteryDataSet = LineDataSet(batteryEntries, "Battery %").apply {
            color = SECONDARY_COLOR
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val lineData = LineData(brightnessDataSet, batteryDataSet)
        
        configureLineChart(lineChart, lineData, labels, "Brightness & Battery Timeline", lineChart.context)
    }

    fun setupBrightnessBatteryCorrelationChart(lineChart: LineChart, history: List<BrightnessAnalytics>) {
        val entries = mutableListOf<Entry>()
        
        if (history.isEmpty()) {
            // REMOVED: Sample data - Only real sensor data shown
            android.util.Log.d("AnalyticsChartManager", "No real sensor data for correlation chart")
        } else {
            history.forEach { data ->
                entries.add(Entry(data.currentBrightness.toFloat(), data.batteryLevel.toFloat()))
            }
        }

        val dataSet = LineDataSet(entries, "Brightness vs Battery").apply {
            color = WARNING_COLOR
            lineWidth = 2f
            setDrawCircles(true)
            circleRadius = 3f
            setCircleColor(WARNING_COLOR)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val lineData = LineData(dataSet)
        configureLineChart(lineChart, lineData, emptyList(), "Brightness vs Battery Correlation", lineChart.context)
    }

    /**
     * Wi-Fi Analytics Charts
     */
    fun setupWifiSignalChart(lineChart: LineChart, history: List<WifiAnalytics>) {
        val signalEntries = mutableListOf<Entry>()
        val speedEntries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()

        if (history.isEmpty()) {
            android.util.Log.d("AnalyticsChartManager", "No real sensor data for WiFi chart - rendering empty chart layout")
            val signalDataSet = LineDataSet(signalEntries, "Signal Strength (dBm)").apply {
                color = PRIMARY_COLOR
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            val speedDataSet = LineDataSet(speedEntries, "Link Speed (Mbps)").apply {
                color = SECONDARY_COLOR
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            val lineData = LineData(signalDataSet, speedDataSet)
            configureLineChart(lineChart, lineData, labels, "Wi-Fi Signal & Speed", lineChart.context)
            return
        }

        history.forEachIndexed { index, data ->
            signalEntries.add(Entry(index.toFloat(), data.signalStrength.toFloat()))
            speedEntries.add(Entry(index.toFloat(), data.linkSpeed.toFloat()))
            labels.add(data.timestamp.format(DateTimeFormatter.ofPattern("HH:mm")))
        }

        val signalDataSet = LineDataSet(signalEntries, "Signal Strength (dBm)").apply {
            color = PRIMARY_COLOR
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val speedDataSet = LineDataSet(speedEntries, "Link Speed (Mbps)").apply {
            color = SECONDARY_COLOR
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val lineData = LineData(signalDataSet, speedDataSet)
        configureLineChart(lineChart, lineData, labels, "Wi-Fi Signal & Speed", lineChart.context)
    }

    fun setupWifiDataUsageChart(pieChart: PieChart, wifiData: Long, mobileData: Long) {
        val entries = mutableListOf<PieEntry>()
        val total = wifiData + mobileData
        
        if (total > 0) {
            val wifiMB = wifiData / (1024 * 1024)
            val mobileMB = mobileData / (1024 * 1024)
            
            entries.add(PieEntry(wifiMB.toFloat(), "Wi-Fi"))
            entries.add(PieEntry(mobileMB.toFloat(), "Mobile"))
        }

        val dataSet = PieDataSet(entries, "Data Usage").apply {
            colors = listOf(PRIMARY_COLOR, WARNING_COLOR)
            valueTextSize = 12f
            valueTextColor = Color.WHITE
        }

        val pieData = PieData(dataSet)
        
        pieChart.apply {
            data = pieData
            description.text = "Wi-Fi vs Mobile Data Usage"
            setUsePercentValues(true)
            setDrawHoleEnabled(true)
            setHoleColor(Color.TRANSPARENT)
            setTransparentCircleRadius(61f)
            animateY(1000)
            invalidate()
        }
        configurePieChart(pieChart, pieChart.context)
    }

    /**
     * Battery Analytics Charts
     */
    fun setupBatteryLevelChart(lineChart: LineChart, history: List<BatteryAnalytics>) {
        val levelEntries = mutableListOf<Entry>()
        val temperatureEntries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()

        if (history.isEmpty()) {
            android.util.Log.d("AnalyticsChartManager", "No real sensor data for battery chart - rendering empty chart layout")
            val levelDataSet = LineDataSet(levelEntries, "Battery Level %").apply {
                color = SECONDARY_COLOR
                lineWidth = 3f
                setDrawCircles(false)
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
                setDrawFilled(true)
                fillColor = SECONDARY_COLOR
                fillAlpha = 50
            }
            val temperatureDataSet = LineDataSet(temperatureEntries, "Temperature °C").apply {
                color = DANGER_COLOR
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            val lineData = LineData(levelDataSet, temperatureDataSet)
            configureLineChart(lineChart, lineData, labels, "Battery Level & Temperature", lineChart.context)
            return
        }
        
        history.forEachIndexed { index, data ->
            levelEntries.add(Entry(index.toFloat(), data.currentLevel.toFloat()))
            temperatureEntries.add(Entry(index.toFloat(), data.temperature))
            labels.add(data.timestamp.format(DateTimeFormatter.ofPattern("HH:mm")))
        }

        val levelDataSet = LineDataSet(levelEntries, "Battery Level %").apply {
            color = SECONDARY_COLOR
            lineWidth = 3f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = SECONDARY_COLOR
            fillAlpha = 50
        }

        val temperatureDataSet = LineDataSet(temperatureEntries, "Temperature °C").apply {
            color = DANGER_COLOR
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val lineData = LineData(levelDataSet, temperatureDataSet)
        configureLineChart(lineChart, lineData, labels, "Battery Level & Temperature", lineChart.context)
    }

    fun setupBatteryHealthChart(barChart: BarChart, current: BatteryAnalytics) {
        val entries = mutableListOf<BarEntry>()
        val labels = mutableListOf<String>()

        // Create health score based on multiple factors
        val healthScore = calculateBatteryHealthScore(current)
        val temperatureScore = calculateTemperatureScore(current.temperature)
        val voltageScore = calculateVoltageScore(current.voltage)
        
        entries.add(BarEntry(0f, healthScore))
        entries.add(BarEntry(1f, temperatureScore))
        entries.add(BarEntry(2f, voltageScore))
        
        labels.addAll(listOf("Overall Health", "Temperature", "Voltage"))

        val dataSet = BarDataSet(entries, "Battery Health Metrics").apply {
            colors = listOf(
                if (healthScore > 70) SECONDARY_COLOR else if (healthScore > 40) WARNING_COLOR else DANGER_COLOR,
                if (temperatureScore > 70) SECONDARY_COLOR else if (temperatureScore > 40) WARNING_COLOR else DANGER_COLOR,
                if (voltageScore > 70) SECONDARY_COLOR else if (voltageScore > 40) WARNING_COLOR else DANGER_COLOR
            )
            valueTextSize = 12f
            valueTextColor = Color.WHITE
        }

        val barData = BarData(dataSet)
        
        barChart.apply {
            data = barData
            description.text = "Battery Health Analysis"
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            axisLeft.axisMaximum = 100f
            axisLeft.axisMinimum = 0f
            axisRight.isEnabled = false
            legend.isEnabled = true
            animateY(1000)
            invalidate()
        }
        configureBarChart(barChart, barChart.context)
    }

    /**
     * Data Analytics Charts
     */
    fun setupDataUsageBreakdownChart(pieChart: PieChart, dataAnalytics: DataAnalytics) {
        val entries = mutableListOf<PieEntry>()
        
        val wifiMB = dataAnalytics.wifiDataUsage / (1024 * 1024)
        val mobileMB = dataAnalytics.mobileDataUsage / (1024 * 1024)
        val backgroundMB = dataAnalytics.backgroundDataUsage / (1024 * 1024)
        val foregroundMB = dataAnalytics.foregroundDataUsage / (1024 * 1024)
        
        // REMOVED: Sample data fallback - Only real sensor data shown
        // If no data, chart will be empty (correct behavior)
        if (wifiMB > 0 || mobileMB > 0 || backgroundMB > 0 || foregroundMB > 0) {
            if (wifiMB > 0) entries.add(PieEntry(wifiMB.toFloat(), "Wi-Fi"))
            if (mobileMB > 0) entries.add(PieEntry(mobileMB.toFloat(), "Mobile"))
            if (backgroundMB > 0) entries.add(PieEntry(backgroundMB.toFloat(), "Background"))
            if (foregroundMB > 0) entries.add(PieEntry(foregroundMB.toFloat(), "Foreground"))
        }

        val dataSet = PieDataSet(entries, "Data Usage Breakdown").apply {
            colors = listOf(PRIMARY_COLOR, WARNING_COLOR, DANGER_COLOR, ACCENT_COLOR)
            valueTextSize = 12f
            valueTextColor = Color.WHITE
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return "${value.toInt()}MB"
                }
            }
        }

        val pieData = PieData(dataSet)
        
        pieChart.apply {
            data = pieData
            description.text = "Data Usage by Type"
            setUsePercentValues(false)
            setDrawHoleEnabled(true)
            setHoleColor(Color.TRANSPARENT)
            animateY(1000)
            invalidate()
        }
        configurePieChart(pieChart, pieChart.context)
    }

    fun setupDataTrendChart(lineChart: LineChart, history: List<DataAnalytics>) {
        val wifiEntries = mutableListOf<Entry>()
        val mobileEntries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()

        // REMOVED: Sample data fallback - Only real sensor data
        val dataToUse = history // Use only real data, empty if none available
        
        dataToUse.forEachIndexed { index, data ->
            val wifiMB = (data.wifiDataUsage / (1024 * 1024)).toFloat()
            val mobileMB = (data.mobileDataUsage / (1024 * 1024)).toFloat()
            
            wifiEntries.add(Entry(index.toFloat(), wifiMB))
            mobileEntries.add(Entry(index.toFloat(), mobileMB))
            labels.add(data.timestamp.format(DateTimeFormatter.ofPattern("HH:mm")))
        }

        val wifiDataSet = LineDataSet(wifiEntries, "Wi-Fi Data (MB)").apply {
            color = PRIMARY_COLOR
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val mobileDataSet = LineDataSet(mobileEntries, "Mobile Data (MB)").apply {
            color = WARNING_COLOR
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val lineData = LineData(wifiDataSet, mobileDataSet)
        configureLineChart(lineChart, lineData, labels, "Data Usage Trend", lineChart.context)
    }

    /**
     * Performance Analytics Charts
     */
    fun setupPerformanceChart(lineChart: LineChart, history: List<PerformanceAnalytics>) {
        val cpuEntries = mutableListOf<Entry>()
        val memoryEntries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()

        if (history.isEmpty()) {
            android.util.Log.d("AnalyticsChartManager", "No real sensor data for performance chart - rendering empty chart layout")
            val cpuDataSet = LineDataSet(cpuEntries, "CPU Usage %").apply {
                color = DANGER_COLOR
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            val memoryDataSet = LineDataSet(memoryEntries, "Memory Usage %").apply {
                color = ACCENT_COLOR
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            val lineData = LineData(cpuDataSet, memoryDataSet)
            configureLineChart(lineChart, lineData, labels, "System Performance", lineChart.context)
            return
        }

        history.forEachIndexed { index, data ->
            cpuEntries.add(Entry(index.toFloat(), data.cpuUsage))
            memoryEntries.add(Entry(index.toFloat(), data.memoryUsage))
            labels.add(data.timestamp.format(DateTimeFormatter.ofPattern("HH:mm")))
        }

        val cpuDataSet = LineDataSet(cpuEntries, "CPU Usage %").apply {
            color = DANGER_COLOR
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val memoryDataSet = LineDataSet(memoryEntries, "Memory Usage %").apply {
            color = ACCENT_COLOR
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val lineData = LineData(cpuDataSet, memoryDataSet)
        configureLineChart(lineChart, lineData, labels, "System Performance", lineChart.context)
    }

    fun setupPerformanceVsBatteryChart(barChart: BarChart, current: PerformanceAnalytics) {
        val entries = mutableListOf<BarEntry>()
        val labels = mutableListOf<String>()

        entries.add(BarEntry(0f, current.cpuUsage))
        entries.add(BarEntry(1f, current.memoryUsage))
        entries.add(BarEntry(2f, current.performanceVsBatteryScore))
        // Normalize launch time to 0-100 scale (assuming max reasonable launch time is 5000ms)
        // 5000ms = 100, 0ms = 0, so formula: (5000 - launchTime) / 50
        val normalizedLaunchTime = ((5000f - current.averageAppLaunchTime.coerceIn(0f, 5000f)) / 50f).coerceIn(0f, 100f)
        entries.add(BarEntry(3f, normalizedLaunchTime))
        
        labels.addAll(listOf("CPU %", "Memory %", "Efficiency", "Launch Time"))

        val dataSet = BarDataSet(entries, "Performance Metrics").apply {
            colors = listOf(
                if (current.cpuUsage < 70) SECONDARY_COLOR else WARNING_COLOR,
                if (current.memoryUsage < 80) SECONDARY_COLOR else WARNING_COLOR,
                if (current.performanceVsBatteryScore > 50) SECONDARY_COLOR else WARNING_COLOR,
                if (current.averageAppLaunchTime < 2000) SECONDARY_COLOR else WARNING_COLOR
            )
            valueTextSize = 12f
            valueTextColor = Color.WHITE
            // Custom formatter: launch time shows actual seconds, others show percentage
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    // Check if this is the launch time entry (index 3, normalized value)
                    val isLaunchTime = kotlin.math.abs(value - normalizedLaunchTime) < 1f
                    return if (isLaunchTime) {
                        String.format("%.1fs", current.averageAppLaunchTime / 1000f)
                    } else {
                        String.format("%.0f%%", value)
                    }
                }
            }
        }

        val barData = BarData(dataSet)
        
        barChart.apply {
            data = barData
            description.text = "Performance vs Battery Analysis"
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            axisLeft.axisMaximum = 100f
            axisLeft.axisMinimum = 0f
            axisRight.isEnabled = false
            legend.isEnabled = true
            animateY(1000)
            invalidate()
        }
        configureBarChart(barChart, barChart.context)
    }

    // Helper functions
    private fun configureLineChart(
        lineChart: LineChart,
        lineData: LineData,
        labels: List<String>,
        description: String,
        context: Context? = null
    ) {
        val bgColor = getChartBackgroundColor(context)
        val textColor = getChartTextColor(context)
        val gridColor = getChartGridColor(context)
        val axisTextColor = getChartAxisTextColor(context)
        
        lineChart.apply {
            data = lineData
            setBackgroundColor(bgColor)
            
            // Description
            this.description.text = description
            this.description.textColor = axisTextColor
            this.description.textSize = 12f
            
            // X Axis
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            xAxis.textColor = axisTextColor
            xAxis.textSize = 11f
            xAxis.axisLineColor = gridColor
            xAxis.setYOffset(8f)
            
            // Y Axis Left
            axisLeft.setDrawGridLines(true)
            axisLeft.gridColor = gridColor
            axisLeft.textColor = axisTextColor
            axisLeft.textSize = 11f
            axisLeft.axisLineColor = gridColor
            axisLeft.setDrawAxisLine(true)
            
            // Y Axis Right
            axisRight.isEnabled = false
            
            // Legend
            legend.isEnabled = true
            legend.textColor = textColor
            legend.textSize = 12f
            legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            legend.orientation = Legend.LegendOrientation.HORIZONTAL
            legend.setDrawInside(false)
            
            // Chart settings
            setTouchEnabled(true)
            setPinchZoom(true)
            setDragEnabled(true)
            setScaleEnabled(true)
            
            animateX(1000)
            invalidate()
        }
    }
    
    private fun configureBarChart(
        barChart: BarChart,
        context: Context? = null
    ) {
        val bgColor = getChartBackgroundColor(context)
        val textColor = getChartTextColor(context)
        val gridColor = getChartGridColor(context)
        val axisTextColor = getChartAxisTextColor(context)
        
        barChart.apply {
            setBackgroundColor(bgColor)
            
            // Description
            description.textColor = axisTextColor
            description.textSize = 12f
            
            // X Axis
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            xAxis.textColor = axisTextColor
            xAxis.textSize = 11f
            xAxis.axisLineColor = gridColor
            xAxis.setYOffset(8f)
            
            // Y Axis Left
            axisLeft.setDrawGridLines(true)
            axisLeft.gridColor = gridColor
            axisLeft.textColor = axisTextColor
            axisLeft.textSize = 11f
            axisLeft.axisLineColor = gridColor
            axisLeft.setDrawAxisLine(true)
            
            // Y Axis Right
            axisRight.isEnabled = false
            
            // Legend
            legend.isEnabled = true
            legend.textColor = textColor
            legend.textSize = 12f
            legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            legend.orientation = Legend.LegendOrientation.HORIZONTAL
            legend.setDrawInside(false)
            
            // Chart settings
            setTouchEnabled(true)
            setPinchZoom(true)
            setDragEnabled(true)
            setScaleEnabled(true)
        }
    }
    
    private fun configurePieChart(
        pieChart: PieChart,
        context: Context? = null
    ) {
        val bgColor = getChartBackgroundColor(context)
        val textColor = getChartTextColor(context)
        val axisTextColor = getChartAxisTextColor(context)
        
        pieChart.apply {
            setBackgroundColor(bgColor)
            
            // Description
            description.textColor = axisTextColor
            description.textSize = 12f
            
            // Legend
            legend.isEnabled = true
            legend.textColor = textColor
            legend.textSize = 12f
            legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            legend.orientation = Legend.LegendOrientation.HORIZONTAL
            legend.setDrawInside(false)
            
            // Chart settings
            setTouchEnabled(true)
            setUsePercentValues(true)
            setDrawHoleEnabled(true)
            setHoleColor(Color.TRANSPARENT)
            setTransparentCircleRadius(61f)
        }
    }

    private fun calculateBatteryHealthScore(battery: BatteryAnalytics): Float {
        var score = 100f
        
        // Penalize for high temperature
        if (battery.temperature > 40) score -= 20
        else if (battery.temperature > 35) score -= 10
        
        // Penalize for low voltage
        if (battery.voltage < 3.6f) score -= 20
        else if (battery.voltage < 3.8f) score -= 10
        
        // Penalize for high discharge rate
        if (battery.dischargingRate > 10) score -= 15
        else if (battery.dischargingRate > 5) score -= 5
        
        return score.coerceIn(0f, 100f)
    }

    private fun calculateTemperatureScore(temperature: Float): Float {
        return when {
            temperature < 30 -> 100f
            temperature < 35 -> 80f
            temperature < 40 -> 60f
            temperature < 45 -> 40f
            else -> 20f
        }
    }

    private fun calculateVoltageScore(voltage: Float): Float {
        return when {
            voltage > 4.0f -> 100f
            voltage > 3.8f -> 80f
            voltage > 3.6f -> 60f
            voltage > 3.4f -> 40f
            else -> 20f
        }
    }

    // REMOVED: All sample data generation functions - No dummy data allowed
    // generateSamplePerformanceData()
    // generateSampleBatteryData()
    // generateSampleDataAnalytics()
    // Charts will show empty if no real sensor data is available (correct behavior)
}
