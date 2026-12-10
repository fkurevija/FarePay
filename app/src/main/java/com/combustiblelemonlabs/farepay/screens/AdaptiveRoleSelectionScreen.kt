package com.combustiblelemonlabs.farepay.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.ui.utils.isTabletSize
import com.combustiblelemonlabs.farepay.viewmodel.RoleSelectionViewModel

@Composable
fun AdaptiveRoleSelectionScreen(
    onRoleEntered: (SessionRole) -> Unit,
    onTripHistorySelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: RoleSelectionViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.roleEntered.collect { role -> onRoleEntered(role) }
    }

    if (isTabletSize()) {
        AdaptiveRoleSelectionTablet(
            uiState = uiState,
            onRoleSelected = viewModel::onRoleSelected,
            onConfirmSwitch = viewModel::confirmSwitch,
            onDismissSwitch = viewModel::dismissSwitch,
            onTripHistorySelected = onTripHistorySelected,
            modifier = modifier,
        )
    } else {
        RoleSelectionScreen(
            uiState = uiState,
            onRoleSelected = viewModel::onRoleSelected,
            onTripHistorySelected = onTripHistorySelected,
            onConfirmSwitch = viewModel::confirmSwitch,
            onDismissSwitch = viewModel::dismissSwitch,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveRoleSelectionTablet(
    uiState: RoleSelectionViewModel.UiState,
    onRoleSelected: (SessionRole) -> Unit,
    onConfirmSwitch: () -> Unit,
    onDismissSwitch: () -> Unit,
    onTripHistorySelected: () -> Unit,
    modifier: Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.role_selection_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.role_selection_subtitle),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TabletRoleCard(
                    title = stringResource(R.string.role_rider),
                    subtitle = stringResource(R.string.role_rider_subtitle),
                    onClick = { onRoleSelected(SessionRole.RIDER) },
                )
                TabletRoleCard(
                    title = stringResource(R.string.role_driver),
                    subtitle = stringResource(R.string.role_driver_subtitle),
                    onClick = { onRoleSelected(SessionRole.DRIVER) },
                )
                TabletRoleCard(
                    title = stringResource(R.string.role_trip_history),
                    subtitle = stringResource(R.string.role_trip_history_subtitle),
                    onClick = onTripHistorySelected,
                )
                RoleSwitchMessages(uiState)
            }
        }
        RoleSwitchDialog(uiState, onConfirmSwitch, onDismissSwitch)
    }
}

@Composable
private fun TabletRoleCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button }
            .clickable(onClick = onClick),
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

@Preview(showBackground = true, name = "Adaptive Role Selection - Phone")
@Composable
fun AdaptiveRoleSelectionPhonePreview() {
    FarePayTheme {
        AdaptiveRoleSelectionScreen(
            onRoleEntered = {},
            onTripHistorySelected = {},
        )
    }
}

@Preview(
    showBackground = true,
    name = "Adaptive Role Selection - Tablet",
    widthDp = 840,
    heightDp = 600,
)
@Composable
fun AdaptiveRoleSelectionTabletPreview() {
    FarePayTheme {
        AdaptiveRoleSelectionScreen(
            onRoleEntered = {},
            onTripHistorySelected = {},
        )
    }
}
