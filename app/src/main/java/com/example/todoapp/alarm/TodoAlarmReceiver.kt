package com.example.todoapp.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.todoapp.data.RepeatInterval
import com.example.todoapp.data.RoomTodoRepository
import com.example.todoapp.data.TodoDatabase
import com.example.todoapp.ui.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles scheduled task alarms as well as Mark Done and Snooze notification actions.
 */
class TodoAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val todoId = intent.getLongExtra(EXTRA_TODO_ID, -1L)
        if (todoId <= 0L) return

        when (intent.action) {
            ACTION_TRIGGER_ALARM -> {
                val title = intent.getStringExtra(EXTRA_TODO_TITLE) ?: "Task reminder"
                val category = intent.getStringExtra(EXTRA_TODO_CATEGORY) ?: "TaskFlow"
                NotificationHelper.showAlarmNotification(context, todoId, title, category)
            }

            ACTION_SNOZE_TASK -> {
                NotificationHelper.cancelNotification(context, todoId)
                val title = intent.getStringExtra(EXTRA_TODO_TITLE) ?: "Task reminder"
                val category = intent.getStringExtra(EXTRA_TODO_CATEGORY) ?: "TaskFlow"
                val snoozeAt = System.currentTimeMillis() + SNOOZE_DURATION_MILLIS
                TodoAlarmScheduler(context).scheduleAt(todoId, title, category, snoozeAt)
            }

            ACTION_COMPLETE_TASK -> {
                NotificationHelper.cancelNotification(context, todoId)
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
        const val ACTION_SNOZE_TASK = "com.example.todoapp.action.SNOOZE_TASK"

        const val EXTRA_TODO_ID = "extra_todo_id"
        const val EXTRA_TODO_TITLE = "extra_todo_title"
        const val EXTRA_TODO_CATEGORY = "extra_todo_category"

        private const val SNOOZE_DURATION_MILLIS = 10 * 60_000L
    }
}
