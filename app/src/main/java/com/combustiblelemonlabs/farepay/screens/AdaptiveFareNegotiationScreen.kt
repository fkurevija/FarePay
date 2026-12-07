package com.combustiblelemonlabs.farepay.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.combustiblelemonlabs.farepay.R
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.ui.utils.isTabletSize

@Composable
fun AdaptiveFareNegotiationScreen(
    fareNegotiationRoute: FareNegotiationRoute,
    modifier: Modifier = Modifier,
    onMatched: () -> Unit = {},
) {
    val isTablet = isTabletSize()

    if (isTablet) {
        AdaptiveFareNegotiationTablet(
            fareNegotiationRoute = fareNegotiationRoute,
            modifier = modifier,
            onMatched = onMatched,
        )
    } else {
        FareNegotiationScreen(
            fareNegotiationRoute = fareNegotiationRoute,
            modifier = modifier,
            onMatched = onMatched,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveFareNegotiationTablet(
    fareNegotiationRoute: FareNegotiationRoute,
    modifier: Modifier,
    onMatched: () -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.fare_negotiation_title)) },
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
            // Left Pane: Ride Details / Info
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
                            text = "Pickup: ${fareNegotiationRoute.pickup}",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "Dropoff: ${fareNegotiationRoute.dropoff}",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "Proposed Fare: $${fareNegotiationRoute.proposedFare}",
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

            // Right Pane: Negotiation Actions / Screen
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                FareNegotiationScreen(
                    fareNegotiationRoute = fareNegotiationRoute,
                    modifier = Modifier.fillMaxSize(),
                    onMatched = onMatched,
                )
            }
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
                rideId = "ride_1"
            )
        )
    }
}

@Preview(
    showBackground = true,
    name = "Adaptive Fare Negotiation - Tablet",
    widthDp = 840,
    heightDp = 600
)
@Composable
fun AdaptiveFareNegotiationTabletPreview() {
    FarePayTheme {
        AdaptiveFareNegotiationScreen(
            fareNegotiationRoute = FareNegotiationRoute(
                pickup = "123 Main St",
                dropoff = "456 Oak Ave",
                proposedFare = "15.00",
                rideId = "ride_1"
            )
        )
    }
}
