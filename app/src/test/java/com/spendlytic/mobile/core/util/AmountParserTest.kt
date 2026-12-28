package com.spendlytic.mobile.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountParserTest {
    @Test
    fun normalizesIndonesianRupiahStrings() {
        assertEquals(25000L, AmountParser.normalizeScannedAmount("Rp 25.000,00"))
        assertEquals(150000L, AmountParser.normalizeScannedAmount("150.000"))
        assertEquals(42500L, AmountParser.normalizeScannedAmount("42,500.00"))
        assertEquals(18000L, AmountParser.normalizeScannedAmount(18000))
        assertEquals(0L, AmountParser.normalizeScannedAmount(""))
    }
}
