package com.combustiblelemonlabs.farepay.navigation

import kotlinx.serialization.Serializable

@Serializable
object RoleSelectionRoute

@Serializable
object DriverDashboardRoute

@Serializable
object RideRequestRoute

@Serializable
data class FareNegotiationRoute(
    val pickup: String = "",
    val dropoff: String = "",
    val proposedFare: String = "",
    val rideId: String = ""
)

@Serializable
data class RideStatusRoute(
    val pickup: String = "",
    val dropoff: String = "",
    val agreedFare: String = "",
    val rideId: String = "",
)

@Serializable
object RideHistoryRoute
