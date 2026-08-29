// ui/category/AddCategoryScreen.kt
package com.jamesalem.expensetracker.ui.category

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.Category
import com.jamesalem.expensetracker.data.viewmodel.CategoryViewModel
import com.jamesalem.expensetracker.ui.navigation.AppScreenTopBar
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.Shapes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCategoryScreen(
    onBack: () -> Unit,
    viewModel: CategoryViewModel = hiltViewModel()
) {
    var categoryName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(Category.CategoryType.EXPENSE) }
    var isSubmitting by remember { mutableStateOf(false) }
    
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(viewModel.userMessage) {
        viewModel.userMessage.collect { message ->
            isSubmitting = false
            snackbarHostState.showSnackbar(message)
            if (message.contains("successfully")) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onBack()
            }
        }
    }

    Scaffold(
        topBar = {
            AppScreenTopBar(
                title = stringResource(R.string.new_category_title),
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimens.large),
            verticalArrangement = Arrangement.spacedBy(Dimens.medium)
        ) {
            Text(
                stringResource(R.string.create_category_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = categoryName,
                onValueChange = { categoryName = it },
                label = { Text(stringResource(R.string.category_name)) },
                placeholder = { Text(stringResource(R.string.category_name_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !isSubmitting,
                shape = Shapes.medium
            )

            Text(
                stringResource(R.string.category_type),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Category.CategoryType.values().filter { it != Category.CategoryType.BOTH }.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.name, modifier = Modifier.padding(horizontal = 8.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(Dimens.medium))

            Button(
                onClick = { 
                    if (categoryName.isNotBlank() && !isSubmitting) {
                        isSubmitting = true
                        viewModel.addCategory(categoryName, selectedType)
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = categoryName.isNotBlank() && !isSubmitting,
                shape = Shapes.medium
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Check, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.create_category), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
