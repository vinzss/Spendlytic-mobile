package com.spendlytic.mobile.ui.screens.analysis

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.spendlytic.mobile.core.i18n.LocalAppStrings
import com.spendlytic.mobile.core.util.CurrencyFormatter
import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.domain.calculator.AnalysisCalculator
import com.spendlytic.mobile.domain.model.AnalysisHistory
import com.spendlytic.mobile.domain.model.AnalysisResult
import com.spendlytic.mobile.ui.components.*
import com.spendlytic.mobile.ui.theme.*
import com.spendlytic.mobile.ui.viewmodel.AnalysisUiState

@Composable
fun AnalyzeScreen(
    uiState: AnalysisUiState,
    availableYears: List<Int>,
    onSelectPeriod: (month: String, year: String) -> Unit,
    onRunAnalysis: (locale: String) -> Unit,
    onSaveSnapshot: (periodLabel: String) -> Unit,
    onSelectHistory: (AnalysisHistory?) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onExportCsv: (AnalysisResult, String) -> Unit,
    onExportPdf: (AnalysisResult, String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    var activeTab by remember { mutableIntStateOf(0) }
    var deleteTarget by remember { mutableStateOf<AnalysisHistory?>(null) }

    val months = remember(strings.locale) { DateUtils.monthNames(strings.locale) }
    val monthLabel = months.find { it.first == uiState.selectedMonth }?.second ?: uiState.selectedMonth
    val periodLabel = "$monthLabel ${uiState.selectedYear}"

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.btnBack)
            }
            Column {
                Text(strings.analyzeDashboard, style = MaterialTheme.typography.titleLarge)
                Text(periodLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        TabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text(strings.analysisTabAnalyze) })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text(strings.analysisTabHistory) })
        }

        if (activeTab == 0) {
            AnalyzeTabContent(
                uiState = uiState,
                periodLabel = periodLabel,
                availableYears = availableYears,
                onSelectPeriod = onSelectPeriod,
                onRunAnalysis = { onRunAnalysis(strings.locale) },
                onSaveSnapshot = { onSaveSnapshot(periodLabel) },
                onExportCsv = { onExportCsv(it, periodLabel) },
                onExportPdf = { onExportPdf(it, periodLabel) }
            )
        } else {
            HistoryTabContent(
                uiState = uiState,
                onSelectHistory = onSelectHistory,
                onRequestDelete = { deleteTarget = it },
                onExportCsv = onExportCsv,
                onExportPdf = onExportPdf
            )
        }
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus riwayat analisis?",
            description = "Snapshot analisis ${target.periodLabel} akan dihapus permanen.",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDeleteHistory(target.id)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun AnalyzeTabContent(
    uiState: AnalysisUiState,
    periodLabel: String,
    availableYears: List<Int>,
    onSelectPeriod: (String, String) -> Unit,
    onRunAnalysis: () -> Unit,
    onSaveSnapshot: () -> Unit,
    onExportCsv: (AnalysisResult) -> Unit,
    onExportPdf: (AnalysisResult) -> Unit
) {
    val strings = LocalAppStrings.current
    val ds = uiState.datasetPreview

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MonthYearFilterRow(
                selectedMonth = uiState.selectedMonth,
                selectedYear = uiState.selectedYear,
                availableYears = availableYears,
                onFilterChange = { m, y ->
                    onSelectPeriod(
                        m.ifBlank { uiState.selectedMonth },
                        y.ifBlank { uiState.selectedYear }
                    )
                }
            )
        }

        // Dataset Preview (12 metrics summary)
        item {
            SpendlyticCard {
                Text("Dataset Preview ($periodLabel)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                DatasetRow(strings.totalIncome, ds.income)
                DatasetRow(strings.totalExpense, ds.totalExpense)
                DatasetRow(strings.savingsTitle, ds.savings)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DatasetRow("Housing (Exp / Bud)", ds.housingExpense, ds.housingBudget)
                DatasetRow("Transport (Exp / Bud)", ds.transportationExpense, ds.transportationBudget)
                DatasetRow("Food (Exp / Bud)", ds.foodExpense, ds.foodBudget)
                DatasetRow("Utilities (Exp / Bud)", ds.utilitiesExpense, ds.utilitiesBudget)
                DatasetRow("Entertainment (Exp / Bud)", ds.entertainmentExpense, ds.entertainmentBudget)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onRunAnalysis,
                    enabled = !uiState.isAnalyzing,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (uiState.isAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (uiState.isAnalyzing) strings.loading else strings.analyze)
                }
            }
        }

        if (!uiState.analyzeError.isNullOrBlank()) {
            item { FeedbackBanner(uiState.analyzeError, isError = true) }
        }
        if (!uiState.saveMessage.isNullOrBlank()) {
            item { FeedbackBanner(uiState.saveMessage, isError = false) }
        }

        uiState.result?.let { res ->
            item {
                AnalysisResultBody(
                    result = res,
                    showSave = true,
                    isSaving = uiState.isSaving,
                    onSaveSnapshot = onSaveSnapshot,
                    onExportCsv = { onExportCsv(res) },
                    onExportPdf = { onExportPdf(res) }
                )
            }
        }
    }
}

