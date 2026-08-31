package com.jamesalem.expensetracker.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.ui.components.cards.BudgetCard
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What the app says to someone who cannot see the screen.
 *
 * Lint cannot answer this for Compose: its ContentDescription check reads XML attributes,
 * and a semantics block carrying a description built at run time is invisible to it. A bar
 * announces the only number it is showing, so if the description goes missing the element
 * becomes an unlabelled progress bar and the figure is simply unavailable.
 *
 * Rendering these cards has a second use. A string whose placeholders outnumber the
 * arguments given to it throws only when it is drawn — which is how a card with three
 * placeholders and two arguments reached the repository in the first place.
 */
@RunWith(AndroidJUnit4::class)
class AccessibilityTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun theBudgetBarAnnouncesTheShareUsed() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                BudgetCard(
                    budget = 2000.0,
                    totalSpent = 500.0,
                    currencyCode = "NGN",
                    onEditClick = {}
                )
            }
        }

        val expected = context.getString(R.string.a11y_budget_used, 25)
        compose.onNodeWithContentDescription(expected).assertIsDisplayed()
    }

    @Test
    fun theBudgetCardRendersWhenSpendingHasPassedTheBudget() {
        // Over budget is the state most likely to be reached with an unusual number, and
        // the one a user is least able to shrug off if the screen fails instead.
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                BudgetCard(
                    budget = 1000.0,
                    totalSpent = 1750.0,
                    currencyCode = "NGN",
                    onEditClick = {}
                )
            }
        }

        // The bar is clamped for display but the announcement reports what was really
        // spent, so a screen reader is not told the budget is merely full.
        val expected = context.getString(R.string.a11y_budget_used, 175)
        compose.onNodeWithContentDescription(expected).assertIsDisplayed()
    }

    @Test
    fun theBudgetCardRendersWithNoBudgetSet() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                BudgetCard(
                    budget = null,
                    totalSpent = 0.0,
                    currencyCode = "NGN",
                    onEditClick = {}
                )
            }
        }

        // Nothing to assert about the bar; the point is that a fresh install, which is
        // every user's first run, draws this card without a budget and does not fail.
        compose.waitForIdle()
    }

    @Test
    fun theLoadingChartIsAnnouncedRatherThanSilent() {
        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                SkeletonChart()
            }
        }

        compose.onNodeWithContentDescription(context.getString(R.string.a11y_loading_chart))
            .assertIsDisplayed()
    }
}
