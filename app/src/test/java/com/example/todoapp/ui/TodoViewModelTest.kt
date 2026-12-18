package com.example.todoapp.ui

import com.example.todoapp.alarm.AlarmScheduler
import com.example.todoapp.data.Priority
import com.example.todoapp.data.RepeatInterval
import com.example.todoapp.data.Subtask
import com.example.todoapp.data.TaskCategory
import com.example.todoapp.data.TodoItem
import com.example.todoapp.data.TodoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun saveTodo_trimsInputSchedulesAlarmAndIgnoresBlankTitle() = runTest {
        val repository = FakeTodoRepository()
        val scheduler = FakeAlarmScheduler()
        val viewModel = TodoViewModel(repository, scheduler)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.saveTodo(
            existing = null,
            title = "   ",
            description = "ignored",
            priority = Priority.LOW,
            category = TaskCategory.PERSONAL,
            dueDateMillis = null,
            hasDueTime = false,
            reminderEnabled = false,
            repeatInterval = RepeatInterval.NONE,
            subtasks = emptyList()
        )
        assertEquals(0, viewModel.uiState.value.totalCount)

        val futureTime = System.currentTimeMillis() + 3_600_000L
        viewModel.saveTodo(
            existing = null,
            title = "  Pay electricity bill  ",
            description = "  Before 6 PM  ",
            priority = Priority.HIGH,
            category = TaskCategory.FINANCE,
            dueDateMillis = futureTime,
            hasDueTime = true,
            reminderEnabled = true,
            repeatInterval = RepeatInterval.NONE,
            subtasks = listOf(Subtask("s1", "  Download invoice  "))
        )

        val saved = viewModel.uiState.value.items.single()
        assertEquals("Pay electricity bill", saved.title)
        assertEquals("Before 6 PM", saved.description)
        assertEquals(TaskCategory.FINANCE, saved.category)
        assertEquals("Download invoice", saved.subtasks.single().title)
        assertTrue(scheduler.scheduledIds.contains(saved.id))
    }

    @Test
    fun toggleRepeatingTask_advancesDueDateAndResetsSubtasks() = runTest {
        val repository = FakeTodoRepository()
        val scheduler = FakeAlarmScheduler()
        val viewModel = TodoViewModel(repository, scheduler)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val initialDue = System.currentTimeMillis() + 3_600_000L
        viewModel.saveTodo(
            existing = null,
            title = "Morning workout",
            description = "",
            priority = Priority.MEDIUM,
            category = TaskCategory.HEALTH,
            dueDateMillis = initialDue,
            hasDueTime = true,
            reminderEnabled = true,
            repeatInterval = RepeatInterval.DAILY,
            subtasks = listOf(Subtask("1", "Warmup", isDone = true))
        )

        val task = viewModel.uiState.value.items.single()
        viewModel.toggleCompleted(task)

        val updated = viewModel.uiState.value.items.single()
        assertFalse(updated.isCompleted)
        assertTrue(updated.dueDateMillis!! > initialDue)
        assertFalse(updated.subtasks.single().isDone)
    }

    @Test
    fun categoryFilterSearchAndUndoDelete_workCorrectly() = runTest {
        val repository = FakeTodoRepository()
        val scheduler = FakeAlarmScheduler()
        val viewModel = TodoViewModel(repository, scheduler)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.saveTodo(
            existing = null,
            title = "Prepare slides",
            description = "Q4 review",
            priority = Priority.HIGH,
            category = TaskCategory.WORK,
            dueDateMillis = null,
            hasDueTime = false,
            reminderEnabled = false,
            repeatInterval = RepeatInterval.NONE,
            subtasks = emptyList()
        )
        viewModel.saveTodo(
            existing = null,
            title = "Buy groceries",
            description = "Milk and fruit",
            priority = Priority.LOW,
            category = TaskCategory.SHOPPING,
            dueDateMillis = null,
            hasDueTime = false,
            reminderEnabled = false,
            repeatInterval = RepeatInterval.NONE,
            subtasks = emptyList()
        )

        viewModel.setCategory(TaskCategory.WORK)
        assertEquals(listOf("Prepare slides"), viewModel.uiState.value.items.map { it.title })

        viewModel.setCategory(null)
        viewModel.setSearchActive(true)
        viewModel.setSearchQuery("Milk")
        assertEquals(listOf("Buy groceries"), viewModel.uiState.value.items.map { it.title })

        viewModel.setSearchActive(false)
        val groceryItem = viewModel.uiState.value.items.first { it.title == "Buy groceries" }
        viewModel.deleteTodo(groceryItem)
        assertEquals(1, viewModel.uiState.value.totalCount)
        assertTrue(scheduler.canceledIds.contains(groceryItem.id))

        viewModel.undoDelete()
        assertEquals(2, viewModel.uiState.value.totalCount)
    }
}

private class FakeTodoRepository : TodoRepository {
    private val itemsFlow = MutableStateFlow<List<TodoItem>>(emptyList())
    private var nextId = 1L

    override fun observeTodos(): Flow<List<TodoItem>> = itemsFlow

    override suspend fun getById(id: Long): TodoItem? =
        itemsFlow.value.firstOrNull { it.id == id }

    override suspend fun getActiveReminders(): List<TodoItem> =
        itemsFlow.value.filter { !it.isCompleted && it.reminderEnabled && it.dueDateMillis != null }

    override suspend fun upsertTodo(item: TodoItem): Long {
        val current = itemsFlow.value.toMutableList()
        return if (item.id == 0L) {
            val id = nextId++
            current.add(item.copy(id = id))
            itemsFlow.value = current
            id
        } else {
            val index = current.indexOfFirst { it.id == item.id }
            if (index >= 0) {
                current[index] = item
            } else {
                current.add(item)
            }
            itemsFlow.value = current
            item.id
        }
    }

    override suspend fun deleteTodo(item: TodoItem) {
        itemsFlow.value = itemsFlow.value.filterNot { it.id == item.id }
    }

    override suspend fun clearCompleted(): List<TodoItem> {
        val removed = itemsFlow.value.filter { it.isCompleted }
        itemsFlow.value = itemsFlow.value.filterNot { it.isCompleted }
        return removed
    }
}

private class FakeAlarmScheduler : AlarmScheduler {
    val scheduledIds = mutableSetOf<Long>()
    val canceledIds = mutableSetOf<Long>()

    override fun schedule(item: TodoItem) {
        if (!item.isCompleted && item.reminderEnabled && item.dueDateMillis != null) {
            scheduledIds.add(item.id)
        } else {
            canceledIds.add(item.id)
        }
    }

    override fun scheduleAt(todoId: Long, title: String, categoryLabel: String, triggerAtMillis: Long) {
        scheduledIds.add(todoId)
    }

    override fun cancel(todoId: Long) {
        canceledIds.add(todoId)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
