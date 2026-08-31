package com.jamesalem.expensetracker.data.backup

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jamesalem.expensetracker.data.local.AppDatabase
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.model.Budget
import com.jamesalem.expensetracker.data.model.Category
import com.jamesalem.expensetracker.data.model.Debt
import com.jamesalem.expensetracker.data.model.DebtDirection
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.RecurringDirection
import com.jamesalem.expensetracker.data.model.SavingsGoal
import com.jamesalem.expensetracker.data.model.Subscription
import com.jamesalem.expensetracker.data.model.TimeEntry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Exports a populated database and restores it into an empty one.
 *
 * This is the path a user takes when moving to a new phone, and it is the only way their
 * history can leave the device at all. A backup that silently drops a table is worse than
 * no backup, because it is discovered only when the original is already gone — so every
 * table the app writes is populated here, and every one is checked coming back.
 *
 * Runs against real SQLite rather than a fake, because the failure this guards against
 * was a query returning nothing, not a serialisation bug.
 */
@RunWith(AndroidJUnit4::class)
class BackupRoundTripTest {

    private lateinit var source: AppDatabase
    private lateinit var destination: AppDatabase

    private fun inMemoryDb(): AppDatabase {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        return Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    private fun managerFor(db: AppDatabase) = BackupManager(
        db = db,
        expenseDao = db.expenseDao(),
        categoryDao = db.categoryDao(),
        budgetDao = db.budgetDao(),
        subscriptionDao = db.subscriptionDao(),
        timeEntryDao = db.timeEntryDao(),
        savingsGoalDao = db.savingsGoalDao(),
        debtDao = db.debtDao(),
        settingsDao = db.settingsDao()
    )

    @Before
    fun setUp() {
        source = inMemoryDb()
        destination = inMemoryDb()
    }

    @After
    fun tearDown() {
        source.close()
        destination.close()
    }

    /** One row in every table the backup claims to cover. */
    private suspend fun populate(db: AppDatabase) {
        db.expenseDao().insert(
            Expense(
                title = "Rent",
                amount = 1200.0,
                date = LocalDate.of(2026, 3, 1),
                category = "Housing",
                note = "March",
                currencyCode = "NGN",
                account = "Bank",
                tags = "#home"
            )
        )
        db.categoryDao().insert(Category(name = "Housing"))
        db.budgetDao().insert(Budget(periodKey = "2026-03", amount = 2000.0))
        db.subscriptionDao().insert(
            Subscription(
                title = "Salary",
                amount = 4000.0,
                nextDueDateString = "2026-04-01",
                direction = RecurringDirection.INCOME
            )
        )
        db.timeEntryDao().insert(
            TimeEntry(
                title = "Client work",
                startTimeMillis = 1_700_000_000_000L,
                endTimeMillis = 1_700_003_600_000L,
                durationSeconds = 3600L,
                isBillable = true,
                hourlyRate = 50.0,
                dateString = "2026-03-02"
            )
        )
        db.savingsGoalDao().insert(
            SavingsGoal(
                name = "School fees",
                targetAmount = 5000.0,
                savedAmount = 1500.0,
                targetDateString = "2026-09-01",
                createdDateString = "2026-01-05"
            )
        )
        db.debtDao().insert(
            Debt(
                counterparty = "Ada",
                direction = DebtDirection.OWED_TO_ME,
                principal = 300.0,
                settledAmount = 100.0,
                dueDateString = "2026-05-01",
                createdDateString = "2026-02-01"
            )
        )
        db.settingsDao().saveSettings(
            AppSettings.getDefault().copy(
                defaultCurrency = "NGN",
                budgetAmount = 2000.0,
                declaredSavings = 800.0
            )
        )
    }

    @Test
    fun everyTableSurvivesTheRoundTrip() = runBlocking {
        populate(source)

        val json = managerFor(source).export()
        val result = managerFor(destination).import(json)

        assertTrue("restore reported $result", result is ImportResult.Success)

        assertEquals(1, destination.expenseDao().getAllExpensesOnce().size)
        assertEquals(1, destination.categoryDao().getAllOnce().size)
        assertEquals(1, destination.budgetDao().getAllOnce().size)
        assertEquals(1, destination.subscriptionDao().getAllOnce().size)
        assertEquals(1, destination.timeEntryDao().getAllOnce().size)
        assertEquals(1, destination.savingsGoalDao().getAllOnce().size)
        assertEquals(1, destination.debtDao().getAllOnce().size)
    }

    @Test
    fun theValuesComeBackUnchanged() = runBlocking {
        populate(source)

        val json = managerFor(source).export()
        managerFor(destination).import(json)

        val expense = destination.expenseDao().getAllExpensesOnce().single()
        assertEquals("Rent", expense.title)
        assertEquals(1200.0, expense.amount, 0.001)
        // The date crosses the file as a string and must not shift by a day on the way.
        assertEquals(LocalDate.of(2026, 3, 1), expense.date)
        assertEquals("NGN", expense.currencyCode)
        assertEquals("Bank", expense.account)

        val goal = destination.savingsGoalDao().getAllOnce().single()
        assertEquals("School fees", goal.name)
        // Progress is stored, not derived; losing it would reset the user to zero.
        assertEquals(1500.0, goal.savedAmount, 0.001)

        val debt = destination.debtDao().getAllOnce().single()
        assertEquals(DebtDirection.OWED_TO_ME, debt.direction)
        // A debt whose repayments were dropped would appear to be owed in full again.
        assertEquals(100.0, debt.settledAmount, 0.001)

        val subscription = destination.subscriptionDao().getAllOnce().single()
        assertEquals(RecurringDirection.INCOME, subscription.direction)

        val settings = destination.settingsDao().getSettings()
        assertEquals("NGN", settings?.defaultCurrency)
        assertEquals(800.0, settings?.declaredSavings ?: 0.0, 0.001)
    }

    @Test
    fun restoringReplacesWhatWasThereRatherThanAddingToIt() = runBlocking {
        populate(source)
        // The destination already holds a different history; a restore is a replacement,
        // so nothing of the old data may survive alongside the new.
        destination.expenseDao().insert(
            Expense(
                title = "Something else",
                amount = 5.0,
                date = LocalDate.of(2025, 1, 1),
                category = "Other",
                currencyCode = "USD"
            )
        )

        managerFor(destination).import(managerFor(source).export())

        val titles = destination.expenseDao().getAllExpensesOnce().map { it.title }
        assertEquals(listOf("Rent"), titles)
    }

    @Test
    fun aRejectedFileLeavesTheExistingDataAlone() = runBlocking {
        populate(destination)

        val result = managerFor(destination).import("this is not a backup")

        assertTrue(result is ImportResult.Failure)
        // The restore wipes before it writes, so a file that fails to parse must be
        // rejected before anything is deleted.
        assertEquals(1, destination.expenseDao().getAllExpensesOnce().size)
        assertEquals(1, destination.savingsGoalDao().getAllOnce().size)
    }
}
