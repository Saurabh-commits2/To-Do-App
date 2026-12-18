package com.example.todoapp.alarm

import com.example.todoapp.data.TodoItem

/**
 * Contract for scheduling and canceling task alarm reminders.
 */
interface AlarmScheduler {
    fun schedule(item: TodoItem)
    fun scheduleAt(todoId: Long, title: String, categoryLabel: String, triggerAtMillis: Long)
    fun cancel(todoId: Long)
}
