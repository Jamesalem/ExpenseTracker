package com.jamesalem.expensetracker.ui.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.ui.more.MoreScreen
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Settings lives under More, and that is the intended design rather than a fallback.
 *
 * It sits below the fold on a normal phone, so the test scrolls to it before tapping:
 * asserting only that the route is wired would pass even if the row were unreachable,
 * which is exactly the kind of gap that is invisible until somebody goes looking for it.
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

        compose.onNodeWithText(string(R.string.settings)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(string(R.string.settings)).performClick()

        assertTrue("Tapping Settings on the More screen did not open settings", opened)
    }
}
