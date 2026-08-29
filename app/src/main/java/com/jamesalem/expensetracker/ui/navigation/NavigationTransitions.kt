package com.jamesalem.expensetracker.ui.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

private const val PUSH_MILLIS = 280
private const val FADE_MILLIS = 200

/** Duration of the bottom bar sliding in and out as full-screen routes come and go. */
internal const val BOTTOM_BAR_MILLIS = 220

// Tabs sit beside one another rather than above or below, so switching between
// them cross-fades instead of implying a direction.
internal val tabEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    fadeIn(tween(FADE_MILLIS, easing = LinearEasing))
}

internal val tabExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    fadeOut(tween(FADE_MILLIS, easing = LinearEasing))
}

private val slideInFromEnd: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(PUSH_MILLIS, easing = FastOutSlowInEasing)
    ) + fadeIn(tween(PUSH_MILLIS, easing = LinearEasing))
}

private val slideOutToStart: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(PUSH_MILLIS, easing = FastOutSlowInEasing)
    ) + fadeOut(tween(PUSH_MILLIS, easing = LinearEasing))
}

private val slideInFromStart: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(PUSH_MILLIS, easing = FastOutSlowInEasing)
    ) + fadeIn(tween(PUSH_MILLIS, easing = LinearEasing))
}

private val slideOutToEnd: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(PUSH_MILLIS, easing = FastOutSlowInEasing)
    ) + fadeOut(tween(PUSH_MILLIS, easing = LinearEasing))
}

/**
 * A destination that is pushed on top of a tab rather than being one. It slides
 * in from the edge and back out the way it came, which reads as depth in a way
 * the tab cross-fade deliberately does not.
 */
internal fun NavGraphBuilder.pushedComposable(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        arguments = arguments,
        enterTransition = slideInFromEnd,
        exitTransition = slideOutToStart,
        popEnterTransition = slideInFromStart,
        popExitTransition = slideOutToEnd,
        content = content
    )
}
