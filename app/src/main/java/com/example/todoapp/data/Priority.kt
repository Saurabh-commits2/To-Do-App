package com.example.todoapp.data

/**
 * Priority level assigned to a todo task.
 */
enum class Priority(val label: String, val sortWeight: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1)
}

/**
 * Category tags for organizing tasks visually.
 */
enum class TaskCategory(val label: String, val colorHex: Long) {
    PERSONAL("Personal", 0xFF5C6BC0),
    WORK("Work", 0xFF00897B),
    SHOPPING("Shopping", 0xFFEF6C00),
    HEALTH("Health", 0xFFE53935),
    STUDY("Study", 0xFF8E24AA),
    FINANCE("Finance", 0xFF2E7D32)
}

/**
 * Recurrence interval for repeating tasks and reminders.
 */
enum class RepeatInterval(val label: String) {
    NONE("No repeat"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

/**
 * Checklist subtask nested inside a todo item.
 */
data class Subtask(
    val id: String,
    val title: String,
    val isDone: Boolean = false
)
