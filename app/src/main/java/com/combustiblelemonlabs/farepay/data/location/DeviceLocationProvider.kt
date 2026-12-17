package com.combustiblelemonlabs.farepay.data.location

import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class GeoCoordinates(val lat: Double, val lon: Double)

/**
 * Provides the current device's GPS coordinates using Android [LocationManager]
 * for runtime-localized map search biasing.
 */
@Singleton
class DeviceLocationProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    companion object {
        // Default fallback: Toronto, Ontario, Canada center
        const val DEFAULT_LAT = 43.6532
        const val DEFAULT_LON = -79.3832
    }

    fun getCurrentCoordinates(): GeoCoordinates {
        try {
            val hasFine = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasFine && !hasCoarse) {
                return GeoCoordinates(DEFAULT_LAT, DEFAULT_LON)
            }

            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return GeoCoordinates(DEFAULT_LAT, DEFAULT_LON)

            val providers = locationManager.getProviders(true)
            var bestLocation: Location? = null
            for (provider in providers) {
                val loc = locationManager.getLastKnownLocation(provider) ?: continue
                if (bestLocation == null || loc.accuracy < bestLocation.accuracy) {
                    bestLocation = loc
                }
            }

            return if (bestLocation != null) {
                GeoCoordinates(bestLocation.latitude, bestLocation.longitude)
            } else {
                GeoCoordinates(DEFAULT_LAT, DEFAULT_LON)
            }
        } catch (_: Exception) {
            return GeoCoordinates(DEFAULT_LAT, DEFAULT_LON)
        }
    }
}
