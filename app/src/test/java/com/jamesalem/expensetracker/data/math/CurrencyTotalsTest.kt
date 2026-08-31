package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.model.Expense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CurrencyTotalsTest {

    private fun tx(
        amount: Double,
        currency: String,
        type: Expense.ExpenseType = Expense.ExpenseType.EXPENSE
    ) = Expense(
        title = "t",
        amount = amount,
        date = LocalDate.of(2026, 3, 1),
        category = "General",
        type = type,
        currencyCode = currency
    )

    @Test
    fun `amounts in other currencies are never added to the base total`() {
        val totals = CurrencyTotals.of(
            listOf(
                tx(50_000.0, "NGN"),
                tx(50.0, "USD")
            ),
            baseCurrency = "NGN"
        )
        // The old behaviour summed these to 50,050 and presented it as money.
        assertEquals(50_000.0, totals.expense, 0.001)
        assertTrue(totals.hasMixedCurrencies)
        assertEquals(1, totals.otherCurrencyCount)
    }

    @Test
    fun `foreign amounts are reported per currency rather than dropped`() {
        val totals = CurrencyTotals.of(
            listOf(
                tx(100.0, "NGN"),
                tx(30.0, "USD"),
                tx(70.0, "USD", Expense.ExpenseType.INCOME),
                tx(10.0, "GHS")
            ),
            baseCurrency = "NGN"
        )
        // USD nets to +40 (70 in, 30 out); GHS is 10 out.
        assertEquals(40.0, totals.otherCurrencies.getValue("USD"), 0.001)
        assertEquals(-10.0, totals.otherCurrencies.getValue("GHS"), 0.001)
        assertEquals(2, totals.otherCurrencies.size)
    }

    @Test
    fun `a single-currency ledger reports no mixing`() {
        val totals = CurrencyTotals.of(
            listOf(
                tx(200.0, "NGN", Expense.ExpenseType.INCOME),
                tx(80.0, "NGN")
            ),
            baseCurrency = "NGN"
        )
        assertFalse(totals.hasMixedCurrencies)
        assertEquals(200.0, totals.income, 0.001)
        assertEquals(80.0, totals.expense, 0.001)
        assertEquals(120.0, totals.net, 0.001)
        assertEquals(0, totals.otherCurrencyCount)
    }

    @Test
    fun `an empty ledger totals to zero rather than failing`() {
        val totals = CurrencyTotals.of(emptyList(), baseCurrency = "USD")
        assertEquals(0.0, totals.net, 0.001)
        assertFalse(totals.hasMixedCurrencies)
    }
}
