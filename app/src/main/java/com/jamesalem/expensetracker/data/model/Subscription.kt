package com.jamesalem.expensetracker.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(
    tableName = "subscriptions",
    indices = [Index(value = ["nextDueDateString"])]
)
@Serializable
data class Subscription(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val title: String,
    val amount: Double,
    val category: String = "Subscriptions",
    val billingCycle: String = "MONTHLY",
    val nextDueDateString: String,
    val note: String? = null,
    val iconName: String = "Subscriptions",
    val isActive: Boolean = true,

    // Recurring income is the same shape as a recurring bill, differing only in which
    // way the money moves. Salary is the single most predictable event in most budgets
    // and, until it could be recorded here, the health score had no income to measure
    // against and every ratio it reports was unavailable.
    val direction: RecurringDirection = RecurringDirection.EXPENSE
)

@Serializable
enum class RecurringDirection { INCOME, EXPENSE }
