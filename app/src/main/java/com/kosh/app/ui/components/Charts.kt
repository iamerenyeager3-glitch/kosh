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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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

/** Ring/donut chart. Provide segments as (color, weight). */
@Composable
fun DonutChart(
    segments: List<Pair<Color, Float>>,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 40f,
    gapDegrees: Float = 2.5f
) {
    val total = segments.fold(0f) { acc, s -> acc + s.second }
    if (segments.isEmpty() || total <= 0f) return
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        val pad = strokeWidth
        val arcSize = Size(size.width - pad, size.height - pad)
        val topLeft = Offset(pad / 2, pad / 2)
        var start = -90f
        segments.forEach { (color, value) ->
            val sweep = value / total * 360f
            drawArc(
                color = color,
                startAngle = start,
                sweepAngle = (sweep - gapDegrees).coerceAtLeast(1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            start += sweep
        }
    }
}

/** Grouped bar chart: income vs expense across months. */
@Composable
fun GroupedBarChart(
    labels: List<String>,
    valuesA: List<Float>,
    valuesB: List<Float>,
    modifier: Modifier = Modifier,
    colorA: Color = MaterialTheme.colorScheme.primary,
    colorB: Color = MaterialTheme.colorScheme.secondary
) {
    if (labels.isEmpty()) return
    val maxVal = (valuesA + valuesB).maxOrNull()?.takeIf { it > 0f } ?: 1f
    val baseline = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val groupW = w / labels.size
        val barW = (groupW * 0.26f).coerceAtMost(22f)
        val radius = CornerRadius(4f, 4f)
        labels.forEachIndexed { i, _ ->
            val cx = i * groupW + groupW / 2
            val aH = (valuesA.getOrElse(i) { 0f } / maxVal) * h
            val bH = (valuesB.getOrElse(i) { 0f } / maxVal) * h
            if (aH > 0.5f) {
                drawRoundRect(
                    color = colorA,
                    topLeft = Offset(cx - barW - 2f, h - aH),
                    size = Size(barW, aH),
                    cornerRadius = radius
                )
            }
            if (bH > 0.5f) {
                drawRoundRect(
                    color = colorB,
                    topLeft = Offset(cx + 2f, h - bH),
                    size = Size(barW, bH),
                    cornerRadius = radius
                )
            }
        }
        drawLine(
            color = baseline,
            start = Offset(0f, h),
            end = Offset(w, h),
            strokeWidth = 1.5f
        )
    }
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

/** Simple vertical bars, e.g. spending per day. */
@Composable
fun DailyBars(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    highlight: Int = -1
) {
    if (values.isEmpty()) return
    val maxVal = values.maxOrNull()?.takeIf { it > 0f } ?: 1f
    val baseline = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val slot = w / values.size
        val barW = (slot * 0.55f).coerceAtLeast(1.5f)
        values.forEachIndexed { i, v ->
            val bh = (v / maxVal) * h
            val barColor = if (i == highlight) color else color.copy(alpha = 0.55f)
            if (bh > 0.5f) {
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(i * slot + (slot - barW) / 2, h - bh),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
        drawLine(
            color = baseline,
            start = Offset(0f, h),
            end = Offset(w, h),
            strokeWidth = 1.5f
        )
    }
}
