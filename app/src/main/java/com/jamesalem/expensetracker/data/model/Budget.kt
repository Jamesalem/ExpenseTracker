// Budget.kt
package com.jamesalem.expensetracker.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["periodKey"], unique = true)]
)
@Serializable
data class Budget(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val periodKey: String,  // e.g. "2025-07" or "project-foo"
    val amount: Double
)
