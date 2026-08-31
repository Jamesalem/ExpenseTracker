package com.jamesalem.expensetracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.util.CurrencyHelper
import com.jamesalem.expensetracker.ui.theme.Dimens
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Fields shared by every dialog that takes a date or an amount.
 *
 * These existed once per feature package before, which is how the goals and debts screens
 * ended up with two identical date pickers whose only difference was the resource id of
 * the word "Clear".
 */

/**
 * Dates carry their year: a savings target or an informal loan easily outlives the
 * calendar year, and a two-digit year reads as ambiguous at a glance.
 */
val AppDateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** Digits with at most two decimal places, matching the amount fields elsewhere. */
val AmountInputPattern = Regex("^\\d*\\.?\\d{0,2}$")

/**
 * A stored amount as the text an amount field will accept back.
 *
 * Deliberately not the localised form: [AmountInputPattern] only admits a dot, so a
 * locale that groups with dots or separates decimals with a comma would produce a value
 * the user could not then edit. Trailing zeros are dropped so a target of 1500 opens as
 * "1500" rather than "1500.00".
 */
fun amountToInput(value: Double): String {
    if (value <= 0.0) return ""
    return BigDecimal.valueOf(value)
        .setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
}

/**
 * A date the user may leave unset.
 *
 * [hint] is shown only while no date is chosen, so a field whose empty state needs no
 * explanation can pass null rather than an empty string.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionalDateField(
    label: String,
    emptyLabel: String,
    date: LocalDate?,
    onDateChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { showPicker = true }) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconS)
                )
                Spacer(Modifier.width(Dimens.small))
                Text(text = date?.let { AppDateFormatter.format(it) } ?: emptyLabel)
            }

            if (date != null) {
                TextButton(onClick = { onDateChange(null) }) {
                    Text(stringResource(R.string.action_clear))
                }
            }
        }

        if (date == null && hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showPicker) {
        // The picker works in UTC millis, so the conversion is pinned to UTC at both
        // ends; running it through the device zone would shift the date across midnight.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date
                ?.atStartOfDay(ZoneOffset.UTC)
                ?.toInstant()
                ?.toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDateChange(
                            pickerState.selectedDateMillis?.let { millis ->
                                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            }
                        )
                        showPicker = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** The currency symbol shown inside an amount field, resolved once per code. */
@Composable
fun CurrencyPrefix(currencyCode: String) {
    val symbol = remember(currencyCode) {
        CurrencyHelper.allCurrencies.firstOrNull { it.code == currencyCode }?.symbol ?: currencyCode
    }
    Text(text = symbol, style = MaterialTheme.typography.bodyLarge)
}
