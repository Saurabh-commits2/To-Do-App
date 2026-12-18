package com.example.todoapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.todoapp.data.Priority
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
    COMPLETED("Completed")
}

enum class TodoSort(val label: String) {
    SMART("Default"),
    PRIORITY("Priority"),
    DUE_DATE("Due date")
}

data class TodoUiState(
    val items: List<TodoItem> = emptyList(),
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val filter: TodoFilter = TodoFilter.ALL,
    val sort: TodoSort = TodoSort.SMART,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false
)

/**
 * Coordinates todo list filtering, sorting, searching, and persistence actions.
 */
class TodoViewModel(
    private val repository: TodoRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(TodoFilter.ALL)
    private val sortFlow = MutableStateFlow(TodoSort.SMART)
    private val searchQueryFlow = MutableStateFlow("")
    private val isSearchActiveFlow = MutableStateFlow(false)

    private var lastDeletedTodo: TodoItem? = null

    val uiState: StateFlow<TodoUiState> = combine(
        repository.observeTodos(),
        filterFlow,
        sortFlow,
        searchQueryFlow,
        isSearchActiveFlow
    ) { allTodos, filter, sort, query, isSearchActive ->
        val filtered = allTodos
            .filter { item ->
                when (filter) {
                    TodoFilter.ALL -> true
                    TodoFilter.ACTIVE -> !item.isCompleted
                    TodoFilter.COMPLETED -> item.isCompleted
                }
            }
            .filter { item ->
                if (query.isBlank()) {
                    true
                } else {
                    val needle = query.trim()
                    item.title.contains(needle, ignoreCase = true) ||
                        item.description.contains(needle, ignoreCase = true)
                }
            }

        val sorted = when (sort) {
            TodoSort.SMART -> filtered.sortedWith(
                compareBy<TodoItem> { it.isCompleted }
                    .thenByDescending { it.priority.sortWeight }
                    .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.createdAtMillis }
            )
            TodoSort.PRIORITY -> filtered.sortedWith(
                compareBy<TodoItem> { it.isCompleted }
                    .thenByDescending { it.priority.sortWeight }
                    .thenByDescending { it.createdAtMillis }
            )
            TodoSort.DUE_DATE -> filtered.sortedWith(
                compareBy<TodoItem> { it.isCompleted }
                    .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.sortWeight }
            )
        }

        val completed = allTodos.count { it.isCompleted }
        TodoUiState(
            items = sorted,
            totalCount = allTodos.size,
            activeCount = allTodos.size - completed,
            completedCount = completed,
            filter = filter,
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

    fun saveTodo(
        existing: TodoItem?,
        title: String,
        description: String,
        priority: Priority,
        dueDateMillis: Long?
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return

        val item = if (existing == null) {
            TodoItem(
                title = trimmedTitle,
                description = description.trim(),
                priority = priority,
                dueDateMillis = dueDateMillis
            )
        } else {
            existing.copy(
                title = trimmedTitle,
                description = description.trim(),
                priority = priority,
                dueDateMillis = dueDateMillis
            )
        }

        viewModelScope.launch {
            repository.upsertTodo(item)
        }
    }

    fun toggleCompleted(item: TodoItem) {
        viewModelScope.launch {
            repository.upsertTodo(item.copy(isCompleted = !item.isCompleted))
        }
    }

    fun deleteTodo(item: TodoItem) {
        lastDeletedTodo = item
        viewModelScope.launch {
            repository.deleteTodo(item)
        }
    }

    fun undoDelete() {
        val item = lastDeletedTodo ?: return
        lastDeletedTodo = null
        viewModelScope.launch {
            repository.upsertTodo(item)
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            repository.clearCompleted()
        }
    }

    class Factory(private val repository: TodoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TodoViewModel::class.java)) {
                return TodoViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
