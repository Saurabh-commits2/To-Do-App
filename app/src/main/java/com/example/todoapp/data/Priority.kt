package com.example.todoapp.data

/**
 * Priority level assigned to a todo task.
 */
enum class Priority(val label: String, val sortWeight: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1)
}
