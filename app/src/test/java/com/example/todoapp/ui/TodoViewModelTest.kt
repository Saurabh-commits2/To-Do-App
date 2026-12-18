package com.example.todoapp.ui

import com.example.todoapp.data.Priority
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
    fun saveTodo_trimsInputAndIgnoresBlankTitle() = runTest {
        val repository = FakeTodoRepository()
        val viewModel = TodoViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.saveTodo(null, "   ", "ignored", Priority.LOW, null)
        assertEquals(0, viewModel.uiState.value.totalCount)

        viewModel.saveTodo(null, "  Buy milk  ", "  2% organic ", Priority.HIGH, null)
        assertEquals(1, viewModel.uiState.value.totalCount)
        assertEquals("Buy milk", viewModel.uiState.value.items.first().title)
        assertEquals("2% organic", viewModel.uiState.value.items.first().description)
    }

    @Test
    fun toggleAndFilter_updatesCountsAndVisibleItems() = runTest {
        val repository = FakeTodoRepository()
        val viewModel = TodoViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.saveTodo(null, "Task A", "", Priority.MEDIUM, null)
        viewModel.saveTodo(null, "Task B", "", Priority.HIGH, null)

        val taskB = viewModel.uiState.value.items.first { it.title == "Task B" }
        viewModel.toggleCompleted(taskB)

        assertEquals(2, viewModel.uiState.value.totalCount)
        assertEquals(1, viewModel.uiState.value.activeCount)
        assertEquals(1, viewModel.uiState.value.completedCount)

        viewModel.setFilter(TodoFilter.ACTIVE)
        assertEquals(listOf("Task A"), viewModel.uiState.value.items.map { it.title })

        viewModel.setFilter(TodoFilter.COMPLETED)
        assertEquals(listOf("Task B"), viewModel.uiState.value.items.map { it.title })
    }

    @Test
    fun deleteAndUndo_restoresDeletedTask() = runTest {
        val repository = FakeTodoRepository()
        val viewModel = TodoViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.saveTodo(null, "Write tests", "", Priority.HIGH, null)
        val created = viewModel.uiState.value.items.single()

        viewModel.deleteTodo(created)
        assertTrue(viewModel.uiState.value.items.isEmpty())

        viewModel.undoDelete()
        assertEquals(1, viewModel.uiState.value.items.size)
        assertEquals("Write tests", viewModel.uiState.value.items.single().title)
    }

    @Test
    fun searchAndClearCompleted_behavesCorrectly() = runTest {
        val repository = FakeTodoRepository()
        val viewModel = TodoViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.saveTodo(null, "Pay rent", "Transfer before Friday", Priority.HIGH, null)
        viewModel.saveTodo(null, "Walk dog", "", Priority.LOW, null)

        val walkDog = viewModel.uiState.value.items.first { it.title == "Walk dog" }
        viewModel.toggleCompleted(walkDog)

        viewModel.setSearchActive(true)
        viewModel.setSearchQuery("Friday")
        assertEquals(listOf("Pay rent"), viewModel.uiState.value.items.map { it.title })

        viewModel.setSearchActive(false)
        viewModel.clearCompleted()
        assertEquals(1, viewModel.uiState.value.totalCount)
        assertFalse(viewModel.uiState.value.items.single().isCompleted)
    }
}

private class FakeTodoRepository : TodoRepository {
    private val itemsFlow = MutableStateFlow<List<TodoItem>>(emptyList())
    private var nextId = 1L

    override fun observeTodos(): Flow<List<TodoItem>> = itemsFlow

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

    override suspend fun clearCompleted() {
        itemsFlow.value = itemsFlow.value.filterNot { it.isCompleted }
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
