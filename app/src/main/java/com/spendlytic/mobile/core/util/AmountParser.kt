package com.spendlytic.mobile.core.util

import kotlin.math.roundToLong

/**
 * Mirrors Frontend useExpensePage.js normalizeScannedAmount so OCR currency strings
 * (e.g. "Rp 25.000,00", "25,000.50", "15000") normalize cleanly to Rupiah integers.
 */
object AmountParser {
    private val digitsOnlyRegex = Regex("^\\d+$")
    private val nonNumericChars = Regex("[^\\d.,-]")

    fun normalizeScannedAmount(value: Any?): Long {
        if (value == null) return 0L
        if (value is Number) {
            val d = value.toDouble()
            return if (d.isFinite()) maxOf(0L, d.roundToLong()) else 0L
        }
        val raw = value.toString().trim()
        if (raw.isEmpty()) return 0L
        if (digitsOnlyRegex.matches(raw)) {
            return raw.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        }

        val cleaned = raw.replace(nonNumericChars, "")
        val lastComma = cleaned.lastIndexOf(',')
        val lastDot = cleaned.lastIndexOf('.')
        val lastSep = maxOf(lastComma, lastDot)
        val hasBoth = lastComma >= 0 && lastDot >= 0

        var integerText = cleaned
        if (lastSep >= 0) {
            val decimalLen = cleaned.length - lastSep - 1
            val intPart = cleaned.substring(0, lastSep)
            val fracPart = cleaned.substring(lastSep + 1)
            val intDigitLen = intPart.count { it.isDigit() }
            val looksLikeDecimal = decimalLen in 1..2 &&
                (hasBoth || intPart.contains('.') || intPart.contains(',') || intDigitLen > 3) &&
                digitsOnlyRegex.matches(fracPart)

            if (looksLikeDecimal) {
                integerText = intPart
            }
        }

        val digits = integerText.filter { it.isDigit() }
        return digits.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    }
}
