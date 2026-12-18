package com.example.todoapp.ui

import com.example.todoapp.data.RepeatInterval
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Local date/time helpers for combining Material 3 DatePicker UTC dates with local TimePicker times.
 */
object DateTimeUtils {
    private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

    fun extractUtcDateParts(utcMillis: Long): Triple<Int, Int, Int> {
        val utc = Calendar.getInstance(utcTimeZone).apply { timeInMillis = utcMillis }
        return Triple(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun localMillisToUtcDatePickerMillis(localMillis: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = localMillis }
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

    fun extractLocalTimeParts(localMillis: Long): Pair<Int, Int> {
        val local = Calendar.getInstance().apply { timeInMillis = localMillis }
        return local.get(Calendar.HOUR_OF_DAY) to local.get(Calendar.MINUTE)
    }

    fun combineLocalDateTime(
        year: Int,
        month: Int,
        day: Int,
        hourOfDay: Int,
        minute: Int
    ): Long {
        val local = Calendar.getInstance().apply {
            clear()
            set(year, month, day, hourOfDay, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return local.timeInMillis
    }

    fun formatDateOnly(localMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = localMillis }
        return when {
            isSameDay(cal, Calendar.getInstance()) -> "Today"
            isSameDay(cal, Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }) -> "Tomorrow"
            else -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(localMillis))
        }
    }

    fun formatTimeOnly(hourOfDay: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
        }
        return DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(cal.time)
    }

    fun formatDateTime(localMillis: Long, hasDueTime: Boolean): String {
        val dateText = formatDateOnly(localMillis)
        if (!hasDueTime) return dateText
        val (hour, minute) = extractLocalTimeParts(localMillis)
        return "$dateText · ${formatTimeOnly(hour, minute)}"
    }

    fun isDueToday(localMillis: Long): Boolean {
        val target = Calendar.getInstance().apply { timeInMillis = localMillis }
        return isSameDay(target, Calendar.getInstance())
    }

    fun isOverdue(localMillis: Long, hasDueTime: Boolean, isCompleted: Boolean): Boolean {
        if (isCompleted) return false
        return if (hasDueTime) {
            localMillis < System.currentTimeMillis()
        } else {
            val todayStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            localMillis < todayStart
        }
    }

    fun nextOccurrenceMillis(currentMillis: Long, repeatInterval: RepeatInterval): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        when (repeatInterval) {
            RepeatInterval.NONE -> Unit
            RepeatInterval.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RepeatInterval.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            RepeatInterval.MONTHLY -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun presetTodayEveningMillis(): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            target.timeInMillis = now.timeInMillis
            target.add(Calendar.HOUR_OF_DAY, 1)
            target.set(Calendar.MINUTE, 0)
            target.set(Calendar.SECOND, 0)
            target.set(Calendar.MILLISECOND, 0)
        }
        return target.timeInMillis
    }

    fun presetTomorrowMorningMillis(): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun presetWeekendMorningMillis(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val day = cal.get(Calendar.DAY_OF_WEEK)
        val daysUntilSaturday = (Calendar.SATURDAY - day + 7) % 7
        cal.add(Calendar.DAY_OF_YEAR, if (daysUntilSaturday == 0) 7 else daysUntilSaturday)
        return cal.timeInMillis
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}
