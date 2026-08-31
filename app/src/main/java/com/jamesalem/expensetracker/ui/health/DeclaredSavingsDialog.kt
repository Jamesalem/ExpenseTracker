// ui/health/DeclaredSavingsDialog.kt
package com.jamesalem.expensetracker.ui.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.util.CurrencyHelper
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.Shapes

/**
 * Where the user tells the app what they have set aside.
 *
 * This is the one figure the app cannot derive: money moved into a savings account never
 * appears as a transaction here, so the emergency-runway pillar stays unmeasurable until
 * it is entered. Clearing sends null rather than zero, which the engine reads as "not
 * told" — a balance of nothing is a different claim and would score badly.
 */
@Composable
fun DeclaredSavingsDialog(
    currentAmount: Double?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit
) {
    var savingsAmount by remember { mutableStateOf(currentAmount?.toString() ?: "") }
    val isValid = savingsAmount.toDoubleOrNull() != null
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Resolved once per currency rather than per recomposition: allCurrencies is a
    // full ICU scan.
    val currencySymbol = remember(currencyCode) {
        CurrencyHelper.allCurrencies.firstOrNull { it.code == currencyCode }?.symbol
            ?: currencyCode
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = Shapes.extraLarge,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.health_savings_title),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close)
                    )
                }
            }
        },
        text = {
            Column(Modifier.padding(Dimens.medium)) {
                Text(
                    text = stringResource(R.string.health_savings_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(Dimens.medium))

                OutlinedTextField(
                    value = savingsAmount,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            savingsAmount = input
                        }
                    },
                    label = { Text(stringResource(R.string.health_savings_amount_label)) },
                    leadingIcon = {
                        Text(
                            text = currencySymbol,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    },
                    isError = savingsAmount.isNotEmpty() && !isValid,
                    supportingText = {
                        if (savingsAmount.isNotEmpty() && !isValid) {
                            Text(stringResource(R.string.invalid_amount))
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                Spacer(Modifier.height(Dimens.large))

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentAmount != null) {
                        TextButton(
                            onClick = {
                                onSave(null)
                                onDismiss()
                            }
                        ) {
                            Text(stringResource(R.string.clear))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.padding(end = Dimens.small)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(
                        onClick = {
                            savingsAmount.toDoubleOrNull()?.let(onSave)
                            onDismiss()
                        },
                        enabled = isValid
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        },
        confirmButton = {},  // handled in text slot
        dismissButton = {}   // handled in text slot
    )

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}
