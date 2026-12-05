package com.combustiblelemonlabs.farepay.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.RideStatusViewModel
import com.combustiblelemonlabs.farepay.viewmodel.RideStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideStatusScreen(
    pickup: String = "",
    dropoff: String = "",
    agreedFare: String = "",
    driverName: String = "Driver",
    driverRating: Float = 4.8f,
    vehicleInfo: String = "",
    modifier: Modifier = Modifier,
) {
    val viewModel: RideStatusViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(pickup, dropoff, agreedFare, driverName, driverRating, vehicleInfo) {
        viewModel.initializeRide(
            pickup = pickup,
            dropoff = dropoff,
            agreedFare = agreedFare,
            driverName = driverName,
            driverRating = driverRating,
            vehicleInfo = vehicleInfo,
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(text = stringResource(R.string.ride_status_title))
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Status Stepper / Timeline
            RideStatusStepper(currentStatus = uiState.currentStatus)

            // Ride Details Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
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
                                text = uiState.pickup,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                ),
                            )
                        }
                    }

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
                                text = uiState.dropoff,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                ),
                            )
                        }
                    }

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
                                text = uiState.agreedFare,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                }
            }

            // Status Message
            StatusMessage(currentStatus = uiState.currentStatus)

            // Driver/Rider Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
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
                                text = uiState.driverName,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${uiState.driverRating.toString()} ★",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (uiState.vehicleInfo.isNotEmpty()) {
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
                                text = uiState.vehicleInfo,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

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
        }
    }
}

/**
 * Visual stepper showing the ride status progression.
 */
@Composable
fun RideStatusStepper(
    currentStatus: RideStatus,
    modifier: Modifier = Modifier,
) {
    val statuses = listOf(
        RideStatus.Requested to stringResource(R.string.ride_status_requested_label),
        RideStatus.Accepted to stringResource(R.string.ride_status_accepted_label),
        RideStatus.InProgress to stringResource(R.string.ride_status_in_progress_label),
        RideStatus.Completed to stringResource(R.string.ride_status_completed_label),
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        statuses.forEachIndexed { index, (status, label) ->
            val isActive = status == currentStatus
            val isCompleted = status.ordinal <= currentStatus.ordinal

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Connector line between steps
                if (index < statuses.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(24.dp)
                            .align(Alignment.CenterHorizontally),
                    ) {
                        // The Box itself draws as a colored rectangle
                    }
                }

                // Step indicator
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .align(Alignment.CenterHorizontally),
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp).align(Alignment.Center),
                        )
                    } else {
                        Text(
                            text = (index + 1).toString(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            ),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }

                // Step label
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isActive) androidx.compose.ui.text.font.FontWeight.Bold
                        else androidx.compose.ui.text.font.FontWeight.Normal,
                        color = if (isActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

/**
 * Displays status-specific message based on current ride status.
 */
@Composable
fun StatusMessage(
    currentStatus: RideStatus,
    modifier: Modifier = Modifier,
) {
    val title: String
    val subtitle: String
    val icon: Any

    when (currentStatus) {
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

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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
}

@Preview(showBackground = true, name = "Ride Status Preview - Requested")
@Composable
fun RideStatusRequestedPreview() {
    FarePayTheme {
        RideStatusScreen(
            pickup = "123 Main St",
            dropoff = "456 Oak Ave",
            agreedFare = "$15.00",
            driverName = "Driver Alex",
            driverRating = 4.8f,
            vehicleInfo = "Toyota Camry · ABC-1234",
        )
    }
}

@Preview(showBackground = true, name = "Ride Status Preview - Completed")
@Composable
fun RideStatusCompletedPreview() {
    FarePayTheme {
        RideStatusScreen(
            pickup = "123 Main St",
            dropoff = "456 Oak Ave",
            agreedFare = "$15.00",
            driverName = "Driver Alex",
            driverRating = 4.8f,
            vehicleInfo = "Toyota Camry · ABC-1234",
        )
    }
}
