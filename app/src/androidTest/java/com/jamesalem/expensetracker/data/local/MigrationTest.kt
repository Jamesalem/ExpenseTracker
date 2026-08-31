package com.jamesalem.expensetracker.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the migration chain against real SQLite.
 *
 * The destructive fallback was removed because this database is the only copy of the
 * user's financial history, which means a missing or wrong migration now fails the app
 * outright instead of silently erasing everything. That is the right trade, but it only
 * pays off if the migrations are actually tested — otherwise the failure lands on a user
 * rather than on CI.
 *
 * Requires the exported schema JSON in app/schemas, which is why exportSchema stays on.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private companion object {
        const val TEST_DB = "migration-test"
        const val LATEST = 18
    }

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private val allMigrations = arrayOf(
        Migration1to2, Migration2to3, Migration3to4, Migration4to5, Migration5to6,
        Migration6to7, Migration7to8, Migration8to9, Migration9to10, Migration10to11,
        Migration11to12, Migration12to13, Migration13to14, Migration14to15,
        Migration15to16, Migration16to17, Migration17to18
    )

    /**
     * The whole chain from the oldest schema Room has on record. Room validates the final
     * schema against the entities, so a column added to a model without a matching
     * migration fails here.
     */
    @Test
    fun migratesFromEarliestExportedSchemaToLatest() {
        helper.createDatabase(TEST_DB, 6).close()
        helper.runMigrationsAndValidate(TEST_DB, LATEST, true, *allMigrations).close()
    }

    @Test
    fun migratesFromTheLastShippedVersion() {
        helper.createDatabase(TEST_DB, 16).close()
        helper.runMigrationsAndValidate(TEST_DB, LATEST, true, *allMigrations).close()
    }

    /**
     * Version 15 exists in two shapes in the wild: one migrated up from 14 without
     * hasCompletedOnboarding, and one Room built straight from the entities with it.
     * Migration15to16 checks before adding the column, and this pins that behaviour.
     */
    @Test
    fun migration15to16IsSafeWhenTheColumnAlreadyExists() {
        // No setup needed: the exported v15 schema already carries the column, because
        // that is the shape Room builds straight from the entities. Adding it here as
        // well was the failure — the test, not the migration, hit "duplicate column".
        helper.createDatabase(TEST_DB, 15).close()
        helper.runMigrationsAndValidate(TEST_DB, LATEST, true, *allMigrations).close()
    }

    /** Records written before a migration must still be there afterwards. */
    @Test
    fun migrationPreservesExistingExpenses() {
        helper.createDatabase(TEST_DB, 16).apply {
            execSQL(
                """
                INSERT INTO expenses (title, amount, date, category, type, currencyCode, account, tags)
                VALUES ('Rent', 1200.0, '2026-02-01', 'Housing & Rent', 'EXPENSE', 'USD', 'Bank', '')
                """.trimIndent()
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, LATEST, true, *allMigrations)
        db.query("SELECT title, amount FROM expenses").use { cursor ->
            assertTrue("the expense written at v16 should survive", cursor.moveToFirst())
            assertEquals("Rent", cursor.getString(0))
            assertEquals(1200.0, cursor.getDouble(1), 0.001)
        }
        db.close()
    }

    /**
     * Existing recurring entries are bills, since that is all the app could record.
     *
     * Starts at 16 rather than 17: Room only exports the schema of the version being
     * built, and 17 and 18 shipped in the same build, so no 17.json was ever produced to
     * seed a database from.
     */
    @Test
    fun migrationDefaultsExistingRecurringEntriesToExpense() {
        helper.createDatabase(TEST_DB, 16).apply {
            execSQL(
                """
                INSERT INTO subscriptions (title, amount, category, billingCycle, nextDueDateString, iconName, isActive)
                VALUES ('Netflix', 15.0, 'Subscriptions', 'MONTHLY', '2026-04-01', 'Subscriptions', 1)
                """.trimIndent()
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, LATEST, true, *allMigrations)
        db.query("SELECT direction FROM subscriptions").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("EXPENSE", cursor.getString(0))
        }
        db.close()
    }
}
