package com.spendlytic.mobile.domain.calculator

import com.spendlytic.mobile.domain.model.AnalysisResult
import com.spendlytic.mobile.domain.model.ExpenseCategory

data class ComparisonRow(
    val category: ExpenseCategory,
    val actualPercent: Double,
    val aiPercent: Double,
    val deltaPercent: Double,
    val actualAmount: Long,
    val aiRecommendedAmount: Long,
    val isOverRecommendation: Boolean
)

data class RecommendationSection(
    val heading: String,
    val items: List<String>
)

object AnalysisCalculator {

    fun buildComparisonRows(result: AnalysisResult): List<ComparisonRow> {
        val income = result.dataset.income.toDouble()
        return ExpenseCategory.entries.map { cat ->
            val actualPct = result.actualPercentage[cat.aiKey] ?: 0.0
            val aiPct = result.aiRecommendation[cat.aiKey] ?: 0.0
            val delta = actualPct - aiPct
            val actualAmount = result.dataset.expenseFor(cat)
            val recAmount = maxOf(0L, ((income * aiPct) / 100.0).toLong())
            ComparisonRow(
                category = cat,
                actualPercent = actualPct,
                aiPercent = aiPct,
                deltaPercent = delta,
                actualAmount = actualAmount,
                aiRecommendedAmount = recAmount,
                isOverRecommendation = actualPct > aiPct
            )
        }
    }

    fun parseGenAiSections(rawText: String): List<RecommendationSection> {
        val cleaned = rawText
            .replace("**", "")
            .replace("*", "")
            .replace(Regex("^\\s*[-•]\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("^\\s*\\d+\\.\\s+", RegexOption.MULTILINE), "")
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        val labelRegex = Regex(
            "^(Kondisi|Prioritas|Rekomendasi|Kesimpulan|Penutup|Condition|Overall|Priority|Recommendation|Recommendations|Conclusion|Closing):\\s*(.*)$",
            RegexOption.IGNORE_CASE
        )

        val sections = mutableListOf<RecommendationSection>()
        var currentHeading = ""
        val buffer = mutableListOf<String>()

        fun flush() {
            if (buffer.isNotEmpty()) {
                sections += RecommendationSection(currentHeading, buffer.toList())
                buffer.clear()
            }
        }

        cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            val match = labelRegex.matchEntire(line)
            if (match != null) {
                flush()
                currentHeading = match.groupValues[1].trim()
                val rest = match.groupValues[2].trim()
                if (rest.isNotEmpty()) buffer += rest
            } else {
                buffer += line
            }
        }
        flush()
        return sections
    }
}
