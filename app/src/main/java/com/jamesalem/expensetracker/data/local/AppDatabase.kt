// data/local/AppDatabase.kt
package com.jamesalem.expensetracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.jamesalem.expensetracker.data.dao.BudgetDao
import com.jamesalem.expensetracker.data.dao.CategoryDao
import com.jamesalem.expensetracker.data.dao.ExpenseDao
import com.jamesalem.expensetracker.data.dao.SettingsDao
import com.jamesalem.expensetracker.data.dao.DebtDao
import com.jamesalem.expensetracker.data.dao.SavingsGoalDao
import com.jamesalem.expensetracker.data.dao.SubscriptionDao
import com.jamesalem.expensetracker.data.dao.TimeEntryDao
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.model.Budget
import com.jamesalem.expensetracker.data.model.Category
import com.jamesalem.expensetracker.data.model.Debt
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.SavingsGoal
import com.jamesalem.expensetracker.data.model.Subscription
import com.jamesalem.expensetracker.data.model.TimeEntry

@Database(
    entities = [
        Expense::class,
        Budget::class,
        Category::class,
        AppSettings::class,
        TimeEntry::class,
        Subscription::class,
        SavingsGoal::class,
        Debt::class
    ],
    version = 18,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao
    abstract fun categoryDao(): CategoryDao
    abstract fun settingsDao(): SettingsDao
    abstract fun timeEntryDao(): TimeEntryDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun debtDao(): DebtDao
}