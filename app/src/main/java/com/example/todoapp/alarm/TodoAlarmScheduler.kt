package com.example.todoapp.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.todoapp.MainActivity
import com.example.todoapp.data.TodoItem

/**
 * AlarmManager-backed scheduler supporting exact alarms on modern Android versions with safe fallback.
 */
class TodoAlarmScheduler(
    private val context: Context
) : AlarmScheduler {

    private val alarmManager: AlarmManager? =
        context.getSystemService(AlarmManager::class.java)

    override fun schedule(item: TodoItem) {
        if (item.id <= 0L || item.isCompleted || !item.reminderEnabled) {
            cancel(item.id)
            return
        }
        val triggerAt = item.dueDateMillis ?: return
        if (triggerAt <= System.currentTimeMillis()) {
            cancel(item.id)
            return
        }
        scheduleAt(
            todoId = item.id,
            title = item.title,
            categoryLabel = item.category.label,
            triggerAtMillis = triggerAt
        )
    }

    override fun scheduleAt(
        todoId: Long,
        title: String,
        categoryLabel: String,
        triggerAtMillis: Long
    ) {
        val manager = alarmManager ?: return
        if (todoId <= 0L) return

        val alarmPendingIntent = buildAlarmPendingIntent(todoId, title, categoryLabel)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

        if (canExact) {
            val showIntent = PendingIntent.getActivity(
                context,
                todoId.toInt(),
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            manager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                alarmPendingIntent
            )
        } else {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                alarmPendingIntent
            )
        }
    }

    override fun cancel(todoId: Long) {
        if (todoId <= 0L) return
        val manager = alarmManager ?: return
        val intent = Intent(context, TodoAlarmReceiver::class.java).apply {
            action = TodoAlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            todoId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildAlarmPendingIntent(
        todoId: Long,
        title: String,
        categoryLabel: String
    ): PendingIntent {
        val intent = Intent(context, TodoAlarmReceiver::class.java).apply {
            action = TodoAlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(TodoAlarmReceiver.EXTRA_TODO_ID, todoId)
            putExtra(TodoAlarmReceiver.EXTRA_TODO_TITLE, title)
            putExtra(TodoAlarmReceiver.EXTRA_TODO_CATEGORY, categoryLabel)
        }
        return PendingIntent.getBroadcast(
            context,
            todoId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        fun canScheduleExactAlarms(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
            val manager = context.getSystemService(AlarmManager::class.java) ?: return false
            return manager.canScheduleExactAlarms()
        }
    }
}
