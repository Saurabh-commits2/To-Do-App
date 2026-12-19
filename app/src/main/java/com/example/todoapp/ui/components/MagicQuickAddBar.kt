package com.example.todoapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.todoapp.data.Priority
import com.example.todoapp.data.RepeatInterval
import com.example.todoapp.ui.DateTimeUtils
import com.example.todoapp.ui.MagicTaskParser
import com.example.todoapp.ui.ParsedQuickTask

/**
 * Magic natural-language quick add input bar with real-time parsed preview chips.
 */
@Composable
fun MagicQuickAddBar(
    onAddParsedTask: (ParsedQuickTask) -> Unit,
    modifier: Modifier = Modifier
) {
    var input by rememberSaveable { mutableStateOf("") }
    var alarmOverride by remember { mutableStateOf<Boolean?>(null) }

    val parsed = remember(input) {
        MagicTaskParser.parse(input)
    }
    val effectiveAlarm = (alarmOverride ?: parsed.alarmEnabled) && parsed.dueDateMillis != null

    val submit: () -> Unit = {
        if (input.isNotBlank()) {
            onAddParsedTask(parsed.copy(alarmEnabled = effectiveAlarm))
            input = ""
            alarmOverride = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it
                alarmOverride = null
            },
            placeholder = {
                Text(
                    text = "Magic Add: \"Gym tomorrow 7am !high #health\"",
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Magic Quick Add",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (input.isNotBlank()) {
                    FilledIconButton(
                        onClick = submit,
                        shape = CircleShape,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Add quick task",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth()
        )

        AnimatedVisibility(visible = input.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val catColor = categoryColor(parsed.category)
                PreviewPill(
                    icon = categoryIcon(parsed.category),
                    label = parsed.category.label,
                    tint = catColor
                )

                if (parsed.priority != Priority.MEDIUM) {
                    PreviewPill(
                        icon = Icons.Rounded.Flag,
                        label = parsed.priority.label,
                        tint = if (parsed.priority == Priority.HIGH) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        }
                    )
                }

                parsed.dueDateMillis?.let { dueMillis ->
                    PreviewPill(
                        icon = Icons.Rounded.Schedule,
                        label = DateTimeUtils.formatDateTime(dueMillis, parsed.hasDueTime),
                        tint = MaterialTheme.colorScheme.primary
                    )

                    FilterChip(
                        selected = effectiveAlarm,
                        onClick = { alarmOverride = !effectiveAlarm },
                        leadingIcon = {
                            Icon(
                                imageVector = if (effectiveAlarm) {
                                    Icons.Rounded.AlarmOn
                                } else {
                                    Icons.Rounded.AlarmOff
                                },
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (effectiveAlarm) "Alarm ON" else "Alarm OFF",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }

                if (parsed.repeatInterval != RepeatInterval.NONE) {
                    PreviewPill(
                        icon = Icons.Rounded.Repeat,
                        label = parsed.repeatInterval.label,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}
