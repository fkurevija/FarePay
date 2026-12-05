package com.combustiblelemonlabs.farepay.navigation

import kotlinx.serialization.Serializable

@Serializable
object RoleSelectionRoute

@Serializable
object RideRequestRoute

@Serializable
data class FareNegotiationRoute(
    val pickup: String = "",
    val dropoff: String = "",
    val proposedFare: String = ""
)

@Serializable
data class RideStatusRoute(
    val pickup: String = "",
    val dropoff: String = "",
    val agreedFare: String = "",
    val driverName: String = "Driver",
    val driverRating: Float = 4.8f,
    val vehicleInfo: String = "",
)
