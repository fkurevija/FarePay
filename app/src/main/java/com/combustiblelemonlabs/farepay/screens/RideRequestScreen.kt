package com.combustiblelemonlabs.farepay.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.domain.model.MarketComparisonStatus
import com.combustiblelemonlabs.farepay.domain.model.MarketRateSummary
import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.RideRequestState
import com.combustiblelemonlabs.farepay.viewmodel.RideRequestViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideRequestScreen(
    onRideRequested: (FareNegotiationRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: RideRequestViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.createdRideId) {
        val rideId = uiState.createdRideId
        if (rideId != null) {
            onRideRequested(
                FareNegotiationRoute(
                    pickup = uiState.pickup,
                    dropoff = uiState.dropoff,
                    proposedFare = uiState.proposedFare,
                    rideId = rideId,
                )
            )
            viewModel.clearCreatedRide()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(text = stringResource(R.string.ride_request_title))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        RideRequestContent(
            uiState = uiState,
            onPickupChange = viewModel::updatePickup,
            onDropoffChange = viewModel::updateDropoff,
            onSelectPickupSuggestion = viewModel::selectPickupSuggestion,
            onSelectDropoffSuggestion = viewModel::selectDropoffSuggestion,
            onProposedFareChange = viewModel::updateProposedFare,
            onCheckMarketRate = viewModel::checkMarketRate,
            onDismissMarketRateDialog = viewModel::dismissMarketRateDialog,
            onApplyMarketRateFare = viewModel::applyMarketRateFare,
            onPostRideRequest = viewModel::postRideRequest,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}

@Composable
fun RideRequestContent(
    uiState: RideRequestState,
    onPickupChange: (String) -> Unit,
    onDropoffChange: (String) -> Unit,
    onProposedFareChange: (String) -> Unit,
    onPostRideRequest: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectPickupSuggestion: (String) -> Unit = onPickupChange,
    onSelectDropoffSuggestion: (String) -> Unit = onDropoffChange,
    onCheckMarketRate: () -> Unit = {},
    onDismissMarketRateDialog: () -> Unit = {},
    onApplyMarketRateFare: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LocationAutocompleteField(
            label = stringResource(R.string.ride_request_pickup_label),
            placeholder = stringResource(R.string.ride_request_pickup_placeholder),
            icon = Icons.Default.Place,
            value = uiState.pickup,
            onValueChange = onPickupChange,
            onSuggestionSelect = onSelectPickupSuggestion,
            suggestions = uiState.pickupSuggestions,
            isSearching = uiState.isSearchingPickup,
        )
        if (uiState.pickup.isBlank()) {
            Text(
                text = stringResource(R.string.ride_request_pickup_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        LocationAutocompleteField(
            label = stringResource(R.string.ride_request_dropoff_label),
            placeholder = stringResource(R.string.ride_request_dropoff_placeholder),
            icon = Icons.Default.Directions,
            value = uiState.dropoff,
            onValueChange = onDropoffChange,
            onSuggestionSelect = onSelectDropoffSuggestion,
            suggestions = uiState.dropoffSuggestions,
            isSearching = uiState.isSearchingDropoff,
        )
        if (uiState.dropoff.isBlank()) {
            Text(
                text = stringResource(R.string.ride_request_dropoff_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        TextField(
            value = uiState.proposedFare,
            onValueChange = onProposedFareChange,
            label = { Text(text = stringResource(R.string.ride_request_fare_label)) },
            placeholder = { Text(text = stringResource(R.string.ride_request_fare_placeholder)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.AttachMoney,
                    contentDescription = null,
                )
            },
            singleLine = true,
        )
        if (uiState.proposedFare.isBlank() || uiState.proposedFare.toDoubleOrNull() == null || uiState.proposedFare.toDoubleOrNull()!! <= 0.0) {
            Text(
                text = stringResource(R.string.ride_request_fare_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedButton(
            onClick = onCheckMarketRate,
            enabled = uiState.pickup.isNotBlank() && uiState.dropoff.isNotBlank() && !uiState.isCheckingMarketRate,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (uiState.isCheckingMarketRate) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = "Check Market Rates & Transit")
            }
        }

        if (uiState.marketRateSummary != null) {
            MarketRateSummaryBadge(summary = uiState.marketRateSummary)
        }

        if (uiState.transitEstimates.isNotEmpty()) {
            TransitComparisonCard(
                estimates = uiState.transitEstimates,
                hasReducedIntegrity = uiState.hasReducedIntegrity,
            )
        }

        if (uiState.error != null) {
            Text(
                text = uiState.error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Button(
            onClick = onPostRideRequest,
            enabled = uiState.pickup.isNotEmpty() &&
                uiState.dropoff.isNotEmpty() &&
                uiState.proposedFare.isNotEmpty() &&
                !uiState.isLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 4.dp,
                )
            } else {
                Text(text = stringResource(R.string.ride_request_post_button))
            }
        }
    }

    if (uiState.showMarketRateDialog && uiState.marketRateSummary != null) {
        MarketRateDialog(
            summary = uiState.marketRateSummary,
            onDismiss = onDismissMarketRateDialog,
            onApply = onApplyMarketRateFare,
        )
    }
}

@Composable
fun TransitComparisonCard(
    estimates: List<TransitRateEstimate>,
    hasReducedIntegrity: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Local Transit & Rideshare Rates",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            if (hasReducedIntegrity) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "External rideshare APIs unreachable; showing estimated historical baselines.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            if (estimates.isEmpty()) {
                Text(
                    text = "No transit rates available for this route.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                estimates.forEach { estimate ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = estimate.providerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                if (estimate.isEstimatedFallback) {
                                    Text(
                                        text = "(Est.)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = "$%.2f (Range $%.2f - $%.2f)".format(
                                    Locale.US,
                                    estimate.estimatedFare,
                                    estimate.minFare,
                                    estimate.maxFare,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (!estimate.deepLinkUri.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, estimate.deepLinkUri.toUri())
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        // Ignore if app not installed
                                    }
                                },
                            ) {
                                Text(text = "Open App")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MarketRateSummaryBadge(
    summary: MarketRateSummary,
    modifier: Modifier = Modifier,
) {
    val (statusText, containerColor, contentColor) = when (summary.comparisonStatus) {
        MarketComparisonStatus.UNDER_MARKET -> Triple(
            "Below Market Average (%.1f%%)".format(Locale.US, summary.percentageDifference),
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        MarketComparisonStatus.FAIR_MARKET -> Triple(
            "Fair Market Rate (Avg $%.2f)".format(Locale.US, summary.averageFare),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        MarketComparisonStatus.ABOVE_MARKET -> Triple(
            "Above Market Average (+%.1f%%)".format(Locale.US, summary.percentageDifference),
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        MarketComparisonStatus.UNKNOWN -> Triple(
            "Market Avg: $%.2f".format(Locale.US, summary.averageFare),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Analytics,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
fun MarketRateDialog(
    summary: MarketRateSummary,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Market Rate Statistics") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Historical Average: $%.2f".format(Locale.US, summary.averageFare),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Median Accepted Fare: $%.2f".format(Locale.US, summary.medianFare),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Historical Range: $%.2f - $%.2f".format(
                        Locale.US,
                        summary.minFare,
                        summary.maxFare,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (summary.sampleCount > 0) {
                    Text(
                        text = "Based on ${summary.sampleCount} recorded rides.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "Based on estimated platform baseline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onApply) {
                Text(text = "Use Market Avg ($%.2f)".format(Locale.US, summary.averageFare))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Dismiss")
            }
        },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun LocationAutocompleteField(
    label: String,
    placeholder: String,
    icon: ImageVector,
    value: String,
    onValueChange: (String) -> Unit,
    onSuggestionSelect: (String) -> Unit,
    suggestions: List<String>,
    isSearching: Boolean,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(suggestions) {
        expanded = suggestions.isNotEmpty()
    }

    ExposedDropdownMenuBox(
        expanded = expanded && suggestions.isNotEmpty(),
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        TextField(
            value = value,
            onValueChange = { text ->
                onValueChange(text)
                expanded = true
            },
            label = { Text(text = label) },
            placeholder = { Text(text = placeholder) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true),
            leadingIcon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        )

        ExposedDropdownMenu(
            expanded = expanded && suggestions.isNotEmpty(),
            onDismissRequest = { expanded = false },
        ) {
            suggestions.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(text = suggestion) },
                    onClick = {
                        onSuggestionSelect(suggestion)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Ride Request Preview")
@Composable
fun RideRequestPreview() {
    FarePayTheme {
        RideRequestContent(
            uiState = RideRequestState(),
            onPickupChange = {},
            onDropoffChange = {},
            onProposedFareChange = {},
            onPostRideRequest = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
