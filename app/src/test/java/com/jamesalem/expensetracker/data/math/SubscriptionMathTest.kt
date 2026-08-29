package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.Subscription
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SubscriptionMathTest {

    @Test
    fun testMonthlySubscriptionCountsAtFaceValue() {
        assertEquals(9.99, SubscriptionMath.monthlyEquivalent(9.99, "MONTHLY"), 0.0001)
    }

    @Test
    fun testYearlySubscriptionIsSpreadOverTwelveMonths() {
        assertEquals(10.0, SubscriptionMath.monthlyEquivalent(120.0, "YEARLY"), 0.0001)
    }

    @Test
    fun testQuarterlyAndWeeklyCyclesAreNormalised() {
        assertEquals(10.0, SubscriptionMath.monthlyEquivalent(30.0, "QUARTERLY"), 0.0001)
        // 52 weekly charges spread across 12 months
        assertEquals(43.333, SubscriptionMath.monthlyEquivalent(10.0, "WEEKLY"), 0.001)
    }

    @Test
    fun testUnknownCycleFallsBackToMonthly() {
        assertEquals(5.0, SubscriptionMath.monthlyEquivalent(5.0, "fortnightly"), 0.0001)
        assertEquals(5.0, SubscriptionMath.monthlyEquivalent(5.0, null), 0.0001)
        assertEquals(5.0, SubscriptionMath.monthlyEquivalent(5.0, ""), 0.0001)
    }

    @Test
    fun testStoredCycleIsMatchedCaseInsensitively() {
        assertEquals(10.0, SubscriptionMath.monthlyEquivalent(120.0, " yearly "), 0.0001)
    }

    @Test
    fun testTotalMixesCyclesCorrectly() {
        val subs = listOf(
            subscription(title = "Music", amount = 9.99, cycle = "MONTHLY"),
            subscription(title = "Domain", amount = 120.0, cycle = "YEARLY")
        )

        assertEquals(19.99, SubscriptionMath.monthlyEquivalentTotal(subs), 0.0001)
    }

    @Test
    fun testRecordedPaymentsAreRecognisedByTitle() {
        val subs = listOf(subscription(title = "Music", amount = 9.99, cycle = "MONTHLY"))
        val expenses = listOf(
            expense(title = "${SubscriptionMath.RECORDED_PAYMENT_TITLE_PREFIX}Music", amount = 9.99),
            expense(title = "Groceries", amount = 40.0),
            expense(title = "${SubscriptionMath.RECORDED_PAYMENT_TITLE_PREFIX}Gym", amount = 25.0)
        )

        // Only the payment matching an active subscription counts
        assertEquals(9.99, SubscriptionMath.recordedPaymentTotal(expenses, subs), 0.0001)
    }

    @Test
    fun testIncomeRowsNeverCountAsRecordedPayments() {
        val subs = listOf(subscription(title = "Music", amount = 9.99, cycle = "MONTHLY"))
        val expenses = listOf(
            expense(
                title = "${SubscriptionMath.RECORDED_PAYMENT_TITLE_PREFIX}Music",
                amount = 9.99,
                type = Expense.ExpenseType.INCOME
            )
        )

        assertEquals(0.0, SubscriptionMath.recordedPaymentTotal(expenses, subs), 0.0001)
    }

    @Test
    fun testNoSubscriptionsMeansNothingRecorded() {
        val expenses = listOf(expense(title = "Subscription: Music", amount = 9.99))

        assertEquals(0.0, SubscriptionMath.recordedPaymentTotal(expenses, emptyList()), 0.0001)
    }

    private fun subscription(title: String, amount: Double, cycle: String) = Subscription(
        title = title,
        amount = amount,
        billingCycle = cycle,
        nextDueDateString = "2026-04-01"
    )

    private fun expense(
        title: String,
        amount: Double,
        type: Expense.ExpenseType = Expense.ExpenseType.EXPENSE
    ) = Expense(
        title = title,
        amount = amount,
        date = LocalDate.of(2026, 3, 4),
        category = "Subscriptions",
        type = type,
        currencyCode = "USD"
    )
}
