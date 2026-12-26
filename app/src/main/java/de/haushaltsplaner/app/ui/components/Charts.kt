package de.haushaltsplaner.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.domain.CategoryBreakdown
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.MoneyFormatter
import de.haushaltsplaner.app.domain.MonthlyTrendPoint
import de.haushaltsplaner.app.ui.theme.LocalAppSemanticColors
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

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
    var selectedIndex by remember(items) { mutableStateOf<Int?>(null) }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val density = LocalDensity.current
    val strokePx = with(density) { strokeWidth.toPx() }
    val selectedItem = selectedIndex?.let { items.getOrNull(it) }

    Box(
        modifier = modifier
            .size(size)
            .pointerInput(items, totalExpenseCents, strokePx) {
                if (items.isEmpty() || totalExpenseCents <= 0L) return@pointerInput
                detectTapGestures { offset ->
                    val cx = this.size.width / 2f
                    val cy = this.size.height / 2f
                    val dx = offset.x - cx
                    val dy = offset.y - cy
                    val dist = sqrt(dx * dx + dy * dy)
                    val outerRadius = minOf(this.size.width, this.size.height) / 2f
                    val innerRadius = outerRadius - strokePx * 1.6f
                    if (dist < innerRadius) {
                        selectedIndex = null
                        return@detectTapGestures
                    }
                    val deg = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0 + 360.0) % 360.0).toFloat()
                    var acc = 0f
                    var hit: Int? = null
                    for ((idx, item) in items.withIndex()) {
                        val sweep = (item.share * 360f).coerceAtLeast(0f)
                        if (deg >= acc && deg < acc + sweep) {
                            hit = idx
                            break
                        }
                        acc += sweep
                    }
                    selectedIndex = if (hit == null || selectedIndex == hit) null else hit
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val baseStroke = strokeWidth.toPx()
            val diameter = this.size.minDimension - baseStroke * 1.25f
            val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            if (items.isEmpty() || totalExpenseCents <= 0L) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = baseStroke)
                )
            } else {
                var startAngle = -90f
                val gap = if (items.size > 1) 2.5f else 0f
                items.forEachIndexed { idx, item ->
                    val sweep = (item.share * 360f).coerceAtLeast(0f)
                    val adjustedSweep = (sweep - gap).coerceAtLeast(1f)
                    val isSelected = selectedIndex == idx
                    val arcAlpha = if (selectedIndex == null || isSelected) 1f else 0.42f
                    val arcStroke = if (isSelected) baseStroke * 1.22f else baseStroke
                    drawArc(
                        color = CategoryIcons.colorFromArgb(item.category.colorArgb).copy(alpha = arcAlpha),
                        startAngle = startAngle,
                        sweepAngle = adjustedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = arcStroke, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            if (selectedItem != null) {
                Text(
                    text = selectedItem.category.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = CategoryIcons.colorFromArgb(selectedItem.category.colorArgb),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = MoneyFormatter.formatCents(selectedItem.totalCents),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${(selectedItem.share * 100f).roundToInt()} %",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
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
}

@Composable
fun MonthlyTrendBarChart(
    points: List<MonthlyTrendPoint>,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val maxValue = max(
        points.maxOfOrNull { max(it.incomeCents, it.expenseCents) } ?: 1L,
        1L
    )
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    val semantic = LocalAppSemanticColors.current
    val incomeColor = semantic.income
    val expenseColor = semantic.expense
    val selectedPoint = selectedIndex?.let { points.getOrNull(it) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (selectedPoint != null) {
            val balance = selectedPoint.incomeCents - selectedPoint.expenseCents
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clickable { selectedIndex = null },
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = DateFormatter.formatMonthLabel(selectedPoint.yearMonth),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Saldo: ${MoneyFormatter.formatSignedCents(balance)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (balance >= 0L) incomeColor else expenseColor
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Einnahmen: ${MoneyFormatter.formatCents(selectedPoint.incomeCents, showPlusSign = true)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = incomeColor
                        )
                        Text(
                            text = "Ausgaben: -${MoneyFormatter.formatCents(selectedPoint.expenseCents)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = expenseColor
                        )
                    }
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .padding(top = 8.dp, bottom = 4.dp)
                .pointerInput(points) {
                    if (points.isEmpty()) return@pointerInput
                    detectTapGestures { offset ->
                        val groupWidth = this.size.width / points.size.toFloat()
                        val idx = (offset.x / groupWidth).toInt().coerceIn(0, points.lastIndex)
                        selectedIndex = if (selectedIndex == idx) null else idx
                    }
                }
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
                val isSelected = selectedIndex == index
                val colAlpha = if (selectedIndex == null || isSelected) 1f else 0.45f

                if (isSelected) {
                    drawRoundRect(
                        color = highlightBg,
                        topLeft = Offset(groupWidth * index + 2.dp.toPx(), 0f),
                        size = Size((groupWidth - 4.dp.toPx()).coerceAtLeast(1f), size.height),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }

                val incomeHeight = (point.incomeCents.toFloat() / maxValue.toFloat()) * size.height
                val expenseHeight = (point.expenseCents.toFloat() / maxValue.toFloat()) * size.height

                // Income bar
                if (point.incomeCents > 0L) {
                    drawRoundRect(
                        color = incomeColor.copy(alpha = colAlpha),
                        topLeft = Offset(centerX - barWidth - barGap / 2f, size.height - incomeHeight),
                        size = Size(barWidth, incomeHeight.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }

                // Expense bar
                if (point.expenseCents > 0L) {
                    drawRoundRect(
                        color = expenseColor.copy(alpha = colAlpha),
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
            points.forEachIndexed { index, point ->
                val isSelected = selectedIndex == index
                Text(
                    text = DateFormatter.formatShortMonth(point.yearMonth),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            selectedIndex = if (selectedIndex == index) null else index
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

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
    val label: String,
    val detail: String? = null
)

@Composable
fun MetricLineChart(
    points: List<LineChartPoint>,
    lineColor: Color,
    valueFormatter: (Float) -> String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val density = LocalDensity.current
    val padXPx = with(density) { 8.dp.toPx() }

    val rawMin = points.minOf { it.value }
    val rawMax = points.maxOf { it.value }
    val padding = ((rawMax - rawMin) * 0.15f).let { if (it <= 0f) max(rawMax * 0.1f, 1f) else it }
    val minVal = (rawMin - padding).coerceAtLeast(0f)
    val maxVal = rawMax + padding
    val range = (maxVal - minVal).coerceAtLeast(0.001f)
    val selectedPoint = selectedIndex?.let { points.getOrNull(it) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (selectedPoint != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clickable { selectedIndex = null },
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = valueFormatter(selectedPoint.value),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = lineColor
                        )
                        Text(
                            text = selectedPoint.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!selectedPoint.detail.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = selectedPoint.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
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
                    text = "${points.size} Einträge · Punkt antippen",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .pointerInput(points, padXPx) {
                    detectTapGestures { offset ->
                        val usableW = (this.size.width - padXPx * 2f).coerceAtLeast(1f)
                        val nearest = points.indices.minByOrNull { idx ->
                            val x = if (points.size == 1) {
                                this.size.width / 2f
                            } else {
                                padXPx + (idx.toFloat() / (points.size - 1).toFloat()) * usableW
                            }
                            abs(offset.x - x)
                        }
                        selectedIndex = if (nearest == null || selectedIndex == nearest) null else nearest
                    }
                }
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

            val usableW = (size.width - padXPx * 2f).coerceAtLeast(1f)
            val usableH = (size.height - 16.dp.toPx()).coerceAtLeast(1f)

            val coords = points.mapIndexed { index, pt ->
                val x = if (points.size == 1) {
                    size.width / 2f
                } else {
                    padXPx + (index.toFloat() / (points.size - 1).toFloat()) * usableW
                }
                val norm = ((pt.value - minVal) / range).coerceIn(0f, 1f)
                val y = 8.dp.toPx() + (1f - norm) * usableH
                Offset(x, y)
            }

            selectedIndex?.let { selIdx ->
                coords.getOrNull(selIdx)?.let { sel ->
                    drawLine(
                        color = lineColor.copy(alpha = 0.4f),
                        start = Offset(sel.x, 0f),
                        end = Offset(sel.x, size.height),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                }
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

            coords.forEachIndexed { idx, center ->
                if (selectedIndex == idx) {
                    drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = center)
                    drawCircle(color = surfaceColor, radius = 6.5.dp.toPx(), center = center)
                    drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = center)
                } else {
                    drawCircle(color = surfaceColor, radius = 5.dp.toPx(), center = center)
                    drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = center)
                }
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
