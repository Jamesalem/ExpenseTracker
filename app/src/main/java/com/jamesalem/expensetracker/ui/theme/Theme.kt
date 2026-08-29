// ui/theme/Theme.kt
package com.jamesalem.expensetracker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Light scheme.
 *
 * Every role is set explicitly. Leaving roles unset means falling back to Material's
 * baseline purple, which clashes with the indigo/emerald brand wherever a component
 * reaches for a role we never thought about (chips, badges, tertiaryContainer surfaces).
 *
 * Contrast ratios measured against their paired on-colour (WCAG 2.1, sRGB):
 *   onPrimary/primary                       6.31:1
 *   onPrimaryContainer/primaryContainer     9.29:1
 *   onSecondary/secondary                   5.55:1
 *   onSecondaryContainer/secondaryContainer 8.54:1
 *   onTertiary/tertiary                     5.74:1
 *   onTertiaryContainer/tertiaryContainer   9.23:1
 *   onError/error                           4.83:1
 *   onErrorContainer/errorContainer         8.23:1
 *   onBackground/background                17.2:1
 *   onSurface/surface                      18.0:1
 *   onSurfaceVariant/surfaceVariant         6.15:1
 *   inverseOnSurface/inverseSurface        13.4:1
 *
 * primary is the 600 tone rather than the #6366F1 seed: white on the seed measures
 * 4.47:1, which fails AA for body text by a hair on every filled button.
 */
private val LightColors = lightColorScheme(
    primary                = Indigo600,
    onPrimary              = Color.White,
    primaryContainer       = Indigo100,
    onPrimaryContainer     = Indigo900,
    inversePrimary         = Indigo300,

    secondary              = Emerald700,
    onSecondary            = Color.White,
    secondaryContainer     = Emerald100,
    onSecondaryContainer   = Color(0xFF064E3B),

    tertiary               = Violet600,
    onTertiary             = Color.White,
    tertiaryContainer      = Violet100,
    onTertiaryContainer    = Violet900,

    error                  = Red600,
    onError                = Color.White,
    errorContainer         = Red100,
    onErrorContainer       = Red900,

    background             = Slate50,
    onBackground           = Slate900,
    surface                = Color.White,
    onSurface              = Slate900,
    surfaceVariant         = Slate200,
    onSurfaceVariant       = Slate600,
    surfaceTint            = Indigo600,

    surfaceBright          = Color.White,
    surfaceDim             = Color(0xFFDFE5EC),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow    = Slate50,
    surfaceContainer       = Slate100,
    surfaceContainerHigh   = Color(0xFFE9EEF3),
    surfaceContainerHighest = Slate200,

    inverseSurface         = Slate800,
    inverseOnSurface       = Slate100,

    outline                = Slate500,
    outlineVariant         = Slate300,
    scrim                  = Color.Black
)

/**
 * Dark scheme.
 *
 * Container roles move to the 800/900 tones and the on-colours to the 100/300 tones, the
 * inverse of the light scheme, so a component that looks correct in one theme cannot
 * silently invert its legibility in the other.
 *
 * Contrast ratios measured against their paired on-colour:
 *   onPrimary/primary                       8.05:1
 *   onPrimaryContainer/primaryContainer     8.06:1
 *   onSecondary/secondary                   9.24:1
 *   onSecondaryContainer/secondaryContainer 6.77:1
 *   onTertiary/tertiary                     7.70:1
 *   onTertiaryContainer/tertiaryContainer   7.57:1
 *   onError/error                           8.52:1
 *   onErrorContainer/errorContainer         6.82:1
 *   onBackground/background                16.5:1
 *   onSurface/surface                      16.5:1
 *   onSurfaceVariant/surfaceVariant         6.97:1
 *   inverseOnSurface/inverseSurface        14.6:1
 */
