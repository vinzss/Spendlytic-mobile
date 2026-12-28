package com.spendlytic.mobile.domain.calculator

import com.spendlytic.mobile.core.util.DateUtils
import com.spendlytic.mobile.domain.model.ChartPoint
import com.spendlytic.mobile.domain.model.TimeFilter
import java.time.temporal.WeekFields
import java.util.Locale

data class DatedAmount(val date: String, val amount: Long)

object TrendChartCalculator {
    fun buildTrend(
        records: List<DatedAmount>,
        timeFilter: TimeFilter,
        localeCode: String = "id"
    ): List<ChartPoint> {
        if (records.isEmpty()) return emptyList()
        val parsed = records.mapNotNull { rec ->
            DateUtils.parseLocalDate(rec.date)?.let { it to rec.amount }
        }.sortedBy { it.first }

        return when (timeFilter) {
            TimeFilter.DAILY -> parsed.groupBy { it.first }
                .map { (date, list) ->
                    ChartPoint(label = "${date.dayOfMonth} ${DateUtils.monthShortLabel(date.monthValue, localeCode)}", value = list.sumOf { it.second })
                }
            TimeFilter.WEEKLY -> {
                val wf = WeekFields.of(Locale.getDefault())
                parsed.groupBy { it.first.year to it.first.get(wf.weekOfWeekBasedYear()) }
                    .map { (key, list) ->
                        val week = key.second
                        ChartPoint(label = "W$week", value = list.sumOf { it.second })
                    }
            }
            TimeFilter.MONTHLY -> parsed.groupBy { it.first.year to it.first.monthValue }
                .map { (key, list) ->
                    val (year, month) = key
                    ChartPoint(label = "${DateUtils.monthShortLabel(month, localeCode)} ${year % 100}", value = list.sumOf { it.second })
                }
            TimeFilter.YEARLY -> parsed.groupBy { it.first.year }
                .map { (year, list) ->
                    ChartPoint(label = year.toString(), value = list.sumOf { it.second })
                }
        }
    }
}
