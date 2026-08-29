package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.model.BillingCycle
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.Subscription

/**
 * Turns recurring subscriptions into figures a monthly dashboard can use.
 *
 * Subscriptions are stored at their billed amount and cadence, so a yearly plan is a
 * single large charge once every twelve months. Comparing that against a month of
 * spending requires spreading it out first.
 */
object SubscriptionMath {

    /** Title prefix written by "pay & record", used to recognise those expenses again. */
    const val RECORDED_PAYMENT_TITLE_PREFIX = "Subscription: "

    /** What [amount] billed on [billingCycle] costs in an average month. */
    fun monthlyEquivalent(amount: Double, billingCycle: String?): Double {
        val months = BillingCycle.fromStored(billingCycle).monthsPerCycle
        return if (months <= 0.0) amount else amount / months
    }

    /** Combined monthly-equivalent cost of [subscriptions]. */
    fun monthlyEquivalentTotal(subscriptions: List<Subscription>): Double =
        subscriptions.sumOf { monthlyEquivalent(it.amount, it.billingCycle) }

    /**
     * How much of [expenses] was already logged by paying one of [subscriptions] through
     * the app. Matching is by title because that is the only link "pay & record" leaves
     * behind; the prefix is shared with the writer so the two cannot drift apart.
     */
    fun recordedPaymentTotal(expenses: List<Expense>, subscriptions: List<Subscription>): Double {
        if (subscriptions.isEmpty()) return 0.0
        val titles = subscriptions.mapTo(mutableSetOf()) { RECORDED_PAYMENT_TITLE_PREFIX + it.title }
        return expenses
            .filter { it.type == Expense.ExpenseType.EXPENSE && it.title in titles }
            .sumOf { it.amount }
    }
}
