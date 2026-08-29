// BillingCycle.kt
package com.jamesalem.expensetracker.data.model

/**
 * How often a [Subscription] is charged. Persisted as the enum name in
 * `subscriptions.billingCycle`, a free-form TEXT column, so parsing has to tolerate
 * anything older builds may have written there.
 */
enum class BillingCycle(val displayName: String, val monthsPerCycle: Double) {
    WEEKLY("Weekly", 12.0 / 52.0),
    MONTHLY("Monthly", 1.0),
    QUARTERLY("Quarterly", 3.0),
    YEARLY("Yearly", 12.0);

    companion object {
        /** Unrecognised values fall back to [MONTHLY], matching the column default. */
        fun fromStored(value: String?): BillingCycle {
            val trimmed = value?.trim().orEmpty()
            return values().firstOrNull { it.name.equals(trimmed, ignoreCase = true) } ?: MONTHLY
        }
    }
}
