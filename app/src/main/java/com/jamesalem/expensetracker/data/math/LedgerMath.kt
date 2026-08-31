package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.model.Debt
import com.jamesalem.expensetracker.data.model.DebtDirection
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.SavingsGoal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

/**
 * Aggregations over accounts, goals and debts.
 *
 * Kept free of Android and of Room so the arithmetic can be unit-tested directly; the
 * view models supply the lists and render what comes back.
 */
object LedgerMath {

    // ---- wallets ----------------------------------------------------------

    data class AccountBalance(
        val account: String,
        val income: Double,
        val expense: Double,
        val transactionCount: Int
    ) {
        val balance: Double get() = income - expense
    }

    /**
     * Balance per account.
     *
     * Every transaction already carries an account, and the field was editable,
     * searchable and displayed — but never added up, so tagging Cash against Bank earned
     * the user nothing back. Only amounts in [baseCurrency] are counted, for the reason
     * given in [CurrencyTotals].
     */
    fun accountBalances(expenses: List<Expense>, baseCurrency: String): List<AccountBalance> =
        expenses
            .filter { it.currencyCode == baseCurrency }
            .groupBy { it.account.ifBlank { "Cash" } }
            .map { (account, items) ->
                AccountBalance(
                    account = account,
                    income = items.filter { it.type == Expense.ExpenseType.INCOME }.sumOf { it.amount },
                    expense = items.filter { it.type == Expense.ExpenseType.EXPENSE }.sumOf { it.amount },
                    transactionCount = items.size
                )
            }
            .sortedByDescending { it.balance }

    // ---- goals ------------------------------------------------------------

    data class GoalProgress(
        val goal: SavingsGoal,
        val fraction: Float,
        val remaining: Double,
        val daysRemaining: Long?,
        /** What must be set aside each month to arrive on time; null without a deadline. */
        val requiredMonthly: Double?,
        val isAchieved: Boolean,
        val isOverdue: Boolean
    )

    fun goalProgress(goal: SavingsGoal, today: LocalDate = LocalDate.now()): GoalProgress {
        val target = goal.targetAmount.coerceAtLeast(0.0)
        val saved = goal.savedAmount.coerceAtLeast(0.0)
        val remaining = (target - saved).coerceAtLeast(0.0)
        val achieved = target > 0.0 && saved >= target

        val due = goal.targetDateString?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val days = due?.let { ChronoUnit.DAYS.between(today, it) }

        // Months are rounded up: arriving a month late is a missed goal, so the figure
        // shown has to be the one that actually gets there in time.
        val monthly = when {
            due == null || achieved || remaining <= 0.0 -> null
            days == null || days <= 0L -> remaining
            else -> remaining / ceil(days / 30.0).coerceAtLeast(1.0)
        }

        return GoalProgress(
            goal = goal,
            fraction = if (target <= 0.0) 0f else (saved / target).toFloat().coerceIn(0f, 1f),
            remaining = remaining,
            daysRemaining = days,
            requiredMonthly = monthly,
            isAchieved = achieved,
            isOverdue = !achieved && days != null && days < 0L
        )
    }

    // ---- debts ------------------------------------------------------------

    data class DebtSummary(
        val owedToMe: Double,
        val iOwe: Double,
        val overdueCount: Int,
        val outstandingCount: Int
    ) {
        /** Positive when more is owed to the user than by them. */
        val net: Double get() = owedToMe - iOwe
    }

    fun debtSummary(debts: List<Debt>, today: LocalDate = LocalDate.now()): DebtSummary {
        val live = debts.filter { !it.isSettled }
        val overdue = live.count { debt ->
            val due = debt.dueDateString?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            due != null && due.isBefore(today)
        }
        return DebtSummary(
            owedToMe = live.filter { it.direction == DebtDirection.OWED_TO_ME }.sumOf { it.outstanding },
            iOwe = live.filter { it.direction == DebtDirection.I_OWE }.sumOf { it.outstanding },
            overdueCount = overdue,
            outstandingCount = live.size
        )
    }
}
