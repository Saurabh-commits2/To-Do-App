package com.example.todoapp.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.todoapp.data.Priority
import com.example.todoapp.data.RepeatInterval
import com.example.todoapp.data.Subtask
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.TodoItem
import com.example.todoapp.ui.DateTimeUtils
import java.util.UUID

/**
 * Full-featured modal bottom sheet for creating or editing a task with date, time, alarm, repeat, category, and subtasks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTodoSheet(
    existingTodo: TodoItem?,
    onDismiss: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSave: (
        title: String,
        description: String,
        priority: Priority,
        category: TaskCategory,
        dueDateMillis: Long?,
        hasDueTime: Boolean,
        reminderEnabled: Boolean,
        repeatInterval: RepeatInterval,
        subtasks: List<Subtask>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by rememberSaveable(existingTodo?.id) {
        mutableStateOf(existingTodo?.title.orEmpty())
    }
    var description by rememberSaveable(existingTodo?.id) {
        mutableStateOf(existingTodo?.description.orEmpty())
    }
    var priority by rememberSaveable(existingTodo?.id) {
        mutableStateOf(existingTodo?.priority ?: Priority.MEDIUM)
    }
    var category by rememberSaveable(existingTodo?.id) {
        mutableStateOf(existingTodo?.category ?: TaskCategory.PERSONAL)
    }
    var dueDateMillis by rememberSaveable(existingTodo?.id) {
        mutableStateOf(existingTodo?.dueDateMillis)
    }
    var hasDueTime by rememberSaveable(existingTodo?.id) {
        mutableStateOf(existingTodo?.hasDueTime ?: false)
    }
    var reminderEnabled by rememberSaveable(existingTodo?.id) {
        mutableStateOf(existingTodo?.reminderEnabled ?: false)
    }
    var repeatInterval by rememberSaveable(existingTodo?.id) {
        mutableStateOf(existingTodo?.repeatInterval ?: RepeatInterval.NONE)
    }

    val subtasks = remember(existingTodo?.id) {
        mutableStateListOf<Subtask>().apply {
            existingTodo?.subtasks?.let { addAll(it) }
        }
    }
    var newSubtaskTitle by remember { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TaskFlowLogo(size = 28.dp)
                Text(
                    text = if (existingTodo == null) "Create Task" else "Edit Task",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                placeholder = { Text("What needs to get done?") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Add context, links, or details") },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick Schedule Presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Schedule Date & Time",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            dueDateMillis = DateTimeUtils.presetTodayEveningMillis()
                            hasDueTime = true
                        },
                        label = { Text("Today Evening") }
                    )
                    AssistChip(
                        onClick = {
                            dueDateMillis = DateTimeUtils.presetTomorrowMorningMillis()
                            hasDueTime = true
                        },
                        label = { Text("Tomorrow 9 AM") }
                    )
                    AssistChip(
                        onClick = {
                            dueDateMillis = DateTimeUtils.presetWeekendMorningMillis()
                            hasDueTime = true
                        },
                        label = { Text("Weekend") }
                    )
                    if (dueDateMillis != null) {
                        AssistChip(
                            onClick = {
                                dueDateMillis = null
                                hasDueTime = false
                                reminderEnabled = false
                            },
                            label = { Text("Clear") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Event,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = dueDateMillis?.let { DateTimeUtils.formatDateOnly(it) } ?: "Pick Date"
                        )
                    }

                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasDueTime && dueDateMillis != null) {
                                val (h, m) = DateTimeUtils.extractLocalTimeParts(dueDateMillis!!)
                                DateTimeUtils.formatTimeOnly(h, m)
                            } else {
                                "Pick Time"
                            }
                        )
                    }
                }
            }

            // Alarm Reminder Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (reminderEnabled) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (reminderEnabled) {
                                Icons.Rounded.AlarmOn
                            } else {
                                Icons.Rounded.Alarm
                            },
                            contentDescription = null,
                            tint = if (reminderEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Alarm Reminder",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = when {
                                    reminderEnabled && dueDateMillis != null ->
                                        "Rings at ${DateTimeUtils.formatDateTime(dueDateMillis!!, hasDueTime)}"
                                    else -> "Set date & time to trigger an alarm"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                onRequestNotificationPermission()
                                if (dueDateMillis == null) {
                                    dueDateMillis = DateTimeUtils.presetTodayEveningMillis()
                                    hasDueTime = true
                                } else if (!hasDueTime) {
                                    val (y, m, d) = DateTimeUtils.extractUtcDateParts(
                                        DateTimeUtils.localMillisToUtcDatePickerMillis(dueDateMillis!!)
                                    )
                                    dueDateMillis = DateTimeUtils.combineLocalDateTime(y, m, d, 9, 0)
                                    hasDueTime = true
                                }
                            }
                            reminderEnabled = enabled
                        }
                    )
                }
            }

            // Repeat Interval
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Repeat",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepeatInterval.entries.forEach { interval ->
                        FilterChip(
                            selected = repeatInterval == interval,
                            onClick = { repeatInterval = interval },
                            label = { Text(interval.label) }
                        )
                    }
                }
            }

            // Category Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskCategory.entries.forEach { cat ->
                        val catColor = categoryColor(cat)
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIcon(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = catColor.copy(alpha = 0.18f),
                                selectedLabelColor = catColor,
                                selectedLeadingIconColor = catColor
                            )
                        )
                    }
                }
            }

            // Priority Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { option ->
                        FilterChip(
                            selected = priority == option,
                            onClick = { priority = option },
                            label = { Text(option.label) }
                        )
                    }
                }
            }

            // Subtasks Checklist Builder
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Checklist Subtasks",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newSubtaskTitle,
                        onValueChange = { newSubtaskTitle = it },
                        placeholder = { Text("Add a step...") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val trimmed = newSubtaskTitle.trim()
                            if (trimmed.isNotEmpty()) {
                                subtasks.add(
                                    Subtask(
                                        id = UUID.randomUUID().toString(),
                                        title = trimmed
                                    )
                                )
                                newSubtaskTitle = ""
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add subtask"
                        )
                    }
                }

                subtasks.forEachIndexed { index, subtask ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "• ${subtask.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { subtasks.removeAt(index) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove subtask",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val pendingSubtask = newSubtaskTitle.trim()
                        val finalSubtasks = if (pendingSubtask.isNotEmpty()) {
                            subtasks + Subtask(
                                id = UUID.randomUUID().toString(),
                                title = pendingSubtask
                            )
                        } else {
                            subtasks.toList()
                        }
                        onSave(
                            title,
                            description,
                            priority,
                            category,
                            dueDateMillis,
                            hasDueTime,
                            reminderEnabled,
                            repeatInterval,
                            finalSubtasks
                        )
                    },
                    enabled = title.trim().isNotEmpty()
                ) {
                    Text(if (existingTodo == null) "Add Task" else "Save Changes")
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDateMillis?.let {
                DateTimeUtils.localMillisToUtcDatePickerMillis(it)
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val (year, month, day) = DateTimeUtils.extractUtcDateParts(utcMillis)
                            val (hour, minute) = if (hasDueTime && dueDateMillis != null) {
                                DateTimeUtils.extractLocalTimeParts(dueDateMillis!!)
                            } else {
                                9 to 0
                            }
                            dueDateMillis = DateTimeUtils.combineLocalDateTime(
                                year = year,
                                month = month,
                                day = day,
                                hourOfDay = hour,
                                minute = minute
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val (initialHour, initialMinute) = if (hasDueTime && dueDateMillis != null) {
            DateTimeUtils.extractLocalTimeParts(dueDateMillis!!)
        } else {
            9 to 0
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val baseLocal = dueDateMillis ?: System.currentTimeMillis()
                        val utcBase = DateTimeUtils.localMillisToUtcDatePickerMillis(baseLocal)
                        val (year, month, day) = DateTimeUtils.extractUtcDateParts(utcBase)
                        dueDateMillis = DateTimeUtils.combineLocalDateTime(
                            year = year,
                            month = month,
                            day = day,
                            hourOfDay = timePickerState.hour,
                            minute = timePickerState.minute
                        )
                        hasDueTime = true
                        showTimePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
