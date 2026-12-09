package com.combustiblelemonlabs.farepay.data.repository

import android.util.Log
import com.combustiblelemonlabs.farepay.domain.repository.LocationAutocompleteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [LocationAutocompleteRepository] that queries the public
 * OpenStreetMap-powered Photon Geocoding API (`https://photon.komoot.io/api/`).
 */
@Singleton
class PhotonLocationAutocompleteRepository @Inject constructor() : LocationAutocompleteRepository {

    private companion object {
        const val TAG = "PhotonRepo"
        const val BASE_URL = "https://photon.komoot.io/api/"
        const val USER_AGENT = "FarePay-AndroidApp/1.0"
        const val CONNECT_TIMEOUT_MS = 5000
        const val READ_TIMEOUT_MS = 5000
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override suspend fun searchLocations(query: String): List<String> =
        withContext(Dispatchers.IO) {
            val trimmedQuery = query.trim()
            if (trimmedQuery.length < 2) {
                return@withContext emptyList()
            }

            try {
                val encodedQuery = URLEncoder.encode(trimmedQuery, "UTF-8")
                val urlString = "$BASE_URL?q=$encodedQuery&limit=5"
                val url = URL(urlString)
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "application/json")
                }

                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    Log.w(TAG, "Photon API HTTP ${connection.responseCode}")
                    connection.disconnect()
                    return@withContext emptyList()
                }

                val jsonResponse = connection.inputStream.bufferedReader().use(BufferedReader::readText)
                connection.disconnect()

                parseLocationsFromJson(jsonResponse)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to query location autocomplete for '$query'", e)
                emptyList()
            }
        }

    internal fun parseLocationsFromJson(jsonResponse: String): List<String> {
        val results = mutableListOf<String>()
        val root = try {
            json.parseToJsonElement(jsonResponse).jsonObject
        } catch (_: Exception) {
            return emptyList()
        }

        val features = root["features"]?.jsonArray ?: return emptyList()

        for (featureElement in features) {
            val props = featureElement.jsonObject["properties"]?.jsonObject ?: continue

            val name = props["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            val housenumber = props["housenumber"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            val street = props["street"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            val city = props["city"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: props["town"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: props["locality"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            val state = props["state"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            val country = props["country"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

            val formatted = buildString {
                when {
                    name != null && name != street -> {
                        append(name)
                        if (street != null) append(", ").append(street)
                        if (city != null) append(", ").append(city)
                        if (country != null) append(", ").append(country)
                    }
                    street != null -> {
                        if (housenumber != null) append(housenumber).append(" ")
                        append(street)
                        if (city != null) append(", ").append(city)
                        if (country != null) append(", ").append(country)
                    }
                    city != null -> {
                        append(city)
                        if (state != null) append(", ").append(state)
                        if (country != null) append(", ").append(country)
                    }
                    country != null -> {
                        append(country)
                    }
                }
            }

            if (formatted.isNotEmpty() && !results.contains(formatted)) {
                results.add(formatted)
            }
        }

        return results
    }
}
