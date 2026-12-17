package com.combustiblelemonlabs.farepay.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.ui.utils.isTabletSize
import com.combustiblelemonlabs.farepay.viewmodel.RideStatus
import com.combustiblelemonlabs.farepay.viewmodel.RideStatusState
import com.combustiblelemonlabs.farepay.viewmodel.RideStatusViewModel

@Composable
fun AdaptiveRideStatusScreen(
    modifier: Modifier = Modifier,
    rideId: String = "",
    pickup: String = "",
    dropoff: String = "",
    agreedFare: String = "",
    onStatusMessage: (String) -> Unit = {},
    role: SessionRole = SessionRole.RIDER,
    onNavigateBack: () -> Unit = {},
) {
    val isTablet = isTabletSize()

    if (isTablet) {
        AdaptiveRideStatusTablet(
            rideId = rideId,
            pickup = pickup,
            dropoff = dropoff,
            agreedFare = agreedFare,
            onStatusMessage = onStatusMessage,
            role = role,
            onNavigateBack = onNavigateBack,
            modifier = modifier,
        )
    } else {
        RideStatusScreen(
            rideId = rideId,
            pickup = pickup,
            dropoff = dropoff,
            agreedFare = agreedFare,
            onStatusMessage = onStatusMessage,
            role = role,
            onNavigateBack = onNavigateBack,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveRideStatusTablet(
    rideId: String,
    pickup: String,
    dropoff: String,
    agreedFare: String,
    onStatusMessage: (String) -> Unit,
    role: SessionRole,
    onNavigateBack: () -> Unit,
    modifier: Modifier,
) {
    val viewModel: RideStatusViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val shareTripTitle = stringResource(R.string.share_trip_title)
    var showCancelWarningDialog by remember { mutableStateOf(false) }

    val requestedMsg = stringResource(R.string.banner_ride_requested)
    val acceptedMsg = stringResource(R.string.banner_ride_accepted)
    val inProgressMsg = stringResource(R.string.banner_ride_in_progress)
    val completedMsg = stringResource(R.string.banner_ride_completed)
    val cancelledMsg = stringResource(R.string.ride_status_cancelled_title)

    BackHandler(enabled = uiState.currentStatus == RideStatus.Requested) {
        showCancelWarningDialog = true
    }

    LaunchedEffect(rideId, pickup, dropoff, agreedFare) {
        viewModel.initializeRide(
            rideId = rideId,
            pickup = pickup,
            dropoff = dropoff,
            agreedFare = agreedFare,
        )
    }

    LaunchedEffect(uiState.currentStatus) {
        when (uiState.currentStatus) {
            RideStatus.Requested -> onStatusMessage(requestedMsg)
            RideStatus.Accepted -> onStatusMessage(acceptedMsg)
            RideStatus.InProgress -> onStatusMessage(inProgressMsg)
            RideStatus.Completed -> onStatusMessage(completedMsg)
            RideStatus.Cancelled -> {
                onStatusMessage(cancelledMsg)
                onNavigateBack()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.ride_status_title)) },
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
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RideDetailsTabletCard(uiState = uiState)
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
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RideStatusStepper(currentStatus = uiState.currentStatus)
                StatusMessage(currentStatus = uiState.currentStatus)

                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                )

                RideStatusActionSection(
                    uiState = uiState,
                    role = role,
                    onAcceptRide = viewModel::acceptRide,
                    onStartRide = viewModel::startRide,
                    onCompleteRide = viewModel::completeRide,
                    onCancelRide = {
                        viewModel.cancelRide()
                    },
                )

                StatusActions(
                    context = context,
                    viewModel = viewModel,
                    shareTripTitle = shareTripTitle,
                )
            }
        }
    }

    if (showCancelWarningDialog) {
        CancelRideRequestDialog(
            onConfirm = {
                showCancelWarningDialog = false
                viewModel.cancelRide()
            },
            onDismiss = { showCancelWarningDialog = false },
        )
    }
}

@Composable
private fun RideDetailsTabletCard(uiState: RideStatusState) {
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
            RideDetailsRows(
                pickup = uiState.pickup,
                dropoff = uiState.dropoff,
                agreedFare = uiState.agreedFare,
                showDividers = true,
            )
            HorizontalDivider(modifier = Modifier.fillMaxWidth())
            DriverInfoCard(
                driverName = uiState.driverName,
                driverRating = uiState.driverRating,
                vehicleInfo = uiState.vehicleInfo,
            )
        }
    }
}

@Preview(showBackground = true, name = "Adaptive Ride Status - Phone")
@Composable
fun AdaptiveRideStatusPhonePreview() {
    FarePayTheme {
        AdaptiveRideStatusScreen(
            pickup = "123 Main St",
            dropoff = "456 Oak Ave",
            agreedFare = "15.00",
        )
    }
}

@Preview(
    showBackground = true,
    name = "Adaptive Ride Status - Tablet",
    widthDp = 840,
    heightDp = 600,
)
@Composable
fun AdaptiveRideStatusTabletPreview() {
    FarePayTheme {
        AdaptiveRideStatusScreen(
            pickup = "123 Main St",
            dropoff = "456 Oak Ave",
            agreedFare = "15.00",
        )
    }
}
