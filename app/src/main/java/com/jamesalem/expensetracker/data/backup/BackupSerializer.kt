// data/backup/BackupSerializer.kt
package com.jamesalem.expensetracker.data.backup

import com.jamesalem.expensetracker.data.model.Expense
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Turns a [BackupEnvelope] into a file and back. Kept free of Android and Room so the
 * format itself can be unit tested.
 */
object BackupSerializer {

    // Unknown keys are ignored so a file written by a future build that only added
    // fields still opens here instead of failing outright. Defaults are written out
    // rather than omitted, so schemaVersion is always present in the file: a later
    // build must read the version the file was written with, not its own default.
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    sealed interface DecodeResult {
        data class Ok(val envelope: BackupEnvelope) : DecodeResult
        data class Rejected(val message: String) : DecodeResult
    }

    fun encode(envelope: BackupEnvelope): String = json.encodeToString(envelope)

    fun decode(raw: String): DecodeResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return DecodeResult.Rejected("The backup file is empty.")
        }

        return try {
            // Builds before the envelope existed wrote a bare array of expenses.
            if (trimmed.startsWith("[")) {
                DecodeResult.Ok(BackupEnvelope(expenses = json.decodeFromString<List<Expense>>(trimmed)))
            } else {
                val envelope = json.decodeFromString<BackupEnvelope>(trimmed)
                when {
                    envelope.schemaVersion < 1 ->
                        DecodeResult.Rejected("This file does not look like an Expense Tracker backup.")
                    envelope.schemaVersion > BACKUP_SCHEMA_VERSION ->
                        DecodeResult.Rejected(
                            "This backup was made by a newer version of the app " +
                                "(format ${envelope.schemaVersion}, this build reads up to " +
                                "$BACKUP_SCHEMA_VERSION). Update the app and try again."
                        )
                    else -> DecodeResult.Ok(envelope)
                }
            }
        } catch (e: Exception) {
            DecodeResult.Rejected("The backup file could not be read: ${e.message ?: "unrecognised format"}")
        }
    }
}
