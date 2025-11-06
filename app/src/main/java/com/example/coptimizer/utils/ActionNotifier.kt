package com.example.coptimizer.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.coptimizer.R
import com.example.coptimizer.optimization.OptimizationAction

object ActionNotifier {
    private const val CHANNEL_ID = "optimization_actions"
    private const val CHANNEL_NAME = "Optimization Actions"

    private fun ensureChannel(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.let {
                val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT)
                it.createNotificationChannel(channel)
        }
    }

    fun notify(context: Context, action: OptimizationAction) {
        // Fixed: Check notification permission before showing notification
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) 
                != PackageManager.PERMISSION_GRANTED) {
                android.util.Log.w("ActionNotifier", "Notification permission not granted, skipping notification")
                return
            }
        }
        
        ensureChannel(context)
        val title = if (action.success) "Optimization applied" else "Optimization failed"
        val text = action.description.ifBlank { action.type.name }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()
        
        try {
            NotificationManagerCompat.from(context).notify(action.id, notification)
        } catch (e: SecurityException) {
            android.util.Log.e("ActionNotifier", "Failed to show notification: ${e.message}", e)
        }
    }
}


