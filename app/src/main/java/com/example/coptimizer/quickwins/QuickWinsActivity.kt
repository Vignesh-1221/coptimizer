package com.example.coptimizer.quickwins

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.coptimizer.R
import com.example.coptimizer.optimization.OptimizationExecutor
import com.example.coptimizer.optimization.OptimizationType
import com.example.coptimizer.optimization.OptimizationLogger
import com.example.coptimizer.analytics.RealTimeSystemDataCollector
import com.example.coptimizer.utils.NetworkQualityDetector
import java.util.Locale
import com.example.coptimizer.utils.ThermalMonitor
import com.example.coptimizer.utils.AdaptiveWorkScheduler
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class QuickWinsActivity : AppCompatActivity() {
    private lateinit var executor: OptimizationExecutor
    private lateinit var logger: OptimizationLogger

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        executor = OptimizationExecutor(this)
        logger = OptimizationLogger(this)

        setContentView(R.layout.activity_quick_wins)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Quick Wins"

        val container = findViewById<LinearLayout>(R.id.content_container)
        container.setBackgroundColor(ContextCompat.getColor(this@QuickWinsActivity, R.color.surface_variant))

        lifecycleScope.launch {
            val suggestions = withContext(Dispatchers.IO) { buildSuggestions() }
            suggestions.forEach { s ->
                val card = MaterialCardView(this@QuickWinsActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = 12
                    }
                    radius = 16f
                    cardElevation = 2f
                    setCardBackgroundColor(ContextCompat.getColor(this@QuickWinsActivity, R.color.surface_background))
                }
                
                val cardContent = LinearLayout(this@QuickWinsActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(20, 20, 20, 20)
                }
                
                val tv = TextView(this@QuickWinsActivity).apply {
                    text = "• ${s.title}\n${s.subtitle}"
                    textSize = 16f
                    setTextColor(ContextCompat.getColor(this@QuickWinsActivity, R.color.text_primary))
                    setPadding(0, 0, 0, 12)
                }
                cardContent.addView(tv)

                val btn = MaterialButton(this@QuickWinsActivity).apply {
                    text = "Apply"
                    setOnClickListener { _ ->
                        lifecycleScope.launch {
                            val action = executor.createAction(s.type, s.applyDescription, s.params)
                            val executed = executor.executeAction(action)
                            try { logger.logAction(executed) } catch (_: Exception) {}
                            
                            // Show user feedback
                            android.widget.Toast.makeText(
                                this@QuickWinsActivity,
                                if (executed.success) {
                                    "✅ ${executed.description}"
                                } else {
                                    "❌ Failed: ${executed.errorMessage ?: "Unknown error"}"
                                },
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                cardContent.addView(btn)
                card.addView(cardContent)
                container.addView(card)
            }
            if (suggestions.isEmpty()) {
                val emptyCard = MaterialCardView(this@QuickWinsActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    radius = 16f
                    cardElevation = 2f
                    setCardBackgroundColor(ContextCompat.getColor(this@QuickWinsActivity, R.color.surface_background))
                }
                
                val tv = TextView(this@QuickWinsActivity).apply {
                    text = "All set! No immediate wins found."
                    textSize = 14f
                    setTextColor(ContextCompat.getColor(this@QuickWinsActivity, R.color.text_secondary))
                    setPadding(20, 20, 20, 20)
                    gravity = android.view.Gravity.CENTER
                }
                emptyCard.addView(tv)
                container.addView(emptyCard)
            }
        }
        
        
    }

    private suspend fun buildSuggestions(): List<Suggestion> {
        val brightness = RealTimeSystemDataCollector.getBrightnessAnalytics(this)
        val battery = RealTimeSystemDataCollector.getBatteryAnalytics(this)
        val wifi = RealTimeSystemDataCollector.getWifiAnalytics(this)

        val out = mutableListOf<Suggestion>()

        // Always-available actions (for demos and proof)
        out.add(
            Suggestion(
                title = "Lower brightness to 30%",
                subtitle = "Instant battery saving",
                type = OptimizationType.BRIGHTNESS_REDUCTION,
                params = mapOf("target_brightness" to 30),
                applyDescription = "Lowered brightness to 30%"
            )
        )
        out.add(
            Suggestion(
                title = "Lower brightness to 10%",
                subtitle = "Aggressive demo save",
                type = OptimizationType.BRIGHTNESS_REDUCTION,
                params = mapOf("target_brightness" to 10),
                applyDescription = "Lowered brightness to 10%"
            )
        )
        out.add(
            Suggestion(
                title = "Disable Wi‑Fi",
                subtitle = "Reduce background scans",
                type = OptimizationType.WIFI_DISABLE,
                params = emptyMap(),
                applyDescription = "Disabled Wi‑Fi"
            )
        )
        out.add(
            Suggestion(
                title = "Enable Wi‑Fi",
                subtitle = "Improve connectivity",
                type = OptimizationType.WIFI_ENABLE,
                params = emptyMap(),
                applyDescription = "Enabled Wi‑Fi"
            )
        )
        out.add(
            Suggestion(
                title = "Enable Battery Saver",
                subtitle = "Extend battery life",
                type = OptimizationType.BATTERY_SAVER_ENABLE,
                params = emptyMap(),
                applyDescription = "Enabled battery saver"
            )
        )

        // Context-driven suggestions (in addition)
        if (brightness != null && battery != null) {
            if (brightness.currentBrightness > 70 && battery.currentLevel < 30) {
                out.add(
                    Suggestion(
                        title = "Lower brightness to 30% (recommended)",
                        subtitle = "Saves ~8-12% battery/day",
                        type = OptimizationType.BRIGHTNESS_REDUCTION,
                        params = mapOf("target_brightness" to 30, "original_brightness" to brightness.currentBrightness),
                        applyDescription = "Lowered brightness to 30%"
                    )
                )
            }
        }
        if (wifi != null && wifi.wifiEnabled && wifi.isWifiConnected && wifi.signalLevel < 2) {
            out.add(
                Suggestion(
                    title = "Turn off weak Wi‑Fi (recommended)",
                    subtitle = "Reduce wakeups and save battery",
                    type = OptimizationType.WIFI_DISABLE,
                    params = emptyMap(),
                    applyDescription = "Disabled Wi‑Fi due to weak signal"
                )
            )
        }
        if (battery != null && battery.currentLevel < 20) {
            out.add(
                Suggestion(
                    title = "Enable Battery Saver (recommended)",
                    subtitle = "Extend remaining battery life",
                    type = OptimizationType.BATTERY_SAVER_ENABLE,
                    params = emptyMap(),
                    applyDescription = "Enabled battery saver"
                )
            )
        }
        
        // 🌐 Network Context Optimizer
        try {
            val networkQuality = NetworkQualityDetector.analyzeNetworkQuality(this)
            when (networkQuality.quality) {
                NetworkQualityDetector.NetworkQualityLevel.POOR,
                NetworkQualityDetector.NetworkQualityLevel.UNSTABLE -> {
                    out.add(
                        Suggestion(
                            title = "🌐 Optimize Network Context",
                            subtitle = networkQuality.recommendation,
                            type = OptimizationType.NETWORK_CONTEXT_OPTIMIZATION,
                            params = mapOf(
                                "quality" to networkQuality.quality.name,
                                "signal_strength" to networkQuality.signalStrength,
                                "latency" to networkQuality.latency
                            ),
                            applyDescription = "Network context optimized: ${networkQuality.recommendation}"
                        )
                    )
                }
                else -> {
                    // Show as available optimization even when good
                    out.add(
                        Suggestion(
                            title = "🌐 Analyze Network Quality",
                            subtitle = "Smart sync optimization based on network conditions",
                            type = OptimizationType.NETWORK_CONTEXT_OPTIMIZATION,
                            params = emptyMap(),
                            applyDescription = "Network quality analyzed: ${networkQuality.recommendation}"
                        )
                    )
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("QuickWins", "Error analyzing network quality", e)
        }
        
        // ⚡ Thermal-Aware Performance Controller
        try {
            val thermalState = ThermalMonitor.getThermalState(this)
            if (thermalState.isThrottling || thermalState.batteryTemperature >= 42f) {
                out.add(
                    Suggestion(
                        title = "⚡ Thermal Management",
                        subtitle = thermalState.recommendation,
                        type = OptimizationType.THERMAL_AWARE_PERFORMANCE,
                        params = mapOf(
                            "battery_temp" to thermalState.batteryTemperature,
                            "cpu_temp" to (thermalState.cpuTemperature ?: 0f),
                            "thermal_status" to thermalState.thermalStatus
                        ),
                        applyDescription = "Thermal management applied: ${thermalState.recommendation}"
                    )
                )
            } else {
                // Show as available optimization
                out.add(
                    Suggestion(
                        title = "⚡ Thermal Monitoring",
                        subtitle = "Proactive thermal management (Current: ${String.format(Locale.US, "%.1f", thermalState.batteryTemperature)}°C)",
                        type = OptimizationType.THERMAL_AWARE_PERFORMANCE,
                        params = emptyMap(),
                        applyDescription = "Thermal state monitored: ${thermalState.recommendation}"
                    )
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("QuickWins", "Error analyzing thermal state", e)
        }
        
        // 🧩 Adaptive WorkManager Scheduler
        try {
            val isSuitable = AdaptiveWorkScheduler.isSuitableForBackgroundWork(this)
            val recommendedDelay = AdaptiveWorkScheduler.getRecommendedWorkDelay(this)
            val constraints = AdaptiveWorkScheduler.generateOptimalConstraints(this)
            
            if (!isSuitable || recommendedDelay > 0) {
                out.add(
                    Suggestion(
                        title = "🧩 Smart Background Scheduling",
                        subtitle = if (recommendedDelay > 0) {
                            "Delaying background tasks by ${recommendedDelay / 1000 / 60} minutes due to current conditions"
                        } else {
                            "Optimizing background work scheduling"
                        },
                        type = OptimizationType.ADAPTIVE_WORK_SCHEDULING,
                        params = mapOf(
                            "is_suitable" to isSuitable,
                            "recommended_delay" to recommendedDelay,
                            "requires_charging" to constraints.requiresCharging,
                            "network_type" to constraints.requiredNetworkType.name
                        ),
                        applyDescription = "Adaptive work scheduling applied"
                    )
                )
            } else {
                out.add(
                    Suggestion(
                        title = "🧩 Enable Smart Scheduling",
                        subtitle = "Context-aware background task optimization",
                        type = OptimizationType.ADAPTIVE_WORK_SCHEDULING,
                        params = emptyMap(),
                        applyDescription = "Adaptive work scheduling enabled"
                    )
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("QuickWins", "Error analyzing work scheduling", e)
        }
        
        return out
    }

    data class Suggestion(
        val title: String,
        val subtitle: String,
        val type: OptimizationType,
        val params: Map<String, Any>,
        val applyDescription: String
    )
}
