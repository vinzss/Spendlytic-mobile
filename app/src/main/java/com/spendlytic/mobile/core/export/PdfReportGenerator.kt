package com.spendlytic.mobile.core.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.spendlytic.mobile.core.util.CurrencyFormatter
import com.spendlytic.mobile.domain.model.AnalysisResult
import com.spendlytic.mobile.domain.model.ExpenseCategory
import com.spendlytic.mobile.domain.model.MonthlyReport
import java.io.File
import java.io.FileOutputStream

/**
 * Generates A4 PDF financial reports & AI analysis snapshots natively via Android PdfDocument,
 * mirroring the visual structure (header, 4 summary cards, charts, tables) of React jsPDF exports.
 */
object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private val brandPurple = Color.rgb(76, 23, 90)
    private val brandOrange = Color.rgb(255, 107, 0)
    private val brandEmerald = Color.rgb(16, 185, 129)
    private val textDark = Color.rgb(24, 24, 38)
    private val textMuted = Color.rgb(100, 116, 139)
    private val borderGray = Color.rgb(226, 232, 240)
    private val softBg = Color.rgb(248, 250, 252)

    fun generateMonthlyReportPdf(context: Context, report: MonthlyReport): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawHeader(canvas, "Financial Report", report.periodLabel)
        y = drawSummaryCards(
            canvas,
            y + 14f,
            listOf(
                SummaryBox("INCOME", CurrencyFormatter.formatRupiah(report.totalIncome), brandPurple),
                SummaryBox("EXPENSE", CurrencyFormatter.formatRupiah(report.totalExpense), brandOrange),
                SummaryBox("NET BALANCE", CurrencyFormatter.formatRupiah(report.netBalance), brandPurple),
                SummaryBox("BUDGET USED", CurrencyFormatter.formatRupiah(report.budgetUsed), brandOrange)
            )
        )

        y = drawSectionHeading(canvas, "Budget vs Actual by Category", y + 24f)
        val maxBudgetVal = maxOf(
            1L,
            report.budgetAnalysis.categories.maxOfOrNull { maxOf(it.plannedAmount, it.actualAmount) } ?: 1L
        )
        report.budgetAnalysis.categories.forEach { item ->
            y = drawComparisonBarRow(
                canvas = canvas,
                y = y + 10f,
                label = item.category.aiKey,
                firstVal = item.plannedAmount,
                secondVal = item.actualAmount,
                maxVal = maxBudgetVal,
                firstColor = brandPurple,
                secondColor = brandOrange,
                rightLabel = "${CurrencyFormatter.formatRupiah(item.actualAmount)} / ${CurrencyFormatter.formatRupiah(item.plannedAmount)}"
            )
        }

        y = drawSectionHeading(canvas, "Saving & Budget Summary", y + 26f)
        val summaryRows = listOf(
            "Saving Target" to CurrencyFormatter.formatRupiah(report.savingSummary.totalTarget),
            "Saving Collected" to CurrencyFormatter.formatRupiah(report.savingSummary.totalSaved),
            "Saving Remaining" to CurrencyFormatter.formatRupiah(report.savingSummary.remaining),
            "Budget Planned" to CurrencyFormatter.formatRupiah(report.budgetAnalysis.totalPlanned),
            "Budget Remaining" to CurrencyFormatter.formatRupiah(report.budgetAnalysis.remaining)
        )
        summaryRows.forEach { (k, v) ->
            y = drawKeyValueRow(canvas, y + 6f, k, v)
        }

        if (report.topCategories.isNotEmpty() && y < PAGE_HEIGHT - 130f) {
            y = drawSectionHeading(canvas, "Top Expense Categories", y + 22f)
            report.topCategories.take(5).forEach { cat ->
                if (y < PAGE_HEIGHT - 55f) {
                    y = drawKeyValueRow(
                        canvas,
                        y + 6f,
                        "${cat.category.aiKey} (${String.format("%.1f", cat.percentage)}%)",
                        CurrencyFormatter.formatRupiah(cat.amount)
                    )
                }
            }
        }

        drawFooter(canvas, 1, 1)
        document.finishPage(page)

        val slug = report.periodLabel.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "all" }
        return saveDocument(context, document, "spendlytic-report-$slug.pdf")
    }

    fun generateAnalysisPdf(context: Context, result: AnalysisResult, periodLabel: String): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawHeader(canvas, "AI Financial Analysis", periodLabel)
        y = drawSummaryCards(
            canvas,
            y + 14f,
            listOf(
                SummaryBox("INCOME", CurrencyFormatter.formatRupiah(result.dataset.income), brandPurple),
                SummaryBox("EXPENSE", CurrencyFormatter.formatRupiah(result.dataset.totalExpense), brandOrange),
                SummaryBox("STATUS", result.financialStatus, brandEmerald),
                SummaryBox("LEVEL", result.financialLevel, brandPurple)
            )
        )

        y = drawSectionHeading(canvas, "Actual Spending vs AI Recommendation (%)", y + 24f)
        val maxPct = maxOf(
            1.0,
            ExpenseCategory.entries.maxOf { cat ->
                maxOf(result.actualPercentage[cat.aiKey] ?: 0.0, result.aiRecommendation[cat.aiKey] ?: 0.0)
            }
        )
        ExpenseCategory.entries.forEach { cat ->
            val actual = result.actualPercentage[cat.aiKey] ?: 0.0
            val ai = result.aiRecommendation[cat.aiKey] ?: 0.0
            y = drawComparisonBarRow(
                canvas = canvas,
                y = y + 10f,
                label = cat.aiKey,
                firstVal = (actual * 10).toLong(),
                secondVal = (ai * 10).toLong(),
                maxVal = (maxPct * 10).toLong().coerceAtLeast(1L),
                firstColor = brandPurple,
                secondColor = brandEmerald,
                rightLabel = "${String.format("%.1f", actual)}% vs ${String.format("%.1f", ai)}%"
            )
        }

        if (result.genAiInsight.isNotBlank()) {
            y = drawSectionHeading(canvas, "Optional Recommendation (GenAI)", y + 24f)
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textDark
                textSize = 10f
            }
            val maxWidth = PAGE_WIDTH - MARGIN * 2
            val words = result.genAiInsight.replace("\n", " ").split(Regex("\\s+"))
            var line = StringBuilder()
            y += 14f
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (bodyPaint.measureText(candidate) > maxWidth) {
                    if (y < PAGE_HEIGHT - 45f) {
                        canvas.drawText(line.toString(), MARGIN, y, bodyPaint)
                        y += 14f
                    }
                    line = StringBuilder(word)
                } else {
                    line = StringBuilder(candidate)
                }
            }
            if (line.isNotEmpty() && y < PAGE_HEIGHT - 45f) {
                canvas.drawText(line.toString(), MARGIN, y, bodyPaint)
            }
        }

        drawFooter(canvas, 1, 1)
        document.finishPage(page)

        val slug = periodLabel.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "analysis" }
        return saveDocument(context, document, "spendlytic-analysis-$slug.pdf")
    }

    private data class SummaryBox(val label: String, val value: String, val accentColor: Int)

    private fun drawHeader(canvas: Canvas, subtitle: String, periodLabel: String): Float {
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandPurple
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 10f
        }
        canvas.drawText("Spendlytic", MARGIN, MARGIN + 18f, brandPaint)
        canvas.drawText(subtitle, MARGIN, MARGIN + 36f, subPaint)
        canvas.drawText("Student Financial Management • Mobile Export", MARGIN, MARGIN + 50f, mutedPaint)

        val badgeRect = RectF(PAGE_WIDTH - MARGIN - 135f, MARGIN + 4f, PAGE_WIDTH - MARGIN, MARGIN + 44f)
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderGray
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(badgeRect, 8f, 8f, cardFill)
        canvas.drawRoundRect(badgeRect, 8f, 8f, cardStroke)
        canvas.drawText("PERIODE", badgeRect.left + 10f, badgeRect.top + 16f, mutedPaint)
        canvas.drawText(periodLabel.take(18), badgeRect.left + 10f, badgeRect.top + 32f, subPaint.apply { textSize = 11f })

        val linePaint = Paint().apply { color = borderGray; strokeWidth = 1f }
        canvas.drawLine(MARGIN, MARGIN + 62f, PAGE_WIDTH - MARGIN, MARGIN + 62f, linePaint)
        return MARGIN + 66f
    }

    private fun drawSummaryCards(canvas: Canvas, startY: Float, boxes: List<SummaryBox>): Float {
        val gap = 10f
        val boxW = (PAGE_WIDTH - MARGIN * 2 - gap * (boxes.size - 1)) / boxes.size
        val boxH = 54f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderGray
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        boxes.forEachIndexed { idx, box ->
            val left = MARGIN + idx * (boxW + gap)
            val rect = RectF(left, startY, left + boxW, startY + boxH)
            canvas.drawRoundRect(rect, 8f, 8f, fill)
            canvas.drawRoundRect(rect, 8f, 8f, stroke)
            canvas.drawText(box.label, left + 10f, startY + 18f, labelPaint)
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = box.accentColor
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(box.value.take(16), left + 10f, startY + 39f, valuePaint)
        }
        return startY + boxH
    }

    private fun drawSectionHeading(canvas: Canvas, title: String, y: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title, MARGIN, y, paint)
        return y + 6f
    }

    private fun drawComparisonBarRow(
        canvas: Canvas,
        y: Float,
        label: String,
        firstVal: Long,
        secondVal: Long,
        maxVal: Long,
        firstColor: Int,
        secondColor: Int,
        rightLabel: String
    ): Float {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(label, MARGIN, y + 10f, labelPaint)
        canvas.drawText(rightLabel, PAGE_WIDTH - MARGIN, y + 10f, valuePaint)

        val trackLeft = MARGIN
        val trackW = PAGE_WIDTH - MARGIN * 2
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }
        val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = firstColor }
        val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondColor }

        val w1 = (firstVal.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * trackW
        val w2 = (secondVal.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * trackW

        canvas.drawRoundRect(RectF(trackLeft, y + 15f, trackLeft + trackW, y + 21f), 3f, 3f, trackPaint)
        canvas.drawRoundRect(RectF(trackLeft, y + 15f, trackLeft + w1, y + 21f), 3f, 3f, p1)
        canvas.drawRoundRect(RectF(trackLeft, y + 24f, trackLeft + trackW, y + 30f), 3f, 3f, trackPaint)
        canvas.drawRoundRect(RectF(trackLeft, y + 24f, trackLeft + w2, y + 30f), 3f, 3f, p2)
        return y + 34f
    }

    private fun drawKeyValueRow(canvas: Canvas, y: Float, key: String, value: String): Float {
        val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textDark; textSize = 10f }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply { color = borderGray; strokeWidth = 0.7f }
        canvas.drawText(key, MARGIN, y + 14f, keyPaint)
        canvas.drawText(value, PAGE_WIDTH - MARGIN, y + 14f, valPaint)
        canvas.drawLine(MARGIN, y + 21f, PAGE_WIDTH - MARGIN, y + 21f, linePaint)
        return y + 21f
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int, totalPages: Int) {
        val footerY = PAGE_HEIGHT - 22f
        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandPurple
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Spendlytic Mobile", MARGIN, footerY, leftPaint)
        canvas.drawText("Page $pageNum of $totalPages", PAGE_WIDTH - MARGIN, footerY, rightPaint)
    }

    private fun saveDocument(context: Context, document: PdfDocument, fileName: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        try {
            FileOutputStream(file).use { fos -> document.writeTo(fos) }
        } finally {
            document.close()
        }
        return file
    }
}
