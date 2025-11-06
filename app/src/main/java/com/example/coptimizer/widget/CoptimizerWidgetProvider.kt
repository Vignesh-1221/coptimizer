package com.example.coptimizer.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.coptimizer.R
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.utils.DeviceContextUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Home screen widget provider for quick stats display
 */
class CoptimizerWidgetProvider : AppWidgetProvider() {
    
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }
    
    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int
    ) {
        scope.launch {
            try {
                val views = RemoteViews(context.packageName, R.layout.widget_coptimizer)
                
                // Get latest context data
                val database = AppDatabase.getDatabase(context)
                val recentData = database.contextDataDao().getRecentDataSync(1)
                
                if (recentData.isNotEmpty()) {
                    val data = recentData[0]
                    
                    // Update battery level
                    views.setTextViewText(R.id.widget_battery_level, "${data.batteryLevel}%")
                    
                    // Update brightness
                    views.setTextViewText(R.id.widget_brightness, "${data.brightness}%")
                    
                    // Update WiFi status
                    val wifiStatus = if (data.wifiState) "ON" else "OFF"
                    views.setTextViewText(R.id.widget_wifi_status, wifiStatus)
                    
                    // Update network type
                    views.setTextViewText(R.id.widget_network_type, data.networkType)
                    
                    // Update CPU usage
                    views.setTextViewText(R.id.widget_cpu_usage, "${data.cpuUsage.toInt()}%")
                    
                    // Update memory usage
                    views.setTextViewText(R.id.widget_memory_usage, "${data.memoryUsage.toInt()}%")
                    
                    // Update last updated time
                    val timeFormat = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                    views.setTextViewText(R.id.widget_last_updated, data.timestamp.format(timeFormat))
                } else {
                    // No data available
                    views.setTextViewText(R.id.widget_battery_level, "N/A")
                    views.setTextViewText(R.id.widget_brightness, "N/A")
                    views.setTextViewText(R.id.widget_wifi_status, "N/A")
                    views.setTextViewText(R.id.widget_network_type, "N/A")
                    views.setTextViewText(R.id.widget_cpu_usage, "N/A")
                    views.setTextViewText(R.id.widget_memory_usage, "N/A")
                }
                
                // Set click intent to open main activity
                val intent = android.content.Intent(context, com.example.coptimizer.MainActivity::class.java)
                val pendingIntent = android.app.PendingIntent.getActivity(
                    context, 0, intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)
                
                appWidgetManager.updateAppWidget(widgetId, views)
            } catch (e: Exception) {
                android.util.Log.e("CoptimizerWidget", "Error updating widget", e)
            }
        }
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                android.content.ComponentName(context, CoptimizerWidgetProvider::class.java)
            )
            onUpdate(context, appWidgetManager, appWidgetIds)
        }
    }
}

