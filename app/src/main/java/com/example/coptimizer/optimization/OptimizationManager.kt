package com.example.coptimizer.optimization

import android.content.Context
import android.util.Log
import androidx.work.*
import com.example.coptimizer.worker.OptimizationWorker
import java.util.concurrent.TimeUnit

/**
 * Manages optimization scheduling and execution
 */
class OptimizationManager(private val context: Context) {
    
    private val workManager = WorkManager.getInstance(context)
    private val decisionEngine = DecisionEngine(context)
    
    companion object {
        private const val OPTIMIZATION_WORK_NAME = "optimization_evaluation"
        // Minimum periodic interval per WorkManager constraints
        private const val OPTIMIZATION_INTERVAL_MINUTES = 15L
    }
    
    /**
     * Start periodic optimization evaluation
     */
    fun startOptimizationScheduler() {
        try {
            // If agent is active, skip scheduling direct optimizations
            val agentActive = try {
                val sp = context.getSharedPreferences("agent_prefs", Context.MODE_PRIVATE)
                sp.contains("shadow_mode")
            } catch (_: Exception) { false }
            if (agentActive) {
                Log.i("OptimizationManager", "Agent active - skipping direct optimization scheduler")
                return
            }
            Log.d("OptimizationManager", "Starting optimization scheduler...")
            
            // Cancel existing work
            workManager.cancelUniqueWork(OPTIMIZATION_WORK_NAME)
            Log.d("OptimizationManager", "Cancelled existing work")
            
            // Create constraints for optimization work
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                // Allow running even when battery is low so we can reduce brightness
                .setRequiresBatteryNotLow(false)
                .setRequiresCharging(false)
                .build()
            Log.d("OptimizationManager", "Created work constraints")
            
            // Create periodic work request
            val optimizationWork = PeriodicWorkRequestBuilder<OptimizationWorker>(
                OPTIMIZATION_INTERVAL_MINUTES, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .addTag("optimization")
                .build()
            Log.d("OptimizationManager", "Created periodic work request")
            
            // Enqueue the work
            workManager.enqueueUniquePeriodicWork(
                OPTIMIZATION_WORK_NAME,
                ExistingPeriodicWorkPolicy.REPLACE,
                optimizationWork
            )
            Log.d("OptimizationManager", "Enqueued optimization work")
            
            Log.i("OptimizationManager", "Optimization scheduler started - evaluating every $OPTIMIZATION_INTERVAL_MINUTES minutes")
        } catch (e: Exception) {
            Log.e("OptimizationManager", "Failed to start optimization scheduler", e)
            throw e // Re-throw to help with debugging
        }
    }
    
    /**
     * Stop optimization scheduler
     */
    fun stopOptimizationScheduler() {
        try {
            workManager.cancelUniqueWork(OPTIMIZATION_WORK_NAME)
            Log.i("OptimizationManager", "Optimization scheduler stopped")
        } catch (e: Exception) {
            Log.e("OptimizationManager", "Failed to stop optimization scheduler", e)
        }
    }
    
    /**
     * Emergency stop - cancel ALL optimization work
     */
    fun emergencyStopAllOptimizations() {
        try {
            // Cancel all work with optimization tag
            workManager.cancelAllWorkByTag("optimization")
            // Cancel the specific optimization work
            workManager.cancelUniqueWork(OPTIMIZATION_WORK_NAME)
            // Cancel all work (nuclear option)
            workManager.cancelAllWork()
            Log.w("OptimizationManager", "🚫 EMERGENCY STOP: All optimization work cancelled")
        } catch (e: Exception) {
            Log.e("OptimizationManager", "Failed to emergency stop optimizations", e)
        }
    }
    
    /**
     * Run optimization evaluation immediately
     */
    suspend fun runOptimizationNow(): List<OptimizationAction> {
        return try {
            val agentActive = try {
                val sp = context.getSharedPreferences("agent_prefs", Context.MODE_PRIVATE)
                sp.contains("shadow_mode")
            } catch (_: Exception) { false }
            if (agentActive) {
                Log.i("OptimizationManager", "Agent active - skipping direct run")
                return emptyList()
            }
            Log.d("OptimizationManager", "Running immediate optimization evaluation...")
            decisionEngine.evaluateAndOptimize()
        } catch (e: Exception) {
            Log.e("OptimizationManager", "Immediate optimization evaluation failed", e)
            emptyList()
        }
    }
    
    /**
     * Get optimization statistics
     */
    suspend fun getOptimizationStats(): Pair<Int, Int> {
        return decisionEngine.getOptimizationStats()
    }
    
    /**
     * Get recent optimization logs
     */
    fun getRecentLogs(since: java.time.LocalDateTime) = decisionEngine.getRecentLogs(since)
    
    /**
     * Clear all optimization logs
     */
    suspend fun clearAllLogs() {
        val logger = OptimizationLogger(context)
        logger.clearAllLogs()
    }
    
    /**
     * Check if optimization scheduler is running
     */
    fun isOptimizationSchedulerRunning(): Boolean {
        return try {
            val workInfos = workManager.getWorkInfosForUniqueWork(OPTIMIZATION_WORK_NAME).get()
            workInfos.any { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED }
        } catch (e: Exception) {
            Log.e("OptimizationManager", "Failed to check scheduler status", e)
            false
        }
    }
}
