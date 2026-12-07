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
fun AdaptiveDriverDashboardScreen(
    onRideSelected: (FareNegotiationRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTablet = isTabletSize()

    if (isTablet) {
        AdaptiveDriverDashboardTablet(
            onRideSelected = onRideSelected,
            modifier = modifier,
        )
    } else {
        DriverDashboardScreen(
            onRideSelected = onRideSelected,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveDriverDashboardTablet(
    onRideSelected: (FareNegotiationRoute) -> Unit,
    modifier: Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.driver_dashboard_title)) },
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
            // Left Pane: Rides List
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                DriverDashboardScreen(
                    onRideSelected = onRideSelected,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            // Right Pane: Dashboard Info Card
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
                            text = stringResource(R.string.driver_dashboard_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Browse incoming ride requests from riders in your area. Select a request to review details and negotiate fares.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Adaptive Driver Dashboard - Phone")
@Composable
fun AdaptiveDriverDashboardPhonePreview() {
    FarePayTheme {
        AdaptiveDriverDashboardScreen(onRideSelected = {})
    }
}

@Preview(
    showBackground = true,
    name = "Adaptive Driver Dashboard - Tablet",
    widthDp = 840,
    heightDp = 600
)
@Composable
fun AdaptiveDriverDashboardTabletPreview() {
    FarePayTheme {
        AdaptiveDriverDashboardScreen(onRideSelected = {})
    }
}
