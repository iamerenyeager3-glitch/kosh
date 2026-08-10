package com.kosh.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Small line sparkline, used on the home card. */
@Composable
fun Sparkline(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Float = 2.5f
) {
    if (values.size < 2) return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val min = values.min()
        val max = values.max()
        val span = (max - min).takeIf { it > 0f } ?: 1f
        val pts = values.mapIndexed { i, v ->
            Offset(
                x = i * w / (values.size - 1),
                y = h - (v - min) / span * (h * 0.72f) - h * 0.1f
            )
        }
        val path = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = color, radius = 3.5f, center = pts.last())
    }
}

/**
 * Area trend chart with optional labels row underneath.
 * Labels are rendered outside the canvas to keep things robust.
 */
@Composable
fun TrendChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    labels: List<String> = emptyList()
) {
    if (values.size < 2) return
    val lineColor = color
    val fillColor = color.copy(alpha = 0.14f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val min = values.min()
        val max = values.max()
        val span = (max - min).takeIf { it > 0f } ?: 1f
        val padY = h * 0.12f
        val pts = values.mapIndexed { i, v ->
            Offset(
                x = i * w / (values.size - 1),
                y = h - padY - (v - min) / span * (h - padY * 2)
            )
        }
        val area = Path().apply {
            moveTo(pts.first().x, h)
            pts.forEach { lineTo(it.x, it.y) }
            lineTo(pts.last().x, h)
            close()
        }
        drawPath(path = area, color = fillColor)
        val line = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            path = line,
            color = lineColor,
            style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = lineColor, radius = 4f, center = pts.last())
    }
    if (labels.isNotEmpty()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, label ->
                if (i > 0) Spacer(Modifier.weight(1f))
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
