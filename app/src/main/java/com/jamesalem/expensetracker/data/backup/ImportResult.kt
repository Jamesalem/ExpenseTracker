// data/backup/ImportResult.kt
package com.jamesalem.expensetracker.data.backup

/** Outcome of restoring a backup file. Failure is reported, never thrown. */
sealed interface ImportResult {
    data class Success(
        val expenses: Int,
        val categories: Int,
        val budgets: Int,
        val subscriptions: Int,
        val timeEntries: Int
    ) : ImportResult

    data class Failure(val message: String) : ImportResult
}
