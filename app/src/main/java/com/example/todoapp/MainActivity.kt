package com.example.todoapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.todoapp.ui.TodoScreen
import com.example.todoapp.ui.TodoViewModel
import com.example.todoapp.ui.theme.TodoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TodoViewModel by viewModels {
        val app = application as TodoApplication
        TodoViewModel.Factory(app.repository, app.alarmScheduler)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TodoTheme {
                TodoScreen(viewModel = viewModel)
            }
        }
    }
}
