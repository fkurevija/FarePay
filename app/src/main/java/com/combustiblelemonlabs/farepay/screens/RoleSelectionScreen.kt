package com.combustiblelemonlabs.farepay.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.RoleSelectionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleSelectionScreen(
    uiState: RoleSelectionViewModel.UiState,
    onRoleSelected: (SessionRole) -> Unit,
    onTripHistorySelected: () -> Unit,
    onConfirmSwitch: () -> Unit,
    onDismissSwitch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(text = stringResource(R.string.role_selection_title))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text(
                text = stringResource(R.string.role_selection_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RoleOptionCard(
                    title = stringResource(R.string.role_rider),
                    subtitle = stringResource(R.string.role_rider_subtitle),
                    onClick = { onRoleSelected(SessionRole.RIDER) },
                    enabled = !uiState.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                RoleOptionCard(
                    title = stringResource(R.string.role_driver),
                    subtitle = stringResource(R.string.role_driver_subtitle),
                    onClick = { onRoleSelected(SessionRole.DRIVER) },
                    enabled = !uiState.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                RoleOptionCard(
                    title = stringResource(R.string.role_trip_history),
                    subtitle = stringResource(R.string.role_trip_history_subtitle),
                    onClick = onTripHistorySelected,
                    enabled = !uiState.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            RoleSwitchMessages(uiState)
        }

        RoleSwitchDialog(uiState, onConfirmSwitch, onDismissSwitch)
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Card(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .semantics { role = Role.Button }
            .clickable(enabled = enabled, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun RoleSwitchMessages(uiState: RoleSelectionViewModel.UiState) {
    if (uiState.isBusy) {
        Text(
            text = uiState.busyMessage ?: stringResource(R.string.switch_role_busy),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    uiState.error?.let { error ->
        Text(
            text = error,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun RoleSwitchDialog(
    uiState: RoleSelectionViewModel.UiState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val pendingRole = uiState.pendingRole
    if (pendingRole != null) {
        val roleName = if (pendingRole == SessionRole.RIDER) {
            stringResource(R.string.role_rider)
        } else {
            stringResource(R.string.role_driver)
        }

        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(text = stringResource(R.string.switch_role_title)) },
            text = { Text(text = stringResource(R.string.switch_role_message)) },
            confirmButton = {
                TextButton(onClick = onConfirm) {
                    Text(text = stringResource(R.string.switch_role_confirm, roleName))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.switch_role_cancel))
                }
            },
        )
    }
}

@Preview(showBackground = true, name = "Role Selection Preview")
@Composable
fun RoleSelectionPreview() {
    FarePayTheme {
        RoleSelectionScreen(
                    uiState = RoleSelectionViewModel.UiState(),
                    onRoleSelected = {},
                    onTripHistorySelected = {},
                    onConfirmSwitch = {},
                    onDismissSwitch = {},
                )
    }
}
