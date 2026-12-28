package com.spendlytic.mobile.core.util

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayIso(): String = LocalDate.now().format(isoFormatter)

    fun currentMonthPadded(): String = LocalDate.now().monthValue.toString().padStart(2, '0')

    fun currentYearString(): String = LocalDate.now().year.toString()

    fun parseLocalDate(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        val candidate = raw.trim().take(10)
        return runCatching { LocalDate.parse(candidate, isoFormatter) }.getOrNull()
    }

    fun formatDisplayDate(raw: String?, localeCode: String = "id"): String {
        val date = parseLocalDate(raw) ?: return "-"
        val locale = if (localeCode == "en") Locale.US else Locale("id", "ID")
        val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
        return date.format(formatter)
    }

    fun monthNames(localeCode: String = "id"): List<Pair<String, String>> {
        val names = if (localeCode == "en") {
            listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        } else {
            listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
        }
        return names.mapIndexed { idx, label -> (idx + 1).toString().padStart(2, '0') to label }
    }

    fun monthShortLabel(month: Int, localeCode: String = "id"): String {
        val idShort = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        val enShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val list = if (localeCode == "en") enShort else idShort
        return list.getOrElse(month - 1) { month.toString().padStart(2, '0') }
    }

    fun daysInMonth(year: Int, month: Int): Int =
        runCatching { YearMonth.of(year, month).lengthOfMonth() }.getOrDefault(30)
}