@Composable
private fun HistoryTabContent(
    uiState: AnalysisUiState,
    onSelectHistory: (AnalysisHistory?) -> Unit,
    onRequestDelete: (AnalysisHistory) -> Unit,
    onExportCsv: (AnalysisResult, String) -> Unit,
    onExportPdf: (AnalysisResult, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val selected = uiState.selectedHistory

    if (selected != null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TextButton(onClick = { onSelectHistory(null) }, contentPadding = PaddingValues(0.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.btnBack} (${selected.periodLabel})")
                }
            }
            item {
                AnalysisResultBody(
                    result = selected.result,
                    showSave = false,
                    isSaving = false,
                    onSaveSnapshot = {},
                    onExportCsv = { onExportCsv(selected.result, selected.periodLabel) },
                    onExportPdf = { onExportPdf(selected.result, selected.periodLabel) }
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (uiState.isHistoryLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (uiState.histories.isEmpty()) {
            item { EmptyStateBox(strings.emptyAnalysisHistory) }
        } else {
            items(uiState.histories, key = { it.id }) { item ->
                SpendlyticCard(modifier = Modifier.clickable { onSelectHistory(item) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.periodLabel, style = MaterialTheme.typography.titleMedium)
                            Text(item.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                DateUtils.formatDisplayDate(item.createdAt, strings.locale),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onRequestDelete(item) }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.btnDelete, tint = ErrorRose)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisResultBody(
    result: AnalysisResult,
    showSave: Boolean,
    isSaving: Boolean,
    onSaveSnapshot: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit
) {
    val strings = LocalAppStrings.current
    val rows = remember(result) { AnalysisCalculator.buildComparisonRows(result) }
    var expandGenAi by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SpendlyticCard {
            Text(result.summary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text("Status: ${result.financialStatus}") })
                AssistChip(onClick = {}, label = { Text("Level: ${result.financialLevel}") })
            }
            Spacer(Modifier.height(12.dp))
            Text(strings.actualVsAiTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            ActualVsAiComparisonList(rows = rows)
        }

        // Optional GenAI Recommendation Panel
        SpendlyticCard {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expandGenAi = !expandGenAi },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.optionalRecommendation, style = MaterialTheme.typography.titleMedium)
                Icon(if (expandGenAi) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
            }
            if (expandGenAi) {
                Spacer(Modifier.height(10.dp))
                if (result.genAiStatus == "available" && result.genAiInsight.isNotBlank()) {
                    val sections = remember(result.genAiInsight) { AnalysisCalculator.parseGenAiSections(result.genAiInsight) }
                    sections.forEach { sec ->
                        if (sec.heading.isNotBlank()) {
                            Text(sec.heading, style = MaterialTheme.typography.labelLarge, color = SafeEmerald)
                        }
                        sec.items.forEach { line ->
                            Text(line, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                } else {
                    Text(
                        result.genAiError.ifBlank { "Rekomendasi opsional GenAI belum aktif. Hasil TensorFlow utama tetap tersedia." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Action Buttons (Save Snapshot, Export CSV, Export PDF)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (showSave) {
                Button(
                    onClick = onSaveSnapshot,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (isSaving) strings.loading else strings.saveAnalysis)
                }
            }
            OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                Text("CSV")
            }
            Button(
                onClick = onExportPdf,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = ExpenseOrange),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("PDF")
            }
        }
    }
}

@Composable
private fun DatasetRow(label: String, primary: Long, secondary: Long? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val valueText = if (secondary != null) {
            "${CurrencyFormatter.formatRupiah(primary)} / ${CurrencyFormatter.formatRupiah(secondary)}"
        } else {
            CurrencyFormatter.formatRupiah(primary)
        }
        Text(valueText, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"))
    }
}
