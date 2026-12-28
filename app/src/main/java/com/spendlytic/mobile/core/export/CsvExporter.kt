package com.spendlytic.mobile.core.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.spendlytic.mobile.domain.model.AnalysisResult
import com.spendlytic.mobile.domain.model.Expense
import com.spendlytic.mobile.domain.model.ExpenseCategory
import com.spendlytic.mobile.domain.model.Income
import com.spendlytic.mobile.domain.model.MonthlyReport
import java.io.File

/**
 * Exports transactions, monthly reports, and AI analysis to CSV while neutralizing
 * spreadsheet formula prefixes (=, +, -, @, tab, CR) against CSV injection.
 */
object CsvExporter {
    private val formulaPrefixes = setOf('=', '+', '-', '@', '\t', '\r')

    fun escapeCsvCell(value: Any?): String {
        val raw = value?.toString().orEmpty()
        val trimmedLeading = raw.trimStart()
        val safe = if (trimmedLeading.isNotEmpty() && trimmedLeading[0] in formulaPrefixes) {
            "'$raw"
        } else {
            raw
        }
        return "\"${safe.replace("\"", "\"\"")}\""
    }

    fun buildRowsCsv(rows: List<List<Any?>>): String =
        rows.joinToString("\n") { row -> row.joinToString(",") { escapeCsvCell(it) } }

    fun exportIncomes(context: Context, incomes: List<Income>): File {
        val rows = mutableListOf<List<Any?>>(listOf("Title", "Amount", "Date", "Category", "Note"))
        incomes.forEach {
            rows += listOf(it.title, it.amount, it.date, it.category.apiValue, it.note)
        }
        return writeExportFile(context, "spendlytic-incomes.csv", buildRowsCsv(rows))
    }

    fun exportExpenses(context: Context, expenses: List<Expense>): File {
        val rows = mutableListOf<List<Any?>>(listOf("Title", "Amount", "Date", "Category", "Note"))
        expenses.forEach {
            rows += listOf(it.title, it.amount, it.date, it.category.apiValue, it.note)
        }
        return writeExportFile(context, "spendlytic-expenses.csv", buildRowsCsv(rows))
    }

    fun exportMonthlyReport(context: Context, report: MonthlyReport): File {
        val rows = mutableListOf<List<Any?>>(
            listOf("Spendlytic Financial Report"),
            listOf("Period", report.periodLabel),
            emptyList(),
            listOf("Metric", "Value"),
            listOf("Total Income", report.totalIncome),
            listOf("Total Expense", report.totalExpense),
            listOf("Net Balance", report.netBalance),
            listOf("Budget Planned", report.budgetAnalysis.totalPlanned),
            listOf("Budget Used", report.budgetUsed),
            listOf("Saving Target", report.savingSummary.totalTarget),
            listOf("Saving Collected", report.savingSummary.totalSaved),
            emptyList(),
            listOf("Budget by Category", "Planned", "Actual", "Remaining", "Status")
        )
        report.budgetAnalysis.categories.forEach {
            rows += listOf(it.category.aiKey, it.plannedAmount, it.actualAmount, it.remaining, it.status.name)
        }
        val slug = toSafeSlug(report.periodLabel)
        return writeExportFile(context, "spendlytic-report-$slug.csv", buildRowsCsv(rows))
    }

    fun exportAnalysis(context: Context, result: AnalysisResult, periodLabel: String): File {
        val rows = mutableListOf<List<Any?>>(
            listOf("Spendlytic AI Analysis"),
            listOf("Period", periodLabel),
            listOf("Summary", result.summary),
            listOf("Financial Status", result.financialStatus),
            listOf("Financial Level", result.financialLevel),
            listOf("Savings Status", result.savingsStatus),
            listOf("Income", result.dataset.income),
            listOf("Total Expense", result.dataset.totalExpense),
            emptyList(),
            listOf("Category", "Actual %", "AI Optimal %", "Actual Amount")
        )
        ExpenseCategory.entries.forEach { cat ->
            val actualPct = result.actualPercentage[cat.aiKey] ?: 0.0
            val aiPct = result.aiRecommendation[cat.aiKey] ?: 0.0
            rows += listOf(cat.aiKey, String.format("%.1f", actualPct), String.format("%.1f", aiPct), result.dataset.expenseFor(cat))
        }
        if (result.genAiInsight.isNotBlank()) {
            rows.add(emptyList())
            rows.add(listOf("Optional GenAI Recommendation", result.genAiInsight))
        }
        val slug = toSafeSlug(periodLabel)
        return writeExportFile(context, "spendlytic-analysis-$slug.csv", buildRowsCsv(rows))
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name))
    }

    private fun writeExportFile(context: Context, fileName: String, content: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    private fun toSafeSlug(label: String): String =
        label.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "all" }
}
