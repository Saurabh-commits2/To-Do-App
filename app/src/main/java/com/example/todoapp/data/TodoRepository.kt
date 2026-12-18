package com.example.todoapp.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Abstraction over todo persistence so ViewModel logic can be unit-tested cleanly.
 */
interface TodoRepository {
    fun observeTodos(): Flow<List<TodoItem>>
    suspend fun getById(id: Long): TodoItem?
    suspend fun getActiveReminders(): List<TodoItem>
    suspend fun upsertTodo(item: TodoItem): Long
    suspend fun deleteTodo(item: TodoItem)
    suspend fun clearCompleted(): List<TodoItem>
}

/**
 * Room-backed implementation of [TodoRepository].
 */
class RoomTodoRepository(
    private val dao: TodoDao
) : TodoRepository {

    override fun observeTodos(): Flow<List<TodoItem>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getById(id: Long): TodoItem? =
        dao.getById(id)?.toDomain()

    override suspend fun getActiveReminders(): List<TodoItem> =
        dao.getActiveReminders().map { it.toDomain() }

    override suspend fun upsertTodo(item: TodoItem): Long {
        val entity = TodoEntity.fromDomain(item)
        return if (item.id == 0L) {
            dao.insert(entity)
        } else {
            dao.update(entity)
            item.id
        }
    }

    override suspend fun deleteTodo(item: TodoItem) {
        dao.delete(TodoEntity.fromDomain(item))
    }

    override suspend fun clearCompleted(): List<TodoItem> {
        dao.deleteCompleted()
        return emptyList()
    }
}
