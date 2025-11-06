package com.example.coptimizer.ml

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.coptimizer.analytics.BrightnessAnalytics
import com.example.coptimizer.analytics.WifiAnalytics
import com.example.coptimizer.analytics.BatteryAnalytics
import com.example.coptimizer.analytics.PerformanceAnalytics
import com.example.coptimizer.analytics.DataAnalytics

/**
 * Lightweight ML inference engine: builds features from real-time analytics,
 * performs online inference, and updates models incrementally.
 */
class MlInferenceEngine(private val context: Context) {
    companion object {
        private const val TAG = "MlInferenceEngine"
        private const val PREFS = "ml_models"
        private const val KEY_BRIGHTNESS_W = "brightness_w"
        private const val KEY_WIFI_W = "wifi_w"
    }

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val brightnessModel = OnlineLinearRegression(learningRate = 0.02)
    private val wifiDisableModel = OnlineLogisticRegression(learningRate = 0.05)

    init {
        restore()
    }

    // -------- Brightness target regression --------
    data class BrightnessPrediction(val targetPercent: Int, val confidence: Float)

    fun predictBrightnessTarget(
        b: BrightnessAnalytics,
        bat: BatteryAnalytics,
        perf: PerformanceAnalytics
    ): BrightnessPrediction {
        val features = doubleArrayOf(
            1.0, // bias
            b.currentBrightness / 100.0,
            bat.currentLevel / 100.0,
            if (b.autoBrightnessEnabled) 1.0 else 0.0,
            perf.cpuUsage / 100.0,
            perf.memoryUsage / 100.0
        )
        val raw = brightnessModel.predict(features)
        val clamped = (raw * 100.0).coerceIn(0.0, 100.0)
        val confidence = 0.5f // simple fixed confidence for now
        return BrightnessPrediction(clamped.toInt(), confidence)
    }

    fun updateBrightnessModel(
        b: BrightnessAnalytics,
        bat: BatteryAnalytics,
        perf: PerformanceAnalytics
    ) {
        val features = doubleArrayOf(
            1.0,
            b.currentBrightness / 100.0,
            bat.currentLevel / 100.0,
            if (b.autoBrightnessEnabled) 1.0 else 0.0,
            perf.cpuUsage / 100.0,
            perf.memoryUsage / 100.0
        )
        val target = b.currentBrightness / 100.0
        brightnessModel.update(features, target)
        persist()
    }

    // -------- Wi‑Fi disable classification --------
    data class WifiDecision(val disable: Boolean, val probability: Float)

    fun predictWifiDisable(w: WifiAnalytics, data: DataAnalytics, bat: BatteryAnalytics): WifiDecision {
        val features = doubleArrayOf(
            1.0,
            (5 - w.signalLevel) / 5.0, // higher when weaker
            if (w.isWifiConnected) 1.0 else 0.0,
            if (w.wifiEnabled) 1.0 else 0.0,
            (data.mobileDataUsage / (1024.0 * 1024.0 * 50.0)).coerceIn(0.0, 5.0),
            (100 - bat.currentLevel) / 100.0
        )
        val p = wifiDisableModel.predictProb(features)
        return WifiDecision(disable = p >= 0.7, probability = p.toFloat())
    }

    fun updateWifiModel(w: WifiAnalytics, data: DataAnalytics, bat: BatteryAnalytics, labelDisable: Boolean) {
        val features = doubleArrayOf(
            1.0,
            (5 - w.signalLevel) / 5.0,
            if (w.isWifiConnected) 1.0 else 0.0,
            if (w.wifiEnabled) 1.0 else 0.0,
            (data.mobileDataUsage / (1024.0 * 1024.0 * 50.0)).coerceIn(0.0, 5.0),
            (100 - bat.currentLevel) / 100.0
        )
        wifiDisableModel.update(features, if (labelDisable) 1 else 0)
        persist()
    }

    private fun persist() {
        try {
            val bw = brightnessModel.getWeights()
            val ww = wifiDisableModel.getWeights()
            prefs.edit()
                .putString(KEY_BRIGHTNESS_W, bw.toBase64())
                .putString(KEY_WIFI_W, ww.toBase64())
                .apply()
        } catch (e: Exception) {
            Log.e(TAG, "Persist ML weights failed", e)
        }
    }

    private fun restore() {
        try {
            prefs.getString(KEY_BRIGHTNESS_W, null)?.let { brightnessModel.setWeights(it.fromBase64()) }
            prefs.getString(KEY_WIFI_W, null)?.let { wifiDisableModel.setWeights(it.fromBase64()) }
        } catch (e: Exception) {
            Log.e(TAG, "Restore ML weights failed", e)
        }
    }
}

private fun DoubleArray.toBase64(): String {
    val bytes = ByteArray(size * 8)
    var idx = 0
    for (d in this) {
        val l = java.lang.Double.doubleToRawLongBits(d)
        for (i in 0 until 8) bytes[idx++] = ((l ushr (i * 8)) and 0xFF).toByte()
    }
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
}

private fun String.fromBase64(): DoubleArray {
    val bytes = Base64.decode(this, Base64.NO_WRAP)
    val n = bytes.size / 8
    val out = DoubleArray(n)
    var idx = 0
    for (i in 0 until n) {
        var l = 0L
        for (b in 0 until 8) l = l or ((bytes[idx++].toLong() and 0xFF) shl (b * 8))
        out[i] = java.lang.Double.longBitsToDouble(l)
    }
    return out
}


