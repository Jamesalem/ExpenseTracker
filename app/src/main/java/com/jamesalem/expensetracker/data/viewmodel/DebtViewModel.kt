package com.jamesalem.expensetracker.data.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.dao.DebtDao
import com.jamesalem.expensetracker.data.dao.ExpenseDao
import com.jamesalem.expensetracker.data.math.LedgerMath
import com.jamesalem.expensetracker.data.model.Debt
import com.jamesalem.expensetracker.data.model.DebtDirection
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class DebtViewModel @Inject constructor(
    private val debtDao: DebtDao,
    private val expenseDao: ExpenseDao,
    settingsRepo: SettingsRepository,
    // The repayment transaction below is written into the user's ledger and stays there,
    // so its title is composed in the app's language rather than in English.
    @ApplicationContext private val context: Context
) : ViewModel() {

    val currencyCode: StateFlow<String> = settingsRepo.appSettings
        .map { it.defaultCurrency }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "USD")

    val debts: StateFlow<List<Debt>> = debtDao.observeOutstanding()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val summary: StateFlow<LedgerMath.DebtSummary> = debtDao.observeOutstanding()
        .map { LedgerMath.debtSummary(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            LedgerMath.DebtSummary(0.0, 0.0, 0, 0)
        )

    fun addDebt(
        counterparty: String,
        direction: DebtDirection,
        principal: Double,
        dueDate: LocalDate?,
        note: String? = null
    ) {
        viewModelScope.launch {
            debtDao.insert(
                Debt(
                    counterparty = counterparty.ifBlank {
                        context.getString(R.string.debts_unnamed_counterparty)
                    },
                    direction = direction,
                    principal = principal.coerceAtLeast(0.0),
                    dueDateString = dueDate?.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    note = note?.takeIf { it.isNotBlank() },
                    createdDateString = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                )
            )
        }
    }

    /**
     * Records a repayment, marking the debt settled once nothing is outstanding.
     *
     * Optionally writes a matching transaction, because repaying a loan moves real money
     * and the ledger would otherwise disagree with the bank. It is opt-in: the user may
     * already have logged the transfer themselves, and recording it twice is worse than
     * not recording it at all.
     */
    fun settle(debtId: Long, amount: Double, currencyCode: String, recordTransaction: Boolean) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            val debt = debtDao.getById(debtId) ?: return@launch
            val settled = (debt.settledAmount + amount).coerceAtMost(debt.principal)
            debtDao.update(
                debt.copy(
                    settledAmount = settled,
                    isSettled = settled >= debt.principal
                )
            )

            if (recordTransaction) {
                expenseDao.insert(
                    Expense(
                        title = context.getString(
                            R.string.debts_repayment_title,
                            debt.counterparty
                        ),
                        amount = amount,
                        date = LocalDate.now(),
                        category = "Other Expense",
                        note = debt.note,
                        // Being repaid is money in; repaying someone is money out.
                        type = if (debt.direction == DebtDirection.OWED_TO_ME) {
                            Expense.ExpenseType.INCOME
                        } else {
                            Expense.ExpenseType.EXPENSE
                        },
                        currencyCode = currencyCode
                    )
                )
            }
        }
    }

    /**
     * Corrects the details of a debt without disturbing what has been repaid.
     *
     * Lowering the principal below what is already settled would otherwise leave a debt
     * owing a negative amount, so repayments are capped at the new figure and the settled
     * flag is recomputed from it — an amount revised downwards can close the debt outright.
     */
    fun updateDebt(
        debtId: Long,
        counterparty: String,
        direction: DebtDirection,
        principal: Double,
        dueDate: LocalDate?,
        note: String? = null
    ) {
        viewModelScope.launch {
            val debt = debtDao.getById(debtId) ?: return@launch
            val newPrincipal = principal.coerceAtLeast(0.0)
            val settled = debt.settledAmount.coerceAtMost(newPrincipal)
            debtDao.update(
                debt.copy(
                    counterparty = counterparty.ifBlank { debt.counterparty },
                    direction = direction,
                    principal = newPrincipal,
                    settledAmount = settled,
                    isSettled = settled >= newPrincipal,
                    dueDateString = dueDate?.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    note = note?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    fun deleteDebt(debtId: Long) {
        viewModelScope.launch { debtDao.deleteById(debtId) }
    }
}
