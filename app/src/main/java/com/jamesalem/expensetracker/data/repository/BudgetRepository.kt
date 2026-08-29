// data/repository/BudgetRepository.kt
package com.jamesalem.expensetracker.data.repository

import com.jamesalem.expensetracker.data.model.Budget
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {
    fun observeAllBudgets(): Flow<List<Budget>>

    suspend fun getBudgetByPeriod(periodKey: String): Budget?
    suspend fun insertBudget(budget: Budget): Long
    suspend fun upsertBudget(budget: Budget)
    suspend fun deleteBudget(id: Long)
    suspend fun convertBudgetAmounts(rate: Double)
}
