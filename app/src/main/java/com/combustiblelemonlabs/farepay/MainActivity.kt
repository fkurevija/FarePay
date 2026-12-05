package com.combustiblelemonlabs.farepay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import dagger.hilt.android.AndroidEntryPoint
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.combustiblelemonlabs.farepay.navigation.FareNegotiationRoute
import com.combustiblelemonlabs.farepay.navigation.RideRequestRoute
import com.combustiblelemonlabs.farepay.navigation.RideStatusRoute
import com.combustiblelemonlabs.farepay.navigation.RoleSelectionRoute
import com.combustiblelemonlabs.farepay.screens.AdaptiveRideStatusScreen
import com.combustiblelemonlabs.farepay.screens.FareNegotiationScreen
import com.combustiblelemonlabs.farepay.screens.RoleSelectionScreen
import com.combustiblelemonlabs.farepay.screens.RideRequestScreen
import com.combustiblelemonlabs.farepay.ui.theme.FarePayTheme
import com.combustiblelemonlabs.farepay.viewmodel.RideRequestViewModel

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
        NavHost(
            navController = navController,
            startDestination = RoleSelectionRoute,
        ) {
            composable<RoleSelectionRoute> {
                RoleSelectionScreen(
                    onRiderSelected = { navController.navigate(RideRequestRoute) },
                    onDriverSelected = { navController.navigate(FareNegotiationRoute) },
                )
            }

            composable<RideRequestRoute> {
                RideRequestScreen(
                    onRideRequested = { route ->
                        navController.navigate(route)
                    }
                )
            }

            composable<FareNegotiationRoute> { backStackEntry ->
                val args = backStackEntry.arguments
                val route = FareNegotiationRoute(
                    pickup = args?.getString("pickup") ?: "",
                    dropoff = args?.getString("dropoff") ?: "",
                    proposedFare = args?.getString("proposedFare") ?: ""
                )
                FareNegotiationScreen(
                    fareNegotiationRoute = route,
                    onMatched = {
                        navController.navigate(
                            RideStatusRoute(
                                pickup = route.pickup,
                                dropoff = route.dropoff,
                                agreedFare = route.proposedFare,
                                driverName = "Driver Alex",
                                driverRating = 4.8f,
                                vehicleInfo = "Toyota Camry · ABC-1234",
                            )
                        )
                    }
                )
            }

            composable<RideStatusRoute> { backStackEntry ->
                val args = backStackEntry.arguments
                val route = RideStatusRoute(
                    pickup = args?.getString("pickup") ?: "",
                    dropoff = args?.getString("dropoff") ?: "",
                    agreedFare = args?.getString("agreedFare") ?: "",
                    driverName = args?.getString("driverName") ?: "Driver",
                    driverRating = args?.getFloat("driverRating") ?: 4.8f,
                    vehicleInfo = args?.getString("vehicleInfo") ?: "",
                )
                AdaptiveRideStatusScreen(
                    pickup = route.pickup,
                    dropoff = route.dropoff,
                    agreedFare = route.agreedFare,
                    driverName = route.driverName,
                    driverRating = route.driverRating,
                    vehicleInfo = route.vehicleInfo,
                )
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
