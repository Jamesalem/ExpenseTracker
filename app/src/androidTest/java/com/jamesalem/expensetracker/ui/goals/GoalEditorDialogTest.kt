package com.jamesalem.expensetracker.ui.goals

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.SavingsGoal
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * The dialog that both creates and edits a savings goal.
 *
 * One dialog doing two jobs is worth testing precisely because the difference between
 * them is invisible in the layout: it is entirely in which values it opens with and which
 * title it shows. A regression would look like a working dialog that quietly discards the
 * goal being edited.
 */
@RunWith(AndroidJUnit4::class)
class GoalEditorDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun string(id: Int) = context.getString(id)

    private val existingGoal = SavingsGoal(
        id = 7L,
        name = "School fees",
        targetAmount = 5000.0,
        savedAmount = 1500.0,
        targetDateString = "2026-09-01",
        createdDateString = "2026-01-05"
    )

    @Test
    fun aNewGoalOpensEmptyAndCannotBeSavedYet() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                GoalEditorDialog(currencyCode = "NGN", onDismiss = {}, onConfirm = { _, _, _, _ -> })
            }
        }

        compose.onNodeWithText(string(R.string.goals_add_title)).assertIsDisplayed()
        // A goal with no name and no target is not a goal; saving stays closed until it is.
        compose.onNodeWithText(string(R.string.save)).assertIsNotEnabled()
    }

    @Test
    fun aNameAndATargetAreEnoughToSave() {
        var savedName: String? = null
        var savedTarget = 0.0

        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                GoalEditorDialog(
                    currencyCode = "NGN",
                    onDismiss = {},
                    onConfirm = { name, target, _, _ ->
                        savedName = name
                        savedTarget = target
                    }
                )
            }
        }

        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("  Rent deposit  ")
        fields[1].performTextInput("2500.50")

        compose.onNodeWithText(string(R.string.save)).assertIsEnabled()
        compose.onNodeWithText(string(R.string.save)).performClick()

        // Trimmed on the way out, so a stray space does not become part of the name.
        assertEquals("Rent deposit", savedName)
        assertEquals(2500.50, savedTarget, 0.001)
    }

    @Test
    fun editingOpensOnTheGoalBeingEdited() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                GoalEditorDialog(
                    currencyCode = "NGN",
                    existing = existingGoal,
                    onDismiss = {},
                    onConfirm = { _, _, _, _ -> }
                )
            }
        }

        compose.onNodeWithText(string(R.string.goals_edit_title)).assertIsDisplayed()
        compose.onNodeWithText("School fees").assertIsDisplayed()
        // 5000.0 has to arrive as "5000", not "5000.00" and not a localised "5 000".
        compose.onNodeWithText("5000").assertIsDisplayed()
        // Already valid, so it can be saved without touching anything.
        compose.onNodeWithText(string(R.string.save)).assertIsEnabled()
    }

    @Test
    fun editingDoesNotOfferToChangeWhatHasBeenPutAside() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                GoalEditorDialog(
                    currencyCode = "NGN",
                    existing = existingGoal,
                    onDismiss = {},
                    onConfirm = { _, _, _, _ -> }
                )
            }
        }

        // savedAmount belongs to the contribution dialog. If it appeared here as an
        // editable value, correcting a target would read as recording a deposit.
        compose.onNodeWithText("1500").assertDoesNotExist()
    }

    @Test
    fun theStoredDeadlineIsShownRatherThanTheEmptyLabel() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                GoalEditorDialog(
                    currencyCode = "NGN",
                    existing = existingGoal,
                    onDismiss = {},
                    onConfirm = { _, _, _, _ -> }
                )
            }
        }

        val expected = com.jamesalem.expensetracker.ui.components.AppDateFormatter
            .format(LocalDate.of(2026, 9, 1))
        compose.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    fun aStoredDateThatCannotBeParsedDoesNotBringTheDialogDown() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                GoalEditorDialog(
                    currencyCode = "NGN",
                    // Older rows, or a hand-edited backup, can carry something that is not
                    // an ISO date. That is a reason to show no deadline, not to crash.
                    existing = existingGoal.copy(targetDateString = "not a date"),
                    onDismiss = {},
                    onConfirm = { _, _, _, _ -> }
                )
            }
        }

        compose.onNodeWithText(string(R.string.goals_deadline_none)).assertIsDisplayed()
    }
}
