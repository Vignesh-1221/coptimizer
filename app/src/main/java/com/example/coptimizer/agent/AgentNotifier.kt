package com.example.coptimizer.agent

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.coptimizer.R

object AgentNotifier {
    private const val CHANNEL_ID = "agent_actions"
    private const val CHANNEL_NAME = "Agent Actions"

    private fun ensureChannel(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT)
            )
    }

    fun notifyApproval(context: Context, taskId: Int, toolName: String, description: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                android.util.Log.w("AgentNotifier", "Notification permission not granted; skipping")
                return
            }
        }
        ensureChannel(context)

        val approveIntent = Intent(context, AgentApprovalReceiver::class.java).apply {
            action = AgentApprovalReceiver.ACTION_APPROVE
            putExtra(AgentApprovalReceiver.EXTRA_TASK_ID, taskId)
        }
        val denyIntent = Intent(context, AgentApprovalReceiver::class.java).apply {
            action = AgentApprovalReceiver.ACTION_DENY
            putExtra(AgentApprovalReceiver.EXTRA_TASK_ID, taskId)
        }

        val approvePending = PendingIntent.getBroadcast(
            context, taskId,
            approveIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val denyPending = PendingIntent.getBroadcast(
            context, -taskId,
            denyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Tapping the notification opens history and scrolls to this task
        val openHistory = Intent(context, AgentHistoryActivity::class.java).apply {
            putExtra(AgentHistoryActivity.EXTRA_HIGHLIGHT_TASK_ID, taskId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentPending = PendingIntent.getActivity(
            context, 100000 + taskId, openHistory, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Approval needed: $toolName")
            .setContentText(description.ifBlank { "Agent proposes to run $toolName" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(description))
            .setContentIntent(contentPending)
            .addAction(R.drawable.ic_check_circle, "Approve", approvePending)
            .addAction(R.drawable.ic_clear, "Deny", denyPending)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(100000 + taskId, notif)
    }
}


