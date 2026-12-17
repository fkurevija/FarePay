package com.combustiblelemonlabs.farepay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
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
import com.combustiblelemonlabs.farepay.viewmodel.SessionRoleViewModel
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

@Composable
fun FarePayNavHost() {
    val navController = rememberNavController()
    var bannerMessage by remember { mutableStateOf<String?>(null) }
    val sessionRoleViewModel: SessionRoleViewModel = hiltViewModel()
    val sessionRole by sessionRoleViewModel.role.collectAsState()

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = RoleSelectionRoute,
            ) {
                composable<RoleSelectionRoute> {
                    AdaptiveRoleSelectionScreen(
                        onRoleEntered = { role ->
                            navController.navigate(
                                when (role) {
                                    SessionRole.RIDER -> RideRequestRoute
                                    SessionRole.DRIVER -> DriverDashboardRoute
                                },
                            ) {
                                popUpTo(RoleSelectionRoute) { inclusive = false }
                            }
                        },
                        onTripHistorySelected = {
                            navController.navigate(RideHistoryRoute)
                        },
                    )
                }

                composable<DriverDashboardRoute> {
                    AdaptiveDriverDashboardScreen(
                        onRideSelected = { route ->
                            navController.navigate(route)
                        },
                    )
                }

                composable<RideRequestRoute> {
                    AdaptiveRideRequestScreen(
                        onRideRequested = { route ->
                            navController.navigate(route)
                        },
                    )
                }

                composable<FareNegotiationRoute> { backStackEntry ->
                    val route = backStackEntry.toRoute<FareNegotiationRoute>()
                    AdaptiveFareNegotiationScreen(
                        fareNegotiationRoute = route,
                        onMatched = { agreedFare ->
                            navController.navigate(
                                RideStatusRoute(
                                    pickup = route.pickup,
                                    dropoff = route.dropoff,
                                    agreedFare = agreedFare,
                                    rideId = route.rideId,
                                )
                            )
                        },
                        onStatusMessage = { bannerMessage = it },
                        onNavigateBack = {
                            navController.popBackStack()
                            navController.popBackStack()
                        },
                    )
                }

                composable<RideStatusRoute> { backStackEntry ->
                    val route = backStackEntry.toRoute<RideStatusRoute>()
                    AdaptiveRideStatusScreen(
                        pickup = route.pickup,
                        dropoff = route.dropoff,
                        agreedFare = route.agreedFare,
                        rideId = route.rideId,
                        onStatusMessage = { bannerMessage = it },
                        role = sessionRole ?: SessionRole.RIDER,
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                    )
                }

                composable<RideHistoryRoute> {
                    RideHistoryScreen()
                }
            }

            StatusNotificationBanner(
                message = bannerMessage,
                onDismiss = { bannerMessage = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
            )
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
