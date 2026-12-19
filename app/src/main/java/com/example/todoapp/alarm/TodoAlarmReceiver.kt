package com.example.todoapp.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.todoapp.data.RepeatInterval
import com.example.todoapp.data.RoomTodoRepository
import com.example.todoapp.data.TodoDatabase
import com.example.todoapp.ui.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles scheduled task alarms as well as Cancel, Snooze, and Mark Done actions.
 */
class TodoAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val todoId = intent.getLongExtra(EXTRA_TODO_ID, -1L)
        val title = intent.getStringExtra(EXTRA_TODO_TITLE) ?: "Task reminder"
        val category = intent.getStringExtra(EXTRA_TODO_CATEGORY) ?: "TaskFlow"

        when (intent.action) {
            ACTION_TRIGGER_ALARM -> {
                val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                    putExtra(EXTRA_TODO_ID, todoId)
                    putExtra(EXTRA_TODO_TITLE, title)
                    putExtra(EXTRA_TODO_CATEGORY, category)
                }
                try {
                    ContextCompat.startForegroundService(context, serviceIntent)
                } catch (_: Exception) {
                    // Fallback: still attempt to show notification if OS blocks FGS start.
                    val fallback = NotificationHelper.buildRingingNotification(
                        context = context,
                        todoId = todoId,
                        title = title,
                        categoryLabel = category
                    )
                    try {
                        androidx.core.app.NotificationManagerCompat.from(context)
                            .notify(NotificationHelper.RINGING_NOTIFICATION_ID, fallback)
                    } catch (_: SecurityException) {
                        // Notification permission missing.
                    }
                }
            }

            ACTION_CANCEL_ALARM -> {
                AlarmRingingService.stop(context)
                NotificationHelper.cancelNotification(context, todoId)
            }

            ACTION_SNOZE_TASK -> {
                AlarmRingingService.stop(context)
                NotificationHelper.cancelNotification(context, todoId)
                val snoozeAt = System.currentTimeMillis() + SNOOZE_DURATION_MILLIS
                val effectiveId = if (todoId > 0L) todoId else TEST_ALARM_ID
                TodoAlarmScheduler(context).scheduleAt(effectiveId, title, category, snoozeAt)
            }

            ACTION_COMPLETE_TASK -> {
                AlarmRingingService.stop(context)
                NotificationHelper.cancelNotification(context, todoId)
                if (todoId <= 0L) return

                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val dao = TodoDatabase.getInstance(context).todoDao()
                        val repository = RoomTodoRepository(dao)
                        val scheduler = TodoAlarmScheduler(context)
                        val item = repository.getById(todoId) ?: return@launch

                        if (item.repeatInterval != RepeatInterval.NONE && item.dueDateMillis != null) {
                            val nextDue = DateTimeUtils.nextOccurrenceMillis(
                                item.dueDateMillis,
                                item.repeatInterval
                            )
                            val updated = item.copy(dueDateMillis = nextDue, isCompleted = false)
                            repository.upsertTodo(updated)
                            scheduler.schedule(updated)
                        } else {
                            repository.upsertTodo(item.copy(isCompleted = true))
                            scheduler.cancel(todoId)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.example.todoapp.action.TRIGGER_ALARM"
        const val ACTION_COMPLETE_TASK = "com.example.todoapp.action.COMPLETE_TASK"
        const val ACTION_SNOZE_TASK = "com.example.todoapp.action.SNOZE_TASK"
        const val ACTION_CANCEL_ALARM = "com.example.todoapp.action.CANCEL_ALARM"

        const val EXTRA_TODO_ID = "extra_todo_id"
        const val EXTRA_TODO_TITLE = "extra_todo_title"
        const val EXTRA_TODO_CATEGORY = "extra_todo_category"

        const val TEST_ALARM_ID = 999_001L
        private const val SNOOZE_DURATION_MILLIS = 10 * 60_000L
    }
}
