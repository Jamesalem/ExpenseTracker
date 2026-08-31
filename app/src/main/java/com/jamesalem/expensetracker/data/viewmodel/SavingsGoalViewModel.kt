package com.jamesalem.expensetracker.data.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.dao.SavingsGoalDao
import com.jamesalem.expensetracker.data.math.LedgerMath
import com.jamesalem.expensetracker.data.model.SavingsGoal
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
class SavingsGoalViewModel @Inject constructor(
    private val goalDao: SavingsGoalDao,
    settingsRepo: SettingsRepository,
    // A goal saved without a name is stored under a placeholder, and that placeholder
    // ends up in the user's records, so it has to be translatable.
    @ApplicationContext private val context: Context
) : ViewModel() {

    val currencyCode: StateFlow<String> = settingsRepo.appSettings
        .map { it.defaultCurrency }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "USD")

    /** Live goals with their progress already worked out, newest deadline first. */
    val goals: StateFlow<List<LedgerMath.GoalProgress>> = goalDao.observeActive()
        .map { list -> list.map { LedgerMath.goalProgress(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addGoal(
        name: String,
        targetAmount: Double,
        targetDate: LocalDate?,
        note: String? = null
    ) {
        viewModelScope.launch {
            goalDao.insert(
                SavingsGoal(
                    name = name.ifBlank { context.getString(R.string.goals_unnamed) },
                    targetAmount = targetAmount.coerceAtLeast(0.0),
                    targetDateString = targetDate?.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    note = note?.takeIf { it.isNotBlank() },
                    createdDateString = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                )
            )
        }
    }

    /**
     * Adds to what has been put aside. Contributions accumulate rather than replacing the
     * total, because the user is reporting a deposit, not restating the balance.
     */
    fun contribute(goalId: Long, amount: Double) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            val goal = goalDao.getById(goalId) ?: return@launch
            goalDao.update(goal.copy(savedAmount = goal.savedAmount + amount))
        }
    }

    /**
     * Corrects the details of a goal, leaving what has been put aside untouched.
     *
     * Takes the edited fields rather than a whole entity so the screen never has to
     * assemble one, and so a stale copy held in the UI cannot silently overwrite a
     * contribution recorded since it was read.
     */
    fun updateGoal(
        goalId: Long,
        name: String,
        targetAmount: Double,
        targetDate: LocalDate?,
        note: String? = null
    ) {
        viewModelScope.launch {
            val goal = goalDao.getById(goalId) ?: return@launch
            goalDao.update(
                goal.copy(
                    name = name.ifBlank { goal.name },
                    targetAmount = targetAmount.coerceAtLeast(0.0),
                    targetDateString = targetDate?.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    note = note?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    /**
     * Archives rather than deletes, so a goal that was met stays part of the record the
     * user can look back on.
     */
    fun archiveGoal(goalId: Long) {
        viewModelScope.launch {
            val goal = goalDao.getById(goalId) ?: return@launch
            goalDao.update(goal.copy(isArchived = true))
        }
    }

    fun deleteGoal(goalId: Long) {
        viewModelScope.launch { goalDao.deleteById(goalId) }
    }
}
