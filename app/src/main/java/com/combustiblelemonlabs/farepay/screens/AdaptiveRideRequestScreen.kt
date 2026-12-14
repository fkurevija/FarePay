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
import com.combustiblelemonlabs.farepay.viewmodel.RideRequestViewModel

@Composable
fun AdaptiveRideRequestScreen(
    onRideRequested: (FareNegotiationRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTablet = isTabletSize()

    if (isTablet) {
        AdaptiveRideRequestTablet(
            onRideRequested = onRideRequested,
            modifier = modifier,
        )
    } else {
        RideRequestScreen(
            onRideRequested = onRideRequested,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveRideRequestTablet(
    onRideRequested: (FareNegotiationRoute) -> Unit,
    modifier: Modifier,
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
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.ride_request_title)) },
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
                            text = stringResource(R.string.ride_request_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(R.string.ride_request_info_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Adaptive Ride Request - Phone")
@Composable
fun AdaptiveRideRequestPhonePreview() {
    FarePayTheme {
        AdaptiveRideRequestScreen(onRideRequested = {})
    }
}

@Preview(
    showBackground = true,
    name = "Adaptive Ride Request - Tablet",
    widthDp = 840,
    heightDp = 600,
)
@Composable
fun AdaptiveRideRequestTabletPreview() {
    FarePayTheme {
        AdaptiveRideRequestScreen(onRideRequested = {})
    }
}
