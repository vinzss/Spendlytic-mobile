package com.spendlytic.mobile.core.export

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvExporterSecurityTest {
    @Test
    fun neutralizesSpreadsheetFormulaInjection() {
        assertEquals("\"'=CMD|' /C calc'!A0\"", CsvExporter.escapeCsvCell("=CMD|' /C calc'!A0"))
        assertEquals("\"'+1+1\"", CsvExporter.escapeCsvCell("+1+1"))
        assertEquals("\"'-2+3\"", CsvExporter.escapeCsvCell("-2+3"))
        assertEquals("\"'@SUM(A1:A2)\"", CsvExporter.escapeCsvCell("@SUM(A1:A2)"))
        assertEquals("\"Makan Siang\"", CsvExporter.escapeCsvCell("Makan Siang"))
    }
}
