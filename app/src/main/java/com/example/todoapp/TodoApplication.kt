package com.example.todoapp

import android.app.Application
import com.example.todoapp.data.RoomTodoRepository
import com.example.todoapp.data.TodoDatabase
import com.example.todoapp.data.TodoRepository

/**
 * Application entry point holding the shared repository dependency.
 */
class TodoApplication : Application() {
    val repository: TodoRepository by lazy {
        val database = TodoDatabase.getInstance(this)
        RoomTodoRepository(database.todoDao())
    }
}
