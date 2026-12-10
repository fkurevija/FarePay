package com.combustiblelemonlabs.farepay.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.ui.utils.isTabletSize
import com.combustiblelemonlabs.farepay.viewmodel.FareNegotiationViewModel
import com.combustiblelemonlabs.farepay.viewmodel.NegotiationStatus

@Composable
fun AdaptiveFareNegotiationScreen(
    fareNegotiationRoute: FareNegotiationRoute,
    modifier: Modifier = Modifier,
    onMatched: (String) -> Unit = {},
    onStatusMessage: (String) -> Unit = {},
    onNavigateBack: () -> Unit = {},
) {
    val isTablet = isTabletSize()

    if (isTablet) {
        AdaptiveFareNegotiationTablet(
            fareNegotiationRoute = fareNegotiationRoute,
            modifier = modifier,
            onMatched = onMatched,
            onStatusMessage = onStatusMessage,
            onNavigateBack = onNavigateBack,
        )
    } else {
        FareNegotiationScreen(
                    fareNegotiationRoute = fareNegotiationRoute,
                    modifier = modifier,
                    onMatched = onMatched,
                    onStatusMessage = onStatusMessage,
                    showTopBar = false,
                    onNavigateBack = onNavigateBack,
                )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveFareNegotiationTablet(
    fareNegotiationRoute: FareNegotiationRoute,
    modifier: Modifier,
    onMatched: (String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onNavigateBack: () -> Unit = {},
) {
    val viewModel: FareNegotiationViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    val acceptedMsg = stringResource(R.string.banner_fare_accepted)
    val rejectedMsg = stringResource(R.string.banner_counter_offer_submitted)
    val matchedMsg = stringResource(R.string.banner_ride_matched)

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
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.fare_negotiation_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    androidx.compose.material3.TextButton(
                        onClick = onNavigateBack,
                    ) {
                        androidx.compose.material3.Text(text = "Back")
                    }
                },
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
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.fare_negotiation_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(
                                R.string.fare_negotiation_pickup_value,
                                uiState.pickup,
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(
                                R.string.fare_negotiation_dropoff_value,
                                uiState.dropoff,
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(
                                R.string.fare_negotiation_fare_value,
                                uiState.proposedFare.removePrefix("$"),
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            FareNegotiationContent(
                uiState = uiState,
                onCounterOfferChange = viewModel::updateCounterOffer,
                onAdjustCounterOffer = viewModel::adjustCounterOffer,
                onAdjustCounterOfferPercent = viewModel::adjustCounterOfferPercent,
                onAcceptFare = viewModel::acceptFare,
                onSubmitCounterOffer = viewModel::submitCounterOffer,
                onResetNegotiation = viewModel::resetNegotiation,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                showDetailsCard = false,
            )
        }
    }
}

@Preview(showBackground = true, name = "Adaptive Fare Negotiation - Phone")
@Composable
fun AdaptiveFareNegotiationPhonePreview() {
    FarePayTheme {
        AdaptiveFareNegotiationScreen(
            fareNegotiationRoute = FareNegotiationRoute(
                pickup = "123 Main St",
                dropoff = "456 Oak Ave",
                proposedFare = "15.00",
                rideId = "ride_1",
            )
        )
    }
}

@Preview(
    showBackground = true,
    name = "Adaptive Fare Negotiation - Tablet",
    widthDp = 840,
    heightDp = 600,
)
@Composable
fun AdaptiveFareNegotiationTabletPreview() {
    FarePayTheme {
        AdaptiveFareNegotiationScreen(
            fareNegotiationRoute = FareNegotiationRoute(
                pickup = "123 Main St",
                dropoff = "456 Oak Ave",
                proposedFare = "15.00",
                rideId = "ride_1",
            )
        )
    }
}
