package com.jamesalem.expensetracker.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.jamesalem.expensetracker.AppReadyState
import com.jamesalem.expensetracker.data.model.ThemeMode
import com.jamesalem.expensetracker.data.viewmodel.SettingsViewModel
import com.jamesalem.expensetracker.ui.category.AddCategoryScreen
import com.jamesalem.expensetracker.ui.category.CategoryListScreen
import com.jamesalem.expensetracker.ui.dashboard.DashboardScreen
import com.jamesalem.expensetracker.ui.debts.DebtsScreen
import com.jamesalem.expensetracker.ui.expense.ExpenseDetailScreen
import com.jamesalem.expensetracker.ui.expense.ExpenseEditScreen
import com.jamesalem.expensetracker.ui.expense.ExpenseFormScreen
import com.jamesalem.expensetracker.ui.expense.ExpenseListScreen
import com.jamesalem.expensetracker.ui.goals.SavingsGoalsScreen
import com.jamesalem.expensetracker.ui.health.FinancialHealthScreen
import com.jamesalem.expensetracker.ui.home.HomeScreen
import com.jamesalem.expensetracker.ui.more.AboutScreen
import com.jamesalem.expensetracker.ui.more.MoreScreen
import com.jamesalem.expensetracker.ui.onboarding.OnboardingScreen
import com.jamesalem.expensetracker.ui.security.LockScreen
import com.jamesalem.expensetracker.ui.setting.SettingsScreen
import com.jamesalem.expensetracker.ui.subscription.SubscriptionScreen
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import com.jamesalem.expensetracker.ui.time.TimeLogListScreen
import com.jamesalem.expensetracker.ui.time.TimeTrackerScreen

/** Destinations that own the whole screen and therefore hide the bottom bar. */
private val fullScreenRoutes = setOf(
    Route.TransactionForm.route,
    Route.TransactionDetail.route,
    Route.TransactionEdit.route
)

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val settingsState by settingsViewModel.appSettings.collectAsState(initial = null)
    val settings = settingsState

    if (settings == null) {
        // Deliberately render nothing: the system splash screen is still on top
        // until AppReadyState flips below. Drawing a spinner here would flash a
        // default-themed frame over the splash before the user's theme is known.
        return
    }

    val lockRequired = settings.useAppLock || settings.useBiometrics

    // Plain remember rather than rememberSaveable: an "unlocked" flag that
    // survived process recreation would let the OS restore the app straight past
    // the lock screen. Losing the flag is the desired behaviour, not a bug.
    var isUnlocked by remember { mutableStateOf(!lockRequired) }

    // Lets the user through the moment onboarding is finished, rather than
    // waiting for the persisted flag to make its way back through the settings
    // flow a frame or two later.
    var onboardingJustFinished by remember { mutableStateOf(false) }

    // Re-arm the lock when the app stops being visible. Deliberately ON_STOP rather
    // than ON_PAUSE: a pause also fires for anything that merely covers the window,
    // including the biometric prompt itself and the notification-permission dialog,
    // which would re-lock the app in the middle of unlocking it.
    LifecycleStartEffect(Unit) {
        onStopOrDispose { isUnlocked = false }
    }

    ExpenseTrackerTheme(
        darkTheme = when (settings.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            else -> isSystemInDarkTheme()
        }
    ) {
        // Settings are resolved, so the theme and the onboarding and lock gates
        // are known and the splash can hand over without a flash of the wrong
        // theme or a glimpse of a locked app's contents.
        LaunchedEffect(Unit) { AppReadyState.isReady = true }

        if (!settings.hasCompletedOnboarding && !onboardingJustFinished) {
            OnboardingScreen(onOnboardingComplete = { onboardingJustFinished = true })
        } else {
            // The lock is drawn over the app rather than replacing it. Replacing it
            // unmounts the whole graph, which throws away the back stack and, worse,
            // tears down the activity-result launchers: a user who re-locked while
            // the system file picker was open would come back to a lost export.
            //
            // This is not weaker than a branch. LockScreen is an opaque, full-bleed
            // surface, and isUnlocked is a plain remember, so process recreation
            // still comes back locked with nothing of the app visible behind it.
            Box(modifier) {
                AppScaffold()

                if (lockRequired && !isUnlocked) {
                    LockScreen(onUnlocked = { isUnlocked = true })
                }
            }
        }
    }
}

