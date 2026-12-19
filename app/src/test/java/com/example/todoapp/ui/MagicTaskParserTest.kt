package com.example.todoapp.ui

import com.example.todoapp.data.Priority
import com.example.todoapp.data.RepeatInterval
import com.example.todoapp.data.TaskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MagicTaskParserTest {

    private fun fixedNow(): Long = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 19, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun parse_extractsTitleCategoryPriorityDateTimeAlarmAndRepeat() {
        val now = fixedNow()
        val parsed = MagicTaskParser.parse(
            "Gym workout tomorrow 7:30am !high #health every day",
            nowMillis = now
        )

        assertEquals("Gym workout", parsed.title)
        assertEquals(Priority.HIGH, parsed.priority)
        assertEquals(TaskCategory.HEALTH, parsed.category)
        assertEquals(RepeatInterval.DAILY, parsed.repeatInterval)
        assertTrue(parsed.hasDueTime)
        assertTrue(parsed.alarmEnabled)
        assertNotNull(parsed.dueDateMillis)

        val cal = Calendar.getInstance().apply { timeInMillis = parsed.dueDateMillis!! }
        assertEquals(20, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, cal.get(Calendar.MINUTE))
    }

    @Test
    fun parse_handlesRelativeMinutesAndNoAlarmFlag() {
        val now = fixedNow()
        val parsed = MagicTaskParser.parse("Check oven in 15 mins @noalarm", nowMillis = now)

        assertEquals("Check oven", parsed.title)
        assertTrue(parsed.hasDueTime)
        assertFalse(parsed.alarmEnabled)
        assertEquals(now + 15 * 60_000L, parsed.dueDateMillis)
    }

    @Test
    fun parse_plainTextDefaultsCleanly() {
        val parsed = MagicTaskParser.parse("Buy birthday card", nowMillis = fixedNow())

        assertEquals("Buy birthday card", parsed.title)
        assertEquals(Priority.MEDIUM, parsed.priority)
        assertEquals(TaskCategory.PERSONAL, parsed.category)
        assertEquals(RepeatInterval.NONE, parsed.repeatInterval)
        assertNull(parsed.dueDateMillis)
        assertFalse(parsed.alarmEnabled)
    }
}
