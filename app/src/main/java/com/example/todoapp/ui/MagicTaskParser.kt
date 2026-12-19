package com.example.todoapp.ui

import com.example.todoapp.data.Priority
import com.example.todoapp.data.RepeatInterval
import com.example.todoapp.data.TaskCategory
import java.util.Calendar
import java.util.Locale

/**
 * Result of parsing a natural-language task string into structured fields.
 */
data class ParsedQuickTask(
    val title: String,
    val priority: Priority = Priority.MEDIUM,
    val category: TaskCategory = TaskCategory.PERSONAL,
    val dueDateMillis: Long? = null,
    val hasDueTime: Boolean = false,
    val alarmEnabled: Boolean = false,
    val repeatInterval: RepeatInterval = RepeatInterval.NONE
)

/**
 * Offline natural-language parser supporting #category, !priority, dates, times, relative durations, repeat, and @alarm.
 */
object MagicTaskParser {

    private val categoryAliases = mapOf(
        "personal" to TaskCategory.PERSONAL,
        "home" to TaskCategory.PERSONAL,
        "work" to TaskCategory.WORK,
        "office" to TaskCategory.WORK,
        "job" to TaskCategory.WORK,
        "shopping" to TaskCategory.SHOPPING,
        "shop" to TaskCategory.SHOPPING,
        "buy" to TaskCategory.SHOPPING,
        "groceries" to TaskCategory.SHOPPING,
        "health" to TaskCategory.HEALTH,
        "gym" to TaskCategory.HEALTH,
        "fitness" to TaskCategory.HEALTH,
        "med" to TaskCategory.HEALTH,
        "study" to TaskCategory.STUDY,
        "school" to TaskCategory.STUDY,
        "learn" to TaskCategory.STUDY,
        "finance" to TaskCategory.FINANCE,
        "money" to TaskCategory.FINANCE,
        "bills" to TaskCategory.FINANCE,
        "bill" to TaskCategory.FINANCE
    )

    private val weekdayAliases = mapOf(
        "sunday" to Calendar.SUNDAY,
        "sun" to Calendar.SUNDAY,
        "monday" to Calendar.MONDAY,
        "mon" to Calendar.MONDAY,
        "tuesday" to Calendar.TUESDAY,
        "tue" to Calendar.TUESDAY,
        "tues" to Calendar.TUESDAY,
        "wednesday" to Calendar.WEDNESDAY,
        "wed" to Calendar.WEDNESDAY,
        "thursday" to Calendar.THURSDAY,
        "thu" to Calendar.THURSDAY,
        "thurs" to Calendar.THURSDAY,
        "friday" to Calendar.FRIDAY,
        "fri" to Calendar.FRIDAY,
        "saturday" to Calendar.SATURDAY,
        "sat" to Calendar.SATURDAY
    )