private val DarkColors = darkColorScheme(
    primary                = Indigo300,
    onPrimary              = Indigo950,
    primaryContainer       = Indigo800,
    onPrimaryContainer     = Indigo100,
    inversePrimary         = Indigo600,

    secondary              = Emerald300,
    onSecondary            = Emerald950,
    secondaryContainer     = Emerald800,
    onSecondaryContainer   = Emerald100,

    tertiary               = Violet300,
    onTertiary             = Violet950,
    tertiaryContainer      = Violet800,
    onTertiaryContainer    = Violet100,

    error                  = Red300,
    onError                = Red950,
    errorContainer         = Red800,
    onErrorContainer       = Red100,

    background             = Slate900,
    onBackground           = Slate100,
    surface                = Slate900,
    onSurface              = Slate100,
    surfaceVariant         = Slate700,
    onSurfaceVariant       = Slate300,
    surfaceTint            = Indigo300,

    surfaceBright          = Slate700,
    surfaceDim             = Color(0xFF0B1120),
    surfaceContainerLowest = Color(0xFF0A0F1C),
    surfaceContainerLow    = Color(0xFF141C2E),
    surfaceContainer       = Slate800,
    surfaceContainerHigh   = Color(0xFF273449),
    surfaceContainerHighest = Slate700,

    inverseSurface         = Slate200,
    inverseOnSurface       = Slate900,

    outline                = Slate500,
    outlineVariant         = Slate700,
    scrim                  = Color.Black
)

/**
 * Roles Material 3 has no slot for: the income/expense convention, the chart palette, and
 * the neutral furniture charts draw (grid lines, unfilled track).
 */
@Immutable
data class ExtendedColors(
    val incomeColor: Color,
    val expenseColor: Color,
    val budgetColor: Color,
    val warningColor: Color,
    val chartColors: List<Color>,
    val chartGrid: Color,
    val chartTrack: Color
)

/**
 * Light values. Income and expense are text colours as often as they are fills, so both
 * are picked to clear 4.5:1 on white: emerald 700 measures 5.55:1, red 600 measures
 * 4.83:1, indigo 600 measures 6.31:1, amber 700 measures 5.02:1.
 */
private val LightExtendedColors = ExtendedColors(
    incomeColor  = Emerald700,
    expenseColor = Red600,
    budgetColor  = Indigo600,
    warningColor = Amber700,
    chartColors  = ChartPaletteLight,
    chartGrid    = Slate200,
    chartTrack   = Slate100
)

/**
 * Dark values, designed rather than derived. Scaling each RGB channel of the light values
 * lifts whichever channel is already dominant fastest, which pulls emerald toward mint and
 * red toward salmon — a hue shift, not a lightness change. These are the 300/400 tones of
 * the same ramps: emerald 400 measures 9.39:1 on #0F172A, red 400 6.47:1, indigo 300
 * 9.04:1, amber 400 10.8:1.
 */
private val DarkExtendedColors = ExtendedColors(
    incomeColor  = Emerald400,
    expenseColor = Red400,
    budgetColor  = Indigo300,
    warningColor = Amber400,
    chartColors  = ChartPaletteDark,
    chartGrid    = Slate700,
    chartTrack   = Color(0xFF273449)
)

private val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/**
 * @param dynamicColor opt in to Material You wallpaper extraction. Off by default: the
 * brand palette, the income/expense convention and the chart palette are all part of the
 * product's identity, and a wallpaper-derived scheme discards every one of them on any
 * Android 12+ device. Callers that genuinely want the system palette must ask for it.
 */
@Composable
fun ExpenseTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val ctx = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colors = when {
        useDynamic && darkTheme -> dynamicDarkColorScheme(ctx)
        useDynamic              -> dynamicLightColorScheme(ctx)
        darkTheme               -> DarkColors
        else                    -> LightColors
    }

    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = colors,
            typography  = Typography,
            shapes      = Shapes,
            content     = content
        )
    }
}

// Expose our extras
val MaterialTheme.extendedColors: ExtendedColors
    @Composable get() = LocalExtendedColors.current

val MaterialTheme.iconColor: Color
    @Composable get() = colorScheme.onSurface

val MaterialTheme.secondaryIconColor: Color
    @Composable get() = colorScheme.onSurfaceVariant

/**
 * Amount colour for the income/expense convention, with a neutral treatment for zero so a
 * blank ledger row is not painted as a loss.
 */
@Composable
fun amountColor(amount: Double, isExpense: Boolean): Color {
    val extended = MaterialTheme.extendedColors
    val neutral = MaterialTheme.colorScheme.onSurface
    return remember(amount, isExpense, extended, neutral) {
        when {
            amount == 0.0 -> neutral
            isExpense     -> extended.expenseColor
            else          -> extended.incomeColor
        }
    }
}
