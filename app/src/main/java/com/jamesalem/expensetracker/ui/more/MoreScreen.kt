package com.jamesalem.expensetracker.ui.more

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.jamesalem.expensetracker.BuildConfig
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.ui.navigation.AppScreenTopBar
import com.jamesalem.expensetracker.ui.navigation.AppTabTopBar
import com.jamesalem.expensetracker.ui.theme.Dimens

private const val PRIVACY_POLICY_URL =
    "https://github.com/Jamesalem/ExpenseTracker/blob/main/PRIVACY_POLICY.md"
private const val TERMS_OF_SERVICE_URL =
    "https://github.com/Jamesalem/ExpenseTracker/blob/main/TERMS_OF_SERVICE.md"

@Composable
fun MoreScreen(
    onOpenSubscriptions: () -> Unit,
    onOpenSavingsGoals: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenTimeTracker: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Scaffold(
        topBar = { AppTabTopBar(title = stringResource(R.string.nav_more)) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            SectionHeader(stringResource(R.string.more_section_track))

            NavigationRow(
                icon = Icons.Filled.Autorenew,
                title = stringResource(R.string.subscriptions_title),
                subtitle = stringResource(R.string.more_subscriptions_subtitle),
                onClick = onOpenSubscriptions
            )
            NavigationRow(
                icon = Icons.Filled.Savings,
                title = stringResource(R.string.goals_title),
                subtitle = stringResource(R.string.more_goals_subtitle),
                onClick = onOpenSavingsGoals
            )
            NavigationRow(
                icon = Icons.Filled.SwapHoriz,
                title = stringResource(R.string.debts_title),
                subtitle = stringResource(R.string.more_debts_subtitle),
                onClick = onOpenDebts
            )
            NavigationRow(
                icon = Icons.Filled.Timer,
                title = stringResource(R.string.time_focus_title),
                subtitle = stringResource(R.string.more_time_focus_subtitle),
                onClick = onOpenTimeTracker
            )
            NavigationRow(
                icon = Icons.Filled.Category,
                title = stringResource(R.string.categories),
                subtitle = stringResource(R.string.more_categories_subtitle),
                onClick = onOpenCategories
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.small))

            SectionHeader(stringResource(R.string.more_section_app))

            NavigationRow(
                icon = Icons.Filled.Settings,
                title = stringResource(R.string.settings),
                subtitle = stringResource(R.string.more_settings_subtitle),
                onClick = onOpenSettings
            )
            NavigationRow(
                icon = Icons.Filled.Info,
                title = stringResource(R.string.about_legal_title),
                subtitle = stringResource(R.string.more_about_subtitle),
                onClick = onOpenAbout
            )
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    fun openUrl(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    Scaffold(
        topBar = {
            AppScreenTopBar(
                title = stringResource(R.string.about_legal_title),
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.large),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.small)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SectionHeader(stringResource(R.string.more_section_legal))

            NavigationRow(
                icon = Icons.Filled.PrivacyTip,
                title = stringResource(R.string.privacy_policy),
                subtitle = stringResource(R.string.privacy_policy_subtitle),
                onClick = { openUrl(PRIVACY_POLICY_URL) }
            )
            NavigationRow(
                icon = Icons.Filled.Gavel,
                title = stringResource(R.string.terms_of_service),
                subtitle = stringResource(R.string.terms_of_service_subtitle),
                onClick = { openUrl(TERMS_OF_SERVICE_URL) }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.large),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.iconS)
                )
                Spacer(Modifier.width(Dimens.small))
                Text(
                    text = stringResource(R.string.offline_privacy_assurance),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(
            start = Dimens.medium,
            end = Dimens.medium,
            top = Dimens.medium,
            bottom = Dimens.small
        )
    )
}

@Composable
private fun NavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.medium, vertical = Dimens.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Dimens.iconM)
        )
        Spacer(Modifier.width(Dimens.medium))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
