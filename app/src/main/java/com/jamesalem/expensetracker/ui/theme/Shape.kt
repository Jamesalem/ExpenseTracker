// ui/theme/Shape.kt
package com.jamesalem.expensetracker.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small      = RoundedCornerShape(8.dp),
    medium     = RoundedCornerShape(12.dp),
    large      = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

// Custom
val BottomSheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
val DialogShape      = RoundedCornerShape(16.dp)
val ChipShape        = RoundedCornerShape(50.dp)

// Cards carry more radius than Shapes.large so a card reads as a distinct plane against
// the smaller controls sitting inside it.
val CardShape        = RoundedCornerShape(20.dp)
val TileShape        = RoundedCornerShape(14.dp)

// Bars and tracks are pill-shaped; the radius is clamped to half the bar height at draw
// time so a thin bar never renders as a lozenge.
val BarShape         = RoundedCornerShape(6.dp)
