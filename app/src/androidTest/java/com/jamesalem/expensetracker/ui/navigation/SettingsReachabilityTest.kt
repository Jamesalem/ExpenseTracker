package com.jamesalem.expensetracker.ui.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.ui.home.HomeAppBar
import com.jamesalem.expensetracker.ui.more.MoreScreen
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Settings has to stay findable.
 *
 * The navigation rework moved it into More, six rows down and below a divider, and removed
 * the icon that used to sit on the main screen. Nothing broke — every route stayed wired —
 * so nothing failed, and the only signal that it had become unreachable in practice was a
 * person saying they could no longer find it.
 *
 * These tests assert the two entry points rather than the route, because a route nobody can
 * reach is the failure that actually happened.
 */
@RunWith(AndroidJUnit4::class)
class SettingsReachabilityTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun string(id: Int) = context.getString(id)

    @Test
    fun settingsIsListedOnTheMoreScreenAndOpensWhenTapped() {
        var opened = false

        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                MoreScreen(
                    onOpenSubscriptions = {},
                    onOpenSavingsGoals = {},
                    onOpenDebts = {},
                    onOpenTimeTracker = {},
                    onOpenCategories = {},
                    onOpenSettings = { opened = true },
                    onOpenAbout = {}
                )
            }
        }

        // Scrolled to first: it sits below the fold on a normal phone, which is the whole
        // reason it stopped being found.
        compose.onNodeWithText(string(R.string.settings)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(string(R.string.settings)).performClick()

        assertTrue("Tapping Settings on the More screen did not open settings", opened)
    }

    @Test
    fun theHomeScreenCarriesASettingsControl() {
        var opened = false

        compose.setContent {
            ExpenseTrackerTheme(darkTheme = false) {
                HomeAppBar(
                    needsAttention = false,
                    onNotificationsClick = {},
                    onOpenSettings = { opened = true }
                )
            }
        }

        // A gear in the corner is where people look first, and looking there and finding
        // nothing is what made settings feel deleted rather than moved.
        compose.onNodeWithContentDescription(string(R.string.settings)).performClick()

        assertTrue("The home app bar has no working settings control", opened)
    }
}
