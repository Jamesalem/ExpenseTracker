// data/viewmodel/CategoryViewModel.kt
package com.jamesalem.expensetracker.data.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.Category
import com.jamesalem.expensetracker.data.repository.CategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val repository: CategoryRepository,
    // Held so the messages below can be translated; the application context outlives the
    // view model, so this leaks nothing.
    @ApplicationContext private val context: Context
) : ViewModel() {

    sealed class CategoryUiState {
        data object Loading : CategoryUiState()
        data class Success(val categories: List<Category>) : CategoryUiState()
        data class Error(val message: String) : CategoryUiState()
    }

    private val _uiState = MutableStateFlow<CategoryUiState>(CategoryUiState.Loading)
    val uiState: StateFlow<CategoryUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    init { loadCategories() }

    private fun loadCategories() {
        viewModelScope.launch {
            repository.getAllCategories()
                .catch { e ->
                    // The exception text belongs in the log: it is untranslated and names
                    // internals the user can do nothing about.
                    Timber.e(e, "Failed to observe categories")
                    _uiState.value = CategoryUiState.Error(
                        context.getString(R.string.categories_load_failed)
                    )
                }
                .collect { cats ->
                    _uiState.value = CategoryUiState.Success(cats)
                }
        }
    }

    fun addCategory(name: String, type: Category.CategoryType = Category.CategoryType.EXPENSE) {
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                repository.insertCategory(Category(name = name.trim(), type = type))
                _userMessage.emit(context.getString(R.string.category_added))
            } catch (e: Exception) {
                Timber.e(e, "Failed to add a category")
                _userMessage.emit(context.getString(R.string.category_add_failed))
            }
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            try {
                repository.updateCategory(category)
                _userMessage.emit(context.getString(R.string.category_updated))
            } catch (e: Exception) {
                Timber.e(e, "Failed to update a category")
                _userMessage.emit(context.getString(R.string.category_update_failed))
            }
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            try {
                repository.deleteCategory(category)
                _userMessage.emit(context.getString(R.string.category_deleted))
            } catch (e: Exception) {
                Timber.e(e, "Failed to delete a category")
                _userMessage.emit(context.getString(R.string.category_delete_failed))
            }
        }
    }
}