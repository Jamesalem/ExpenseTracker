// ui/theme/Color.kt
package com.jamesalem.expensetracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import kotlin.math.absoluteValue

// Brand seeds. Every scheme role below is derived from a tonal ramp around these two
// so the product still reads as "indigo and emerald" no matter which role is in play.
val Primary      = Color(0xFF6366F1) // Royal Indigo
val PrimaryLight = Color(0xFF818CF8) // Indigo Soft
val PrimaryDark  = Color(0xFF4F46E5) // Deep Indigo

val Secondary      = Color(0xFF10B981) // Emerald Cash
val SecondaryLight = Color(0xFF34D399) // Mint Soft
val SecondaryDark  = Color(0xFF059669) // Forest Emerald

val AccentViolet   = Color(0xFF8B5CF6) // Violet Neon
val AccentRose     = Color(0xFFF43F5E) // Rose Coral

// Status
val Success = Color(0xFF10B981)
val Warning = Color(0xFFF59E0B)
val Error   = Color(0xFFEF4444)

// Neutral & Backgrounds
val Background      = Color(0xFFF8FAFC)
val Surface         = Color(0xFFFFFFFF)
val OnSurface       = Color(0xFF0F172A)
val SurfaceVariant  = Color(0xFFF1F5F9)

val DarkBackground     = Color(0xFF0F172A) // Slate Void
val DarkSurface        = Color(0xFF1E293B) // Dark Slate Card
val DarkSurfaceVariant = Color(0xFF334155) // Slate Border/Elevated
val DarkOnSurface      = Color(0xFFF8FAFC)

// Glassmorphism Strokes
val GlassBorderLight = Color(0x336366F1)
val GlassBorderDark  = Color(0x33818CF8)

// Indigo ramp — primary role.
internal val Indigo50  = Color(0xFFEEF2FF)
internal val Indigo100 = Color(0xFFE0E7FF)
internal val Indigo200 = Color(0xFFC7D2FE)
internal val Indigo300 = Color(0xFFA5B4FC)
internal val Indigo400 = Color(0xFF818CF8)
internal val Indigo500 = Color(0xFF6366F1)
internal val Indigo600 = Color(0xFF4F46E5)
internal val Indigo700 = Color(0xFF4338CA)
internal val Indigo800 = Color(0xFF3730A3)
internal val Indigo900 = Color(0xFF312E81)
internal val Indigo950 = Color(0xFF1E1B4B)

// Emerald ramp — secondary role and the "money in" convention.
internal val Emerald100 = Color(0xFFD1FAE5)
internal val Emerald300 = Color(0xFF6EE7B7)
internal val Emerald400 = Color(0xFF34D399)
internal val Emerald600 = Color(0xFF059669)
internal val Emerald700 = Color(0xFF047857)
internal val Emerald800 = Color(0xFF065F46)
internal val Emerald950 = Color(0xFF022C22)

// Violet ramp — tertiary role. Sits between the two brand seeds on the wheel, so it
// reads as an accent rather than a third competing brand colour.
internal val Violet100 = Color(0xFFEDE9FE)
internal val Violet300 = Color(0xFFC4B5FD)
internal val Violet600 = Color(0xFF7C3AED)
internal val Violet800 = Color(0xFF5B21B6)
internal val Violet900 = Color(0xFF4C1D95)
internal val Violet950 = Color(0xFF2E1065)

// Red ramp — error role and the "money out" convention.
internal val Red100 = Color(0xFFFEE2E2)
internal val Red300 = Color(0xFFFCA5A5)
internal val Red400 = Color(0xFFF87171)
internal val Red600 = Color(0xFFDC2626)
internal val Red800 = Color(0xFF991B1B)
internal val Red900 = Color(0xFF7F1D1D)
internal val Red950 = Color(0xFF450A0A)

// Amber ramp — warning role.
internal val Amber400 = Color(0xFFFBBF24)
internal val Amber700 = Color(0xFFB45309)

// Slate ramp — every neutral surface and outline.
internal val Slate50  = Color(0xFFF8FAFC)
internal val Slate100 = Color(0xFFF1F5F9)
internal val Slate200 = Color(0xFFE2E8F0)
internal val Slate300 = Color(0xFFCBD5E1)
internal val Slate500 = Color(0xFF64748B)
internal val Slate600 = Color(0xFF475569)
internal val Slate700 = Color(0xFF334155)
internal val Slate800 = Color(0xFF1E293B)
internal val Slate900 = Color(0xFF0F172A)

// Functional Financial Colors — legacy entry points. Prefer MaterialTheme.extendedColors,
// which resolves the correct light/dark variant instead of using one value for both.
val IncomeColor  = Emerald700
val ExpenseColor = Red600
val BudgetColor  = Indigo600

/**
 * Categorical chart palette, light surfaces.
 *
 * Ordered so that hues which converge under deuteranopia/protanopia (indigo/violet,
 * sky/cyan, amber/orange) are never adjacent, and every entry clears 3:1 against white
 * so a bar or line remains a distinguishable graphical object, not just a distinguishable
 * hue. Eight entries is deliberate: past eight, categorical encoding stops working and
 * CategoryBarChart collapses the tail into "Other" instead of inventing a ninth colour.
 */
val ChartPaletteLight: List<Color> = listOf(
    Color(0xFF4F46E5), // indigo
    Color(0xFF059669), // emerald
    Color(0xFFD97706), // amber
    Color(0xFFE11D48), // rose
    Color(0xFF0284C7), // sky
    Color(0xFF7C3AED), // violet
    Color(0xFFEA580C), // orange
    Color(0xFF0891B2)  // cyan
)

/**
 * Categorical chart palette, dark surfaces.
 *
 * Same hue order so a category keeps its identity across a theme switch, lifted to the
 * 400-level tones because the light palette's mid-tones collapse into a #0F172A ground.
 */
val ChartPaletteDark: List<Color> = listOf(
    Color(0xFF818CF8), // indigo
    Color(0xFF34D399), // emerald
    Color(0xFFFBBF24), // amber
    Color(0xFFFB7185), // rose
    Color(0xFF38BDF8), // sky
    Color(0xFFA78BFA), // violet
    Color(0xFFFB923C), // orange
    Color(0xFF22D3EE)  // cyan
)

/**
 * Default palette for non-composable callers. Composables should read
 * `MaterialTheme.extendedColors.chartColors` so the dark variant is applied.
 */
val ChartPalette: List<Color> = ChartPaletteLight

/**
 * Deterministically pick one of ChartPalette based on a seed string.
 *
 * Not theme-aware — kept for call sites outside composition. Use [rememberCategoryColor]
 * from a composable.
 */
fun generateRandomColor(seed: String): Color {
    val idx = seed.hashCode().absoluteValue % ChartPalette.size
    return ChartPalette[idx]
}

/**
 * Deterministically pick one of ChartPalette based on a category ID
 */
fun generateCategoryColor(id: Long): Color =
    generateRandomColor(id.toString())

/**
 * Theme-aware counterpart of [generateRandomColor]: the same category maps to the same
 * palette slot in both themes, but resolves to the variant legible on the current surface.
 */
@Composable
fun rememberCategoryColor(seed: String): Color {
    val palette = MaterialTheme.extendedColors.chartColors
    return palette[seed.hashCode().absoluteValue % palette.size]
}

/**
 * Theme-aware category colour keyed by a stable category id.
 */
@Composable
fun rememberCategoryColor(id: Long): Color = rememberCategoryColor(id.toString())
