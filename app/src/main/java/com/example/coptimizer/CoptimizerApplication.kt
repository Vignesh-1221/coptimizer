package com.example.coptimizer

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.coptimizer.database.AppDatabase
import com.example.coptimizer.worker.ContextWorker
import com.example.coptimizer.worker.AgentOrchestratorWorker

class CoptimizerApplication : Application(), Configuration.Provider {
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize database with error handling
        try {
            AppDatabase.getDatabase(this)
            android.util.Log.i("CoptimizerApplication", "Database initialized successfully")
        } catch (e: Exception) {
            android.util.Log.e("CoptimizerApplication", "Database initialization failed, attempting to recreate", e)
            try {
                // Force recreate the database if initialization fails
                AppDatabase.forceRecreateDatabase(this)
                AppDatabase.getDatabase(this)
                android.util.Log.i("CoptimizerApplication", "Database recreated successfully")
            } catch (e2: Exception) {
                android.util.Log.e("CoptimizerApplication", "Database recreation failed", e2)
                // Continue without database - app will handle gracefully
            }
        }
        
        // Manually initialize WorkManager since the default initializer is disabled in Manifest
        // Check if already initialized to prevent IllegalStateException
        try {
            WorkManager.initialize(this, workManagerConfiguration)
            android.util.Log.i("CoptimizerApplication", "WorkManager initialized successfully")
        } catch (e: IllegalStateException) {
            // WorkManager already initialized, which is fine
            android.util.Log.d("CoptimizerApplication", "WorkManager already initialized")
        }
        
        // Start background data collection
        ContextWorker.startPeriodicWork(this)
        // Start agent orchestrator loop
        AgentOrchestratorWorker.startPeriodicWork(this)
        // Initialize agent config so old optimizer knows agent is active
        com.example.coptimizer.agent.AgentConfig.setShadowMode(this, true)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG_LOGGING) android.util.Log.DEBUG else android.util.Log.INFO)
            .build()
}
