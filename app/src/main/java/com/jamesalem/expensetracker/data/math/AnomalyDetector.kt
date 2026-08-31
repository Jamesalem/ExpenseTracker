package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.model.Expense
import kotlin.math.abs

/**
 * Finds transactions that are out of character for their own category.
 *
 * Compares each amount against the median for its category using the modified z-score,
 * which is built on the median absolute deviation. A mean and a standard deviation would
 * be dragged upwards by the very outlier being looked for; the median is not, so one
 * unusual month does not make the next one look normal.
 *
 * Reports the figures rather than a sentence about them: this runs below the UI and has
 * neither a locale nor a currency to phrase one with.
 */
object AnomalyDetector {

    data class AnomalyResult(
        val expenseId: Long,
        val title: String,
        val category: String,
        val amount: Double,
        val medianCategorySpend: Double,
        val modifiedZScore: Double,
        val isAnomaly: Boolean,
        /** How many times the category's usual spend this one is, e.g. 3.4. */
        val multipleOfUsual: Double
    )

    /**
     * Identifies unusual spending spikes in a list of expenses by category.
     *
     * @param expenses All recent expenses to analyze
     * @param threshold Modified Z-score threshold (standard is 3.0 or 3.5)
     */
    fun detectExpenseAnomalies(
        expenses: List<Expense>,
        threshold: Double = 3.0
    ): List<AnomalyResult> {
        val expenseItems = expenses.filter { it.type == Expense.ExpenseType.EXPENSE && it.amount > 0 }
        if (expenseItems.size < 5) return emptyList()

        val results = mutableListOf<AnomalyResult>()
        val byCategory = expenseItems.groupBy { it.category }

        for ((category, items) in byCategory) {
            if (items.size < 4) continue // Need enough samples per category

            val amounts = items.map { it.amount }.sorted()
            val median = calculateMedian(amounts)

            val absoluteDeviations = amounts.map { abs(it - median) }.sorted()
            val mad = calculateMedian(absoluteDeviations)

            if (mad <= 0.0001) continue // Avoid division by zero when amounts are identical

            for (expense in items) {
                // Modified Z-Score: M_i = 0.6745 * (x_i - median) / MAD
                val modifiedZ = (0.6745 * (expense.amount - median)) / mad
                if (modifiedZ >= threshold) {
                    results.add(
                        AnomalyResult(
                            expenseId = expense.id,
                            title = expense.title,
                            category = category,
                            amount = expense.amount,
                            medianCategorySpend = median,
                            modifiedZScore = modifiedZ,
                            isAnomaly = true,
                            // The figures, not a sentence about them: the card has the
                            // locale and the currency, and this object has neither.
                            multipleOfUsual = expense.amount / median.coerceAtLeast(0.01)
                        )
                    )
                }
            }
        }

        return results.sortedByDescending { it.modifiedZScore }
    }

    private fun calculateMedian(sortedList: List<Double>): Double {
        if (sortedList.isEmpty()) return 0.0
        val size = sortedList.size
        return if (size % 2 == 1) {
            sortedList[size / 2]
        } else {
            (sortedList[size / 2 - 1] + sortedList[size / 2]) / 2.0
        }
    }
}
