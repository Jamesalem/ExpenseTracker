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

    /**
     * Why a restore did not happen.
     *
     * A reason rather than a sentence: this layer has no locale, and a message assembled
     * here would reach the user in English however the app is set. The screen turns the
     * reason into words.
     *
     * [fileFormat] is only meaningful for [Reason.NEWER_FORMAT], where the user is told
     * which format the file uses and which this build understands.
     */
    data class Failure(
        val reason: Reason,
        val fileFormat: Int = 0,
        val supportedFormat: Int = BACKUP_SCHEMA_VERSION
    ) : ImportResult

    enum class Reason {
        /** The file held nothing at all. */
        EMPTY_FILE,

        /** Readable, but not a backup this app wrote. */
        NOT_A_BACKUP,

        /** Written by a later build, in a format this one does not know how to read. */
        NEWER_FORMAT,

        /** Malformed beyond the point of being identified. */
        UNREADABLE,

        /** The file was fine; writing it into the database failed and was rolled back. */
        WRITE_FAILED
    }
}
