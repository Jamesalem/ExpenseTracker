// data/repository/BudgetRepositoryImpl.kt
package com.jamesalem.expensetracker.data.repository

import com.jamesalem.expensetracker.data.dao.BudgetDao
import com.jamesalem.expensetracker.data.model.Budget
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BudgetRepositoryImpl @Inject constructor(
    private val dao: BudgetDao
) : BudgetRepository {

    override fun observeAllBudgets(): Flow<List<Budget>> =
        dao.observeAll()

    override suspend fun getBudgetByPeriod(periodKey: String): Budget? =
        dao.getByPeriodKey(periodKey)

    override suspend fun insertBudget(budget: Budget): Long =
        dao.insert(budget)

    override suspend fun upsertBudget(budget: Budget) {
        dao.upsert(budget)
    }

    override suspend fun deleteBudget(id: Long) {
        dao.delete(id)
    }

    override suspend fun convertBudgetAmounts(rate: Double) {
        dao.convertBudgetAmounts(rate)
    }
}
