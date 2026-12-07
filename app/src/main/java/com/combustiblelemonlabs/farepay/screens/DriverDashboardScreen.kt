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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.DriverDashboardViewModel
import com.combustiblelemonlabs.farepay.viewmodel.RideFilterOption
import com.combustiblelemonlabs.farepay.viewmodel.RideSortOption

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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Filter & Sort Controls Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Filter Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val filters = listOf(
                        RideFilterOption.ALL to "All",
                        RideFilterOption.PENDING to "Pending",
                        RideFilterOption.ACCEPTED to "Accepted",
                        RideFilterOption.COUNTER_OFFERED to "Counter-Offered",
                    )
                    filters.forEach { (option, label) ->
                        FilterChip(
                            selected = uiState.filterOption == option,
                            onClick = { viewModel.setFilterOption(option) },
                            label = { Text(label) },
                        )
                    }
                }

                // Sort Selector / Dropdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    var sortMenuExpanded by remember { mutableStateOf(false) }
                    val sortLabel = when (uiState.sortOption) {
                        RideSortOption.HIGHEST_FARE -> "Highest Fare"
                        RideSortOption.LOWEST_FARE -> "Lowest Fare"
                        RideSortOption.NEWEST -> "Newest"
                    }
                    Box {
                        OutlinedButton(
                            onClick = { sortMenuExpanded = true },
                        ) {
                            Text(text = "Sort: $sortLabel")
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Highest Fare") },
                                onClick = {
                                    viewModel.setSortOption(RideSortOption.HIGHEST_FARE)
                                    sortMenuExpanded = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Lowest Fare") },
                                onClick = {
                                    viewModel.setSortOption(RideSortOption.LOWEST_FARE)
                                    sortMenuExpanded = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Newest") },
                                onClick = {
                                    viewModel.setSortOption(RideSortOption.NEWEST)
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
                    items(uiState.rides) { ride ->
                        RideRequestItemCard(
                            ride = ride,
                            onSelect = {
                                onRideSelected(
                                    FareNegotiationRoute(
                                        pickup = ride.pickup,
                                        dropoff = ride.dropoff,
                                        proposedFare = ride.proposedFare.toString(),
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
}

@Composable
private fun RideRequestItemCard(
    ride: RideRequest,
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
                text = "Pickup: ${ride.pickup}",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "Dropoff: ${ride.dropoff}",
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Fare: $${ride.proposedFare}",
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
        DriverDashboardScreen(
            onRideSelected = {},
        )
    }
}
