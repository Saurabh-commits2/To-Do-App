package com.example.todoapp.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Date formatting and overdue helpers compatible with Material 3 DatePicker UTC millis.
 */
object DateUtils {
    private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

    fun formatUtcDate(millis: Long): String {
        val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply {
            timeZone = utcTimeZone
        }
        return formatter.format(Date(millis))
    }

    fun isOverdue(dueDateMillis: Long, isCompleted: Boolean): Boolean {
        if (isCompleted) return false
        return dueDateMillis < todayUtcMidnightMillis()
    }

    fun isDueToday(dueDateMillis: Long): Boolean =
        dueDateMillis == todayUtcMidnightMillis()

    private fun todayUtcMidnightMillis(): Long {
        val local = Calendar.getInstance()
        val utc = Calendar.getInstance(utcTimeZone).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH)
            )
        }
        return utc.timeInMillis
    }
}
