package com.example.todoapp.data

/**
 * Domain model representing a single todo task.
 */
data class TodoItem(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val priority: Priority = Priority.MEDIUM,
    val dueDateMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
