package com.jamesalem.expensetracker.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * The date and amount fields every dialog builds on.
 *
 * They were three near-identical copies until recently, and the copy that survived is now
 * behind the goals dialogs, the debts dialogs and anything added later — so a regression
 * here is a regression in several places at once.
 *
 * Strings are read from resources rather than typed in, so a translation does not break
 * the tests and the tests do not quietly assert that the app is in English.
 */
@RunWith(AndroidJUnit4::class)
class DateAndAmountFieldsTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun string(id: Int) = context.getString(id)

    @Test
    fun anUnsetDateShowsItsEmptyLabelAndItsHint() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                OptionalDateField(
                    label = "Deadline",
                    emptyLabel = "No deadline",
                    hint = "Optional",
                    date = null,
                    onDateChange = {}
                )
            }
        }

        compose.onNodeWithText("No deadline").assertIsDisplayed()
        compose.onNodeWithText("Optional").assertIsDisplayed()
    }

    @Test
    fun aSetDateIsShownAndTheHintIsNot() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                OptionalDateField(
                    label = "Deadline",
                    emptyLabel = "No deadline",
                    hint = "Optional",
                    date = LocalDate.of(2026, 3, 14),
                    onDateChange = {}
                )
            }
        }

        val shown = AppDateFormatter.format(LocalDate.of(2026, 3, 14))
        compose.onNodeWithText(shown).assertIsDisplayed()
        // The hint explains the empty state, so it has no business remaining once a date
        // has been chosen.
        compose.onNodeWithText("Optional").assertDoesNotExist()
    }

    @Test
    fun clearingIsOnlyOfferedWhenThereIsSomethingToClear() {
        var current: LocalDate? = LocalDate.of(2026, 3, 14)
        var reported: LocalDate? = LocalDate.of(2026, 3, 14)

        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                OptionalDateField(
                    label = "Deadline",
                    emptyLabel = "No deadline",
                    date = current,
                    onDateChange = { reported = it }
                )
            }
        }

        compose.onNodeWithText(string(R.string.action_clear)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.action_clear)).performClick()

        // Clearing reports null upwards rather than holding state of its own: the caller
        // owns the value, which is what lets the same field edit a stored record.
        assertNull(reported)
    }

    @Test
    fun noClearActionIsOfferedForAnEmptyDate() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                OptionalDateField(
                    label = "Deadline",
                    emptyLabel = "No deadline",
                    date = null,
                    onDateChange = {}
                )
            }
        }

        compose.onNodeWithText(string(R.string.action_clear)).assertDoesNotExist()
    }

    @Test
    fun amountsOpenAsTextTheFieldWouldAcceptBack() {
        // The editing dialogs put a stored amount straight back into a field guarded by
        // AmountInputPattern, so anything amountToInput produces has to satisfy it.
        val cases = listOf(1500.0, 12.5, 0.99, 1234567.89, 12.505)
        for (value in cases) {
            val text = amountToInput(value)
            assertTrue("$value produced \"$text\"", AmountInputPattern.matches(text))
        }

        assertEquals("1500", amountToInput(1500.0))
        assertEquals("12.5", amountToInput(12.5))
        // Nothing to edit yet reads as an empty field, not as a zero to delete first.
        assertEquals("", amountToInput(0.0))
    }
}
