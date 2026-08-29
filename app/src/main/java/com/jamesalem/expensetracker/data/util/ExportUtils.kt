package com.jamesalem.expensetracker.data.util

import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.TimeEntry
import java.util.Locale

object ExportUtils {

    // Spreadsheets treat a cell opening with one of these as a formula to evaluate, which
    // turns a note the user typed into executable content on whatever machine opens it.
    private const val FORMULA_TRIGGERS = "=+-@\t\r"

    fun generateExpensesCsv(expenses: List<Expense>): String {
        val sb = StringBuilder()
        sb.append("ID,Title,Amount,Type,Category,Date,Currency,Note\n")
        for (e in expenses) {
            sb.append(
                listOf(
                    e.id.toString(),
                    e.title,
                    e.amount.toString(),
                    e.type.name,
                    e.category,
                    e.date.toString(),
                    e.currencyCode,
                    e.note.orEmpty()
                ).joinToString(",") { escapeCsvField(it) }
            )
            sb.append("\n")
        }
        return sb.toString()
    }

    fun generateTimeLogsCsv(timeEntries: List<TimeEntry>): String {
        val sb = StringBuilder()
        sb.append("ID,Title,Category,Date,DurationMinutes,IsBillable,HourlyRate,Earnings\n")
        for (t in timeEntries) {
            val minutes = t.durationSeconds / 60
            val earnings = if (t.isBillable && t.hourlyRate != null) {
                (t.durationSeconds / 3600.0) * t.hourlyRate
            } else {
                0.0
            }
            sb.append(
                listOf(
                    t.id.toString(),
                    t.title,
                    t.category,
                    t.dateString,
                    minutes.toString(),
                    t.isBillable.toString(),
                    (t.hourlyRate ?: 0.0).toString(),
                    // Locale.ROOT keeps the decimal separator a dot; a locale that uses a
                    // comma would split the number across two columns.
                    String.format(Locale.ROOT, "%.2f", earnings)
                ).joinToString(",") { escapeCsvField(it) }
            )
            sb.append("\n")
        }
        return sb.toString()
    }

    /**
     * Renders one value as an RFC 4180 field: quoted when it contains a comma, quote or
     * line break, with internal quotes doubled. A leading formula character is prefixed
     * with an apostrophe so spreadsheets show the text instead of evaluating it.
     */
    fun escapeCsvField(value: String?): String {
        val raw = value.orEmpty()
        val guarded = if (raw.isNotEmpty() && raw[0] in FORMULA_TRIGGERS) "'$raw" else raw
        return if (guarded.any { it == '"' || it == ',' || it == '\n' || it == '\r' }) {
            "\"" + guarded.replace("\"", "\"\"") + "\""
        } else {
            guarded
        }
    }
}
