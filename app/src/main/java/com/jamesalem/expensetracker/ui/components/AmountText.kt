// ui/components/AmountText.kt
package com.jamesalem.expensetracker.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.moneyMedium
import kotlin.math.abs

/**
 * Currency amount rendered with the app's money conventions.
 *
 * Two things it centralises. First, every money style carries tabular figures, so a value
 * that ticks upward does not change width and shove the rest of the row around. Second,
 * the income/expense colour convention lives here rather than in a dozen inline
 * `if (isIncome) green else red` expressions, each of which had to be kept in step with
 * dark mode by hand.
 *
 * @param isExpense null renders the amount neutrally — for a total or a balance, where
 * neither convention applies.
 * @param showSign prefixes an explicit + or -, for ledgers where direction is the point.
 */
@Composable
fun AmountText(
    amount: Double,
    currencyCode: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.moneyMedium,
    isExpense: Boolean? = null,
    showSign: Boolean = false,
    color: Color? = null,
    decimalPlaces: Int = 2,
    useGrouping: Boolean = true,
    textAlign: TextAlign? = null,
    maxLines: Int = 1
) {
    val extended = MaterialTheme.extendedColors
    val neutral = MaterialTheme.colorScheme.onSurface
    val resolvedColor = color ?: when (isExpense) {
        true -> extended.expenseColor
        false -> extended.incomeColor
        null -> neutral
    }

    // Formatting goes through NumberFormat, which is not cheap enough to redo on every
    // recomposition of a list row.
    val text = remember(amount, currencyCode, decimalPlaces, useGrouping, showSign, isExpense) {
        val negative = amount < 0.0 || isExpense == true
        val magnitude = CurrencyFormatter.format(
            amount = abs(amount),
            currencyCode = currencyCode,
            decimalPlaces = decimalPlaces,
            useGrouping = useGrouping
        )
        when {
            negative && (showSign || amount < 0.0) -> "-$magnitude"
            showSign -> "+$magnitude"
            else -> magnitude
        }
    }

    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = resolvedColor,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}
