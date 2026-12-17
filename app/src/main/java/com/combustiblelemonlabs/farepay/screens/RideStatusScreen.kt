package com.combustiblelemonlabs.farepay.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.domain.model.MarketRateSummary
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.RideStatus
import com.combustiblelemonlabs.farepay.viewmodel.RideStatusState
import com.combustiblelemonlabs.farepay.viewmodel.RideStatusViewModel
import java.util.Locale

fun shareTripDetails(
    context: Context,
    details: String,
    shareTripTitle: String,
) {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, shareTripTitle)
        putExtra(Intent.EXTRA_TEXT, details)
    }
    context.startActivity(
        Intent.createChooser(sendIntent, shareTripTitle)
    )
}

fun sendSosBroadcast(
    context: Context,
    details: String,
) {
    context.sendBroadcast(
        Intent("com.combustiblelemonlabs.farepay.SOS_ALERT").apply {
            setPackage(context.packageName)
            putExtra("tripDetails", details)
        }
    )
}

@Composable
fun StatusActions(
    context: Context,
    viewModel: RideStatusViewModel,
    shareTripTitle: String,
) {
    var showSosDialog by remember { mutableStateOf(false) }

    SafetyControlsRow(
        onShareTrip = {
            shareTripDetails(
                context = context,
                details = viewModel.getTripDetailsForSharing(),
                shareTripTitle = shareTripTitle,
            )
        },
        onSosClick = { showSosDialog = true },
    )

    if (showSosDialog) {
        SosConfirmationDialog(
            onConfirm = {
                showSosDialog = false
                sendSosBroadcast(
                    context = context,
                    details = viewModel.getTripDetailsForSharing(),
                )
            },
            onDismiss = { showSosDialog = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideStatusScreen(
    modifier: Modifier = Modifier,
    rideId: String = "",
    pickup: String = "",
    dropoff: String = "",
    agreedFare: String = "",
    onStatusMessage: (String) -> Unit = {},
    role: SessionRole = SessionRole.RIDER,
    onNavigateBack: () -> Unit = {},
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
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(text = stringResource(R.string.ride_status_title))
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
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RideStatusStepper(currentStatus = uiState.currentStatus)

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
            ) {
                RideDetailsRows(
                    pickup = uiState.pickup,
                    dropoff = uiState.dropoff,
                    agreedFare = uiState.agreedFare,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                )
            }

            if (uiState.marketRateSummary != null) {
                MarketRateSummaryBadge(summary = uiState.marketRateSummary!!)
            }

            StatusMessage(currentStatus = uiState.currentStatus)

            DriverInfoCard(
                driverName = uiState.driverName,
                driverRating = uiState.driverRating,
                vehicleInfo = uiState.vehicleInfo,
            )

            RideStatusActionSection(
                uiState = uiState,
                role = role,
                onAcceptRide = viewModel::acceptRide,
                onStartRide = viewModel::startRide,
                onCompleteRide = viewModel::completeRide,
                onCancelRide = viewModel::cancelRide,
                onStartEditFare = viewModel::startEditingFare,
            )

            StatusActions(
                context = context,
                viewModel = viewModel,
                shareTripTitle = shareTripTitle,
            )
        }

        if (uiState.isEditingFare) {
            EditFareDialog(
                editableFare = uiState.editableFare,
                marketRateSummary = uiState.marketRateSummary,
                onFareChange = viewModel::updateEditableFare,
                onAdjustDelta = viewModel::adjustEditableFare,
                onAdjustPercent = viewModel::adjustEditableFarePercent,
                onApplyMarketRate = viewModel::applyMarketRateToEditableFare,
                onSave = viewModel::saveEditedFare,
                onDismiss = viewModel::cancelEditingFare,
            )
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
}

@Composable
fun CancelRideRequestDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Cancel Ride Request?") },
        text = { Text(text = "Going back will cancel your pending ride request.") },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(text = "Cancel Ride")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Keep Waiting")
            }
        },
    )
}

@Composable
fun EditFareDialog(
    editableFare: String,
    marketRateSummary: MarketRateSummary?,
    onFareChange: (String) -> Unit,
    onAdjustDelta: (Double) -> Unit,
    onAdjustPercent: (Int) -> Unit,
    onApplyMarketRate: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Edit Proposed Fare") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Adjust your offered fare rate to attract drivers.",
                    style = MaterialTheme.typography.bodyMedium,
                )

                TextField(
                    value = editableFare,
                    onValueChange = onFareChange,
                    label = { Text(text = "New Proposed Fare ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onAdjustDelta(2.0) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = "+$2")
                    }
                    OutlinedButton(
                        onClick = { onAdjustDelta(5.0) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = "+$5")
                    }
                    OutlinedButton(
                        onClick = { onAdjustPercent(10) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = "+10%")
                    }
                }

                if (marketRateSummary != null) {
                    OutlinedButton(
                        onClick = onApplyMarketRate,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = "Use Market Avg ($%.2f)".format(Locale.US, marketRateSummary.averageFare))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onSave) {
                Text(text = "Save Fare")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        },
    )
}

