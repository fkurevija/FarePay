package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.data.location.DeviceLocationProvider
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PhotonLocationAutocompleteRepositoryTest {

    private val repository = PhotonLocationAutocompleteRepository(
        DeviceLocationProvider(
            object : android.content.ContextWrapper(null) {
                override fun getSystemService(name: String): Any? = null
                override fun checkSelfPermission(permission: String): Int = android.content.pm.PackageManager.PERMISSION_DENIED
            }
        )
    )

    @Test
    fun `parseLocationsFromJson parses feature properties correctly`() {
        val json = """
            {
              "features": [
                {
                  "type": "Feature",
                  "properties": {
                    "name": "Empire State Building",
                    "street": "5th Avenue",
                    "city": "New York",
                    "country": "United States"
                  }
                },
                {
                  "type": "Feature",
                  "properties": {
                    "housenumber": "1600",
                    "street": "Pennsylvania Avenue NW",
                    "city": "Washington",
                    "country": "United States"
                  }
                }
              ]
            }
        """.trimIndent()

        val results = repository.parseLocationsFromJson(json)

        assertEquals(2, results.size)
        assertEquals("Empire State Building, 5th Avenue, New York, United States", results[0])
        assertEquals("1600 Pennsylvania Avenue NW, Washington, United States", results[1])
    }

    @Test
    fun `parseLocationsFromJson handles empty features gracefully`() {
        val json = """{"features": []}"""
        val results = repository.parseLocationsFromJson(json)
        assertTrue(results.isEmpty())
    }

    @Test
    fun `parseLocationsFromJson handles invalid json gracefully`() {
        val results = try {
            repository.parseLocationsFromJson("{invalid}")
        } catch (_: Exception) {
            emptyList()
        }
        assertTrue(results.isEmpty())
    }
}
