// AppModule.kt
package com.jamesalem.expensetracker.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.work.WorkManager
import com.jamesalem.expensetracker.data.dao.BudgetDao
import com.jamesalem.expensetracker.data.dao.CategoryDao
import com.jamesalem.expensetracker.data.dao.DebtDao
import com.jamesalem.expensetracker.data.dao.SavingsGoalDao
import com.jamesalem.expensetracker.data.dao.ExpenseDao
import com.jamesalem.expensetracker.data.dao.SettingsDao
import com.jamesalem.expensetracker.data.dao.SubscriptionDao
import com.jamesalem.expensetracker.data.dao.TimeEntryDao
import com.jamesalem.expensetracker.data.local.AppDatabase
import com.jamesalem.expensetracker.data.local.Migration1to2
import com.jamesalem.expensetracker.data.local.Migration2to3
import com.jamesalem.expensetracker.data.local.Migration3to4
import com.jamesalem.expensetracker.data.local.Migration4to5
import com.jamesalem.expensetracker.data.local.Migration5to6
import com.jamesalem.expensetracker.data.local.Migration6to7
import com.jamesalem.expensetracker.data.local.Migration7to8
import com.jamesalem.expensetracker.data.local.Migration8to9
import com.jamesalem.expensetracker.data.local.Migration9to10
import com.jamesalem.expensetracker.data.local.Migration10to11
import com.jamesalem.expensetracker.data.local.Migration11to12
import com.jamesalem.expensetracker.data.local.Migration12to13
import com.jamesalem.expensetracker.data.local.Migration13to14
import com.jamesalem.expensetracker.data.local.Migration14to15
import com.jamesalem.expensetracker.data.local.Migration15to16
import com.jamesalem.expensetracker.data.local.Migration16to17
import com.jamesalem.expensetracker.data.local.Migration17to18
import com.jamesalem.expensetracker.data.repository.BudgetRepository
import com.jamesalem.expensetracker.data.repository.BudgetRepositoryImpl
import com.jamesalem.expensetracker.data.repository.CategoryRepository
import com.jamesalem.expensetracker.data.repository.CategoryRepositoryImpl
import com.jamesalem.expensetracker.data.repository.ExpenseRepository
import com.jamesalem.expensetracker.data.repository.ExpenseRepositoryImpl
import com.jamesalem.expensetracker.data.repository.SettingsRepository
import com.jamesalem.expensetracker.data.repository.SettingsRepositoryImpl
import com.jamesalem.expensetracker.data.repository.TimeRepository
import com.jamesalem.expensetracker.data.repository.TimeRepositoryImpl
import com.jamesalem.expensetracker.data.util.settingsDataStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// 1️⃣ Database + DAOs
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        // No destructive fallback: this database is the only copy of the user's financial
        // history, so a missing migration must fail loudly in testing rather than wipe it.
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "expense_tracker_db"
        )
            .addMigrations(
                Migration1to2, Migration2to3, Migration3to4, Migration4to5, Migration5to6,
                Migration6to7, Migration7to8, Migration8to9, Migration9to10,
                Migration10to11, Migration11to12, Migration12to13, Migration13to14,
                Migration14to15, Migration15to16, Migration16to17, Migration17to18
            )
            .build()
    }

    @Provides fun provideExpenseDao(db: AppDatabase): ExpenseDao = db.expenseDao()
    @Provides fun provideBudgetDao(db: AppDatabase): BudgetDao = db.budgetDao()
    @Provides fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()
    @Provides fun provideSettingsDao(db: AppDatabase): SettingsDao = db.settingsDao()
    @Provides fun provideTimeEntryDao(db: AppDatabase): TimeEntryDao = db.timeEntryDao()
    @Provides fun provideSubscriptionDao(db: AppDatabase): SubscriptionDao = db.subscriptionDao()
    @Provides fun provideSavingsGoalDao(db: AppDatabase): SavingsGoalDao = db.savingsGoalDao()
    @Provides fun provideDebtDao(db: AppDatabase): DebtDao = db.debtDao()
}

// 2️⃣ Repositories
@Module
@InstallIn(SingletonComponent::class)
@Suppress("Unused") // Suppress 'unused' warning for Hilt-bound interfaces
interface RepositoryModule {

    @Binds @Suppress("Unused") fun bindCategoryRepository(impl: CategoryRepositoryImpl): CategoryRepository
    @Binds @Suppress("Unused") fun bindExpenseRepository(impl: ExpenseRepositoryImpl): ExpenseRepository
    @Binds @Suppress("Unused") fun bindBudgetRepository(impl: BudgetRepositoryImpl): BudgetRepository
    @Binds @Suppress("Unused") fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
    @Binds @Suppress("Unused") fun bindTimeRepository(impl: TimeRepositoryImpl): TimeRepository
}

// 3️⃣ DataStore & WorkManager
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.settingsDataStore

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)
}
