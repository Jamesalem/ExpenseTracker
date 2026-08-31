package com.jamesalem.expensetracker.data.backup

import com.jamesalem.expensetracker.data.model.Budget
import com.jamesalem.expensetracker.data.model.Category
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.Subscription
import com.jamesalem.expensetracker.data.model.TimeEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupSerializerTest {

    @Test
    fun testRoundTripPreservesEveryTable() {
        val original = sampleEnvelope()

        val decoded = BackupSerializer.decode(BackupSerializer.encode(original))

        assertTrue(decoded is BackupSerializer.DecodeResult.Ok)
        assertEquals(original, (decoded as BackupSerializer.DecodeResult.Ok).envelope)
    }

    @Test
    fun testExportedFileCarriesNoSecurityState() {
        val json = BackupSerializer.encode(sampleEnvelope())

        assertTrue(json.contains("defaultCurrency"))
        assertFalse(json.contains("appLockPin"))
        assertFalse(json.contains("useBiometrics"))
        assertFalse(json.contains("useAppLock"))
    }

    @Test
    fun testNewerSchemaVersionIsRejectedWithTheFormatItUses() {
        val json = """{"schemaVersion":${BACKUP_SCHEMA_VERSION + 1},"expenses":[]}"""

        val decoded = BackupSerializer.decode(json)

        assertTrue(decoded is BackupSerializer.DecodeResult.Rejected)
        val rejected = decoded as BackupSerializer.DecodeResult.Rejected
        assertEquals(ImportResult.Reason.NEWER_FORMAT, rejected.reason)
        // The screen tells the user which format the file uses, so it has to survive.
        assertEquals(BACKUP_SCHEMA_VERSION + 1, rejected.fileFormat)
    }

    @Test
    fun testEachKindOfBadFileIsRejectedForItsOwnReason() {
        fun reasonFor(raw: String) =
            (BackupSerializer.decode(raw) as BackupSerializer.DecodeResult.Rejected).reason

        assertEquals(ImportResult.Reason.EMPTY_FILE, reasonFor(""))
        assertEquals(ImportResult.Reason.EMPTY_FILE, reasonFor("   "))
        assertEquals(ImportResult.Reason.UNREADABLE, reasonFor("not json at all"))
        assertEquals(
            ImportResult.Reason.NOT_A_BACKUP,
            reasonFor("""{"schemaVersion":0,"expenses":[]}""")
        )
    }

    @Test
    fun testUnknownKeysFromAFutureBuildAreIgnored() {
        val json = """{"schemaVersion":1,"somethingAddedLater":true,"expenses":[]}"""

        val decoded = BackupSerializer.decode(json)

        assertTrue(decoded is BackupSerializer.DecodeResult.Ok)
        assertEquals(0, (decoded as BackupSerializer.DecodeResult.Ok).envelope.expenses.size)
    }

    @Test
    fun testLegacyBareExpenseArrayStillOpens() {
        // Older builds wrote just the expense list, with no envelope around it
        val legacy =
            """[{"title":"Coffee","amount":3.5,"date":"2026-03-04","category":"Food","currencyCode":"USD"}]"""

        val decoded = BackupSerializer.decode(legacy)

        assertTrue(decoded is BackupSerializer.DecodeResult.Ok)
        assertEquals(1, (decoded as BackupSerializer.DecodeResult.Ok).envelope.expenses.size)
        assertEquals("Coffee", decoded.envelope.expenses.first().title)
    }

    @Test
    fun testGarbageIsReportedRatherThanThrown() {
        assertTrue(BackupSerializer.decode("not json at all") is BackupSerializer.DecodeResult.Rejected)
        assertTrue(BackupSerializer.decode("") is BackupSerializer.DecodeResult.Rejected)
        assertTrue(BackupSerializer.decode("   ") is BackupSerializer.DecodeResult.Rejected)
    }

    private fun sampleEnvelope() = BackupEnvelope(
        schemaVersion = BACKUP_SCHEMA_VERSION,
        appVersion = "1.0.0",
        exportedAtEpochMillis = 1_772_000_000_000L,
        expenses = listOf(
            Expense(
                id = 1,
                title = "Coffee",
                amount = 3.5,
                date = LocalDate.of(2026, 3, 4),
                category = "Food & Dining",
                note = "flat white",
                currencyCode = "USD",
                tags = "morning"
            )
        ),
        categories = listOf(Category(id = 2, name = "Food & Dining", isCustom = false)),
        budgets = listOf(Budget(id = 3, periodKey = "2026-3", amount = 900.0)),
        subscriptions = listOf(
            Subscription(
                id = 4,
                title = "Music",
                amount = 120.0,
                billingCycle = "YEARLY",
                nextDueDateString = "2026-12-01"
            )
        ),
        timeEntries = listOf(
            TimeEntry(
                id = 5,
                title = "Design review",
                startTimeMillis = 1_772_000_000_000L,
                durationSeconds = 3600L,
                dateString = "2026-03-04"
            )
        ),
        settings = BackupSettings(
            hasCompletedOnboarding = true,
            defaultCurrency = "EUR",
            budgetAmount = 900.0
        )
    )
}
