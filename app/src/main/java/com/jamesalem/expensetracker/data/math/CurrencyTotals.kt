package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.model.Expense

/**
 * Totals that respect the currency each amount was recorded in.
 *
 * Every total in the app used to be `sumOf { it.amount }`, which adds a number recorded
 * in one currency to a number recorded in another and reports the result as money. Log
 * 50,000 in one currency and 50 in another and the balance read 50,050 of nothing.
 *
 * That became likelier once changing the display currency stopped relabelling history,
 * which is the correct behaviour but leaves genuinely mixed data in the ledger. Rather
 * than invent an exchange rate this offline app has no way to obtain, amounts are grouped
 * by the currency they were entered in: the base currency is totalled, and anything else
 * is reported separately so it is visible rather than silently folded in or dropped.
 */
object CurrencyTotals {

    data class Totals(
        val baseCurrency: String,
        val income: Double,
        val expense: Double,
        /**
         * Net position per non-base currency, income less expense. Empty in the common
         * case where the user only ever works in one currency.
         */
        val otherCurrencies: Map<String, Double>,
        val otherCurrencyCount: Int
    ) {
        val net: Double get() = income - expense
        val hasMixedCurrencies: Boolean get() = otherCurrencies.isNotEmpty()
    }

    fun of(expenses: List<Expense>, baseCurrency: String): Totals {
        val base = expenses.filter { it.currencyCode == baseCurrency }
        val foreign = expenses.filter { it.currencyCode != baseCurrency }

        val others = foreign
            .groupBy { it.currencyCode }
            .mapValues { (_, items) -> items.sumOf { it.signedAmount() } }
            // A currency whose entries cancel out exactly is still worth surfacing, but a
            // currency with no entries at all never reaches here.
            .toSortedMap()
            .toMap()

        return Totals(
            baseCurrency = baseCurrency,
            income = base.filter { it.type == Expense.ExpenseType.INCOME }.sumOf { it.amount },
            expense = base.filter { it.type == Expense.ExpenseType.EXPENSE }.sumOf { it.amount },
            otherCurrencies = others,
            otherCurrencyCount = foreign.size
        )
    }

    private fun Expense.signedAmount(): Double =
        if (type == Expense.ExpenseType.INCOME) amount else -amount
}
