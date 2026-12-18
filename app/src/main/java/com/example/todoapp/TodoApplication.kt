package com.example.todoapp

import android.app.Application
import com.example.todoapp.alarm.AlarmScheduler
import com.example.todoapp.alarm.NotificationHelper
import com.example.todoapp.alarm.TodoAlarmScheduler
import com.example.todoapp.data.RoomTodoRepository
import com.example.todoapp.data.TodoDatabase
import com.example.todoapp.data.TodoRepository

/**
 * Application entry point holding shared persistence and alarm scheduling dependencies.
 */
class TodoApplication : Application() {
    val repository: TodoRepository by lazy {
        val database = TodoDatabase.getInstance(this)
        RoomTodoRepository(database.todoDao())
    }

    val alarmScheduler: AlarmScheduler by lazy {
        TodoAlarmScheduler(this)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
    }
}
