// ui/goals/GoalDialogs.kt
package com.jamesalem.expensetracker.ui.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.SavingsGoal
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.ui.components.AmountInputPattern
import com.jamesalem.expensetracker.ui.components.AppDateFormatter
import com.jamesalem.expensetracker.ui.components.CurrencyPrefix
import com.jamesalem.expensetracker.ui.components.OptionalDateField
import com.jamesalem.expensetracker.ui.components.amountToInput
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.Shapes
import java.time.LocalDate

/**
 * Creates a goal, or edits one that already exists.
 *
 * One dialog rather than two: the fields, the validation and the wording are the same,
 * and the only thing an edit changes is where the initial values come from. What is put
 * aside is not editable here — that is what the contribution dialog is for, and letting
 * the total be overwritten in passing would make an accidental edit look like a deposit.
 */
@Composable
fun GoalEditorDialog(
    currencyCode: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, targetAmount: Double, targetDate: LocalDate?, note: String?) -> Unit,
    existing: SavingsGoal? = null
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var targetText by remember {
        mutableStateOf(existing?.targetAmount?.let(::amountToInput).orEmpty())
    }
    var targetDate by remember {
        // A stored date that cannot be parsed is treated as no date rather than crashing
        // the dialog; the user can simply set one.
        mutableStateOf(existing?.targetDateString?.let { runCatching { LocalDate.parse(it) }.getOrNull() })
    }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }

    val target = targetText.toDoubleOrNull()
    val isValid = name.isNotBlank() && target != null && target > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = Shapes.extraLarge,
        title = {
            Text(
                stringResource(
                    if (existing == null) R.string.goals_add_title else R.string.goals_edit_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.goals_name_label)) },
                    placeholder = { Text(stringResource(R.string.goals_name_hint)) },
                    singleLine = true,
                    shape = Shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { input ->
                        if (input.isEmpty() || AmountInputPattern.matches(input)) targetText = input
                    },
                    label = { Text(stringResource(R.string.goals_target_label)) },
                    leadingIcon = { CurrencyPrefix(currencyCode) },
                    isError = targetText.isNotEmpty() && (target == null || target <= 0.0),
                    supportingText = {
                        if (targetText.isNotEmpty() && (target == null || target <= 0.0)) {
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
                    label = stringResource(R.string.goals_deadline_label),
                    emptyLabel = stringResource(R.string.goals_deadline_none),
                    hint = stringResource(R.string.goals_deadline_hint),
                    date = targetDate,
                    onDateChange = { targetDate = it }
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.goals_note_label)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = Shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), target ?: 0.0, targetDate, note.trim()) },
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
 * Where a deposit is recorded.
 *
 * The wording is deliberate: the amount is added to what is already put aside rather than
 * replacing it, and a field labelled with the current balance would invite the opposite
 * reading, so the balance is stated as context and never as the field value.
 */
@Composable
fun ContributeToGoalDialog(
    goalName: String,
    remaining: Double,
    currencyCode: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    val amount = amountText.toDoubleOrNull()
    val isValid = amount != null && amount > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = Shapes.extraLarge,
        title = { Text(stringResource(R.string.goals_contribute_title, goalName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)) {
                Text(
                    text = stringResource(R.string.goals_contribute_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || AmountInputPattern.matches(input)) amountText = input
                    },
                    label = { Text(stringResource(R.string.goals_contribute_amount_label)) },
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

                Text(
                    text = stringResource(
                        R.string.goals_contribute_remaining,
                        CurrencyFormatter.format(remaining, currencyCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { amount?.let(onConfirm) },
                enabled = isValid
            ) {
                Text(stringResource(R.string.goals_contribute_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun ArchiveGoalDialog(
    goalName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goals_archive_title)) },
        text = { Text(stringResource(R.string.goals_archive_body, goalName)) },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.goals_archive_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun DeleteGoalDialog(
    goalName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goals_delete_title)) },
        text = { Text(stringResource(R.string.goals_delete_body, goalName)) },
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


