package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.repository.LocationAutocompleteRepository
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GetLocationAutocompleteUseCaseTest {

    private class FakeRepository : LocationAutocompleteRepository {
        var lastQuery: String? = null

        override suspend fun searchLocations(query: String): List<String> {
            lastQuery = query
            return listOf("$query Location 1", "$query Location 2")
        }
    }

    @Test
    fun `invoke returns empty list for short queries`() = runBlocking {
        val repo = FakeRepository()
        val useCase = GetLocationAutocompleteUseCase(repo)

        val results = useCase("a")

        assertTrue(results.isEmpty())
        assertEquals(null, repo.lastQuery)
    }

    @Test
    fun `invoke delegates query to repository for valid input`() = runBlocking {
        val repo = FakeRepository()
        val useCase = GetLocationAutocompleteUseCase(repo)

        val results = useCase("Main St")

        assertEquals(2, results.size)
        assertEquals("Main St", repo.lastQuery)
        assertEquals("Main St Location 1", results[0])
    }
}
