package com.combustiblelemonlabs.farepay.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.ui.utils.isTabletSize
import com.combustiblelemonlabs.farepay.viewmodel.DriverDashboardViewModel

@Composable
fun AdaptiveDriverDashboardScreen(
    onRideSelected: (FareNegotiationRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTablet = isTabletSize()

    if (isTablet) {
        AdaptiveDriverDashboardTablet(
            onRideSelected = onRideSelected,
            modifier = modifier,
        )
    } else {
        DriverDashboardScreen(
            onRideSelected = onRideSelected,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveDriverDashboardTablet(
    onRideSelected: (FareNegotiationRoute) -> Unit,
    modifier: Modifier,
) {
    val viewModel: DriverDashboardViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.driver_dashboard_title)) },
                actions = {
                    IconButton(onClick = { viewModel.loadRides() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.driver_dashboard_refresh),
                        )
                    }
                },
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
            DriverDashboardContent(
                uiState = uiState,
                onFilterSelected = viewModel::setFilterOption,
                onSortSelected = viewModel::setSortOption,
                onRetry = viewModel::loadRides,
                onRideSelected = onRideSelected,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.driver_dashboard_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(R.string.driver_dashboard_info_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Adaptive Driver Dashboard - Phone")
@Composable
fun AdaptiveDriverDashboardPhonePreview() {
    FarePayTheme {
        AdaptiveDriverDashboardScreen(onRideSelected = {})
    }
}

@Preview(
    showBackground = true,
    name = "Adaptive Driver Dashboard - Tablet",
    widthDp = 840,
    heightDp = 600,
)
@Composable
fun AdaptiveDriverDashboardTabletPreview() {
    FarePayTheme {
        AdaptiveDriverDashboardScreen(onRideSelected = {})
    }
}