@Composable
fun RideDetailsRows(
    pickup: String,
    dropoff: String,
    agreedFare: String,
    modifier: Modifier = Modifier,
    showDividers: Boolean = false,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RideDetailRow(
            icon = Icons.Default.Route,
            iconContentDesc = stringResource(R.string.ride_status_pickup_content_desc),
            label = stringResource(R.string.ride_status_pickup_label),
            value = pickup,
        )
        if (showDividers) HorizontalDivider(modifier = Modifier.fillMaxWidth())
        RideDetailRow(
            icon = Icons.Default.Route,
            iconContentDesc = stringResource(R.string.ride_status_dropoff_content_desc),
            label = stringResource(R.string.ride_status_dropoff_label),
            value = dropoff,
        )
        if (showDividers) HorizontalDivider(modifier = Modifier.fillMaxWidth())
        RideDetailRow(
            icon = Icons.Default.CheckCircle,
            iconContentDesc = stringResource(R.string.ride_status_fare_content_desc),
            label = stringResource(R.string.ride_status_fare_label),
            value = agreedFare,
            highlightValue = true,
        )
    }
}

@Composable
private fun RideDetailRow(
    icon: ImageVector,
    iconContentDesc: String,
    label: String,
    value: String,
    highlightValue: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = iconContentDesc,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (highlightValue) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                ),
            )
        }
    }
}

@Composable
fun DriverInfoCard(
    driverName: String,
    driverRating: Float,
    vehicleInfo: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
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

@Composable
fun RideStatusActionSection(
    uiState: RideStatusState,
    role: SessionRole,
    onAcceptRide: () -> Unit,
    onStartRide: () -> Unit,
    onCompleteRide: () -> Unit,
    onCancelRide: () -> Unit,
    onStartEditFare: () -> Unit = {},
) {
    if (uiState.error != null) {
        Text(
            text = uiState.error,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    when (uiState.currentStatus) {
        RideStatus.Requested -> {
            if (role == SessionRole.DRIVER) {
                Button(
                    onClick = onAcceptRide,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.ride_status_accept_button))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onStartEditFare,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = "Edit Proposed Fare")
                    }
                    FilledTonalButton(
                        onClick = onCancelRide,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.ride_status_cancel_button))
                    }
                }
            }
        }

        RideStatus.Accepted -> {
            if (role == SessionRole.DRIVER) {
                Button(
                    onClick = onStartRide,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.ride_status_start_ride_button))
                }
            } else {
                FilledTonalButton(
                    onClick = onCancelRide,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.ride_status_cancel_button))
                }
            }
        }

        RideStatus.InProgress -> {
            if (role == SessionRole.DRIVER) {
                Button(
                    onClick = onCompleteRide,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.ride_status_complete_ride_button))
                }
            } else {
                Text(
                    text = stringResource(R.string.ride_status_driver_en_route),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        RideStatus.Completed -> Unit

        RideStatus.Cancelled -> {
            Text(
                text = stringResource(R.string.ride_status_cancelled_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SafetyControlsRow(
    onShareTrip: () -> Unit,
    onSosClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalButton(
            onClick = onShareTrip,
            modifier = Modifier.weight(1f),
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

        ElevatedButton(
            onClick = onSosClick,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.elevatedButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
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

@Composable
fun SosConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.sos_dialog_title))
        },
        text = {
            Text(text = stringResource(R.string.sos_dialog_message))
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(text = stringResource(R.string.sos_confirm_button))
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(text = stringResource(R.string.sos_cancel_button))
            }
        },
    )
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
    val completedText = stringResource(R.string.ride_status_step_completed)
    val currentText = stringResource(R.string.ride_status_step_current)
    val upcomingText = stringResource(R.string.ride_status_step_upcoming)

    Box(modifier = modifier.fillMaxWidth()) {
        // Connecting line behind the circles, at the circle's vertical center.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 15.dp)
                .height(2.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            statuses.forEachIndexed { index, (status, label) ->
                val isActive = status == currentStatus
                val isCompleted = currentStatus != RideStatus.Cancelled && status.ordinal <= currentStatus.ordinal
                val stepStateDesc = when {
                    isActive -> currentText
                    isCompleted -> completedText
                    else -> upcomingText
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {
                            stateDescription = stepStateDesc
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .align(Alignment.CenterHorizontally)
                            .background(MaterialTheme.colorScheme.surface, CircleShape),
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.Center),
                            )
                        } else {
                            Text(
                                text = (index + 1).toString(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }

                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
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
    val icon: ImageVector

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
        RideStatus.Completed -> {
            title = stringResource(R.string.ride_status_completed_title)
            subtitle = stringResource(R.string.ride_status_completed_subtitle)
            icon = Icons.Default.CheckCircle
        }
        RideStatus.InProgress -> {
            title = stringResource(R.string.ride_status_in_progress_title)
            subtitle = stringResource(R.string.ride_status_in_progress_subtitle)
            icon = Icons.Default.DirectionsCar
        }
        RideStatus.Cancelled -> {
            title = stringResource(R.string.ride_status_cancelled_title)
            subtitle = stringResource(R.string.ride_status_cancelled_subtitle)
            icon = Icons.Default.Warning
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
            textAlign = TextAlign.Center,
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
            agreedFare = "15.00",
        )
    }
}
