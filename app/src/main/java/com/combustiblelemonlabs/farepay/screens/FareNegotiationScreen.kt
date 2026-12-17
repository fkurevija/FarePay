package com.combustiblelemonlabs.farepay.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.FareNegotiationViewModel
import com.combustiblelemonlabs.farepay.viewmodel.NegotiationState
import com.combustiblelemonlabs.farepay.viewmodel.NegotiationStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FareNegotiationScreen(
    fareNegotiationRoute: FareNegotiationRoute,
    modifier: Modifier = Modifier,
    onMatched: (String) -> Unit = {},
    onStatusMessage: (String) -> Unit = {},
    showTopBar: Boolean = true,
    onNavigateBack: () -> Unit = {},
) {
    val viewModel: FareNegotiationViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    var showCancelWarningDialog by remember { mutableStateOf(false) }

    val acceptedMsg = stringResource(R.string.banner_fare_accepted)
    val rejectedMsg = stringResource(R.string.banner_counter_offer_submitted)
    val matchedMsg = stringResource(R.string.banner_ride_matched)

    BackHandler(enabled = uiState.negotiationStatus == NegotiationStatus.Pending) {
        showCancelWarningDialog = true
    }

    LaunchedEffect(fareNegotiationRoute) {
        viewModel.updateRideDetails(
            rideId = fareNegotiationRoute.rideId,
            pickup = fareNegotiationRoute.pickup,
            dropoff = fareNegotiationRoute.dropoff,
            proposedFare = fareNegotiationRoute.proposedFare,
        )
    }

    LaunchedEffect(uiState.negotiationStatus) {
        when (uiState.negotiationStatus) {
            NegotiationStatus.Accepted -> onStatusMessage(acceptedMsg)
            NegotiationStatus.Rejected -> onStatusMessage(rejectedMsg)
            NegotiationStatus.Matched -> {
                onStatusMessage(matchedMsg)
                onMatched(uiState.proposedFare)
            }
            NegotiationStatus.Pending -> Unit
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Text(text = stringResource(R.string.fare_negotiation_title))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FareNegotiationContent(
                uiState = uiState,
                onCounterOfferChange = viewModel::updateCounterOffer,
                onAdjustCounterOffer = viewModel::adjustCounterOffer,
                onAdjustCounterOfferPercent = viewModel::adjustCounterOfferPercent,
                onAcceptFare = viewModel::acceptFare,
                onSubmitCounterOffer = viewModel::submitCounterOffer,
                onResetNegotiation = viewModel::resetNegotiation,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                showDetailsCard = true,
            )
        }
    }

    if (showCancelWarningDialog) {
        AlertDialog(
            onDismissRequest = { showCancelWarningDialog = false },
            title = { Text(text = "Cancel Negotiation?") },
            text = { Text(text = "Going back will cancel this ride request and negotiation.") },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelWarningDialog = false
                        viewModel.resetNegotiation()
                        onNavigateBack()
                    }
                ) {
                    Text(text = "Cancel Ride")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelWarningDialog = false }) {
                    Text(text = "Keep Negotiating")
                }
            },
        )
    }
}

