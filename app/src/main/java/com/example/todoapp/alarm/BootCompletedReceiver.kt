package com.example.todoapp.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.todoapp.data.RoomTodoRepository
import com.example.todoapp.data.TodoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Re-schedules active task alarms after device reboot.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = TodoDatabase.getInstance(context).todoDao()
                val repository = RoomTodoRepository(dao)
                val scheduler = TodoAlarmScheduler(context)
                repository.getActiveReminders().forEach { item ->
                    scheduler.schedule(item)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
