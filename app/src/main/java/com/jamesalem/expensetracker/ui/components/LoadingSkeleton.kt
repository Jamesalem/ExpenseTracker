// ui/components/LoadingSkeleton.kt
package com.jamesalem.expensetracker.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jamesalem.expensetracker.ui.theme.CardShape
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import androidx.compose.ui.res.stringResource
import com.jamesalem.expensetracker.R

// Sweep length in pixels. Fixed rather than measured because the placeholders are all
// roughly screen-width and a per-element measurement would cost a layout pass per frame.
private const val ShimmerSpanPx = 600f
private const val ShimmerDurationMillis = 1200

/**
 * Sweeping gradient used to fill skeleton placeholders.
 *
 * A skeleton beats a spinner here because these screens have a known layout: showing the
 * shape of the content that is coming stops the page from jumping when it arrives.
 *
 * When the user has asked for reduced motion the target is pinned to the start value, so
 * the transition settles immediately and stops invalidating — the placeholder is still
 * visible, it just does not sweep.
 */
@Composable
fun rememberShimmerBrush(enabled: Boolean = true): Brush {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    val animate = rememberAnimationsEnabled(enabled)

    val transition = rememberInfiniteTransition(label = "skeletonShimmer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (animate) 1f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = ShimmerDurationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeletonShimmerPhase"
    )

    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(phase * 2f * ShimmerSpanPx - ShimmerSpanPx, 0f),
        end = Offset(phase * 2f * ShimmerSpanPx, 0f)
    )
}

/**
 * A single placeholder block. Give it a size through [modifier].
 */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Dimens.cornerM),
    brush: Brush = rememberShimmerBrush()
) {
    Spacer(modifier = modifier.background(brush, shape))
}

/**
 * Stacked placeholder lines. The last line is short, because real paragraphs are.
 */
@Composable
fun SkeletonText(
    modifier: Modifier = Modifier,
    lines: Int = 3,
    lineHeight: Dp = 12.dp,
    brush: Brush = rememberShimmerBrush()
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.small)
    ) {
        repeat(lines) { index ->
            val isLast = index == lines - 1
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth(if (isLast) 0.6f else 1f)
                    .height(lineHeight),
                shape = CircleShape,
                brush = brush
            )
        }
    }
}

/**
 * Placeholder shaped like a list row: leading avatar, two text lines, trailing amount.
 */
@Composable
fun SkeletonListItem(
    modifier: Modifier = Modifier,
    brush: Brush = rememberShimmerBrush()
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkeletonBox(
            modifier = Modifier.size(Dimens.iconXL),
            shape = CircleShape,
            brush = brush
        )
        Spacer(Modifier.width(Dimens.smallPlus))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Dimens.small)
        ) {
            SkeletonBox(
                modifier = Modifier.fillMaxWidth(0.55f).height(12.dp),
                shape = CircleShape,
                brush = brush
            )
            SkeletonBox(
                modifier = Modifier.fillMaxWidth(0.3f).height(10.dp),
                shape = CircleShape,
                brush = brush
            )
        }
        Spacer(Modifier.width(Dimens.smallPlus))
        SkeletonBox(
            modifier = Modifier.width(64.dp).height(14.dp),
            shape = CircleShape,
            brush = brush
        )
    }
}

/**
 * Placeholder shaped like an [AppCard] with a heading and body.
 */
@Composable
fun SkeletonCard(
    modifier: Modifier = Modifier,
    lines: Int = 3,
    brush: Brush = rememberShimmerBrush()
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, CardShape)
            .padding(Dimens.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
    ) {
        SkeletonBox(
            modifier = Modifier.fillMaxWidth(0.45f).height(16.dp),
            shape = CircleShape,
            brush = brush
        )
        SkeletonText(lines = lines, brush = brush)
    }
}

/**
 * Placeholder shaped like [com.jamesalem.expensetracker.ui.components.charts.CategoryBarChart],
 * so the chart card does not resize when real rows arrive.
 */
@Composable
fun SkeletonChart(
    modifier: Modifier = Modifier,
    rows: Int = 5,
    brush: Brush = rememberShimmerBrush()
) {
    // Descending widths mirror a ranked bar chart, so the placeholder reads as "a chart"
    // rather than "a list", and the eye lands in the right place when data arrives.
    val widths = skeletonBarWidths(rows)
    val loadingLabel = stringResource(R.string.a11y_loading_chart)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
    ) {
        widths.forEach { fraction ->
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.xSmallPlus)) {
                SkeletonBox(
                    modifier = Modifier.fillMaxWidth(0.4f).height(10.dp),
                    shape = CircleShape,
                    brush = brush
                )
                SkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(Dimens.barTrackHeight),
                    shape = CircleShape,
                    brush = brush
                )
            }
        }
    }
}

private fun skeletonBarWidths(rows: Int): List<Float> =
    List(rows.coerceAtLeast(1)) { index ->
        (1f - index * 0.15f).coerceAtLeast(0.2f)
    }

@Preview(showBackground = true)
@Composable
private fun SkeletonPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Column(
            modifier = Modifier.padding(Dimens.medium),
            verticalArrangement = Arrangement.spacedBy(Dimens.medium)
        ) {
            SkeletonCard()
            SkeletonListItem()
            SkeletonChart(rows = 4)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SkeletonDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        Column(
            modifier = Modifier.padding(Dimens.medium),
            verticalArrangement = Arrangement.spacedBy(Dimens.medium)
        ) {
            SkeletonCard()
            SkeletonChart(rows = 3)
        }
    }
}
