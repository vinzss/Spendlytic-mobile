package com.spendlytic.mobile.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendlytic.mobile.core.i18n.LocalAppStrings
import com.spendlytic.mobile.core.util.CurrencyFormatter
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.domain.model.*
import com.spendlytic.mobile.ui.components.*
import com.spendlytic.mobile.ui.theme.*
import com.spendlytic.mobile.ui.viewmodel.DashboardUiState
import java.time.LocalTime

@Composable
fun DashboardScreen(
    user: User?,
    uiState: DashboardUiState,
    onRefresh: () -> Unit,
    onUpdatePeriod: (PeriodFilter) -> Unit,
    onUpdateSort: (TransactionSortOption) -> Unit,
    onNavigateIncome: () -> Unit,
    onNavigateExpense: () -> Unit,
    onOpenAnalyze: () -> Unit,
    onExportReportCsv: () -> Unit,
    onExportReportPdf: () -> Unit,
    onClearFeedback: () -> Unit
) {
    val strings = LocalAppStrings.current
    val firstName = user?.name?.trim()?.split(" ")?.firstOrNull().orEmpty().ifBlank { "Spendlytic" }
    val greeting = remember(strings.locale) { getGreeting(strings.locale) }
    val summary = uiState.summary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("$greeting, $firstName", style = MaterialTheme.typography.headlineMedium)
                Text(
                    strings.dashboardSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!uiState.errorMessage.isNullOrBlank()) {
            item { FeedbackBanner(uiState.errorMessage, isError = true, onDismiss = onClearFeedback) }
        }
        if (!uiState.infoMessage.isNullOrBlank()) {
            item { FeedbackBanner(uiState.infoMessage, isError = false, onDismiss = onClearFeedback) }
        }

        // Quick Actions
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onNavigateIncome,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.incomeTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onNavigateExpense,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseOrange),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.expenseTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onOpenAnalyze,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.analyze, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Period Filter Bar (All Year, Year, Month, Month Range, Year Range, Date Range)
        item {
            DashboardPeriodChips(
                active = uiState.periodFilter,
                availableYears = summary?.availableYears ?: listOf(DateUtils.currentYearString().toInt()),
                onSelect = onUpdatePeriod
            )
        }

        if (uiState.isLoading && summary == null) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (summary != null) {
            // Net Balance + Burn Rate Hero Card
            item {
                NetBalanceCard(
                    balance = summary.totalBalance,
                    burnRate = summary.expenseRatio
                )
            }

            // 4 Core Metrics (2x2 Grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            title = strings.totalIncome,
                            value = CurrencyFormatter.formatRupiah(summary.totalIncome),
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            title = strings.totalExpense,
                            value = CurrencyFormatter.formatRupiah(summary.totalExpense),
                            icon = Icons.AutoMirrored.Filled.TrendingDown,
                            accentColor = ExpenseOrange,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            title = strings.savingsProgress,
                            value = "${String.format("%.1f", summary.savingProgress)}%",
                            icon = Icons.Default.Savings,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            title = strings.budgetUsed,
                            value = "${String.format("%.1f", summary.budgetUsage)}%",
                            icon = Icons.Default.PieChart,
                            accentColor = WarningAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Cash Flow Chart
            item {
                SpendlyticCard {
                    Text(strings.cashFlow, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    CashFlowGroupedChart(points = summary.cashFlowChart)
                }
            }

            // Earning Overview Chart
            item {
                SpendlyticCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.earningOverview, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${String.format("%.1f", summary.earningOverviewSavingRate)}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = SafeEmerald
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    TrendAreaChart(
                        points = summary.earningOverviewChart,
                        lineColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Insight Panels: Top Spending, Recent Savings, Recent Budgets
            item {
                SpendlyticCard {
                    Text(strings.spendingByCategory, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    if (summary.categorySpending.isEmpty()) {
                        EmptyStateBox(strings.emptyTransactions)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            summary.categorySpending.forEach { cat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(strings.expenseCategoryLabel(cat.category), style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${String.format("%.1f", cat.percentage)}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        CurrencyFormatter.formatRupiah(cat.amount),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = ExpenseOrange
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Transactions with Sort Options
            item {
                RecentTransactionsCard(
                    transactions = summary.recentTransactions,
                    sortOption = uiState.sortOption,
                    onSortChange = onUpdateSort
                )
            }

            // Monthly Report Panel + Export CSV & PDF
            item {
                val report = uiState.monthlyReport
                SpendlyticCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.reportsTitle, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = report?.periodLabel ?: strings.filterAllYears,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onExportReportCsv,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.exportCsv)
                        }
                        Button(
                            onClick = onExportReportPdf,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ExpenseOrange)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.exportPdf)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NetBalanceCard(balance: Long, burnRate: Double) {
    val strings = LocalAppStrings.current
    val isSafe = balance >= 0L
    val normalizedBurn = burnRate.coerceIn(0.0, 100.0)

    SpendlyticCard(contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.totalBalance, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (isSafe) strings.budgetSafe else strings.budgetOver,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSafe) SafeEmerald else ExpenseOrange,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (isSafe) SafeEmeraldSoft else ExpenseOrangeSoft)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = CurrencyFormatter.formatRupiah(balance),
            style = MaterialTheme.typography.displaySmall,
            color = if (isSafe) MaterialTheme.colorScheme.onSurface else ExpenseOrange
        )
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(strings.burnRate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${normalizedBurn.toInt()}%", style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((normalizedBurn / 100.0).toFloat())
                    .clip(RoundedCornerShape(99.dp))
                    .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, ExpenseOrange)))
            )
        }
    }
}

@Composable
private fun DashboardPeriodChips(
    active: PeriodFilter,
    availableYears: List<Int>,
    onSelect: (PeriodFilter) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentYear = availableYears.lastOrNull()?.toString() ?: DateUtils.currentYearString()
    val currentMonth = DateUtils.currentMonthPadded()

    val presets = listOf(
        strings.filterAllYears to PeriodFilter(mode = PeriodMode.ALL_YEARS),
        currentYear to PeriodFilter(mode = PeriodMode.YEAR, year = currentYear),
        "${DateUtils.monthShortLabel(currentMonth.toInt(), strings.locale)} $currentYear" to
            PeriodFilter(mode = PeriodMode.MONTH, month = currentMonth, year = currentYear),
        "Q1-Q2 $currentYear" to PeriodFilter(mode = PeriodMode.MONTH_RANGE, year = currentYear, startMonth = "01", endMonth = "06"),
        "Q3-Q4 $currentYear" to PeriodFilter(mode = PeriodMode.MONTH_RANGE, year = currentYear, startMonth = "07", endMonth = "12")
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(presets) { (label, filter) ->
            val selected = active.mode == filter.mode && active.year == filter.year &&
                active.month == filter.month && active.startMonth == filter.startMonth
            FilterChip(
                selected = selected,
                onClick = { onSelect(filter) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun RecentTransactionsCard(
    transactions: List<UnifiedTransaction>,
    sortOption: TransactionSortOption,
    onSortChange: (TransactionSortOption) -> Unit
) {
    val strings = LocalAppStrings.current
    var sortMenuOpen by remember { mutableStateOf(false) }

    SpendlyticCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.recentTransaction, style = MaterialTheme.typography.titleLarge)
            Box {
                AssistChip(
                    onClick = { sortMenuOpen = true },
                    label = { Text(sortLabel(sortOption, strings.locale)) },
                    trailingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                    TransactionSortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(sortLabel(option, strings.locale)) },
                            onClick = {
                                sortMenuOpen = false
                                onSortChange(option)
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (transactions.isEmpty()) {
            EmptyStateBox(strings.emptyTransactions)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                transactions.forEach { tx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val tint = if (tx.isIncome) MaterialTheme.colorScheme.primary else ErrorRose
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tint.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (tx.isIncome) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(tx.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${tx.category.uppercase()} • ${DateUtils.formatDisplayDate(tx.date, strings.locale)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "${if (tx.isIncome) "+" else "-"}${CurrencyFormatter.formatRupiah(tx.amount)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                            color = if (tx.isIncome) MaterialTheme.colorScheme.primary else ErrorRose
                        )
                    }
                }
            }
        }
    }
}

private fun sortLabel(option: TransactionSortOption, locale: String): String = when (option) {
    TransactionSortOption.LATEST -> if (locale == "en") "Latest" else "Terbaru"
    TransactionSortOption.OLDEST -> if (locale == "en") "Oldest" else "Terlama"
    TransactionSortOption.HIGHEST -> if (locale == "en") "Highest" else "Tertinggi"
    TransactionSortOption.LOWEST -> if (locale == "en") "Lowest" else "Terendah"
}

private fun getGreeting(locale: String): String {
    val hour = LocalTime.now().hour
    return if (locale == "en") {
        when {
            hour < 11 -> "Good morning"
            hour < 15 -> "Good afternoon"
            hour < 18 -> "Good evening"
            else -> "Good night"
        }
    } else {
        when {
            hour < 11 -> "Selamat pagi"
            hour < 15 -> "Selamat siang"
            hour < 18 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }
}
