package com.example.todoapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import org.json.JSONArray
import org.json.JSONObject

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
    val category: TaskCategory,
    val dueDateMillis: Long?,
    val hasDueTime: Boolean,
    val reminderEnabled: Boolean,
    val repeatInterval: RepeatInterval,
    val subtasks: List<Subtask>,
    val createdAtMillis: Long
) {
    fun toDomain(): TodoItem = TodoItem(
        id = id,
        title = title,
        description = description,
        isCompleted = isCompleted,
        priority = priority,
        category = category,
        dueDateMillis = dueDateMillis,
        hasDueTime = hasDueTime,
        reminderEnabled = reminderEnabled,
        repeatInterval = repeatInterval,
        subtasks = subtasks,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(item: TodoItem): TodoEntity = TodoEntity(
            id = item.id,
            title = item.title,
            description = item.description,
            isCompleted = item.isCompleted,
            priority = item.priority,
            category = item.category,
            dueDateMillis = item.dueDateMillis,
            hasDueTime = item.hasDueTime,
            reminderEnabled = item.reminderEnabled,
            repeatInterval = item.repeatInterval,
            subtasks = item.subtasks,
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

    @TypeConverter
    fun fromCategory(category: TaskCategory): String = category.name

    @TypeConverter
    fun toCategory(value: String): TaskCategory =
        TaskCategory.entries.firstOrNull { it.name == value } ?: TaskCategory.PERSONAL

    @TypeConverter
    fun fromRepeatInterval(interval: RepeatInterval): String = interval.name

    @TypeConverter
    fun toRepeatInterval(value: String): RepeatInterval =
        RepeatInterval.entries.firstOrNull { it.name == value } ?: RepeatInterval.NONE

    @TypeConverter
    fun fromSubtasks(subtasks: List<Subtask>): String {
        val array = JSONArray()
        subtasks.forEach { subtask ->
            val obj = JSONObject().apply {
                put("id", subtask.id)
                put("title", subtask.title)
                put("isDone", subtask.isDone)
            }
            array.put(obj)
        }
        return array.toString()
    }

    @TypeConverter
    fun toSubtasks(raw: String): List<Subtask> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        Subtask(
                            id = obj.optString("id", i.toString()),
                            title = obj.optString("title", ""),
                            isDone = obj.optBoolean("isDone", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
