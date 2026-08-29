// ui/theme/Dimens.kt
package com.jamesalem.expensetracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

@Immutable
object Dimens {
    // Spacing
    val none      = 0.dp
    val extraSmall = 4.dp
    val small      = 8.dp
    val medium     = 16.dp
    val large      = 24.dp
    val extraLarge = 32.dp

    // Between the 8/16 steps. Card interiors need 12 and 20 often enough that call sites
    // were reaching for raw dp literals instead.
    val xSmallPlus = 6.dp
    val smallPlus  = 12.dp
    val mediumPlus = 20.dp

    // Icon sizes
    val iconXS = 8.dp
    val iconS  = 16.dp
    val iconM  = 24.dp
    val iconL  = 32.dp
    val iconXL = 48.dp

    // Component heights
    val buttonHeight     = 48.dp
    val inputFieldHeight = 56.dp
    val smallIconButton  = 40.dp

    // Borders & elevation
    val borderThin   = 1.dp
    val borderMedium = 2.dp
    val elevationS   = 2.dp
    val elevationM   = 4.dp
    val elevationL   = 8.dp

    // Corners
    val cornerS = 4.dp
    val cornerM = 8.dp
    val cornerL = 16.dp

    // Card interior padding. Cards were each picking their own 16/18/20 value, which made
    // stacked cards look misaligned down the left edge.
    val cardPadding      = 18.dp
    val cardSpacing      = 14.dp
    val screenPadding    = 16.dp
    val listItemSpacing  = 10.dp

    // Charts
    val chartHeight       = 200.dp
    val chartHeightCompact = 140.dp
    val barRowHeight      = 12.dp
    val barTrackHeight    = 10.dp
    val donutStroke       = 16.dp
    val donutSize         = 148.dp
    val donutSizeCompact  = 88.dp
    val sparklineHeight   = 32.dp
    val chartStroke       = 2.5.dp
}
