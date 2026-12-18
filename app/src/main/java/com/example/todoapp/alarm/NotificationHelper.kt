package com.example.todoapp.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.todoapp.MainActivity
import com.example.todoapp.R

/**
 * Manages the high-priority alarm notification channel and rich action notifications.
 */
object NotificationHelper {
    const val CHANNEL_ID = "taskflow_alarm_channel"
    private const val COMPLETE_REQUEST_OFFSET = 100_000
    private const val SNOOZE_REQUEST_OFFSET = 200_000

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Task Alarms & Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alarms and scheduled reminders for your tasks"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 400L, 200L, 400L)
            setSound(alarmSound, audioAttributes)
        }
        manager.createNotificationChannel(channel)
    }

    fun showAlarmNotification(
        context: Context,
        todoId: Long,
        title: String,
        categoryLabel: String
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = PendingIntent.getActivity(
            context,
            todoId.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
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

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("$categoryLabel · Task reminder")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(openIntent)
            .addAction(0, "Mark Done", completeIntent)
            .addAction(0, "Snooze 10m", snoozeIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(todoId.toInt(), notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify.
        }
    }

    fun cancelNotification(context: Context, todoId: Long) {
        NotificationManagerCompat.from(context).cancel(todoId.toInt())
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
