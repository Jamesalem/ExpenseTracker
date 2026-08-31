package com.jamesalem.expensetracker.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * A named savings target, such as school fees or a rent deposit.
 *
 * Separate from [AppSettings.declaredSavings], which is the single figure the health
 * score uses as an emergency buffer. A goal is money with a purpose attached; the two
 * answer different questions and are deliberately not the same number.
 *
 * Progress is stored rather than derived, because the app cannot observe a transfer into
 * a savings account any more than it can observe the balance itself.
 */
@Entity(
    tableName = "savings_goals",
    indices = [Index(value = ["isArchived"])]
)
@Serializable
data class SavingsGoal(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val name: String,
    val targetAmount: Double,
    val savedAmount: Double = 0.0,

    /** ISO-8601, or null when the goal has no deadline. */
    val targetDateString: String? = null,

    val note: String? = null,
    val isArchived: Boolean = false,
    val createdDateString: String
)
