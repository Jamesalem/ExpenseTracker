package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.model.Expense
import java.time.YearMonth

/**
 * Reduces the whole ledger to the handful of typical-month figures the health engine
 * scores.
 *
 * Extracted from the dashboard view model so it can be tested directly: it decides what
 * counts as a typical month, and a mistake here misreports the score without the engine
 * itself being wrong.
 *
 * Medians rather than means throughout, so one unusual month — a holiday, an annual
 * insurance bill, a bonus — shifts the score far less than it shifts the month it landed
 * in. [referenceMonth] is a parameter rather than `YearMonth.now()` for the same reason
 * the rest is pure: a function whose answer depends on the wall clock cannot be tested.
 */
object HealthInputBuilder {

    fun build(
        allExpenses: List<Expense>,
        monthlyBudget: Double,
        monthlyFixedCommitments: Double,
        declaredSavings: Double?,
        recurringMonthlyIncome: Double,
        referenceMonth: YearMonth = YearMonth.now()
    ): FinancialHealthEngine.HealthInput {
        // The month in progress is excluded: it is only ever a partial observation, and
        // including it made the score read excellent on payday and poor by month end.
        val completed = allExpenses
            .groupBy { YearMonth.from(it.date) }
            .filterKeys { it < referenceMonth }

        val largestCategory = completed.values.flatten()
            .filter { it.type == Expense.ExpenseType.EXPENSE }
            .groupBy { it.category }
            .mapValues { (_, items) -> items.sumOf { it.amount } }
            .maxByOrNull { it.value }
            ?.let { (name, total) ->
                FinancialHealthEngine.CategorySpend(
                    name = name,
                    monthlyAmount = total / completed.size.coerceAtLeast(1)
                )
            }

        return FinancialHealthEngine.HealthInput(
            completedMonths = completed.size,
            transactionCount = allExpenses.size,
            // A declared salary counts even before any income transaction is logged,
            // which is what lets the score work in the first week rather than the second
            // month. The larger of the two sources is used, so declaring a salary and
            // also logging it does not count it twice.
            typicalMonthlyIncome = maxOf(
                completed.medianOf(Expense.ExpenseType.INCOME),
                recurringMonthlyIncome
            ),
            typicalMonthlyExpense =
                completed.medianOf(Expense.ExpenseType.EXPENSE) + monthlyFixedCommitments,
            // A budget of zero means unset, which the engine must not read as a real
            // limit of nothing.
            monthlyBudget = monthlyBudget.takeIf { it > 0.0 },
            monthlyFixedCommitments = monthlyFixedCommitments,
            declaredSavings = declaredSavings,
            largestCategory = largestCategory
        )
    }

    private fun Map<YearMonth, List<Expense>>.medianOf(type: Expense.ExpenseType): Double {
        val totals = values
            .map { month -> month.filter { it.type == type }.sumOf { it.amount } }
            .sorted()
        if (totals.isEmpty()) return 0.0
        val mid = totals.size / 2
        return if (totals.size % 2 == 1) totals[mid] else (totals[mid - 1] + totals[mid]) / 2.0
    }
}
