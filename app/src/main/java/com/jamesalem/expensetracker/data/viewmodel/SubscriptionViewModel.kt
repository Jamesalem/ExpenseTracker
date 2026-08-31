package com.jamesalem.expensetracker.data.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jamesalem.expensetracker.data.dao.ExpenseDao
import com.jamesalem.expensetracker.data.dao.SubscriptionDao
import com.jamesalem.expensetracker.data.math.SubscriptionMath
import com.jamesalem.expensetracker.data.model.BillingCycle
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.RecurringDirection
import com.jamesalem.expensetracker.data.model.Subscription
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
    private val subscriptionDao: SubscriptionDao,
    private val expenseDao: ExpenseDao
) : ViewModel() {

    val subscriptions: StateFlow<List<Subscription>> = subscriptionDao.observeActiveSubscriptions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Derived here rather than read from the DAO's SUM(amount): that query adds a yearly
    // plan to a monthly one at face value, and now that the same table holds salaries it
    // would add those in too.
    val monthlyBillsTotal: StateFlow<Double> = subscriptions
        .map { SubscriptionMath.monthlyEquivalentTotal(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val monthlyIncomeTotal: StateFlow<Double> = subscriptions
        .map { SubscriptionMath.monthlyIncomeTotal(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun addSubscription(
        title: String,
        amount: Double,
        category: String,
        billingCycle: String,
        nextDueDateString: String,
        note: String?,
        direction: RecurringDirection = RecurringDirection.EXPENSE
    ) {
        viewModelScope.launch {
            val sub = Subscription(
                title = title.ifBlank { "Subscription" },
                amount = amount,
                category = category.ifBlank { "Subscriptions" },
                billingCycle = billingCycle,
                nextDueDateString = nextDueDateString.ifBlank {
                    LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                },
                note = note,
                direction = direction
            )
            subscriptionDao.insert(sub)
        }
    }

    fun deleteSubscription(id: Long) {
        viewModelScope.launch {
            subscriptionDao.deleteById(id)
        }
    }

    fun payAndRecordExpense(subscription: Subscription, defaultCurrency: String) {
        viewModelScope.launch {
            // A recurring income entry has to be recorded as income: writing a salary
            // into the ledger as an expense would move the balance the wrong way twice.
            val isIncome = subscription.direction == RecurringDirection.INCOME
            val cycleName = subscription.billingCycle.lowercase()
            val expense = Expense(
                title = "${SubscriptionMath.RECORDED_PAYMENT_TITLE_PREFIX}${subscription.title}",
                amount = subscription.amount,
                date = LocalDate.now(),
                category = subscription.category,
                note = if (isIncome) "Recurring $cycleName income" else "Recurring $cycleName payment",
                type = if (isIncome) Expense.ExpenseType.INCOME else Expense.ExpenseType.EXPENSE,
                currencyCode = defaultCurrency
            )
            expenseDao.insert(expense)

            // Roll the due date forward by one billing period
            val currentDue = try {
                LocalDate.parse(subscription.nextDueDateString)
            } catch (e: Exception) {
                LocalDate.now()
            }
            val nextDue = when (BillingCycle.fromStored(subscription.billingCycle)) {
                BillingCycle.WEEKLY -> currentDue.plusWeeks(1)
                BillingCycle.MONTHLY -> currentDue.plusMonths(1)
                BillingCycle.QUARTERLY -> currentDue.plusMonths(3)
                BillingCycle.YEARLY -> currentDue.plusYears(1)
            }

            val updatedSub = subscription.copy(
                nextDueDateString = nextDue.format(DateTimeFormatter.ISO_LOCAL_DATE)
            )
            subscriptionDao.update(updatedSub)
        }
    }
}
