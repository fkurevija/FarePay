package com.combustiblelemonlabs.farepay.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.ui.utils.isTabletSize
import com.combustiblelemonlabs.farepay.viewmodel.RideStatus
import com.combustiblelemonlabs.farepay.viewmodel.RideStatusViewModel

@Composable
fun AdaptiveRideStatusScreen(
    modifier: Modifier = Modifier,
    rideId: String = "",
    pickup: String = "",
    dropoff: String = "",
    agreedFare: String = "",
) {
    val viewModel: RideStatusViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val isTablet = isTabletSize()
    val context = LocalContext.current
    val shareTripTitle = stringResource(R.string.share_trip_title)

    LaunchedEffect(rideId, pickup, dropoff, agreedFare) {
        viewModel.initializeRide(
            rideId = rideId,
            pickup = pickup,
            dropoff = dropoff,
            agreedFare = agreedFare,
        )
    }

    /** Shares trip details via the system share intent. */
    fun onShareTrip() {
        val details = viewModel.getTripDetailsForSharing()
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, shareTripTitle)
            putExtra(Intent.EXTRA_TEXT, details)
        }
        context.startActivity(
            Intent.createChooser(
                sendIntent,
                shareTripTitle,
            )
        )
    }

    /** Simulates triggering an emergency SOS alert. */
    fun triggerSosAlert() {
        val details = viewModel.getTripDetailsForSharing()
        context.sendBroadcast(Intent("com.combustiblelemonlabs.farepay.SOS_ALERT").apply {
            putExtra("tripDetails", details)
        })
    }

    if (isTablet) {
        AdaptiveRideStatusTablet(
            uiState = uiState,
            viewModel = viewModel,
            modifier = modifier,
            onShareTrip = ::onShareTrip,
            triggerSosAlert = ::triggerSosAlert,
        )
    } else {
        RideStatusScreen(
            rideId = rideId,
            pickup = pickup,
            dropoff = dropoff,
            agreedFare = agreedFare,
            modifier = modifier,
        )
    }
}

@Composable
private fun AdaptiveRideStatusTablet(
    uiState: com.combustiblelemonlabs.farepay.viewmodel.RideStatusState,
    viewModel: RideStatusViewModel,
    modifier: Modifier,
    onShareTrip: () -> Unit,
    triggerSosAlert: () -> Unit,
) {
    var showSosDialog by remember { mutableStateOf(false) }

    androidx.compose.material3.Scaffold(
        modifier = modifier,
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Left pane: Ride Details
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RideDetailsCard(
                    pickup = uiState.pickup,
                    dropoff = uiState.dropoff,
                    agreedFare = uiState.agreedFare,
                    driverName = uiState.driverName,
                    driverRating = uiState.driverRating,
                    vehicleInfo = uiState.vehicleInfo,
                )
            }

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
            )

            // Right pane: Status Stepper and Action Buttons
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RideStatusStepper(currentStatus = uiState.currentStatus)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val title: String
                    val subtitle: String
                    val icon: Any

                    when (uiState.currentStatus) {
                        RideStatus.Requested -> {
                            title = stringResource(R.string.ride_status_requested_title)
                            subtitle = stringResource(R.string.ride_status_requested_subtitle)
                            icon = Icons.Default.Route
                        }
                        RideStatus.Accepted -> {
                            title = stringResource(R.string.ride_status_accepted_title)
                            subtitle = stringResource(R.string.ride_status_accepted_subtitle)
                            icon = Icons.Default.CheckCircle
                        }
                        RideStatus.InProgress -> {
                            title = stringResource(R.string.ride_status_in_progress_title)
                            subtitle = stringResource(R.string.ride_status_in_progress_subtitle)
                            icon = Icons.Default.DirectionsCar
                        }
                        RideStatus.Completed -> {
                            title = stringResource(R.string.ride_status_completed_title)
                            subtitle = stringResource(R.string.ride_status_completed_subtitle)
                            icon = Icons.Default.CheckCircle
                        }
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )

                // Status-specific Action Button
                when (uiState.currentStatus) {
                    RideStatus.Requested -> {
                        Button(
                            onClick = { viewModel.acceptRide() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(R.string.ride_status_accept_button))
                        }
                    }

                    RideStatus.Accepted -> {
                        Button(
                            onClick = { viewModel.startRide() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(R.string.ride_status_start_ride_button))
                        }
                    }

                    RideStatus.InProgress -> {
                        Button(
                            onClick = { viewModel.completeRide() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(R.string.ride_status_complete_ride_button))
                        }
                    }

                    RideStatus.Completed -> {
                        // No action button for completed state
                    }
                }

                // Safety / Share Trip Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = { onShareTrip() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.share_trip_content_desc),
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 4.dp),
                            )
                            Text(text = stringResource(R.string.share_trip_button))
                        }
                    }

                    ElevatedButton(
                        onClick = { showSosDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = stringResource(R.string.sos_content_desc),
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 4.dp),
                            )
                            Text(text = stringResource(R.string.sos_button))
                        }
                    }
                }

                // SOS Confirmation Dialog
                if (showSosDialog) {
                    AlertDialog(
                        onDismissRequest = { showSosDialog = false },
                        title = {
                            Text(text = stringResource(R.string.sos_dialog_title))
                        },
                        text = {
                            Text(text = stringResource(R.string.sos_dialog_message))
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showSosDialog = false
                                    triggerSosAlert()
                                },
                            ) {
                                Text(text = stringResource(R.string.sos_confirm_button))
                            }
                        },
                        dismissButton = {
                            Button(
                                onClick = { showSosDialog = false },
                            ) {
                                Text(text = stringResource(R.string.sos_cancel_button))
                            }
                        },
                    )
                }
            }
        }
    }
}

/**
 * Ride details card shown in the left pane for tablets.
 */
@Composable
private fun RideDetailsCard(
    pickup: String,
    dropoff: String,
    agreedFare: String,
    driverName: String,
    driverRating: Float,
    vehicleInfo: String,
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.ride_status_title),
                style = MaterialTheme.typography.titleLarge,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Route,
                    contentDescription = stringResource(R.string.ride_status_pickup_content_desc),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.ride_status_pickup_label),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = pickup,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        ),
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.fillMaxWidth())

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Route,
                    contentDescription = stringResource(R.string.ride_status_dropoff_content_desc),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.ride_status_dropoff_label),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = dropoff,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        ),
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.fillMaxWidth())

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = stringResource(R.string.ride_status_fare_content_desc),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.ride_status_fare_label),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = agreedFare,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.fillMaxWidth())

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = stringResource(R.string.ride_status_driver_content_desc),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column {
                    Text(
                        text = driverName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "$driverRating ★",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (vehicleInfo.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = stringResource(R.string.ride_status_vehicle_content_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = vehicleInfo,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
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
            agreedFare = "$15.00",

        )
    }
}

@Preview(showBackground = true, name = "Adaptive Ride Status - Tablet")
@Composable
fun AdaptiveRideStatusTabletPreview() {
    FarePayTheme {
        AdaptiveRideStatusScreen(
            pickup = "123 Main St",
            dropoff = "456 Oak Ave",
            agreedFare = "$15.00",

        )
    }
}
