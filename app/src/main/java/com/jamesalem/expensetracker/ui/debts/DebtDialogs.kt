// ui/debts/DebtDialogs.kt
package com.jamesalem.expensetracker.ui.debts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.Debt
import com.jamesalem.expensetracker.data.model.DebtDirection
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.ui.components.AmountInputPattern
import com.jamesalem.expensetracker.ui.components.CurrencyPrefix
import com.jamesalem.expensetracker.ui.components.OptionalDateField
import com.jamesalem.expensetracker.ui.components.amountToInput
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.Shapes
import java.time.LocalDate



/**
 * Records a debt, or edits one that already exists.
 *
 * A single dialog for both: an edit differs only in where the initial values come from.
 * What has been repaid is not editable here, so a correction to the amount owed cannot be
 * mistaken for a repayment.
 */
@Composable
fun DebtEditorDialog(
    currencyCode: String,
    onDismiss: () -> Unit,
    onConfirm: (
        counterparty: String,
        direction: DebtDirection,
        principal: Double,
        dueDate: LocalDate?,
        note: String?
    ) -> Unit,
    existing: Debt? = null
) {
    var counterparty by remember { mutableStateOf(existing?.counterparty.orEmpty()) }
    var direction by remember { mutableStateOf(existing?.direction ?: DebtDirection.OWED_TO_ME) }
    var principalText by remember {
        mutableStateOf(existing?.principal?.let(::amountToInput).orEmpty())
    }
    var dueDate by remember {
        // An unparseable stored date is treated as no date rather than failing the dialog.
        mutableStateOf(existing?.dueDateString?.let { runCatching { LocalDate.parse(it) }.getOrNull() })
    }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }

    val principal = principalText.toDoubleOrNull()
    val isValid = counterparty.isNotBlank() && principal != null && principal > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = Shapes.extraLarge,
        title = {
            Text(
                stringResource(
                    if (existing == null) R.string.debts_add_title else R.string.debts_edit_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
            ) {
                Text(
                    text = stringResource(R.string.debts_direction_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.small)
                ) {
                    FilterChip(
                        selected = direction == DebtDirection.OWED_TO_ME,
                        onClick = { direction = DebtDirection.OWED_TO_ME },
                        label = { Text(stringResource(R.string.debts_direction_owed_to_me)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = direction == DebtDirection.I_OWE,
                        onClick = { direction = DebtDirection.I_OWE },
                        label = { Text(stringResource(R.string.debts_direction_i_owe)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = counterparty,
                    onValueChange = { counterparty = it },
                    label = { Text(stringResource(R.string.debts_counterparty_label)) },
                    placeholder = { Text(stringResource(R.string.debts_counterparty_hint)) },
                    singleLine = true,
                    shape = Shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = principalText,
                    onValueChange = { input ->
                        if (input.isEmpty() || AmountInputPattern.matches(input)) principalText = input
                    },
                    label = { Text(stringResource(R.string.debts_principal_label)) },
                    leadingIcon = { CurrencyPrefix(currencyCode) },
                    isError = principalText.isNotEmpty() && (principal == null || principal <= 0.0),
                    supportingText = {
                        if (principalText.isNotEmpty() && (principal == null || principal <= 0.0)) {
                            Text(stringResource(R.string.invalid_amount))
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    singleLine = true,
                    shape = Shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )

                OptionalDateField(
                    label = stringResource(R.string.debts_due_label),
                    emptyLabel = stringResource(R.string.debts_due_none),
                    date = dueDate,
                    onDateChange = { dueDate = it }
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.debts_note_label)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = Shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(counterparty.trim(), direction, principal ?: 0.0, dueDate, note.trim())
                },
                enabled = isValid
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/**
 * A repayment, in full or in part.
 *
 * The transaction checkbox stays off until the user says otherwise. Repaying a loan moves
 * real money, so the ledger has a claim on it — but the user may well have logged the
 * transfer already, and a duplicate entry corrupts every total the app derives, which is a
 * worse outcome than one missing row.
 */
@Composable
fun SettleDebtDialog(
    debt: Debt,
    currencyCode: String,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, recordTransaction: Boolean) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var recordTransaction by remember { mutableStateOf(false) }

    val amount = amountText.toDoubleOrNull()
    val isValid = amount != null && amount > 0.0
    val incoming = debt.direction == DebtDirection.OWED_TO_ME

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = Shapes.extraLarge,
        title = {
            Text(
                text = if (incoming) {
                    stringResource(R.string.debts_settle_title_in, debt.counterparty)
                } else {
                    stringResource(R.string.debts_settle_title_out, debt.counterparty)
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
            ) {
                Text(
                    text = stringResource(
                        R.string.debts_settle_body,
                        CurrencyFormatter.format(debt.outstanding, currencyCode)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || AmountInputPattern.matches(input)) amountText = input
                    },
                    label = { Text(stringResource(R.string.debts_settle_amount_label)) },
                    leadingIcon = { CurrencyPrefix(currencyCode) },
                    isError = amountText.isNotEmpty() && !isValid,
                    supportingText = {
                        if (amountText.isNotEmpty() && !isValid) {
                            Text(stringResource(R.string.invalid_amount))
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    singleLine = true,
                    shape = Shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Shapes.medium)
                        .toggleable(
                            value = recordTransaction,
                            role = Role.Checkbox,
                            onValueChange = { recordTransaction = it }
                        )
                        .padding(vertical = Dimens.small),
                    verticalAlignment = Alignment.Top
                ) {
                    // The row owns the toggle semantics, so the box itself stays silent.
                    Checkbox(checked = recordTransaction, onCheckedChange = null)
                    Spacer(Modifier.width(Dimens.small))
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)) {
                        Text(
                            text = stringResource(R.string.debts_settle_record_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (incoming) {
                                stringResource(R.string.debts_settle_record_body_in)
                            } else {
                                stringResource(R.string.debts_settle_record_body_out)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { amount?.let { onConfirm(it, recordTransaction) } },
                enabled = isValid
            ) {
                Text(stringResource(R.string.debts_settle_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun DeleteDebtDialog(
    counterparty: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.debts_delete_title)) },
        text = { Text(stringResource(R.string.debts_delete_body, counterparty)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.delete),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}


