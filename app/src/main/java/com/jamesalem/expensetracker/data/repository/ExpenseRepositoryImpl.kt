// data/repository/ExpenseRepositoryImpl.kt
package com.jamesalem.expensetracker.data.repository

import com.jamesalem.expensetracker.data.dao.ExpenseDao
import com.jamesalem.expensetracker.data.model.Expense
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpenseRepositoryImpl @Inject constructor(
    private val dao: ExpenseDao
) : ExpenseRepository {

    override fun observeAllExpenses(): Flow<List<Expense>> =
        dao.observeAll()

    override fun observeExpensesBetweenDates(start: LocalDate, end: LocalDate): Flow<List<Expense>> =
        dao.observeBetweenDates(start, end)

    override fun observeRecentExpenses(limit: Int): Flow<List<Expense>> =
        dao.observeRecent(limit)

    override fun observeExpenseById(id: Long): Flow<Expense> =
        dao.observeById(id)

    override fun observeTotalIncomeIn(currency: String): Flow<Double> =
        dao.observeTotalIncomeIn(currency).map { it ?: 0.0 }

    override fun observeTotalExpenseIn(currency: String): Flow<Double> =
        dao.observeTotalExpenseIn(currency).map { it ?: 0.0 }

    override fun observeForeignCurrencyCount(currency: String): Flow<Int> =
        dao.observeForeignCurrencyCount(currency)

    override suspend fun getExpenseById(id: Long): Expense? =
        dao.getById(id)

    override suspend fun insertExpense(expense: Expense): Long =
        dao.insert(expense)

    override suspend fun updateExpense(expense: Expense) {
        dao.update(expense)
    }

    override suspend fun deleteExpense(expense: Expense) {
        dao.delete(expense)
    }

    override suspend fun deleteExpenseById(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun getAllExpensesOnce(): List<Expense> =
        dao.getAllExpensesOnce()

    override suspend fun getBetweenDates(start: LocalDate, end: LocalDate): List<Expense> =
        dao.getBetweenDates(start, end)

    override suspend fun getTotalSpentBetween(start: LocalDate, end: LocalDate): Double =
        dao.getTotalSpentBetween(start, end) ?: 0.0

    override suspend fun replaceAllExpenses(expenses: List<Expense>) {
        dao.replaceAllExpenses(expenses)
    }

    override suspend fun deleteAllExpenses() {
        dao.deleteAll()
    }

    override suspend fun convertCurrencyAmounts(newCurrencyCode: String, rate: Double) {
        dao.convertCurrencyAmounts(newCurrencyCode, rate)
    }

    override suspend fun relabelCurrencyCodeWithoutConversion(newCurrencyCode: String) {
        dao.relabelCurrencyCodeWithoutConversion(newCurrencyCode)
    }

    override suspend fun hasIncome(): Boolean =
        dao.countIncomeEntries() > 0
}
