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

    /**
     * The outcome of reading a file.
     *
     * A rejection carries a reason, not a sentence. This object is deliberately free of
     * Android, so it has no access to resources and any message it wrote would reach the
     * user in English whatever language the app is running in.
     */
    sealed interface DecodeResult {
        data class Ok(val envelope: BackupEnvelope) : DecodeResult
        data class Rejected(
            val reason: ImportResult.Reason,
            val fileFormat: Int = 0
        ) : DecodeResult
    }

    fun encode(envelope: BackupEnvelope): String = json.encodeToString(envelope)

    fun decode(raw: String): DecodeResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return DecodeResult.Rejected(ImportResult.Reason.EMPTY_FILE)
        }

        return try {
            // Builds before the envelope existed wrote a bare array of expenses.
            if (trimmed.startsWith("[")) {
                DecodeResult.Ok(BackupEnvelope(expenses = json.decodeFromString<List<Expense>>(trimmed)))
            } else {
                val envelope = json.decodeFromString<BackupEnvelope>(trimmed)
                when {
                    envelope.schemaVersion < 1 ->
                        DecodeResult.Rejected(ImportResult.Reason.NOT_A_BACKUP)
                    envelope.schemaVersion > BACKUP_SCHEMA_VERSION ->
                        DecodeResult.Rejected(
                            reason = ImportResult.Reason.NEWER_FORMAT,
                            fileFormat = envelope.schemaVersion
                        )
                    else -> DecodeResult.Ok(envelope)
                }
            }
        } catch (e: Exception) {
            DecodeResult.Rejected(ImportResult.Reason.UNREADABLE)
        }
    }
}
