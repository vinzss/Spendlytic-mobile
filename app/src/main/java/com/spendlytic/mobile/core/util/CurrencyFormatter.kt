package com.spendlytic.mobile.core.util

import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {
    private val indonesiaLocale = Locale("id", "ID")

    fun formatRupiah(amount: Long): String {
        val nf = NumberFormat.getNumberInstance(indonesiaLocale)
        val sign = if (amount < 0) "-" else ""
        return "${sign}Rp${nf.format(kotlin.math.abs(amount))}"
    }

    fun formatRupiah(amount: Double): String = formatRupiah(kotlin.math.round(amount).toLong())

    fun formatInputDigits(raw: String): Pair<String, String> {
        val digits = raw.filter { it.isDigit() }.take(15)
        if (digits.isEmpty()) return "" to ""
        val parsed = digits.toLongOrNull() ?: 0L
        val formatted = NumberFormat.getNumberInstance(indonesiaLocale).format(parsed)
        return digits to formatted
    }

    fun onlyDigits(raw: String): String = raw.filter { it.isDigit() }.take(15)
}
