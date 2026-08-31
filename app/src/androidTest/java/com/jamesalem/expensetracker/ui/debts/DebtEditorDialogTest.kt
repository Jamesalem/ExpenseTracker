package com.jamesalem.expensetracker.ui.debts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.Debt
import com.jamesalem.expensetracker.data.model.DebtDirection
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The dialog that both records and edits an informal debt.
 *
 * Direction is the field with real consequences: the same amount is money coming in or
 * money going out depending on it, and it decides whether a settlement is logged as income
 * or expense. Opening an edit on the wrong side would silently invert a record the user
 * cannot check against a bank statement, because none of this is in one.
 */
@RunWith(AndroidJUnit4::class)
class DebtEditorDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun string(id: Int) = context.getString(id)

    private val borrowed = Debt(
        id = 3L,
        counterparty = "Ada",
        direction = DebtDirection.I_OWE,
        principal = 300.0,
        settledAmount = 100.0,
        dueDateString = "2026-05-01",
        createdDateString = "2026-02-01"
    )

    @Test
    fun aNewRecordOpensOwedToMeAndCannotBeSavedEmpty() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                DebtEditorDialog(
                    currencyCode = "NGN",
                    onDismiss = {},
                    onConfirm = { _, _, _, _, _ -> }
                )
            }
        }

        compose.onNodeWithText(string(R.string.debts_add_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.debts_direction_owed_to_me)).assertIsSelected()
        compose.onNodeWithText(string(R.string.save)).assertIsNotEnabled()
    }

    @Test
    fun editingOpensOnTheSideTheDebtWasRecordedOn() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                DebtEditorDialog(
                    currencyCode = "NGN",
                    existing = borrowed,
                    onDismiss = {},
                    onConfirm = { _, _, _, _, _ -> }
                )
            }
        }

        compose.onNodeWithText(string(R.string.debts_edit_title)).assertIsDisplayed()
        compose.onNodeWithText("Ada").assertIsDisplayed()
        compose.onNodeWithText("300").assertIsDisplayed()
        // The stored direction wins over the default, or every edit would flip a debt the
        // user owes into one owed to them.
        compose.onNodeWithText(string(R.string.debts_direction_i_owe)).assertIsSelected()
        compose.onNodeWithText(string(R.string.save)).assertIsEnabled()
    }

    @Test
    fun editingDoesNotOfferToChangeWhatHasBeenRepaid() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                DebtEditorDialog(
                    currencyCode = "NGN",
                    existing = borrowed,
                    onDismiss = {},
                    onConfirm = { _, _, _, _, _ -> }
                )
            }
        }

        // Repayments belong to the settle dialog. Editing the amount owed must not read
        // as recording a payment against it.
        compose.onNodeWithText("100").assertDoesNotExist()
    }

    @Test
    fun changingTheDirectionIsReportedBack() {
        var reported: DebtDirection? = null

        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                DebtEditorDialog(
                    currencyCode = "NGN",
                    existing = borrowed,
                    onDismiss = {},
                    onConfirm = { _, direction, _, _, _ -> reported = direction }
                )
            }
        }

        compose.onNodeWithText(string(R.string.debts_direction_owed_to_me)).performClick()
        compose.onNodeWithText(string(R.string.save)).performClick()

        assertEquals(DebtDirection.OWED_TO_ME, reported)
    }
}