@Composable
fun FareNegotiationContent(
    uiState: NegotiationState,
    onCounterOfferChange: (String) -> Unit,
    onAdjustCounterOffer: (Double) -> Unit,
    onAdjustCounterOfferPercent: (Int) -> Unit,
    onAcceptFare: () -> Unit,
    onSubmitCounterOffer: () -> Unit,
    onResetNegotiation: () -> Unit,
    modifier: Modifier = Modifier,
    showDetailsCard: Boolean = true,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showDetailsCard) {
            Card(
                modifier = Modifier.fillMaxWidth(),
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
                    NegotiationDetailRow(
                        label = stringResource(R.string.fare_negotiation_pickup_label),
                        value = uiState.pickup,
                    )
                    NegotiationDetailRow(
                        label = stringResource(R.string.fare_negotiation_dropoff_label),
                        value = uiState.dropoff,
                    )
                    NegotiationDetailRow(
                        label = stringResource(R.string.fare_negotiation_proposed_fare_label),
                        value = uiState.proposedFare,
                    )
                }
            }
        }

        if (uiState.marketRateSummary != null) {
            MarketRateSummaryBadge(summary = uiState.marketRateSummary)
        }

        TransitComparisonCard(
            estimates = uiState.transitEstimates,
            hasReducedIntegrity = uiState.hasReducedIntegrity,
        )

        Text(
            text = stringResource(
                when (uiState.role) {
                    SessionRole.DRIVER -> R.string.fare_negotiation_role_driver
                    SessionRole.RIDER -> R.string.fare_negotiation_role_rider
                    else -> R.string.fare_negotiation_role_needed
                }
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )

        if (uiState.canNegotiate) {
            TextField(
                value = uiState.counterOffer,
                onValueChange = onCounterOfferChange,
                label = { Text(text = stringResource(R.string.fare_negotiation_counter_offer_label)) },
                placeholder = { Text(text = stringResource(R.string.fare_negotiation_counter_offer_placeholder)) },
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SuggestionChip(
                    onClick = { onAdjustCounterOffer(1.0) },
                    label = { Text("+$1") },
                )
                SuggestionChip(
                    onClick = { onAdjustCounterOffer(2.0) },
                    label = { Text("+$2") },
                )
                SuggestionChip(
                    onClick = { onAdjustCounterOffer(5.0) },
                    label = { Text("+$5") },
                )
                SuggestionChip(
                    onClick = { onAdjustCounterOffer(-1.0) },
                    label = { Text("-$1") },
                )
                SuggestionChip(
                    onClick = { onAdjustCounterOffer(-2.0) },
                    label = { Text("-$2") },
                )
                SuggestionChip(
                    onClick = { onAdjustCounterOfferPercent(10) },
                    label = { Text("+10%") },
                )
                SuggestionChip(
                    onClick = { onAdjustCounterOfferPercent(-10) },
                    label = { Text("-10%") },
                )
            }
        }

        if (uiState.error != null) {
            Text(
                text = uiState.error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        when (uiState.negotiationStatus) {
            NegotiationStatus.Pending -> {
                if (uiState.canNegotiate) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = onAcceptFare,
                            enabled = !uiState.isLoading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(R.string.fare_negotiation_accept_button))
                        }

                        Button(
                            onClick = onSubmitCounterOffer,
                            enabled = uiState.counterOffer.isNotBlank() && !uiState.isLoading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(R.string.fare_negotiation_counter_offer_button))
                        }

                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 4.dp,
                            )
                        }
                    }
                } else {
                    NegotiationWaitingPanel(
                        title = stringResource(R.string.fare_negotiation_waiting_title),
                        message = uiState.actionMessage
                            ?: "This ride is not available for negotiation.",
                    )
                }
            }

            NegotiationStatus.Accepted -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.fare_negotiation_accepted_content_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = stringResource(R.string.fare_negotiation_accepted_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(R.string.fare_negotiation_accepted_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            NegotiationStatus.Rejected -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.fare_negotiation_rejected_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = stringResource(R.string.fare_negotiation_rejected_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = onResetNegotiation,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.fare_negotiation_try_again_button))
                    }
                }
            }

            NegotiationStatus.Matched -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.fare_negotiation_matched_content_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp),
                    )
                    Text(
                        text = stringResource(R.string.fare_negotiation_matched_title),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = stringResource(R.string.fare_negotiation_matched_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun NegotiationWaitingPanel(
    title: String,
    message: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NegotiationDetailRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(0.3f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(0.7f),
            textAlign = TextAlign.End,
        )
    }
}

@Preview(showBackground = true, name = "Fare Negotiation Preview - Pending")
@Composable
fun FareNegotiationPendingPreview() {
    FarePayTheme {
        FareNegotiationContent(
            uiState = NegotiationState(
                rideId = "ride_1",
                pickup = "123 Main St",
                dropoff = "456 Oak Ave",
                proposedFare = "15.00",
                role = SessionRole.DRIVER,
                rideStatus = "PENDING",
                canNegotiate = true,
            ),
            onCounterOfferChange = {},
            onAdjustCounterOffer = {},
            onAdjustCounterOfferPercent = {},
            onAcceptFare = {},
            onSubmitCounterOffer = {},
            onResetNegotiation = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
