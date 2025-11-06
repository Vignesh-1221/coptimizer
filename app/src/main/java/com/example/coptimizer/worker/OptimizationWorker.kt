package com.example.coptimizer.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.coptimizer.optimization.DecisionEngine

/**
 * WorkManager worker that runs optimization evaluation every 15 minutes
 */
class OptimizationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result {
        return try {
            Log.d("OptimizationWorker", "Starting optimization evaluation...")
            
            val decisionEngine = DecisionEngine(applicationContext)
            val executedActions = decisionEngine.evaluateAndOptimize()
            
            Log.i("OptimizationWorker", "Optimization evaluation completed. Executed ${executedActions.size} actions.")
            
            Result.success()
        } catch (e: Exception) {
            Log.e("OptimizationWorker", "Optimization evaluation failed", e)
            Result.retry()
        }
    }
}
