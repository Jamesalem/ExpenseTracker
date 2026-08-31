// data/backup/ImportResult.kt
package com.jamesalem.expensetracker.data.backup

/** Outcome of restoring a backup file. Failure is reported, never thrown. */
sealed interface ImportResult {
    data class Success(
        val expenses: Int,
        val categories: Int,
        val budgets: Int,
        val subscriptions: Int,
        val timeEntries: Int,
        val savingsGoals: Int = 0,
        val debts: Int = 0
    ) : ImportResult

    data class Failure(val message: String) : ImportResult
}
