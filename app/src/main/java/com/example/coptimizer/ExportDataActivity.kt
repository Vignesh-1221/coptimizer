package com.example.coptimizer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.coptimizer.utils.DataExporter
import com.example.coptimizer.utils.LogUtils
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Activity for exporting analytics data to CSV or JSON
 */
class ExportDataActivity : AppCompatActivity() {
    
    private lateinit var exportCsvButton: Button
    private lateinit var exportJsonButton: Button
    private lateinit var statusText: TextView
    private lateinit var progressBar: ProgressBar
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_export_data)
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Export Data"

        val container = findViewById<android.widget.LinearLayout>(R.id.content_container)

        val title = TextView(this).apply {
            text = "Export Analytics Data"
            textSize = 24f
            setPadding(0, 0, 0, 32)
        }
        container.addView(title)

        statusText = TextView(this).apply {
            text = "Select export format to download your analytics data"
            setPadding(0, 0, 0, 24)
        }
        container.addView(statusText)

        exportCsvButton = Button(this).apply {
            text = "Export to CSV"
            setOnClickListener { exportData(format = "CSV") }
        }
        container.addView(exportCsvButton, android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 16
        })

        exportJsonButton = Button(this).apply {
            text = "Export to JSON"
            setOnClickListener { exportData(format = "JSON") }
        }
        container.addView(exportJsonButton, android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        progressBar = ProgressBar(this).apply {
            visibility = android.view.View.GONE
        }
        container.addView(progressBar)
    }
    
    private fun exportData(format: String) {
        exportCsvButton.isEnabled = false
        exportJsonButton.isEnabled = false
        progressBar.visibility = android.view.View.VISIBLE
        statusText.text = "Exporting data to $format..."
        
        lifecycleScope.launch {
            val result = when (format) {
                "CSV" -> DataExporter.exportToCsv(this@ExportDataActivity)
                "JSON" -> DataExporter.exportToJson(this@ExportDataActivity)
                else -> return@launch
            }
            
            result.fold(
                onSuccess = { uri ->
                    statusText.text = "Export successful! File saved to Documents folder."
                    shareFile(uri, format)
                    Toast.makeText(
                        this@ExportDataActivity,
                        "Data exported successfully",
                        Toast.LENGTH_LONG
                    ).show()
                },
                onFailure = { error ->
                    statusText.text = "Export failed: ${error.message}"
                    LogUtils.e("ExportDataActivity", "Export failed", error)
                    Toast.makeText(
                        this@ExportDataActivity,
                        "Export failed: ${error.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
            
            exportCsvButton.isEnabled = true
            exportJsonButton.isEnabled = true
            progressBar.visibility = android.view.View.GONE
        }
    }
    
    private fun shareFile(uri: Uri, format: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = when (format) {
                "CSV" -> "text/csv"
                "JSON" -> "application/json"
                else -> "*/*"
            }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Coptimizer Analytics Data ($format)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        startActivity(Intent.createChooser(shareIntent, "Share exported data"))
    }
}

