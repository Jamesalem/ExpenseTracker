package com.jamesalem.expensetracker.data.util

import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.TimeEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExportUtilsTest {

    @Test
    fun testPlainFieldIsLeftAlone() {
        assertEquals("Groceries", ExportUtils.escapeCsvField("Groceries"))
        assertEquals("", ExportUtils.escapeCsvField(null))
    }

    @Test
    fun testCommaQuoteAndNewlineAreQuoted() {
        assertEquals("\"Coffee, black\"", ExportUtils.escapeCsvField("Coffee, black"))
        assertEquals("\"He said \"\"hi\"\"\"", ExportUtils.escapeCsvField("He said \"hi\""))
        assertEquals("\"line one\nline two\"", ExportUtils.escapeCsvField("line one\nline two"))
        assertEquals("\"carriage\rreturn\"", ExportUtils.escapeCsvField("carriage\rreturn"))
    }

    @Test
    fun testFormulaLeadingCharactersAreNeutralised() {
        assertEquals("'=SUM(A1:A9)", ExportUtils.escapeCsvField("=SUM(A1:A9)"))
        assertEquals("'+1", ExportUtils.escapeCsvField("+1"))
        assertEquals("'-1", ExportUtils.escapeCsvField("-1"))
        assertEquals("'@import", ExportUtils.escapeCsvField("@import"))
    }

    @Test
    fun testFormulaFieldThatAlsoNeedsQuotingGetsBoth() {
        assertEquals("\"'=1,2\"", ExportUtils.escapeCsvField("=1,2"))
    }

    @Test
    fun testExpenseRowStaysOnOneLineWithEightColumns() {
        val expense = Expense(
            id = 7,
            title = "Dinner, with \"friends\"",
            amount = 42.5,
            date = LocalDate.of(2026, 3, 4),
            category = "Food & Dining",
            note = "line one\nline two",
            type = Expense.ExpenseType.EXPENSE,
            currencyCode = "USD"
        )

        val rows = ExportUtils.generateExpensesCsv(listOf(expense)).trimEnd('\n').split("\n")

        // Header plus the three physical lines the quoted note spans
        assertEquals(3, rows.size)
        assertTrue(rows[1].startsWith("7,\"Dinner, with \"\"friends\"\"\",42.5,EXPENSE,"))
        assertTrue(rows[1].endsWith("USD,\"line one"))
        assertEquals("line two\"", rows[2])
    }

    @Test
    fun testTimeLogEarningsUseADotDecimalSeparator() {
        val entry = TimeEntry(
            id = 1,
            title = "Design review",
            category = "Work",
            startTimeMillis = 0L,
            durationSeconds = 3600L,
            isBillable = true,
            hourlyRate = 50.0,
            dateString = "2026-03-04"
        )

        val row = ExportUtils.generateTimeLogsCsv(listOf(entry)).trimEnd('\n').split("\n")[1]

        assertEquals("1,Design review,Work,2026-03-04,60,true,50.0,50.00", row)
    }
}
