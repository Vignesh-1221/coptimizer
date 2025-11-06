package com.example.coptimizer.utils

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.FileProvider
import com.example.coptimizer.ContextData
import com.example.coptimizer.database.AppDatabase
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Utility class for exporting analytics data to CSV or JSON formats
 */
object DataExporter {
    
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
    
    /**
     * Export context data to CSV format
     */
    suspend fun exportToCsv(
        context: Context,
        startDate: LocalDateTime? = null,
        endDate: LocalDateTime? = null
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val database = AppDatabase.getDatabase(context)
            val data = if (startDate != null && endDate != null) {
                // Get first emission from Flow
                database.contextDataDao().getContextDataInRange(startDate, endDate).first()
            } else {
                database.contextDataDao().getRecentDataSync(10000) // Export last 10k records
            }
            
            val timestamp = LocalDateTime.now().format(dateFormatter)
            val fileName = "coptimizer_data_$timestamp.csv"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)
            
            FileWriter(file).use { writer ->
                // Write CSV header
                writer.appendLine("Timestamp,Battery%,Brightness%,WiFi,NetworkType,Signal%,CPU%,Memory%,Temperature,Voltage,ChargingStatus,ScreenOnTime(m),AppForegroundTime(m)")
                
                // Write data rows
                data.forEach { contextData ->
                    writer.appendLine(
                        "${contextData.timestamp}," +
                        "${contextData.batteryLevel}," +
                        "${contextData.brightness}," +
                        "${if (contextData.wifiState) "ON" else "OFF"}," +
                        "${contextData.networkType}," +
                        "${contextData.signalStrength}," +
                        "${String.format(Locale.US, "%.2f", contextData.cpuUsage)}," +
                        "${String.format(Locale.US, "%.2f", contextData.memoryUsage)}," +
                        "${String.format(Locale.US, "%.1f", contextData.batteryTemperature)}," +
                        "${String.format(Locale.US, "%.2f", contextData.batteryVoltage)}," +
                        "${contextData.chargingStatus}," +
                        "${contextData.screenOnTime}," +
                        "${contextData.appForegroundTime}"
                    )
                }
            }
            
            val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            
            LogUtils.i("DataExporter", "Exported ${data.size} records to CSV: $fileName")
            Result.success(uri)
        } catch (e: Exception) {
            LogUtils.e("DataExporter", "Failed to export CSV", e)
            Result.failure(e)
        }
    }
    
    /**
     * Export context data to JSON format
     */
    suspend fun exportToJson(
        context: Context,
        startDate: LocalDateTime? = null,
        endDate: LocalDateTime? = null
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val database = AppDatabase.getDatabase(context)
            val data = if (startDate != null && endDate != null) {
                // Get first emission from Flow
                database.contextDataDao().getContextDataInRange(startDate, endDate).first()
            } else {
                database.contextDataDao().getRecentDataSync(10000)
            }
            
            val timestamp = LocalDateTime.now().format(dateFormatter)
            val fileName = "coptimizer_data_$timestamp.json"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)
            
            val exportData = mapOf(
                "exportDate" to LocalDateTime.now().toString(),
                "recordCount" to data.size,
                "data" to data
            )
            
            FileWriter(file).use { writer ->
                writer.write(gson.toJson(exportData))
            }
            
            val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            
            LogUtils.i("DataExporter", "Exported ${data.size} records to JSON: $fileName")
            Result.success(uri)
        } catch (e: Exception) {
            LogUtils.e("DataExporter", "Failed to export JSON", e)
            Result.failure(e)
        }
    }
    
    /**
     * Get export file count
     */
    suspend fun getExportFileCount(context: Context): Int = withContext(Dispatchers.IO) {
        try {
            val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            docsDir?.listFiles()?.count { 
                it.name.startsWith("coptimizer_data_") && 
                (it.name.endsWith(".csv") || it.name.endsWith(".json"))
            } ?: 0
        } catch (e: Exception) {
            LogUtils.e("DataExporter", "Failed to count export files", e)
            0
        }
    }
}

