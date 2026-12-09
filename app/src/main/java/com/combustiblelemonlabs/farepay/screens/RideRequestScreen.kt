package com.combustiblelemonlabs.farepay.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.RideRequestState
import com.combustiblelemonlabs.farepay.viewmodel.RideRequestViewModel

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
