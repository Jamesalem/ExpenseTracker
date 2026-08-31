package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.model.Debt
import com.jamesalem.expensetracker.data.model.DebtDirection
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.SavingsGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LedgerMathTest {

    private val today: LocalDate = LocalDate.of(2026, 3, 15)

    private fun tx(
        amount: Double,
        account: String,
        type: Expense.ExpenseType = Expense.ExpenseType.EXPENSE,
        currency: String = "NGN"
    ) = Expense(
        title = "t",
        amount = amount,
        date = today,
        category = "General",
        type = type,
        currencyCode = currency,
        account = account
    )

    // ---- wallets ----------------------------------------------------------

    @Test
    fun `balances are reported per account`() {
        val balances = LedgerMath.accountBalances(
            listOf(
                tx(1000.0, "Bank", Expense.ExpenseType.INCOME),
                tx(250.0, "Bank"),
                tx(100.0, "Cash")
            ),
            baseCurrency = "NGN"
        )
        val bank = balances.first { it.account == "Bank" }
        assertEquals(750.0, bank.balance, 0.001)
        assertEquals(2, bank.transactionCount)
        assertEquals(-100.0, balances.first { it.account == "Cash" }.balance, 0.001)
    }

    @Test
    fun `an untagged transaction falls back to cash rather than a blank wallet`() {
        val balances = LedgerMath.accountBalances(listOf(tx(40.0, "")), baseCurrency = "NGN")
        assertEquals(1, balances.size)
        assertEquals("Cash", balances.first().account)
    }

    @Test
    fun `foreign amounts stay out of account balances`() {
        val balances = LedgerMath.accountBalances(
            listOf(tx(100.0, "Bank"), tx(9999.0, "Bank", currency = "USD")),
            baseCurrency = "NGN"
        )
        assertEquals(-100.0, balances.first().balance, 0.001)
    }

    // ---- goals ------------------------------------------------------------

    private fun goal(target: Double, saved: Double, due: String?) = SavingsGoal(
        name = "School fees",
        targetAmount = target,
        savedAmount = saved,
        targetDateString = due,
        createdDateString = "2026-01-01"
    )

    @Test
    fun `progress reports the remainder and the monthly amount that arrives on time`() {
        // 60 days out, 6000 still to find: two months of 3000.
        val p = LedgerMath.goalProgress(goal(10_000.0, 4_000.0, "2026-05-14"), today)
        assertEquals(0.4f, p.fraction, 0.001f)
        assertEquals(6_000.0, p.remaining, 0.001)
        assertEquals(60L, p.daysRemaining)
        assertEquals(3_000.0, p.requiredMonthly!!, 0.001)
        assertFalse(p.isAchieved)
        assertFalse(p.isOverdue)
    }

    @Test
    fun `a goal without a deadline asks for no monthly figure`() {
        val p = LedgerMath.goalProgress(goal(5_000.0, 1_000.0, null), today)
        assertNull(p.requiredMonthly)
        assertNull(p.daysRemaining)
        assertFalse(p.isOverdue)
    }

    @Test
    fun `a met goal is achieved and asks for nothing more`() {
        val p = LedgerMath.goalProgress(goal(5_000.0, 5_000.0, "2026-04-01"), today)
        assertTrue(p.isAchieved)
        assertEquals(1f, p.fraction, 0.001f)
        assertEquals(0.0, p.remaining, 0.001)
        assertNull(p.requiredMonthly)
    }

    @Test
    fun `a passed deadline with money still owing is overdue`() {
        val p = LedgerMath.goalProgress(goal(5_000.0, 1_000.0, "2026-02-01"), today)
        assertTrue(p.isOverdue)
        assertEquals(4_000.0, p.requiredMonthly!!, 0.001)
    }

    @Test
    fun `a zero target cannot divide by zero`() {
        val p = LedgerMath.goalProgress(goal(0.0, 0.0, null), today)
        assertEquals(0f, p.fraction, 0.001f)
        assertFalse(p.isAchieved)
    }

    // ---- debts ------------------------------------------------------------

    private fun debt(
        amount: Double,
        direction: DebtDirection,
        settled: Double = 0.0,
        due: String? = null,
        isSettled: Boolean = false
    ) = Debt(
        counterparty = "Ada",
        direction = direction,
        principal = amount,
        settledAmount = settled,
        dueDateString = due,
        isSettled = isSettled,
        createdDateString = "2026-01-01"
    )

    @Test
    fun `outstanding balances are netted by direction`() {
        val s = LedgerMath.debtSummary(
            listOf(
                debt(5_000.0, DebtDirection.OWED_TO_ME),
                debt(2_000.0, DebtDirection.OWED_TO_ME, settled = 500.0),
                debt(1_000.0, DebtDirection.I_OWE)
            ),
            today
        )
        assertEquals(6_500.0, s.owedToMe, 0.001)
        assertEquals(1_000.0, s.iOwe, 0.001)
        assertEquals(5_500.0, s.net, 0.001)
        assertEquals(3, s.outstandingCount)
    }

    @Test
    fun `settled debts leave the running totals`() {
        val s = LedgerMath.debtSummary(
            listOf(debt(5_000.0, DebtDirection.OWED_TO_ME, settled = 5_000.0, isSettled = true)),
            today
        )
        assertEquals(0.0, s.owedToMe, 0.001)
        assertEquals(0, s.outstandingCount)
    }

    @Test
    fun `a debt past its due date is counted as overdue`() {
        val s = LedgerMath.debtSummary(
            listOf(
                debt(100.0, DebtDirection.I_OWE, due = "2026-01-01"),
                debt(100.0, DebtDirection.I_OWE, due = "2026-12-01"),
                debt(100.0, DebtDirection.I_OWE, due = null)
            ),
            today
        )
        assertEquals(1, s.overdueCount)
    }

    @Test
    fun `overpayment never reports a negative outstanding balance`() {
        val s = LedgerMath.debtSummary(
            listOf(debt(100.0, DebtDirection.I_OWE, settled = 150.0)),
            today
        )
        assertEquals(0.0, s.iOwe, 0.001)
    }
}
