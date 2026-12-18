package com.example.todoapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

/**
 * Room database entity for storing todo items locally.
 */
@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val description: String,
    val isCompleted: Boolean,
    val priority: Priority,
    val dueDateMillis: Long?,
    val createdAtMillis: Long
) {
    fun toDomain(): TodoItem = TodoItem(
        id = id,
        title = title,
        description = description,
        isCompleted = isCompleted,
        priority = priority,
        dueDateMillis = dueDateMillis,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(item: TodoItem): TodoEntity = TodoEntity(
            id = item.id,
            title = item.title,
            description = item.description,
            isCompleted = item.isCompleted,
            priority = item.priority,
            dueDateMillis = item.dueDateMillis,
            createdAtMillis = item.createdAtMillis
        )
    }
}

class TodoConverters {
    @TypeConverter
    fun fromPriority(priority: Priority): String = priority.name

    @TypeConverter
    fun toPriority(value: String): Priority =
        Priority.entries.firstOrNull { it.name == value } ?: Priority.MEDIUM
}
