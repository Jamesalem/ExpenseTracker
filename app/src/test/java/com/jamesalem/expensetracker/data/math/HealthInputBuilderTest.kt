package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.model.Expense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class HealthInputBuilderTest {

    private val reference: YearMonth = YearMonth.of(2026, 4)

    private fun tx(
        month: Int,
        amount: Double,
        type: Expense.ExpenseType,
        category: String = "General"
    ) = Expense(
        title = "t",
        amount = amount,
        date = LocalDate.of(2026, month, 5),
        category = category,
        type = type,
        currencyCode = "USD"
    )

    private fun build(
        expenses: List<Expense>,
        budget: Double = 0.0,
        commitments: Double = 0.0,
        savings: Double? = null,
        recurringIncome: Double = 0.0
    ) = HealthInputBuilder.build(
        allExpenses = expenses,
        monthlyBudget = budget,
        monthlyFixedCommitments = commitments,
        declaredSavings = savings,
        recurringMonthlyIncome = recurringIncome,
        referenceMonth = reference
    )

    @Test
    fun `the month in progress is excluded from the typical month`() {
        val input = build(
            listOf(
                tx(1, 1_000.0, Expense.ExpenseType.EXPENSE),
                tx(2, 1_000.0, Expense.ExpenseType.EXPENSE),
                tx(3, 1_000.0, Expense.ExpenseType.EXPENSE),
                // April is the reference month and only part-observed.
                tx(4, 50.0, Expense.ExpenseType.EXPENSE)
            )
        )
        assertEquals(3, input.completedMonths)
        // 50 would drag the median down if the partial month counted.
        assertEquals(1_000.0, input.typicalMonthlyExpense, 0.001)
        // The partial month still counts toward how much evidence exists.
        assertEquals(4, input.transactionCount)
    }

    @Test
    fun `an outlier month moves the median far less than it moves a mean`() {
        val input = build(
            listOf(
                tx(1, 1_000.0, Expense.ExpenseType.EXPENSE),
                tx(2, 1_000.0, Expense.ExpenseType.EXPENSE),
                tx(3, 9_000.0, Expense.ExpenseType.EXPENSE)
            )
        )
        // Mean would be 3,667; the median holds at the habitual 1,000.
        assertEquals(1_000.0, input.typicalMonthlyExpense, 0.001)
    }

    @Test
    fun `an even number of months averages the middle two`() {
        val input = build(
            listOf(
                tx(1, 1_000.0, Expense.ExpenseType.EXPENSE),
                tx(2, 2_000.0, Expense.ExpenseType.EXPENSE)
            )
        )
        assertEquals(1_500.0, input.typicalMonthlyExpense, 0.001)
    }

    @Test
    fun `fixed commitments are added on top of observed spending`() {
        val input = build(
            listOf(tx(1, 1_000.0, Expense.ExpenseType.EXPENSE)),
            commitments = 250.0
        )
        assertEquals(1_250.0, input.typicalMonthlyExpense, 0.001)
        assertEquals(250.0, input.monthlyFixedCommitments, 0.001)
    }

    @Test
    fun `a declared salary counts before any income is ever logged`() {
        val input = build(
            listOf(tx(1, 500.0, Expense.ExpenseType.EXPENSE)),
            recurringIncome = 3_000.0
        )
        assertEquals(3_000.0, input.typicalMonthlyIncome, 0.001)
    }

    @Test
    fun `logging the salary as well as declaring it does not double it`() {
        val input = build(
            listOf(
                tx(1, 3_000.0, Expense.ExpenseType.INCOME),
                tx(2, 3_000.0, Expense.ExpenseType.INCOME)
            ),
            recurringIncome = 3_000.0
        )
        assertEquals(3_000.0, input.typicalMonthlyIncome, 0.001)
    }

    @Test
    fun `a zero budget is reported as unset rather than a limit of nothing`() {
        assertNull(build(listOf(tx(1, 10.0, Expense.ExpenseType.EXPENSE)), budget = 0.0).monthlyBudget)
        assertEquals(
            500.0,
            build(listOf(tx(1, 10.0, Expense.ExpenseType.EXPENSE)), budget = 500.0).monthlyBudget!!,
            0.001
        )
    }

    @Test
    fun `the largest category is reported as a monthly average across completed months`() {
        val input = build(
            listOf(
                tx(1, 400.0, Expense.ExpenseType.EXPENSE, "Food & Dining"),
                tx(2, 600.0, Expense.ExpenseType.EXPENSE, "Food & Dining"),
                tx(1, 100.0, Expense.ExpenseType.EXPENSE, "Transport")
            )
        )
        val largest = input.largestCategory!!
        assertEquals("Food & Dining", largest.name)
        // 1,000 total spread over the two completed months.
        assertEquals(500.0, largest.monthlyAmount, 0.001)
    }

    @Test
    fun `an empty ledger produces a zeroed input rather than failing`() {
        val input = build(emptyList())
        assertEquals(0, input.completedMonths)
        assertEquals(0.0, input.typicalMonthlyIncome, 0.001)
        assertNull(input.largestCategory)
    }

    @Test
    fun `a ledger with only the current month has no completed months`() {
        val input = build(listOf(tx(4, 900.0, Expense.ExpenseType.EXPENSE)))
        assertEquals(0, input.completedMonths)
        assertEquals(0.0, input.typicalMonthlyExpense, 0.001)
    }
}
