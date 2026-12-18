package com.example.todoapp.data

/**
 * Domain model representing a rich todo task with date/time, alarm reminder, category, repeat, and subtasks.
 */
data class TodoItem(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val priority: Priority = Priority.MEDIUM,
    val category: TaskCategory = TaskCategory.PERSONAL,
    val dueDateMillis: Long? = null,
    val hasDueTime: Boolean = false,
    val reminderEnabled: Boolean = false,
    val repeatInterval: RepeatInterval = RepeatInterval.NONE,
    val subtasks: List<Subtask> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
)
