// data/repository/ExpenseRepository.kt
package com.jamesalem.expensetracker.data.repository

import com.jamesalem.expensetracker.data.model.Expense
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ExpenseRepository {
    /** Observers **/
    fun observeAllExpenses(): Flow<List<Expense>>
    fun observeExpensesBetweenDates(start: LocalDate, end: LocalDate): Flow<List<Expense>>
    fun observeRecentExpenses(limit: Int): Flow<List<Expense>>
    fun observeExpenseById(id: Long): Flow<Expense>
    fun observeTotalIncomeIn(currency: String): Flow<Double>
    fun observeTotalExpenseIn(currency: String): Flow<Double>
    fun observeForeignCurrencyCount(currency: String): Flow<Int>

    /** CRUD **/
    suspend fun getExpenseById(id: Long): Expense?
    suspend fun insertExpense(expense: Expense): Long
    suspend fun updateExpense(expense: Expense)
    suspend fun deleteExpense(expense: Expense)
    suspend fun deleteExpenseById(id: Long)

    /** Batch **/
    /** Every expense ever recorded; the only correct source for a full export. **/
    suspend fun getAllExpensesOnce(): List<Expense>
    suspend fun getBetweenDates(start: LocalDate, end: LocalDate): List<Expense>
    suspend fun getTotalSpentBetween(start: LocalDate, end: LocalDate): Double
    suspend fun replaceAllExpenses(expenses: List<Expense>)
    suspend fun deleteAllExpenses()

    /** Multi-currency **/
    /** Converts stored amounts by [rate] and re-denominates them in [newCurrencyCode]. **/
    suspend fun convertCurrencyAmounts(newCurrencyCode: String, rate: Double)

    /**
     * Changes only the currency label on existing rows, leaving amounts as they are.
     * This rewrites what past records mean, so it is only appropriate before the user
     * has any real history (onboarding). Prefer [convertCurrencyAmounts] otherwise.
     */
    suspend fun relabelCurrencyCodeWithoutConversion(newCurrencyCode: String)

    suspend fun hasIncome(): Boolean
}
