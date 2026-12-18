package com.example.todoapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.todoapp.data.TaskCategory

/**
 * Custom vector/Canvas brand emblem for TaskFlow used in the header and empty states.
 */
@Composable
fun TaskFlowLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val corner = w * 0.28f

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF4338CA),
                    Color(0xFF7C3AED),
                    Color(0xFF0EA5E9)
                ),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            cornerRadius = CornerRadius(corner, corner)
        )

        val inset = w * 0.08f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2f, h - inset * 2f),
            cornerRadius = CornerRadius(corner * 0.8f, corner * 0.8f),
            style = Stroke(width = w * 0.035f)
        )

        val checkPath = Path().apply {
            moveTo(w * 0.28f, h * 0.53f)
            lineTo(w * 0.44f, h * 0.69f)
            lineTo(w * 0.73f, h * 0.36f)
        }
        drawPath(
            path = checkPath,
            color = Color.White,
            style = Stroke(
                width = w * 0.11f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Reminder pulse dot
        val dotCenter = Offset(w * 0.76f, h * 0.25f)
        drawCircle(
            color = Color(0xFF22D3EE),
            radius = w * 0.105f,
            center = dotCenter
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.048f,
            center = dotCenter
        )
    }
}

/**
 * Custom multi-layered illustration displayed when no tasks match or the list is empty.
 */
@Composable
fun TaskFlowHeroIllustration(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(120.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(120.dp)) {
            val w = size.width
            val h = size.height

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF6366F1).copy(alpha = 0.22f),
                        Color(0xFF06B6D4).copy(alpha = 0.05f),
                        Color.Transparent
                    )
                ),
                radius = w * 0.5f
            )

            // Decorative floating card outlines
            drawRoundRect(
                color = Color(0xFF818CF8).copy(alpha = 0.22f),
                topLeft = Offset(w * 0.10f, h * 0.24f),
                size = Size(w * 0.80f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
            )
            drawCircle(
                color = Color(0xFF22D3EE).copy(alpha = 0.55f),
                radius = w * 0.045f,
                center = Offset(w * 0.18f, h * 0.18f)
            )
            drawCircle(
                color = Color(0xFFA855F7).copy(alpha = 0.45f),
                radius = w * 0.032f,
                center = Offset(w * 0.84f, h * 0.78f)
            )
        }
        TaskFlowLogo(size = 64.dp)
    }
}

fun categoryIcon(category: TaskCategory): ImageVector = when (category) {
    TaskCategory.PERSONAL -> Icons.Rounded.Person
    TaskCategory.WORK -> Icons.Rounded.Work
    TaskCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    TaskCategory.HEALTH -> Icons.Rounded.FitnessCenter
    TaskCategory.STUDY -> Icons.Rounded.School
    TaskCategory.FINANCE -> Icons.Rounded.AccountBalanceWallet
}

fun categoryColor(category: TaskCategory): Color = Color(category.colorHex)
