package com.jamesalem.expensetracker.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Money lent to or borrowed from a person, outside any formal account.
 *
 * Informal lending is a large part of household finance in the communities this app is
 * built for, and it is invisible to a ledger of expenses: handing a friend cash looks
 * identical to spending it, and being repaid looks like income. Tracking it separately
 * keeps both the expense history and the health score honest.
 *
 * Partial repayment is normal, so [settledAmount] accumulates rather than the record
 * flipping straight to settled.
 */
@Entity(
    tableName = "debts",
    indices = [Index(value = ["isSettled"]), Index(value = ["dueDateString"])]
)
@Serializable
data class Debt(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    /** The other person. Free text: this app has no contacts permission by design. */
    val counterparty: String,

    val direction: DebtDirection,
    val principal: Double,
    val settledAmount: Double = 0.0,

    /** ISO-8601, or null when nothing was agreed. */
    val dueDateString: String? = null,

    val note: String? = null,
    val isSettled: Boolean = false,
    val createdDateString: String
) {
    val outstanding: Double
        get() = (principal - settledAmount).coerceAtLeast(0.0)
}

@Serializable
enum class DebtDirection {
    /** Someone owes the user. An asset. */
    OWED_TO_ME,

    /** The user owes someone. A liability, and part of their commitment load. */
    I_OWE
}
