package com.example.todoapp.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todoapp.alarm.AlarmPopupScreen
import com.example.todoapp.alarm.AlarmStateHolder
import com.example.todoapp.alarm.NotificationHelper
import com.example.todoapp.alarm.TodoAlarmReceiver
import com.example.todoapp.alarm.TodoAlarmScheduler
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.TodoItem
import com.example.todoapp.ui.components.AddEditTodoSheet
import com.example.todoapp.ui.components.DashboardHeader
import com.example.todoapp.ui.components.MagicQuickAddBar
import com.example.todoapp.ui.components.TaskFlowHeroIllustration
import com.example.todoapp.ui.components.TaskFlowLogo
import com.example.todoapp.ui.components.TodoItemCard
import com.example.todoapp.ui.components.categoryColor
import com.example.todoapp.ui.components.categoryIcon
import kotlinx.coroutines.launch

/**
 * Main TaskFlow screen with branded header, Magic Quick Add, dashboard progress card, category filters, and alarm pop-up support.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    viewModel: TodoViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeAlarm by AlarmStateHolder.activeAlarm.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editingTodo by remember { mutableStateOf<TodoItem?>(null) }
    var isSheetOpen by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var dismissAlarmPermissionHint by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Enable notifications in Settings so task alarms can ring.")
            }
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TaskFlowLogo(size = 34.dp)
                        Column {
                            Text(
                                text = "TaskFlow",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${uiState.activeCount} active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.setSearchActive(!uiState.isSearchActive) }) {
                        Icon(
                            imageVector = if (uiState.isSearchActive) {
                                Icons.Rounded.Close
                            } else {
                                Icons.Rounded.Search
                            },
                            contentDescription = "Search tasks"
                        )
                    }

                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Sort tasks"
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            TodoSort.entries.forEach { sortOption ->
                                DropdownMenuItem(
                                    text = {
                                        val suffix = if (uiState.sort == sortOption) " ✓" else ""
                                        Text("${sortOption.label}$suffix")
                                    },
                                    onClick = {
                                        viewModel.setSort(sortOption)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options"
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Test Alarm (5s)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    requestNotificationPermission()
                                    TodoAlarmScheduler(context).scheduleAt(
                                        todoId = TodoAlarmReceiver.TEST_ALARM_ID,
                                        title = "Test TaskFlow Alarm",
                                        categoryLabel = "Demo",
                                        triggerAtMillis = System.currentTimeMillis() + 5_000L
                                    )
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Test alarm will ring in 5 seconds")
                                    }
                                }
                            )
                            if (uiState.completedCount > 0) {
                                DropdownMenuItem(
                                    text = { Text("Clear completed (${uiState.completedCount})") },
                                    onClick = {
                                        viewModel.clearCompleted()
                                        showOverflowMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingTodo = null
                    isSheetOpen = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                },
                text = { Text("New Task") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = uiState.isSearchActive) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    placeholder = { Text("Search tasks, notes, or subtasks") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            val needsExactAlarm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !TodoAlarmScheduler.canScheduleExactAlarms(context)
            val needsFullScreen = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                !NotificationHelper.canUseFullScreenIntent(context)

            if (uiState.activeAlarmsCount > 0 && (needsExactAlarm || needsFullScreen) && !dismissAlarmPermissionHint) {
                AlarmPermissionBanner(
                    message = if (needsExactAlarm) {
                        "Allow exact alarms for on-the-minute ringing"
                    } else {
                        "Allow full-screen alarms for lockscreen pop-ups"
                    },
                    onAllow = {
                        val action = if (needsExactAlarm) {
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                        } else {
                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT
                        }
                        val intent = Intent(action).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    },
                    onDismiss = { dismissAlarmPermissionHint = true }
                )
            }

            DashboardHeader(
                totalCount = uiState.totalCount,
                completedCount = uiState.completedCount,
                dueTodayCount = uiState.dueTodayCount,
                activeAlarmsCount = uiState.activeAlarmsCount,
                overdueCount = uiState.overdueCount,
                progressFraction = uiState.progressFraction
            )

            MagicQuickAddBar(
                onAddParsedTask = { parsed ->
                    if (parsed.alarmEnabled) {
                        requestNotificationPermission()
                    }
                    viewModel.saveParsedQuickTask(parsed)
                }
            )

            StatusSegmentedFilter(
                selectedFilter = uiState.filter,
                totalCount = uiState.totalCount,
                activeCount = uiState.activeCount,
                completedCount = uiState.completedCount,
                onSelectFilter = viewModel::setFilter
            )

            CategoryFilterRow(
                selectedCategory = uiState.selectedCategory,
                onSelectCategory = viewModel::setCategory
            )

            if (uiState.items.isEmpty()) {
                EmptyTodoState(
                    hasAnyTodos = uiState.totalCount > 0,
                    filter = uiState.filter,
                    hasSearch = uiState.searchQuery.isNotBlank() || uiState.selectedCategory != null
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = uiState.items,
                        key = { it.id }
                    ) { item ->
                        TodoItemCard(
                            item = item,
                            onToggleCompleted = { viewModel.toggleCompleted(item) },
                            onToggleSubtask = { subtaskId ->
                                viewModel.toggleSubtask(item, subtaskId)
                            },
                            onEdit = {
                                editingTodo = item
                                isSheetOpen = true
                            },
                            onDelete = {
                                viewModel.deleteTodo(item)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Deleted \"${item.title}\"",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.undoDelete()
                                    }
                                }
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    // Immediate full-screen pop-up inside the app whenever an alarm is actively ringing
    activeAlarm?.let { alarm ->
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            AlarmPopupScreen(
                title = alarm.title,
                categoryLabel = alarm.categoryLabel,
                startedAtMillis = alarm.startedAtMillis,
                canMarkDone = alarm.todoId > 0L && alarm.todoId != TodoAlarmReceiver.TEST_ALARM_ID,
                onMarkDone = {
                    context.sendBroadcast(
                        Intent(context, TodoAlarmReceiver::class.java).apply {
                            action = TodoAlarmReceiver.ACTION_COMPLETE_TASK
                            putExtra(TodoAlarmReceiver.EXTRA_TODO_ID, alarm.todoId)
                        }
                    )
                },
                onSnooze = {
                    context.sendBroadcast(
                        Intent(context, TodoAlarmReceiver::class.java).apply {
                            action = TodoAlarmReceiver.ACTION_SNOZE_TASK
                            putExtra(TodoAlarmReceiver.EXTRA_TODO_ID, alarm.todoId)
                            putExtra(TodoAlarmReceiver.EXTRA_TODO_TITLE, alarm.title)
                            putExtra(TodoAlarmReceiver.EXTRA_TODO_CATEGORY, alarm.categoryLabel)
                        }
                    )
                },
                onCancel = {
                    context.sendBroadcast(
                        Intent(context, TodoAlarmReceiver::class.java).apply {
                            action = TodoAlarmReceiver.ACTION_CANCEL_ALARM
                            putExtra(TodoAlarmReceiver.EXTRA_TODO_ID, alarm.todoId)
                        }
                    )
                }
            )
        }
    }

    if (isSheetOpen) {
        AddEditTodoSheet(
            existingTodo = editingTodo,
            onDismiss = { isSheetOpen = false },
            onRequestNotificationPermission = requestNotificationPermission,
            onSave = { title, description, priority, category, dueDateMillis, hasDueTime, reminderEnabled, repeatInterval, subtasks ->
                viewModel.saveTodo(
                    existing = editingTodo,
                    title = title,
                    description = description,
                    priority = priority,
                    category = category,
                    dueDateMillis = dueDateMillis,
                    hasDueTime = hasDueTime,
                    reminderEnabled = reminderEnabled,
                    repeatInterval = repeatInterval,
                    subtasks = subtasks
                )
                isSheetOpen = false
            }
        )
    }
}

@Composable
private fun AlarmPermissionBanner(
    message: String,
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onAllow) {
                Text("Allow")
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusSegmentedFilter(
    selectedFilter: TodoFilter,
    totalCount: Int,
    activeCount: Int,
    completedCount: Int,
    onSelectFilter: (TodoFilter) -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        TodoFilter.entries.forEachIndexed { index, filter ->
            val count = when (filter) {
                TodoFilter.ALL -> totalCount
                TodoFilter.ACTIVE -> activeCount
                TodoFilter.COMPLETED -> completedCount
            }
            SegmentedButton(
                selected = selectedFilter == filter,
                onClick = { onSelectFilter(filter) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = TodoFilter.entries.size
                )
            ) {
                Text("${filter.label} ($count)")
            }
        }
    }
}

@Composable
private fun CategoryFilterRow(
    selectedCategory: TaskCategory?,
    onSelectCategory: (TaskCategory?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
            label = { Text("All Categories") }
        )
        TaskCategory.entries.forEach { category ->
            val color = categoryColor(category)
            FilterChip(
                selected = selectedCategory == category,
                onClick = {
                    onSelectCategory(if (selectedCategory == category) null else category)
                },
                leadingIcon = {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(category.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = color.copy(alpha = 0.18f),
                    selectedLabelColor = color,
                    selectedLeadingIconColor = color
                )
            )
        }
    }
}

@Composable
private fun EmptyTodoState(
    hasAnyTodos: Boolean,
    filter: TodoFilter,
    hasSearch: Boolean
) {
    val (headline, body) = when {
        hasSearch -> "No matching tasks" to "Try a different search term or category."
        !hasAnyTodos -> "Welcome to TaskFlow" to "Try Magic Add above or tap + New Task to schedule an alarm."
        filter == TodoFilter.ACTIVE -> "You're all caught up!" to "Every active task has been completed."
        filter == TodoFilter.COMPLETED -> "No completed tasks yet" to "Check off tasks to track your progress."
        else -> "No tasks" to "Tap + New Task to add a task."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TaskFlowHeroIllustration()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = headline,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
