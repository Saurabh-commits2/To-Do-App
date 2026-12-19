package com.example.todoapp.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todoapp.ui.components.TaskFlowLogo
import com.example.todoapp.ui.theme.TodoTheme
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-screen lockscreen-capable pop-up displayed while a task alarm is ringing.
 */
class AlarmPopupActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockscreenFlags()
        enableEdgeToEdge()

        val initialId = intent.getLongExtra(TodoAlarmReceiver.EXTRA_TODO_ID, -1L)
        val initialTitle = intent.getStringExtra(TodoAlarmReceiver.EXTRA_TODO_TITLE) ?: "Task Alarm"
        val initialCategory = intent.getStringExtra(TodoAlarmReceiver.EXTRA_TODO_CATEGORY) ?: "TaskFlow"

        setContent {
            TodoTheme(darkTheme = true, dynamicColor = false) {
                val activeAlarm by AlarmStateHolder.activeAlarm.collectAsStateWithLifecycle()

                // Close automatically if stopped via notification action.
                LaunchedEffect(activeAlarm) {
                    if (activeAlarm == null && intent.action != PREVIEW_ACTION) {
                        // Small delay allows first frame if started right before state update.
                        delay(400L)
                        if (AlarmStateHolder.activeAlarm.value == null) {
                            finish()
                        }
                    }
                }

                val todoId = activeAlarm?.todoId ?: initialId
                val title = activeAlarm?.title ?: initialTitle
                val category = activeAlarm?.categoryLabel ?: initialCategory
                val startedAt = activeAlarm?.startedAtMillis ?: System.currentTimeMillis()

                AlarmPopupScreen(
                    title = title,
                    categoryLabel = category,
                    startedAtMillis = startedAt,
                    canMarkDone = todoId > 0L && todoId != TodoAlarmReceiver.TEST_ALARM_ID,
                    onMarkDone = {
                        sendAlarmAction(
                            action = TodoAlarmReceiver.ACTION_COMPLETE_TASK,
                            todoId = todoId,
                            title = title,
                            category = category
                        )
                        finish()
                    },
                    onSnooze = {
                        sendAlarmAction(
                            action = TodoAlarmReceiver.ACTION_SNOZE_TASK,
                            todoId = todoId,
                            title = title,
                            category = category
                        )
                        finish()
                    },
                    onCancel = {
                        sendAlarmAction(
                            action = TodoAlarmReceiver.ACTION_CANCEL_ALARM,
                            todoId = todoId,
                            title = title,
                            category = category
                        )
                        finish()
                    }
                )
            }
        }
    }

    private fun configureLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun sendAlarmAction(
        action: String,
        todoId: Long,
        title: String,
        category: String
    ) {
        val intent = Intent(this, TodoAlarmReceiver::class.java).apply {
            this.action = action
            putExtra(TodoAlarmReceiver.EXTRA_TODO_ID, todoId)
            putExtra(TodoAlarmReceiver.EXTRA_TODO_TITLE, title)
            putExtra(TodoAlarmReceiver.EXTRA_TODO_CATEGORY, category)
        }
        sendBroadcast(intent)
    }

    companion object {
        const val PREVIEW_ACTION = "preview_alarm_popup"
    }
}

@Composable
fun AlarmPopupScreen(
    title: String,
    categoryLabel: String,
    startedAtMillis: Long,
    canMarkDone: Boolean,
    onMarkDone: () -> Unit,
    onSnooze: () -> Unit,
    onCancel: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "alarmPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val elapsedSeconds = ((nowMillis - startedAtMillis).coerceAtLeast(0L) / 1000L).toInt()
    val elapsedText = String.format(Locale.US, "%d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
    val clockText = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
        .format(Date(nowMillis))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A),
                        Color(0xFF1E1B4B),
                        Color(0xFF312E81)
                    )
                )
            )
            .padding(horizontal = 24.dp, vertical = 48.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$categoryLabel · Ringing $elapsedText",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .scale(pulseScale)
                            .background(
                                color = Color(0xFF6366F1).copy(alpha = 0.28f),
                                shape = CircleShape
                            )
                    )
                    Surface(
                        modifier = Modifier.size(92.dp),
                        shape = CircleShape,
                        color = Color(0xFF4F46E5)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Alarm ringing",
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Scheduled task alarm",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (canMarkDone) {
                    Button(
                        onClick = onMarkDone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mark Task Done", fontWeight = FontWeight.SemiBold)
                    }
                }

                FilledTonalButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFF4338CA),
                        contentColor = Color.White
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.Snooze, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Snooze 10 Minutes", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFFCA5A5)
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.AlarmOff, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cancel Alarm", fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TaskFlowLogo(size = 24.dp)
                }
            }
        }
    }
}
