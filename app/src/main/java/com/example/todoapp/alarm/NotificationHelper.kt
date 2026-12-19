package com.example.todoapp.alarm

import android.Manifest
import android.app.Notification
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
import com.example.todoapp.R

/**
 * Manages alarm notification channels and full-screen / heads-up alarm notifications.
 */
object NotificationHelper {
    const val CHANNEL_RINGING_ID = "taskflow_ringing_alarm_channel"
    const val RINGING_NOTIFICATION_ID = 900_001

    private const val COMPLETE_REQUEST_OFFSET = 100_000
    private const val SNOOZE_REQUEST_OFFSET = 200_000
    private const val CANCEL_REQUEST_OFFSET = 300_000

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_RINGING_ID) != null) return

        // Silent channel because AlarmRingingService plays continuous looping alarm audio + vibration directly.
        val channel = NotificationChannel(
            CHANNEL_RINGING_ID,
            "Active Task Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen ringing alarm alerts for scheduled tasks"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    fun buildRingingNotification(
        context: Context,
        todoId: Long,
        title: String,
        categoryLabel: String
    ): Notification {
        ensureChannel(context)

        val popupIntent = Intent(context, AlarmPopupActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(TodoAlarmReceiver.EXTRA_TODO_ID, todoId)
            putExtra(TodoAlarmReceiver.EXTRA_TODO_TITLE, title)
            putExtra(TodoAlarmReceiver.EXTRA_TODO_CATEGORY, categoryLabel)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            todoId.toInt(),
            popupIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = PendingIntent.getBroadcast(
            context,
            todoId.toInt() + COMPLETE_REQUEST_OFFSET,
            Intent(context, TodoAlarmReceiver::class.java).apply {
                action = TodoAlarmReceiver.ACTION_COMPLETE_TASK
                putExtra(TodoAlarmReceiver.EXTRA_TODO_ID, todoId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            todoId.toInt() + SNOOZE_REQUEST_OFFSET,
            Intent(context, TodoAlarmReceiver::class.java).apply {
                action = TodoAlarmReceiver.ACTION_SNOZE_TASK
                putExtra(TodoAlarmReceiver.EXTRA_TODO_ID, todoId)
                putExtra(TodoAlarmReceiver.EXTRA_TODO_TITLE, title)
                putExtra(TodoAlarmReceiver.EXTRA_TODO_CATEGORY, categoryLabel)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getBroadcast(
            context,
            todoId.toInt() + CANCEL_REQUEST_OFFSET,
            Intent(context, TodoAlarmReceiver::class.java).apply {
                action = TodoAlarmReceiver.ACTION_CANCEL_ALARM
                putExtra(TodoAlarmReceiver.EXTRA_TODO_ID, todoId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_RINGING_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("$categoryLabel · Alarm ringing")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, "Cancel", cancelIntent)
            .addAction(0, "Snooze 10m", snoozeIntent)
            .addAction(0, "Mark Done", completeIntent)
            .build()
    }

    fun cancelNotification(context: Context, todoId: Long) {
        NotificationManagerCompat.from(context).cancel(RINGING_NOTIFICATION_ID)
        NotificationManagerCompat.from(context).cancel(todoId.toInt())
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.canUseFullScreenIntent()
    }
}
