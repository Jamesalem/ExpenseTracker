// data/viewmodel/BudgetViewModel.kt
package com.jamesalem.expensetracker.data.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.Budget
import com.jamesalem.expensetracker.data.repository.BudgetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val repository: BudgetRepository,
    // The application context, so the messages this emits can be translated. It outlives
    // the view model, so holding it here leaks nothing.
    @ApplicationContext private val context: Context
) : ViewModel() {

    sealed class BudgetUiState {
        object Loading : BudgetUiState()
        data class Success(val budgets: List<Budget>) : BudgetUiState()
        data class Error(val message: String) : BudgetUiState()
    }

    private val _uiState = MutableStateFlow<BudgetUiState>(BudgetUiState.Loading)
    val uiState: StateFlow<BudgetUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage

    init {
        loadBudgets()
    }

    private fun loadBudgets() {
        viewModelScope.launch {
            repository.observeAllBudgets()
                .catch { e ->
                    // The exception text is for the log, not the user: it is untranslated,
                    // usually names internals, and tells them nothing they can act on.
                    Timber.e(e, "Failed to observe budgets")
                    _uiState.value = BudgetUiState.Error(
                        context.getString(R.string.budgets_load_failed)
                    )
                }
                .collect { budgets ->
                    _uiState.value = BudgetUiState.Success(budgets)
                }
        }
    }

    /**
     * Create or update a budget for the given period.
     */
    fun saveBudget(periodKey: String, amount: Double) {
        viewModelScope.launch {
            try {
                repository.upsertBudget(Budget(periodKey = periodKey, amount = amount))
                _userMessage.emit(context.getString(R.string.budget_saved))
            } catch (e: Exception) {
                Timber.e(e, "Failed to save budget for %s", periodKey)
                _userMessage.emit(context.getString(R.string.budget_save_failed))
            }
        }
    }

    /**
     * Delete a budget by its ID, then reload the list.
     */
    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteBudget(id)
                _userMessage.emit(context.getString(R.string.budget_deleted))
                loadBudgets()
            } catch (e: Exception) {
                Timber.e(e, "Failed to delete budget %d", id)
                _userMessage.emit(context.getString(R.string.budget_delete_failed))
            }
        }
    }
}
