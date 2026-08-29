// ui/components/charts/ChartAnimation.kt
package com.jamesalem.expensetracker.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember

internal const val ChartEntryDurationMillis = 650
internal const val ChartChangeDurationMillis = 420

/**
 * Reveal progress, 0f to 1f, run once when the chart first enters composition.
 *
 * Charts use two animations rather than one. This is the reveal: bars grow out of the
 * axis, the line draws itself in. It intentionally does *not* restart when the data
 * changes — replaying it on every update would collapse the chart to nothing and regrow
 * it, which reads as a reload rather than as a change.
 *
 * The returned [State] should be read inside a draw lambda so an in-flight animation
 * invalidates only the draw phase, not composition.
 */
@Composable
internal fun rememberChartEntryProgress(animate: Boolean): State<Float> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(animate) {
        if (animate) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = ChartEntryDurationMillis,
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            progress.snapTo(1f)
        }
    }
    return progress.asState()
}

/**
 * A value that eases to its new target, for data changes after the reveal has finished.
 *
 * With animation disabled the spec becomes `snap()`, so the value still tracks the target
 * exactly — reduced motion means no transition, not stale data.
 */
@Composable
internal fun animatedChartValue(
    target: Float,
    animate: Boolean,
    label: String = "chartValue"
): State<Float> = animateFloatAsState(
    targetValue = target,
    animationSpec = if (animate) {
        tween(durationMillis = ChartChangeDurationMillis, easing = FastOutSlowInEasing)
    } else {
        snap()
    },
    label = label
)
