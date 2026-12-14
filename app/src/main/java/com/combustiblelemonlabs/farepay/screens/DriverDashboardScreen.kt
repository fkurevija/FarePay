package com.combustiblelemonlabs.farepay.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.domain.model.MarketRateSummary
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.DriverDashboardState
import com.combustiblelemonlabs.farepay.viewmodel.DriverDashboardViewModel
import com.combustiblelemonlabs.farepay.viewmodel.RideFilterOption
import com.combustiblelemonlabs.farepay.viewmodel.RideSortOption
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverDashboardScreen(
    onRideSelected: (FareNegotiationRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: DriverDashboardViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(text = stringResource(R.string.driver_dashboard_title))
                },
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
        DriverDashboardContent(
            uiState = uiState,
            onFilterSelected = viewModel::setFilterOption,
            onSortSelected = viewModel::setSortOption,
            onRetry = viewModel::loadRides,
            onRideSelected = onRideSelected,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}

@Composable
fun DriverDashboardContent(
    uiState: DriverDashboardState,
    onFilterSelected: (RideFilterOption) -> Unit,
    onSortSelected: (RideSortOption) -> Unit,
    onRetry: () -> Unit,
    onRideSelected: (FareNegotiationRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val filters = listOf(
                    RideFilterOption.ALL to stringResource(R.string.driver_dashboard_filter_all),
                    RideFilterOption.PENDING to stringResource(R.string.driver_dashboard_filter_pending),
                    RideFilterOption.ACCEPTED to stringResource(R.string.driver_dashboard_filter_accepted),
                    RideFilterOption.COUNTER_OFFERED to stringResource(R.string.driver_dashboard_filter_counter_offered),
                )
                filters.forEach { (option, label) ->
                    FilterChip(
                        selected = uiState.filterOption == option,
                        onClick = { onFilterSelected(option) },
                        label = { Text(label) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                var sortMenuExpanded by remember { mutableStateOf(false) }
                val sortLabel = when (uiState.sortOption) {
                    RideSortOption.HIGHEST_FARE -> stringResource(R.string.driver_dashboard_sort_highest)
                    RideSortOption.LOWEST_FARE -> stringResource(R.string.driver_dashboard_sort_lowest)
                    RideSortOption.NEWEST -> stringResource(R.string.driver_dashboard_sort_newest)
                }
                Box {
                    OutlinedButton(
                        onClick = { sortMenuExpanded = true },
                    ) {
                        Text(text = stringResource(R.string.driver_dashboard_sort_prefix, sortLabel))
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.driver_dashboard_sort_highest)) },
                            onClick = {
                                onSortSelected(RideSortOption.HIGHEST_FARE)
                                sortMenuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.driver_dashboard_sort_lowest)) },
                            onClick = {
                                onSortSelected(RideSortOption.LOWEST_FARE)
                                sortMenuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.driver_dashboard_sort_newest)) },
                            onClick = {
                                onSortSelected(RideSortOption.NEWEST)
                                sortMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        } else if (uiState.error != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                Text(
                    text = uiState.error,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
                Button(onClick = onRetry) {
                    Text(text = stringResource(R.string.driver_dashboard_retry))
                }
            }
        } else if (uiState.rides.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.driver_dashboard_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = uiState.rides,
                    key = { it.id },
                ) { ride ->
                    RideRequestItemCard(
                        ride = ride,
                        marketRateSummary = uiState.marketRates[ride.id],
                        onSelect = {
                            onRideSelected(
                                FareNegotiationRoute(
                                    pickup = ride.pickup,
                                    dropoff = ride.dropoff,
                                    proposedFare = "%.2f".format(Locale.US, ride.proposedFare),
                                    rideId = ride.id,
                                )
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RideRequestItemCard(
    ride: RideRequest,
    marketRateSummary: MarketRateSummary?,
    onSelect: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.driver_dashboard_pickup, ride.pickup),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.driver_dashboard_dropoff, ride.dropoff),
                style = MaterialTheme.typography.bodyLarge,
            )

            if (marketRateSummary != null) {
                MarketRateSummaryBadge(summary = marketRateSummary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.driver_dashboard_fare,
                        "%.2f".format(Locale.US, ride.proposedFare),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Button(
                    onClick = onSelect,
                ) {
                    Text(text = stringResource(R.string.driver_dashboard_select_button))
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Driver Dashboard Preview")
@Composable
fun DriverDashboardPreview() {
    FarePayTheme {
        DriverDashboardContent(
            uiState = DriverDashboardState(),
            onFilterSelected = {},
            onSortSelected = {},
            onRetry = {},
            onRideSelected = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
