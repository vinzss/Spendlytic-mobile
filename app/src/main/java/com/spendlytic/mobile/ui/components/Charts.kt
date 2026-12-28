package com.spendlytic.mobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.spendlytic.mobile.core.i18n.LocalAppStrings
import com.spendlytic.mobile.core.util.CurrencyFormatter
import com.spendlytic.mobile.domain.calculator.ComparisonRow
import com.spendlytic.mobile.domain.model.ChartPoint
import com.spendlytic.mobile.ui.theme.*

@Composable
fun TrendAreaChart(
    points: List<ChartPoint>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        EmptyStateBox(text = LocalAppStrings.current.emptyTransactions, modifier = modifier)
        return
    }
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val maxVal = maxOf(1L, points.maxOf { kotlin.math.abs(it.value) })

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .padding(vertical = 8.dp)
        ) {
            val h = size.height
            val w = size.width
            for (i in 0..3) {
                val y = (h / 3f) * i
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            val stepX = if (points.size <= 1) 0f else w / (points.size - 1).toFloat()
            val coords = points.mapIndexed { idx, p ->
                val x = if (points.size == 1) w / 2f else idx * stepX
                val ratio = (p.value.coerceAtLeast(0L).toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                Offset(x, h - ratio * (h - 14f) - 7f)
            }

            if (coords.size >= 2) {
                val area = Path().apply {
                    moveTo(coords.first().x, h)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, h)
                    close()
                }
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent))
                )

                val line = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(line, color = lineColor, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
            }

            coords.forEach { pt ->
                drawCircle(color = lineColor, radius = 6f, center = pt)
                drawCircle(color = Color.White, radius = 3f, center = pt)
            }
        }

        // X-axis sample labels (first, middle, last) to keep labels crisp without overlap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (points.size > 2) {
                Text(points[points.size / 2].label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (points.size > 1) {
                Text(points.last().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun CashFlowGroupedChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    if (points.isEmpty() || points.all { it.income == 0L && it.expense == 0L }) {
        EmptyStateBox(text = strings.emptyTransactions, modifier = modifier)
        return
    }

    val incomeColor = MaterialTheme.colorScheme.primary
    val expenseColor = ExpenseOrange
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val visiblePoints = if (points.size > 12) points.takeLast(12) else points
    val maxVal = maxOf(1L, visiblePoints.maxOf { maxOf(it.income, it.expense) })

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = incomeColor, label = strings.incomeTitle)
            LegendDot(color = expenseColor, label = strings.expenseTitle)
        }
        Spacer(Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val h = size.height
            val w = size.width
            for (i in 0..3) {
                val y = (h / 3f) * i
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            val groupW = w / visiblePoints.size.toFloat()
            val barW = (groupW * 0.32f).coerceIn(6f, 24f)

            visiblePoints.forEachIndexed { idx, point ->
                val centerX = idx * groupW + groupW / 2f
                val incH = (point.income.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * (h - 8f)
                val expH = (point.expense.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * (h - 8f)

                if (incH > 0f) {
                    drawRoundRect(
                        color = incomeColor,
                        topLeft = Offset(centerX - barW - 2f, h - incH),
                        size = Size(barW, incH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                if (expH > 0f) {
                    drawRoundRect(
                        color = expenseColor,
                        topLeft = Offset(centerX + 2f, h - expH),
                        size = Size(barW, expH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(visiblePoints.first().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (visiblePoints.size > 2) {
                Text(visiblePoints[visiblePoints.size / 2].label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (visiblePoints.size > 1) {
                Text(visiblePoints.last().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ActualVsAiComparisonList(
    rows: List<ComparisonRow>,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val maxPct = maxOf(1.0, rows.maxOfOrNull { maxOf(it.actualPercent, it.aiPercent) } ?: 1.0)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(color = MaterialTheme.colorScheme.primary, label = strings.mySpending)
            LegendDot(color = SafeEmerald, label = strings.aiRecommendation)
        }

        rows.forEach { row ->
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.expenseCategoryLabel(row.category),
                        style = MaterialTheme.typography.titleMedium
                    )
                    val badgeBg = if (row.isOverRecommendation) ErrorRoseSoft else SafeEmeraldSoft
                    val badgeFg = if (row.isOverRecommendation) ErrorRose else SafeEmerald
                    val statusText = if (row.isOverRecommendation) {
                        "+${String.format("%.1f", row.deltaPercent)}%"
                    } else {
                        "On Track"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                HorizontalMetricBar(
                    fraction = (row.actualPercent / maxPct).toFloat(),
                    color = MaterialTheme.colorScheme.primary,
                    label = "${String.format("%.1f", row.actualPercent)}% (${CurrencyFormatter.formatRupiah(row.actualAmount)})"
                )
                HorizontalMetricBar(
                    fraction = (row.aiPercent / maxPct).toFloat(),
                    color = SafeEmerald,
                    label = "${String.format("%.1f", row.aiPercent)}% (${CurrencyFormatter.formatRupiah(row.aiRecommendedAmount)})"
                )
            }
        }
    }
}

@Composable
private fun HorizontalMetricBar(fraction: Float, color: Color, label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(99.dp))
                    .background(color)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
