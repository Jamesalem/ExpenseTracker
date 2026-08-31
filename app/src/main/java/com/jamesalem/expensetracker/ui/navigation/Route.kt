package com.jamesalem.expensetracker.ui.navigation

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument

/**
 * Every destination in the app. Each entry owns its own route pattern, and the
 * ones that take arguments also own their argument list and a builder that fills
 * the pattern in, so no caller ever has to assemble a route string by hand.
 *
 * Routes stay string-based: Navigation Compose 2.7.7 has no type-safe routes.
 */
sealed class Route(val route: String) {

    open val arguments: List<NamedNavArgument> get() = emptyList()

    // A tab's graph route is deliberately distinct from its start destination:
    // the graph is what the bottom bar navigates to, which is what lets each tab
    // keep, save and restore a back stack of its own.
    data object HomeGraph : Route("graph/home")
    data object TransactionsGraph : Route("graph/transactions")
    data object InsightsGraph : Route("graph/insights")
    data object MoreGraph : Route("graph/more")

    data object Home : Route("home")
    data object Transactions : Route("transactions")
    data object Insights : Route("insights")
    data object More : Route("more")

    // Declared at the root of the host rather than inside a tab, because the
    // form and the detail screen are reachable from more than one tab and a
    // route may only be declared once.
    data object TransactionForm : Route("transaction/new")

    data object TransactionDetail : Route("transaction/detail/{$ARG_TRANSACTION_ID}") {
        override val arguments: List<NamedNavArgument> = listOf(
            navArgument(ARG_TRANSACTION_ID) { type = NavType.LongType }
        )

        fun build(transactionId: Long): String = "transaction/detail/$transactionId"
    }

    data object TransactionEdit : Route("transaction/edit/{$ARG_TRANSACTION_ID}") {
        override val arguments: List<NamedNavArgument> = listOf(
            navArgument(ARG_TRANSACTION_ID) { type = NavType.LongType }
        )

        fun build(transactionId: Long): String = "transaction/edit/$transactionId"
    }

    data object FinancialHealth : Route("insights/health")

    data object Subscriptions : Route("more/subscriptions")
    data object SavingsGoals : Route("more/goals")
    data object Debts : Route("more/debts")
    data object TimeTracker : Route("more/time")
    data object TimeLogs : Route("more/time/logs")
    data object Categories : Route("more/categories")
    data object AddCategory : Route("more/categories/new")
    data object Settings : Route("more/settings")
    data object About : Route("more/about")

    companion object {
        const val ARG_TRANSACTION_ID = "transactionId"
    }
}
