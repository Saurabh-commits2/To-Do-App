package com.example.todoapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.todoapp.alarm.AlarmScheduler
import com.example.todoapp.data.Priority
import com.example.todoapp.data.RepeatInterval
import com.example.todoapp.data.Subtask
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.TodoItem
import com.example.todoapp.data.TodoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TodoFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    COMPLETED("Done")
}

enum class TodoSort(val label: String) {
    SMART("Smart"),
    PRIORITY("Priority"),
    DUE_DATE("Due date")
}

data class TodoUiState(
    val items: List<TodoItem> = emptyList(),
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val dueTodayCount: Int = 0,
    val overdueCount: Int = 0,
    val activeAlarmsCount: Int = 0,
    val progressFraction: Float = 0f,
    val filter: TodoFilter = TodoFilter.ALL,
    val selectedCategory: TaskCategory? = null,
    val sort: TodoSort = TodoSort.SMART,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false
)

/**
 * Coordinates todo list filtering, sorting, searching, subtasks, and alarm scheduling.
 */
class TodoViewModel(
    private val repository: TodoRepository,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    private val filterFlow = MutableStateFlow(TodoFilter.ALL)
    private val categoryFlow = MutableStateFlow<TaskCategory?>(null)
    private val sortFlow = MutableStateFlow(TodoSort.SMART)
    private val searchQueryFlow = MutableStateFlow("")
    private val isSearchActiveFlow = MutableStateFlow(false)

    private var lastDeletedTodo: TodoItem? = null

    val uiState: StateFlow<TodoUiState> = combine(
        repository.observeTodos(),
        filterFlow,
        categoryFlow,
        sortFlow,
        combine(searchQueryFlow, isSearchActiveFlow) { query, active -> query to active }
    ) { allTodos, filter, selectedCategory, sort, searchPair ->
        val (query, isSearchActive) = searchPair
        val filtered = allTodos
            .filter { item ->
                when (filter) {
                    TodoFilter.ALL -> true
                    TodoFilter.ACTIVE -> !item.isCompleted
                    TodoFilter.COMPLETED -> item.isCompleted
                }
            }
            .filter { item ->
                selectedCategory == null || item.category == selectedCategory
            }
            .filter { item ->
                if (query.isBlank()) {
                    true
                } else {
                    val needle = query.trim()
                    item.title.contains(needle, ignoreCase = true) ||
                        item.description.contains(needle, ignoreCase = true) ||
                        item.subtasks.any { it.title.contains(needle, ignoreCase = true) }
                }
            }

        val sorted = when (sort) {
            TodoSort.SMART -> filtered.sortedWith(
                compareBy<TodoItem> { it.isCompleted }
                    .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.sortWeight }
                    .thenByDescending { it.createdAtMillis }
            )
            TodoSort.PRIORITY -> filtered.sortedWith(
                compareBy<TodoItem> { it.isCompleted }
                    .thenByDescending { it.priority.sortWeight }
                    .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
            )
            TodoSort.DUE_DATE -> filtered.sortedWith(
                compareBy<TodoItem> { it.isCompleted }
                    .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.sortWeight }
            )
        }

        val completed = allTodos.count { it.isCompleted }
        val total = allTodos.size
        val dueToday = allTodos.count { item ->
            !item.isCompleted && item.dueDateMillis != null && DateTimeUtils.isDueToday(item.dueDateMillis)
        }
        val overdue = allTodos.count { item ->
            item.dueDateMillis != null &&
                DateTimeUtils.isOverdue(item.dueDateMillis, item.hasDueTime, item.isCompleted)
        }
        val activeAlarms = allTodos.count { item ->
            !item.isCompleted && item.reminderEnabled && item.dueDateMillis != null
        }

        TodoUiState(
            items = sorted,
            totalCount = total,
            activeCount = total - completed,
            completedCount = completed,
            dueTodayCount = dueToday,
            overdueCount = overdue,
            activeAlarmsCount = activeAlarms,
            progressFraction = if (total == 0) 0f else completed.toFloat() / total.toFloat(),
            filter = filter,
            selectedCategory = selectedCategory,
            sort = sort,
            searchQuery = query,
            isSearchActive = isSearchActive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodoUiState()
    )

    fun setFilter(filter: TodoFilter) {
        filterFlow.value = filter
    }

    fun setCategory(category: TaskCategory?) {
        categoryFlow.value = category
    }

    fun setSort(sort: TodoSort) {
        sortFlow.value = sort
    }

    fun setSearchActive(active: Boolean) {
        isSearchActiveFlow.value = active
        if (!active) {
            searchQueryFlow.value = ""
        }
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun saveParsedQuickTask(parsed: ParsedQuickTask) {
        saveTodo(
            existing = null,
            title = parsed.title,
            description = "",
            priority = parsed.priority,
            category = parsed.category,
            dueDateMillis = parsed.dueDateMillis,
            hasDueTime = parsed.hasDueTime,
            reminderEnabled = parsed.alarmEnabled,
            repeatInterval = parsed.repeatInterval,
            subtasks = emptyList()
        )
    }

    fun saveTodo(
        existing: TodoItem?,
        title: String,
        description: String,
        priority: Priority,
        category: TaskCategory,
        dueDateMillis: Long?,
        hasDueTime: Boolean,
        reminderEnabled: Boolean,
        repeatInterval: RepeatInterval,
        subtasks: List<Subtask>
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return

        val cleanedSubtasks = subtasks
            .map { it.copy(title = it.title.trim()) }
            .filter { it.title.isNotEmpty() }

        val effectiveReminder = reminderEnabled && dueDateMillis != null

        val draft = if (existing == null) {
            TodoItem(
                title = trimmedTitle,
                description = description.trim(),
                priority = priority,
                category = category,
                dueDateMillis = dueDateMillis,
                hasDueTime = hasDueTime && dueDateMillis != null,
                reminderEnabled = effectiveReminder,
                repeatInterval = repeatInterval,
                subtasks = cleanedSubtasks
            )
        } else {
            existing.copy(
                title = trimmedTitle,
                description = description.trim(),
                priority = priority,
                category = category,
                dueDateMillis = dueDateMillis,
                hasDueTime = hasDueTime && dueDateMillis != null,
                reminderEnabled = effectiveReminder,
                repeatInterval = repeatInterval,
                subtasks = cleanedSubtasks
            )
        }

        viewModelScope.launch {
            val savedId = repository.upsertTodo(draft)
            val persisted = draft.copy(id = savedId)
            alarmScheduler.schedule(persisted)
        }
    }

    fun toggleCompleted(item: TodoItem) {
        viewModelScope.launch {
            val nextItem = if (
                !item.isCompleted &&
                item.repeatInterval != RepeatInterval.NONE &&
                item.dueDateMillis != null
            ) {
                item.copy(
                    dueDateMillis = DateTimeUtils.nextOccurrenceMillis(
                        item.dueDateMillis,
                        item.repeatInterval
                    ),
                    isCompleted = false,
                    subtasks = item.subtasks.map { it.copy(isDone = false) }
                )
            } else {
                item.copy(isCompleted = !item.isCompleted)
            }

            repository.upsertTodo(nextItem)
            alarmScheduler.schedule(nextItem)
        }
    }

    fun toggleSubtask(item: TodoItem, subtaskId: String) {
        val updatedSubtasks = item.subtasks.map { subtask ->
            if (subtask.id == subtaskId) subtask.copy(isDone = !subtask.isDone) else subtask
        }
        val updated = item.copy(subtasks = updatedSubtasks)
        viewModelScope.launch {
            repository.upsertTodo(updated)
        }
    }

    fun deleteTodo(item: TodoItem) {
        lastDeletedTodo = item
        alarmScheduler.cancel(item.id)
        viewModelScope.launch {
            repository.deleteTodo(item)
        }
    }

    fun undoDelete() {
        val item = lastDeletedTodo ?: return
        lastDeletedTodo = null
        viewModelScope.launch {
            val savedId = repository.upsertTodo(item)
            alarmScheduler.schedule(item.copy(id = savedId))
        }
    }

    fun clearCompleted() {
        val completedIds = uiState.value.items
            .filter { it.isCompleted }
            .map { it.id }
        completedIds.forEach { alarmScheduler.cancel(it) }
        viewModelScope.launch {
            repository.clearCompleted()
        }
    }

    class Factory(
        private val repository: TodoRepository,
        private val alarmScheduler: AlarmScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TodoViewModel::class.java)) {
                return TodoViewModel(repository, alarmScheduler) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
