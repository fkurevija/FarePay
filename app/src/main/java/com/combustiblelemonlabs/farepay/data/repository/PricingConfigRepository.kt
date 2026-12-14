package com.combustiblelemonlabs.farepay.data.repository

import android.util.Log
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for fetching and caching dynamic pricing configurations from Firebase Remote Config.
 */
@Singleton
class PricingConfigRepository @Inject constructor() {

    private companion object {
        const val TAG = "PricingConfigRepo"
        const val KEY_TAXI_BASE_FARE = "taxi_base_fare"
        const val KEY_TAXI_PER_MILE_RATE = "taxi_per_mile_rate"
        private const val DEFAULT_BASE_FARE = 3.50
        private const val DEFAULT_PER_MILE_RATE = 2.25
    }

    private val remoteConfig: FirebaseRemoteConfig? = try {
        FirebaseRemoteConfig.getInstance().apply {
            val configSettings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(3600)
                .build()
            setConfigSettingsAsync(configSettings)
            setDefaultsAsync(
                mapOf(
                    KEY_TAXI_BASE_FARE to DEFAULT_BASE_FARE,
                    KEY_TAXI_PER_MILE_RATE to DEFAULT_PER_MILE_RATE,
                )
            )
        }
    } catch (e: Exception) {
        Log.w(TAG, "FirebaseRemoteConfig initialization failed (e.g. in unit tests)", e)
        null
    }

    init {
        fetchConfig()
    }

    fun fetchConfig() {
        try {
            remoteConfig?.fetchAndActivate()
                ?.addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Log.d(TAG, "Remote config fetched and activated successfully.")
                    } else {
                        Log.w(TAG, "Remote config fetch failed.", task.exception)
                    }
                }
        } catch (_: Exception) {
            // Ignored in unit test environments without Firebase app initialized
        }
    }

    fun getBaseFare(): Double {
        return try {
            remoteConfig?.getDouble(KEY_TAXI_BASE_FARE)?.let { if (it > 0.0) it else DEFAULT_BASE_FARE } ?: DEFAULT_BASE_FARE
        } catch (_: Exception) {
            DEFAULT_BASE_FARE
        }
    }

    fun getPerMileRate(): Double {
        return try {
            remoteConfig?.getDouble(KEY_TAXI_PER_MILE_RATE)?.let { if (it > 0.0) it else DEFAULT_PER_MILE_RATE } ?: DEFAULT_PER_MILE_RATE
        } catch (_: Exception) {
            DEFAULT_PER_MILE_RATE
        }
    }
}