    fun parse(rawInput: String, nowMillis: Long = System.currentTimeMillis()): ParsedQuickTask {
        var working = rawInput.trim()
        if (working.isEmpty()) return ParsedQuickTask(title = "")

        var priority = Priority.MEDIUM
        var category = TaskCategory.PERSONAL
        var repeatInterval = RepeatInterval.NONE
        var explicitAlarmRequested = false
        var explicitAlarmDisabled = false

        var parsedDateCal: Calendar? = null
        var parsedHour: Int? = null
        var parsedMinute: Int? = null
        var relativeTargetMillis: Long? = null

        // 1. Category tags (#work, #health, etc.)
        val hashtagRegex = Regex("""(?i)(?:^|\s)#([a-z]+)""")
        working = hashtagRegex.replace(working) { match ->
            val tag = match.groupValues[1].lowercase(Locale.US)
            val matched = categoryAliases[tag]
            if (matched != null) {
                category = matched
                ""
            } else {
                match.value
            }
        }

        // 2. Priority tokens (!high, !medium, !low, !!!, !!)
        val priorityRegex = Regex("""(?i)(?:^|\s)(!high|!urgent|!medium|!med|!low|!!!|!!)""")
        working = priorityRegex.replace(working) { match ->
            when (match.groupValues[1].lowercase(Locale.US)) {
                "!high", "!urgent", "!!!" -> priority = Priority.HIGH
                "!medium", "!med", "!!" -> priority = Priority.MEDIUM
                "!low" -> priority = Priority.LOW
            }
            ""
        }

        // 3. Alarm tokens (@alarm, @noalarm, remind me)
        val alarmRegex = Regex("""(?i)(?:^|\s)(@alarm|@noalarm|\balarm\b|\bremind me\b)""")
        working = alarmRegex.replace(working) { match ->
            val token = match.groupValues[1].lowercase(Locale.US)
            if (token == "@noalarm") {
                explicitAlarmDisabled = true
            } else {
                explicitAlarmRequested = true
            }
            ""
        }

        // 4. Repeat tokens (every day / daily / every week / weekly / every month / monthly)
        val repeatRegex = Regex("""(?i)(?:^|\s)(every\s+day|daily|every\s+week|weekly|every\s+month|monthly)\b""")
        working = repeatRegex.replace(working) { match ->
            val token = match.groupValues[1].lowercase(Locale.US).replace(Regex("""\s+"""), " ")
            repeatInterval = when (token) {
                "every day", "daily" -> RepeatInterval.DAILY
                "every week", "weekly" -> RepeatInterval.WEEKLY
                "every month", "monthly" -> RepeatInterval.MONTHLY
                else -> repeatInterval
            }
            ""
        }

        // 5. Relative durations ("in 15 mins", "in 2 hours", "in 3 days")
        val relativeRegex = Regex("""(?i)(?:^|\s)in\s+(\d+)\s*(min|mins|minute|minutes|m|hr|hrs|hour|hours|h|day|days|d)\b""")
        working = relativeRegex.replace(working) { match ->
            val amount = match.groupValues[1].toIntOrNull() ?: return@replace match.value
            val unit = match.groupValues[2].lowercase(Locale.US)
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            when {
                unit.startsWith("m") -> {
                    cal.add(Calendar.MINUTE, amount)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    relativeTargetMillis = cal.timeInMillis
                }
                unit.startsWith("h") -> {
                    cal.add(Calendar.HOUR_OF_DAY, amount)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    relativeTargetMillis = cal.timeInMillis
                }
                unit.startsWith("d") -> {
                    cal.add(Calendar.DAY_OF_YEAR, amount)
                    parsedDateCal = cal
                }
            }
            ""
        }

        // 6. Date keywords (today, tomorrow, tmr, weekend, weekday names)
        val dateKeywordRegex = Regex(
            """(?i)(?:^|\s)(?:on\s+)?(today|tomorrow|tmr|weekend|sunday|sun|monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thu|friday|fri|saturday|sat)\b"""
        )
        working = dateKeywordRegex.replace(working) { match ->
            val token = match.groupValues[1].lowercase(Locale.US)
            val base = Calendar.getInstance().apply { timeInMillis = nowMillis }
            when (token) {
                "today" -> parsedDateCal = base
                "tomorrow", "tmr" -> {
                    base.add(Calendar.DAY_OF_YEAR, 1)
                    parsedDateCal = base
                }
                "weekend" -> {
                    val dow = base.get(Calendar.DAY_OF_WEEK)
                    val delta = (Calendar.SATURDAY - dow + 7) % 7
                    base.add(Calendar.DAY_OF_YEAR, if (delta == 0) 7 else delta)
                    parsedDateCal = base
                }
                else -> {
                    val targetDow = weekdayAliases[token]
                    if (targetDow != null) {
                        val currentDow = base.get(Calendar.DAY_OF_WEEK)
                        val delta = (targetDow - currentDow + 7) % 7
                        base.add(Calendar.DAY_OF_YEAR, if (delta == 0) 7 else delta)
                        parsedDateCal = base
                    }
                }
            }
            ""
        }

        // 7. Explicit times ("at 6:30 pm", "7am", "18:45", "noon", "evening", "morning")
        val time12Regex = Regex("""(?i)(?:^|\s)(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b""")
        working = time12Regex.replace(working) { match ->
            val rawHour = match.groupValues[1].toIntOrNull() ?: return@replace match.value
            val min = match.groupValues[2].toIntOrNull() ?: 0
            val amPm = match.groupValues[3].lowercase(Locale.US)
            if (rawHour !in 1..12 || min !in 0..59) return@replace match.value
            val hour24 = when {
                amPm == "am" && rawHour == 12 -> 0
                amPm == "pm" && rawHour != 12 -> rawHour + 12
                else -> rawHour
            }
            parsedHour = hour24
            parsedMinute = min
            ""
        }

        if (parsedHour == null) {
            val time24Regex = Regex("""(?i)(?:^|\s)(?:at\s+)?([01]?\d|2[0-3]):([0-5]\d)\b""")
            working = time24Regex.replace(working) { match ->
                parsedHour = match.groupValues[1].toInt()
                parsedMinute = match.groupValues[2].toInt()
                ""
            }
        }

        if (parsedHour == null) {
            val namedTimeRegex = Regex("""(?i)(?:^|\s)(?:at\s+|this\s+)?(morning|afternoon|evening|night|noon)\b""")
            working = namedTimeRegex.replace(working) { match ->
                when (match.groupValues[1].lowercase(Locale.US)) {
                    "morning" -> { parsedHour = 9; parsedMinute = 0 }
                    "noon" -> { parsedHour = 12; parsedMinute = 0 }
                    "afternoon" -> { parsedHour = 14; parsedMinute = 0 }
                    "evening" -> { parsedHour = 18; parsedMinute = 0 }
                    "night" -> { parsedHour = 21; parsedMinute = 0 }
                }
                ""
            }
        }

        val hasTime = relativeTargetMillis != null || parsedHour != null

        val finalDueMillis: Long? = when {
            relativeTargetMillis != null -> relativeTargetMillis
            parsedDateCal != null || parsedHour != null -> {
                val cal = parsedDateCal ?: Calendar.getInstance().apply { timeInMillis = nowMillis }
                val hour = parsedHour ?: 9
                val minute = parsedMinute ?: 0
                cal.set(Calendar.HOUR_OF_DAY, hour)
                cal.set(Calendar.MINUTE, minute)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)

                // If user only specified a time (no explicit date) and that time already passed today, move to tomorrow
                if (parsedDateCal == null && parsedHour != null && cal.timeInMillis <= nowMillis) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                cal.timeInMillis
            }
            explicitAlarmRequested -> {
                Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.HOUR_OF_DAY, 1)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            else -> null
        }

        val alarmEnabled = !explicitAlarmDisabled && (explicitAlarmRequested || (hasTime && finalDueMillis != null))

        val cleanTitle = working
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifEmpty { rawInput.trim() }

        return ParsedQuickTask(
            title = cleanTitle,
            priority = priority,
            category = category,
            dueDateMillis = finalDueMillis,
            hasDueTime = hasTime || explicitAlarmRequested,
            alarmEnabled = alarmEnabled,
            repeatInterval = repeatInterval
        )
    }
}
