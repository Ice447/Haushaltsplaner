package de.haushaltsplaner.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.domain.CategoryBreakdown
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.MoneyFormatter
import de.haushaltsplaner.app.domain.MonthlyTrendPoint
import de.haushaltsplaner.app.ui.theme.LocalAppSemanticColors
import kotlin.math.max

@Composable
fun budgetStatusColor(progress: Float): Color {
    val semantic = LocalAppSemanticColors.current
    return when {
        progress >= 1.0f -> semantic.budgetRed
        progress >= 0.8f -> semantic.budgetAmber
        else -> semantic.income
    }
}

@Composable
fun BudgetProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val barColor = budgetStatusColor(progress)
    LinearProgressIndicator(
        progress = { clamped },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2)),
        color = barColor,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round
    )
}

@Composable
fun CategoryDonutChart(
    items: List<CategoryBreakdown>,
    totalExpenseCents: Long,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp,
    strokeWidth: Dp = 22.dp
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val diameter = this.size.minDimension - strokePx
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            val arcSize = Size(diameter, diameter)

            if (items.isEmpty() || totalExpenseCents <= 0L) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )
            } else {
                var startAngle = -90f
                val gap = if (items.size > 1) 2.5f else 0f
                items.forEach { item ->
                    val sweep = (item.share * 360f).coerceAtLeast(0f)
                    val adjustedSweep = (sweep - gap).coerceAtLeast(1f)
                    drawArc(
                        color = CategoryIcons.colorFromArgb(item.category.colorArgb),
                        startAngle = startAngle,
                        sweepAngle = adjustedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Ausgaben",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = MoneyFormatter.formatCents(totalExpenseCents),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MonthlyTrendBarChart(
    points: List<MonthlyTrendPoint>,
    modifier: Modifier = Modifier
) {
    val maxValue = max(
        points.maxOfOrNull { max(it.incomeCents, it.expenseCents) } ?: 1L,
        1L
    )
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val semantic = LocalAppSemanticColors.current
    val incomeColor = semantic.income
    val expenseColor = semantic.expense

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .padding(top = 8.dp, bottom = 4.dp)
        ) {
            // Subtle horizontal guide lines
            for (i in 0..2) {
                val y = size.height * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.isEmpty()) return@Canvas
            val groupWidth = size.width / points.size.toFloat()
            val barWidth = (groupWidth * 0.28f).coerceAtMost(22.dp.toPx())
            val barGap = 4.dp.toPx()

            points.forEachIndexed { index, point ->
                val centerX = groupWidth * index + groupWidth / 2f
                val incomeHeight = (point.incomeCents.toFloat() / maxValue.toFloat()) * size.height
                val expenseHeight = (point.expenseCents.toFloat() / maxValue.toFloat()) * size.height

                // Income bar
                if (point.incomeCents > 0L) {
                    drawRoundRect(
                        color = incomeColor,
                        topLeft = Offset(centerX - barWidth - barGap / 2f, size.height - incomeHeight),
                        size = Size(barWidth, incomeHeight.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }

                // Expense bar
                if (point.expenseCents > 0L) {
                    drawRoundRect(
                        color = expenseColor,
                        topLeft = Offset(centerX + barGap / 2f, size.height - expenseHeight),
                        size = Size(barWidth, expenseHeight.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { point ->
                Text(
                    text = DateFormatter.formatShortMonth(point.yearMonth),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = incomeColor, label = "Einnahmen")
            Spacer(modifier = Modifier.width(20.dp))
            LegendDot(color = expenseColor, label = "Ausgaben")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

data class LineChartPoint(
    val value: Float,
    val label: String
)

@Composable
fun MetricLineChart(
    points: List<LineChartPoint>,
    lineColor: Color,
    valueFormatter: (Float) -> String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

    val rawMin = points.minOf { it.value }
    val rawMax = points.maxOf { it.value }
    val padding = ((rawMax - rawMin) * 0.15f).let { if (it <= 0f) max(rawMax * 0.1f, 1f) else it }
    val minVal = (rawMin - padding).coerceAtLeast(0f)
    val maxVal = rawMax + padding
    val range = (maxVal - minVal).coerceAtLeast(0.001f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = valueFormatter(rawMax),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${points.size} Einträge",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            for (i in 0..2) {
                val y = size.height * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val padX = 8.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val usableH = (size.height - 16.dp.toPx()).coerceAtLeast(1f)

            val coords = points.mapIndexed { index, pt ->
                val x = if (points.size == 1) {
                    size.width / 2f
                } else {
                    padX + (index.toFloat() / (points.size - 1).toFloat()) * usableW
                }
                val norm = ((pt.value - minVal) / range).coerceIn(0f, 1f)
                val y = 8.dp.toPx() + (1f - norm) * usableH
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val areaPath = Path().apply {
                    moveTo(coords.first().x, size.height)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, size.height)
                    close()
                }
                drawPath(
                    path = areaPath,
                    color = lineColor.copy(alpha = 0.14f)
                )

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        lineTo(coords[i].x, coords[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            coords.forEach { center ->
                drawCircle(color = surfaceColor, radius = 5.dp.toPx(), center = center)
                drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = center)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Min: ${valueFormatter(rawMin)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (points.size >= 2) {
                Text(
                    text = points.last().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
