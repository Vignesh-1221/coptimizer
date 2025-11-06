package com.example.coptimizer.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import com.example.coptimizer.Automation
import com.example.coptimizer.ContextData
import com.example.coptimizer.optimization.OptimizationLog
import com.example.coptimizer.automationdetector.DetectedAutomation
import com.example.coptimizer.automationdetector.AutomationEvidence
import com.example.coptimizer.automationdetector.AutomationEvent
import com.example.coptimizer.automationdetector.AutomationDetectionDao
import com.example.coptimizer.ml.UserBrightnessBehavior
import com.example.coptimizer.ml.UserBatteryBehavior
import com.example.coptimizer.ml.UserWiFiBehavior
import com.example.coptimizer.ml.UserPerformanceBehavior
import com.example.coptimizer.ml.UserFeedback
import com.example.coptimizer.rules.UserRule
import com.example.coptimizer.rules.UserRuleDao
import com.example.coptimizer.ml.UserBehaviorDao
import com.example.coptimizer.agent.AgentGoal
import com.example.coptimizer.agent.AgentTask
import com.example.coptimizer.agent.AgentObservation
import com.example.coptimizer.agent.AgentDao

@Database(
    entities = [
        Automation::class, 
        ContextData::class, 
        com.example.coptimizer.optimization.OptimizationLog::class,
        DetectedAutomation::class,
        AutomationEvidence::class,
        AutomationEvent::class,
        UserBrightnessBehavior::class,
        UserBatteryBehavior::class,
        UserWiFiBehavior::class,
        UserPerformanceBehavior::class,
        UserFeedback::class,
        UserRule::class,
        AgentGoal::class,
        AgentTask::class,
        AgentObservation::class
    ],
    version = 10, // Incremented to add agent tables
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun automationDao(): AutomationDao
    abstract fun contextDataDao(): ContextDataDao
    abstract fun optimizationLogDao(): com.example.coptimizer.optimization.OptimizationLogDao
    abstract fun automationDetectionDao(): AutomationDetectionDao
    abstract fun userBehaviorDao(): com.example.coptimizer.ml.UserBehaviorDao
    abstract fun userRuleDao(): UserRuleDao
    abstract fun agentDao(): AgentDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        // Migration from version 1 to 2
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Since we don't know the exact schema of version 1, we'll recreate the tables
                database.execSQL("DROP TABLE IF EXISTS automations")
                database.execSQL("DROP TABLE IF EXISTS context_data")
                database.execSQL("DROP TABLE IF EXISTS optimization_logs")
                database.execSQL("DROP TABLE IF EXISTS detected_automations")
                database.execSQL("DROP TABLE IF EXISTS automation_evidence")
                database.execSQL("DROP TABLE IF EXISTS automation_events")
                
                // Create tables for version 2
                createTables(database)
            }
        }
        
        // Migration from version 2 to 3
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add any new columns or tables for version 3
                // For now, we'll just recreate to ensure consistency
                recreateTables(database)
            }
        }
        
        // Migration from version 3 to 4
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add any new columns or tables for version 4
                // For now, we'll just recreate to ensure consistency
                recreateTables(database)
            }
        }
        
        // Migration from version 4 to 5
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Update tables to match new entity schemas
                recreateTables(database)
            }
        }
        
        // Migration from version 5 to 6
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Check if columns exist before adding them
                val columnsToAdd = listOf(
                    "networkType TEXT NOT NULL DEFAULT 'None'",
                    "signalStrength INTEGER NOT NULL DEFAULT 0",
                    "cpuUsage REAL NOT NULL DEFAULT 0.0",
                    "memoryUsage REAL NOT NULL DEFAULT 0.0",
                    "screenOnTime INTEGER NOT NULL DEFAULT 0",
                    "appForegroundTime INTEGER NOT NULL DEFAULT 0",
                    "automationType TEXT"
                )
                
                // Get existing columns
                val cursor = database.query("PRAGMA table_info(context_data)")
                val existingColumns = mutableSetOf<String>()
                while (cursor.moveToNext()) {
                    existingColumns.add(cursor.getString(1)) // Column name is at index 1
                }
                cursor.close()
                
                // Add only missing columns
                columnsToAdd.forEach { columnDef ->
                    val columnName = columnDef.split(" ")[0]
                    if (!existingColumns.contains(columnName)) {
                        try {
                            database.execSQL("ALTER TABLE context_data ADD COLUMN $columnDef")
                        } catch (e: Exception) {
                            // Log but don't crash
                            android.util.Log.w("Migration", "Failed to add column $columnName: ${e.message}")
                        }
                    }
                }
            }
        }
        
        private fun createTables(database: SupportSQLiteDatabase) {
            // Create automations table
            database.execSQL("""
                CREATE TABLE IF NOT EXISTS automations (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    description TEXT NOT NULL,
                    isActive INTEGER NOT NULL DEFAULT 0,
                    type TEXT NOT NULL,
                    iconResId INTEGER NOT NULL
                )
            """)
            
            // Create context_data table with unique constraint on timestamp
            database.execSQL("""
                CREATE TABLE IF NOT EXISTS context_data (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    timestamp TEXT NOT NULL UNIQUE,
                    batteryLevel INTEGER NOT NULL,
                    brightness INTEGER NOT NULL,
                    wifiState INTEGER NOT NULL,
                    batteryTemperature REAL NOT NULL,
                    batteryVoltage REAL NOT NULL,
                    chargingStatus TEXT NOT NULL,
                    networkType TEXT NOT NULL,
                    signalStrength INTEGER NOT NULL,
                    cpuUsage REAL NOT NULL,
                    memoryUsage REAL NOT NULL,
                    screenOnTime INTEGER NOT NULL,
                    appForegroundTime INTEGER NOT NULL,
                    automationType TEXT
                )
            """)
            // Ensure a unique index exists matching Room's @Index expectation
            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_context_data_timestamp ON context_data(timestamp)")
            
            // Create optimization_logs table
            database.execSQL("""
                CREATE TABLE IF NOT EXISTS optimization_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    timestamp TEXT NOT NULL,
                    automationId INTEGER NOT NULL,
                    action TEXT NOT NULL,
                    result TEXT NOT NULL,
                    details TEXT
                )
            """)
            
            // Create detected_automations table
            database.execSQL("""
                CREATE TABLE IF NOT EXISTS detected_automations (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    packageName TEXT NOT NULL,
                    appName TEXT NOT NULL,
                    automationType TEXT NOT NULL,
                    source TEXT NOT NULL,
                    firstDetected TEXT NOT NULL,
                    lastDetected TEXT NOT NULL,
                    detectionCount INTEGER NOT NULL DEFAULT 1,
                    confidenceScore REAL NOT NULL,
                    impactScore REAL NOT NULL,
                    staticScore REAL NOT NULL,
                    dynamicScore REAL NOT NULL,
                    correlationScore REAL NOT NULL,
                    isWhitelisted INTEGER NOT NULL DEFAULT 0,
                    isMarkedSuspicious INTEGER NOT NULL DEFAULT 0,
                    userNotes TEXT NOT NULL DEFAULT '',
                    batteryImpact REAL NOT NULL DEFAULT 0.0,
                    dataImpact REAL NOT NULL DEFAULT 0.0,
                    cpuImpact REAL NOT NULL DEFAULT 0.0,
                    averageFrequencyHours REAL NOT NULL DEFAULT 0.0,
                    lastRunTime TEXT,
                    nextExpectedRun TEXT,
                    evidenceCount INTEGER NOT NULL DEFAULT 0,
                    hasManifestEvidence INTEGER NOT NULL DEFAULT 0,
                    hasRuntimeEvidence INTEGER NOT NULL DEFAULT 0,
                    hasSystemCorrelation INTEGER NOT NULL DEFAULT 0
                )
            """)
            
            // Create automation_evidence table
            database.execSQL("""
                CREATE TABLE IF NOT EXISTS automation_evidence (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    automationId INTEGER NOT NULL,
                    evidenceType TEXT NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    confidence REAL NOT NULL,
                    timestamp TEXT NOT NULL,
                    metadata TEXT NOT NULL DEFAULT '',
                    isActive INTEGER NOT NULL DEFAULT 1
                )
            """)
            
            // Create automation_events table
            database.execSQL("""
                CREATE TABLE IF NOT EXISTS automation_events (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    automationId INTEGER NOT NULL,
                    eventType TEXT NOT NULL,
                    timestamp TEXT NOT NULL,
                    description TEXT NOT NULL,
                    impact REAL NOT NULL DEFAULT 0.0,
                    metadata TEXT NOT NULL DEFAULT ''
                )
            """)
        }
        
        private fun recreateTables(database: SupportSQLiteDatabase) {
            // Drop all existing tables
            database.execSQL("DROP TABLE IF EXISTS automations")
            database.execSQL("DROP TABLE IF EXISTS context_data")
            database.execSQL("DROP TABLE IF EXISTS optimization_logs")
            database.execSQL("DROP TABLE IF EXISTS detected_automations")
            database.execSQL("DROP TABLE IF EXISTS automation_evidence")
            database.execSQL("DROP TABLE IF EXISTS automation_events")
            
            // Recreate tables
            createTables(database)
        }
        
        // Migration from version 6 to 7
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add new tables for ML entities
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS user_brightness_behavior (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId TEXT NOT NULL,
                        timeOfDay INTEGER NOT NULL,
                        ambientLight REAL NOT NULL,
                        preferredBrightness INTEGER NOT NULL,
                        userAdjustment INTEGER NOT NULL,
                        timestamp TEXT NOT NULL
                    )
                """)
                
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS user_battery_behavior (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId TEXT NOT NULL,
                        timeOfDay INTEGER NOT NULL,
                        appUsage TEXT NOT NULL,
                        batteryDrain REAL NOT NULL,
                        timestamp TEXT NOT NULL
                    )
                """)
                
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS user_wifi_behavior (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId TEXT NOT NULL,
                        location TEXT NOT NULL,
                        timeOfDay INTEGER NOT NULL,
                        wifiEnabled INTEGER NOT NULL,
                        signalStrength INTEGER NOT NULL,
                        timestamp TEXT NOT NULL
                    )
                """)
                
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS user_performance_behavior (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId TEXT NOT NULL,
                        context TEXT NOT NULL,
                        cpuUsage REAL NOT NULL,
                        memoryUsage REAL NOT NULL,
                        userSatisfaction REAL NOT NULL,
                        timestamp TEXT NOT NULL
                    )
                """)
                
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS user_feedback (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId TEXT NOT NULL,
                        actionId TEXT NOT NULL,
                        satisfaction REAL NOT NULL,
                        context TEXT NOT NULL,
                        timestamp TEXT NOT NULL
                    )
                """)
            }
        }
        
        // Migration from version 7 to 8 - Add unique constraint on timestamp
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Remove any existing duplicates first (keep the most recent one per minute)
                android.util.Log.d("Migration", "Removing duplicate context_data entries...")
                database.execSQL("""
                    DELETE FROM context_data 
                    WHERE id NOT IN (
                        SELECT MIN(id) 
                        FROM context_data 
                        GROUP BY strftime('%Y-%m-%d %H:%M', timestamp)
                    )
                """)
                
                // Create new table with unique constraint
                android.util.Log.d("Migration", "Creating new context_data table with unique constraint...")
                database.execSQL("DROP TABLE IF EXISTS context_data_new")
                database.execSQL("""
                    CREATE TABLE context_data_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestamp TEXT NOT NULL UNIQUE,
                        batteryLevel INTEGER NOT NULL,
                        brightness INTEGER NOT NULL,
                        wifiState INTEGER NOT NULL,
                        batteryTemperature REAL NOT NULL,
                        batteryVoltage REAL NOT NULL,
                        chargingStatus TEXT NOT NULL,
                        networkType TEXT NOT NULL,
                        signalStrength INTEGER NOT NULL,
                        cpuUsage REAL NOT NULL,
                        memoryUsage REAL NOT NULL,
                        screenOnTime INTEGER NOT NULL,
                        appForegroundTime INTEGER NOT NULL,
                        automationType TEXT
                    )
                """)
                
                // Copy data from old table
                database.execSQL("""
                    INSERT INTO context_data_new 
                    SELECT * FROM context_data
                    WHERE id IN (
                        SELECT MIN(id) 
                        FROM context_data 
                        GROUP BY strftime('%Y-%m-%d %H:%M', timestamp)
                    )
                """)
                
                // Replace old table
                database.execSQL("DROP TABLE context_data")
                database.execSQL("ALTER TABLE context_data_new RENAME TO context_data")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_context_data_timestamp ON context_data(timestamp)")
                android.util.Log.d("Migration", "Migration 7->8 completed: Added unique constraint on timestamp")
            }
        }

        // Migration from version 8 to 9 - Add user_rules table
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_rules (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        enabled INTEGER NOT NULL,
                        triggerType TEXT NOT NULL,
                        triggerParamsJson TEXT NOT NULL,
                        actionType TEXT NOT NULL,
                        actionParamsJson TEXT NOT NULL,
                        createdAt TEXT NOT NULL,
                        updatedAt TEXT NOT NULL
                    )
                    """
                )
            }
        }

        // Migration from version 9 to 10 - Add agent tables
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS agent_goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        description TEXT NOT NULL,
                        status TEXT NOT NULL,
                        createdAt TEXT NOT NULL
                    )
                    """
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_agent_goals_createdAt ON agent_goals(createdAt)")

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS agent_tasks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        goalId INTEGER NOT NULL,
                        toolName TEXT NOT NULL,
                        inputJson TEXT NOT NULL,
                        status TEXT NOT NULL,
                        retries INTEGER NOT NULL,
                        createdAt TEXT NOT NULL,
                        updatedAt TEXT NOT NULL
                    )
                    """
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_agent_tasks_goalId ON agent_tasks(goalId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_agent_tasks_status ON agent_tasks(status)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_agent_tasks_createdAt ON agent_tasks(createdAt)")

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS agent_observations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        taskId INTEGER NOT NULL,
                        outputJson TEXT NOT NULL,
                        success INTEGER NOT NULL,
                        costMs INTEGER NOT NULL,
                        createdAt TEXT NOT NULL
                    )
                    """
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_agent_observations_taskId ON agent_observations(taskId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_agent_observations_createdAt ON agent_observations(createdAt)")
            }
        }
        
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "coptimizer_database"
                )
                // Register all migrations for proper schema evolution
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10
                )
                // Fallback to destructive migration only if migrations fail
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
        
        /**
         * Clear the database instance. This can be useful when dealing with migration issues.
         * Note: This will close the current database connection.
         */
        fun clearInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
        
        /**
         * Force recreate the database by clearing the instance and deleting the database file.
         * This is a nuclear option for when migrations fail completely.
         */
        fun forceRecreateDatabase(context: Context) {
            synchronized(this) {
                // Close and clear the instance
                INSTANCE?.close()
                INSTANCE = null
                
                // Delete the database file
                val databaseFile = context.getDatabasePath("coptimizer_database")
                if (databaseFile.exists()) {
                    databaseFile.delete()
                }
                
                // Also delete any journal files
                val journalFile = context.getDatabasePath("coptimizer_database-journal")
                if (journalFile.exists()) {
                    journalFile.delete()
                }
                
                // Also delete any WAL files
                val walFile = context.getDatabasePath("coptimizer_database-wal")
                if (walFile.exists()) {
                    walFile.delete()
                }
            }
        }
    }
}
