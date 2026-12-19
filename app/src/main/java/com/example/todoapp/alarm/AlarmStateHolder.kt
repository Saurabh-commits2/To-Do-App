package com.example.todoapp.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Represents an alarm that is currently ringing.
 */
data class ActiveAlarm(
    val todoId: Long,
    val title: String,
    val categoryLabel: String,
    val startedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Process-wide holder for tracking the currently ringing alarm so UI pop-ups stay synchronized.
 */
object AlarmStateHolder {
    private val _activeAlarm = MutableStateFlow<ActiveAlarm?>(null)
    val activeAlarm: StateFlow<ActiveAlarm?> = _activeAlarm.asStateFlow()

    fun setRinging(alarm: ActiveAlarm) {
        _activeAlarm.value = alarm
    }

    fun clear() {
        _activeAlarm.value = null
    }
}
