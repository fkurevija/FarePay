package com.combustiblelemonlabs.farepay.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.FareNegotiationViewModel
import com.combustiblelemonlabs.farepay.viewmodel.NegotiationStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FareNegotiationScreen(
    fareNegotiationRoute: FareNegotiationRoute,
    onMatched: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val viewModel: FareNegotiationViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    var counterOfferText by remember { mutableStateOf("") }

    LaunchedEffect(fareNegotiationRoute) {
        viewModel.updateRideDetails(
            pickup = fareNegotiationRoute.pickup,
            dropoff = fareNegotiationRoute.dropoff,
            proposedFare = fareNegotiationRoute.proposedFare
        )
    }

    LaunchedEffect(uiState.negotiationStatus) {
        if (uiState.negotiationStatus == NegotiationStatus.Matched) {
            onMatched()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(text = stringResource(R.string.fare_negotiation_title))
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
            Text(
                text = stringResource(R.string.fare_negotiation_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 16.dp),
            )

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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.fare_negotiation_pickup_label),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(0.3f),
                        )
                        Text(
                            text = uiState.pickup,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            ),
                            modifier = Modifier.weight(0.7f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.fare_negotiation_dropoff_label),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(0.3f),
                        )
                        Text(
                            text = uiState.dropoff,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                ),
                            modifier = Modifier.weight(0.7f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.fare_negotiation_proposed_fare_label),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(0.3f),
                        )
                        Text(
                            text = uiState.proposedFare,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                ),
                            modifier = Modifier.weight(0.7f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        )
                    }
                }
            }

            TextField(
                value = counterOfferText,
                onValueChange = { newValue ->
                    counterOfferText = newValue
                    viewModel.updateCounterOffer(newValue)
                },
                label = { Text(text = stringResource(R.string.fare_negotiation_counter_offer_label)) },
                placeholder = { Text(text = stringResource(R.string.fare_negotiation_counter_offer_placeholder)) },
                keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.AttachMoney,
                        contentDescription = null,
                    )
                },
                singleLine = true,
            )

            when (uiState.negotiationStatus) {
                NegotiationStatus.Pending -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = { viewModel.acceptFare() },
                            enabled = !uiState.isLoading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(R.string.fare_negotiation_accept_button))
                        }

                        Button(
                            onClick = { viewModel.submitCounterOffer() },
                            enabled = counterOfferText.isNotBlank() && !uiState.isLoading,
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
                            onClick = { viewModel.resetNegotiation() },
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
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Fare Negotiation Preview - Pending")
@Composable
fun FareNegotiationPendingPreview() {
    FarePayTheme {
        FareNegotiationScreen(
            fareNegotiationRoute = FareNegotiationRoute(
                pickup = "123 Main St",
                dropoff = "456 Oak Ave",
                proposedFare = "$15.00"
            )
        )
    }
}
