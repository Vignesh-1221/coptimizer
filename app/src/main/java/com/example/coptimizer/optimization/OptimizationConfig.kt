package com.example.coptimizer.optimization

import android.content.Context
import android.content.SharedPreferences

/**
 * Configuration for optimization system
 */
object OptimizationConfig {
    
    private const val PREFS_NAME = "optimization_config"
    private const val KEY_TEST_MODE = "test_mode"
    private const val KEY_REAL_OPTIMIZATIONS = "real_optimizations"
    private const val KEY_ML_ONLY = "ml_only_mode"
    private const val KEY_BRIGHTNESS_OPT_ENABLED = "brightness_optimization_enabled"
    
    /**
     * Check if we're in test mode (sample data only)
     */
    fun isTestMode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_TEST_MODE, false)
    }
    
    /**
     * Set test mode
     */
    fun setTestMode(context: Context, isTestMode: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_TEST_MODE, isTestMode).apply()
    }
    
    /**
     * Check if real optimizations are enabled
     */
    fun areRealOptimizationsEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_REAL_OPTIMIZATIONS, false) // Default to false for safety
    }
    
    /**
     * Enable/disable real optimizations
     */
    fun setRealOptimizationsEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_REAL_OPTIMIZATIONS, enabled).apply()
    }

    /** ML-only mode: when true, skip rule/built-in heuristics and use ML predictions exclusively */
    fun isMlOnlyMode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ML_ONLY, false)
    }

    fun setMlOnlyMode(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ML_ONLY, enabled).apply()
    }
    
    /**
     * Whether the app is allowed to change system screen brightness
     * Defaults to false to keep brightness as-is unless explicitly enabled by user
     */
    fun isBrightnessOptimizationEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BRIGHTNESS_OPT_ENABLED, false)
    }

    fun setBrightnessOptimizationEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_BRIGHTNESS_OPT_ENABLED, enabled).apply()
    }
    
    /**
     * Get configuration summary
     */
    fun getConfigSummary(context: Context): String {
        val testMode = isTestMode(context)
        val realOptimizations = areRealOptimizationsEnabled(context)
        
        return when {
            testMode -> "Test Mode - Sample data only, no real optimizations"
            realOptimizations -> "Production Mode - Real data and real optimizations"
            else -> "Demo Mode - Real data but no real optimizations"
        }
    }
}
