package com.combustiblelemonlabs.farepay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.combustiblelemonlabs.farepay.navigation.DriverDashboardRoute
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.navigation.RideHistoryRoute
import com.combustiblelemonlabs.farepay.navigation.RideRequestRoute
import com.combustiblelemonlabs.farepay.navigation.RideStatusRoute
import com.combustiblelemonlabs.farepay.navigation.RoleSelectionRoute
import com.combustiblelemonlabs.farepay.screens.AdaptiveDriverDashboardScreen
import com.combustiblelemonlabs.farepay.screens.AdaptiveFareNegotiationScreen
import com.combustiblelemonlabs.farepay.screens.AdaptiveRideRequestScreen
import com.combustiblelemonlabs.farepay.screens.AdaptiveRideStatusScreen
import com.combustiblelemonlabs.farepay.screens.AdaptiveRoleSelectionScreen
import com.combustiblelemonlabs.farepay.screens.RideHistoryScreen
import com.combustiblelemonlabs.farepay.ui.components.StatusNotificationBanner
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.FareNegotiationViewModel
import com.combustiblelemonlabs.farepay.viewmodel.NegotiationStatus
import com.combustiblelemonlabs.farepay.viewmodel.RideStatus
import com.combustiblelemonlabs.farepay.viewmodel.RideStatusViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FarePayTheme {
                FarePayNavHost()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarePayNavHost() {
    val navController = rememberNavController()

    class BannerHolder(var message: String? = null)

    val bannerHolder = remember { BannerHolder() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(text = stringResource(R.string.app_name))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            StatusNotificationBanner(
                message = bannerHolder.message,
                onDismiss = { bannerHolder.message = null },
            )
            NavHost(
                navController = navController,
                startDestination = RoleSelectionRoute,
            ) {
                composable<RoleSelectionRoute> {
                    AdaptiveRoleSelectionScreen(
                        onRiderSelected = { navController.navigate(RideRequestRoute) },
                        onDriverSelected = { navController.navigate(DriverDashboardRoute) },
                        onTripHistorySelected = { navController.navigate(RideHistoryRoute) },
                    )
                }

                composable<DriverDashboardRoute> {
                    AdaptiveDriverDashboardScreen(
                        onRideSelected = { route ->
                            navController.navigate(route)
                        }
                    )
                }

            composable<RideRequestRoute> {
                AdaptiveRideRequestScreen(
                    onRideRequested = { route ->
                        navController.navigate(route)
                    }
                )
            }

            composable<FareNegotiationRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<FareNegotiationRoute>()
                val viewModel: FareNegotiationViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsState()

                LaunchedEffect(uiState.negotiationStatus) {
                    when (uiState.negotiationStatus) {
                        NegotiationStatus.Accepted -> {
                            bannerHolder.message = "Fare accepted. Waiting for driver confirmation."
                        }

                        NegotiationStatus.Rejected -> {
                            bannerHolder.message = "Counter offer submitted."
                        }

                        NegotiationStatus.Matched -> {
                            bannerHolder.message = "Ride matched! Your driver is on the way."
                        }

                        NegotiationStatus.Pending -> {
                            // No banner for pending state
                        }
                    }
                }

                AdaptiveFareNegotiationScreen(
                    fareNegotiationRoute = route,
                    onMatched = {
                        navController.navigate(
                            RideStatusRoute(
                                pickup = route.pickup,
                                dropoff = route.dropoff,
                                agreedFare = route.proposedFare,
                                rideId = route.rideId,
                            )
                        )
                    }
                )
            }

            composable<RideStatusRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<RideStatusRoute>()
                val viewModel: RideStatusViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsState()

                LaunchedEffect(uiState.currentStatus) {
                    when (uiState.currentStatus) {
                        RideStatus.Accepted -> {
                            bannerHolder.message = "Driver accepted your ride."
                        }

                        RideStatus.InProgress -> {
                            bannerHolder.message =
                                "Ride in progress. Your driver has picked you up."
                        }

                        RideStatus.Completed -> {
                            bannerHolder.message =
                                "Ride completed. Thank you for riding with FarePay."
                        }

                        RideStatus.Requested -> {
                            bannerHolder.message = "Ride requested. Waiting for a driver to accept."
                        }
                    }
                }

                AdaptiveRideStatusScreen(
                    pickup = route.pickup,
                    dropoff = route.dropoff,
                    agreedFare = route.agreedFare,
                    rideId = route.rideId,
                )
            }

                composable<RideHistoryRoute> {
                    RideHistoryScreen()
                }
        }
    }
}
}

@Preview(showBackground = true, name = "Main Activity Preview - Phone")
@Composable
fun MainActivityPreviewPhone() {
    FarePayTheme {
        FarePayNavHost()
    }
}

@Preview(showBackground = true, name = "Main Activity Preview - Tablet")
@Composable
fun MainActivityPreviewTablet() {
    FarePayTheme {
        FarePayNavHost()
    }
}