@Composable
private fun AppScaffold(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination != null && currentDestination.route !in fullScreenRoutes

    Scaffold(
        modifier = modifier,
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(animationSpec = tween(BOTTOM_BAR_MILLIS)) { it } +
                    fadeIn(tween(BOTTOM_BAR_MILLIS)),
                exit = slideOutVertically(animationSpec = tween(BOTTOM_BAR_MILLIS)) { it } +
                    fadeOut(tween(BOTTOM_BAR_MILLIS))
            ) {
                AppBottomBar(
                    currentDestination = currentDestination,
                    onTabSelected = { tab ->
                        if (currentDestination.isTabSelected(tab)) {
                            // Re-selecting the tab you are already on is a request
                            // to get back to its root, not to reload it.
                            navController.popBackStack(tab.start.route, inclusive = false)
                        } else {
                            navController.switchTab(tab)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.HomeGraph.route,
            // Consuming the padding as insets stops every screen's own Scaffold
            // and TopAppBar from applying the system bars a second time.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            enterTransition = tabEnterTransition,
            exitTransition = tabExitTransition,
            popEnterTransition = tabEnterTransition,
            popExitTransition = tabExitTransition
        ) {
            homeGraph(navController)
            transactionsGraph(navController)
            insightsGraph(navController)
            moreGraph(navController)
            transactionDestinations(navController)
        }
    }
}

private fun NavGraphBuilder.homeGraph(navController: NavHostController) {
    navigation(startDestination = Route.Home.route, route = Route.HomeGraph.route) {
        composable(Route.Home.route) {
            HomeScreen(
                onAddTransaction = { navController.navigate(Route.TransactionForm.route) },
                onViewAllTransactions = { navController.switchTab(TopLevelDestination.TRANSACTIONS) },
                onOpenTimer = {
                    navController.switchTab(TopLevelDestination.MORE, Route.TimeTracker.route)
                },
                onOpenSubscriptions = {
                    navController.switchTab(TopLevelDestination.MORE, Route.Subscriptions.route)
                },
                onOpenReports = { navController.switchTab(TopLevelDestination.INSIGHTS) },
                onOpenFinancialHealth = {
                    navController.switchTab(TopLevelDestination.INSIGHTS, Route.FinancialHealth.route)
                },
                onOpenSettings = {
                    navController.switchTab(TopLevelDestination.MORE, Route.Settings.route)
                }
            )
        }
    }
}

private fun NavGraphBuilder.transactionsGraph(navController: NavHostController) {
    navigation(startDestination = Route.Transactions.route, route = Route.TransactionsGraph.route) {
        composable(Route.Transactions.route) {
            ExpenseListScreen(
                onTransactionClick = { id ->
                    navController.navigate(Route.TransactionDetail.build(id))
                },
                onAddTransaction = { navController.navigate(Route.TransactionForm.route) }
            )
        }
    }
}

private fun NavGraphBuilder.insightsGraph(navController: NavHostController) {
    navigation(startDestination = Route.Insights.route, route = Route.InsightsGraph.route) {
        composable(Route.Insights.route) {
            DashboardScreen(
                onOpenFinancialHealth = { navController.navigate(Route.FinancialHealth.route) },
                onOpenTransactions = { navController.switchTab(TopLevelDestination.TRANSACTIONS) }
            )
        }

        pushedComposable(Route.FinancialHealth.route) {
            FinancialHealthScreen(
                onBack = { navController.popBackStack() },
                onAddTransaction = { navController.navigate(Route.TransactionForm.route) },
                onOpenSettings = {
                    navController.switchTab(TopLevelDestination.MORE, Route.Settings.route)
                }
            )
        }
    }
}

private fun NavGraphBuilder.moreGraph(navController: NavHostController) {
    navigation(startDestination = Route.More.route, route = Route.MoreGraph.route) {
        composable(Route.More.route) {
            MoreScreen(
                onOpenSubscriptions = { navController.navigate(Route.Subscriptions.route) },
                onOpenSavingsGoals = { navController.navigate(Route.SavingsGoals.route) },
                onOpenDebts = { navController.navigate(Route.Debts.route) },
                onOpenTimeTracker = { navController.navigate(Route.TimeTracker.route) },
                onOpenCategories = { navController.navigate(Route.Categories.route) },
                onOpenSettings = { navController.navigate(Route.Settings.route) },
                onOpenAbout = { navController.navigate(Route.About.route) }
            )
        }

        pushedComposable(Route.Subscriptions.route) {
            SubscriptionScreen(onBack = { navController.popBackStack() })
        }

        pushedComposable(Route.SavingsGoals.route) {
            SavingsGoalsScreen(onBack = { navController.popBackStack() })
        }

        pushedComposable(Route.Debts.route) {
            DebtsScreen(onBack = { navController.popBackStack() })
        }

        pushedComposable(Route.TimeTracker.route) {
            TimeTrackerScreen(
                onBack = { navController.popBackStack() },
                onOpenTimeLogs = { navController.navigate(Route.TimeLogs.route) }
            )
        }

        pushedComposable(Route.TimeLogs.route) {
            TimeLogListScreen(onBack = { navController.popBackStack() })
        }

        pushedComposable(Route.Categories.route) {
            CategoryListScreen(
                onAddCategory = { navController.navigate(Route.AddCategory.route) },
                onBack = { navController.popBackStack() }
            )
        }

        pushedComposable(Route.AddCategory.route) {
            AddCategoryScreen(onBack = { navController.popBackStack() })
        }

        pushedComposable(Route.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenCategories = { navController.navigate(Route.Categories.route) }
            )
        }

        pushedComposable(Route.About.route) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}

/**
 * Reachable from both the Home and the Transactions tab, so they live at the root
 * of the host: a route may only be declared once in the graph.
 */
private fun NavGraphBuilder.transactionDestinations(navController: NavHostController) {
    pushedComposable(Route.TransactionForm.route) {
        ExpenseFormScreen(onBack = { navController.popBackStack() })
    }

    pushedComposable(
        route = Route.TransactionDetail.route,
        arguments = Route.TransactionDetail.arguments
    ) { backStackEntry ->
        backStackEntry.arguments
            ?.getLong(Route.ARG_TRANSACTION_ID)
            ?.takeIf { it >= 0L }
            ?.let { id ->
                ExpenseDetailScreen(
                    expenseId = id,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Route.TransactionEdit.build(it)) }
                )
            }
    }

    pushedComposable(
        route = Route.TransactionEdit.route,
        arguments = Route.TransactionEdit.arguments
    ) { backStackEntry ->
        backStackEntry.arguments
            ?.getLong(Route.ARG_TRANSACTION_ID)
            ?.takeIf { it >= 0L }
            ?.let { id ->
                ExpenseEditScreen(
                    expenseId = id,
                    onBack = { navController.popBackStack() }
                )
            }
    }
}

/**
 * Switches to [tab], keeping the stack the user left behind in the tab they are
 * leaving and restoring the one they are returning to. [destination], when given,
 * is then pushed on top of the tab that was just restored.
 */
private fun NavController.switchTab(tab: TopLevelDestination, destination: String? = null) {
    navigate(tab.graph.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    destination?.let { route -> navigate(route) { launchSingleTop = true } }
}
