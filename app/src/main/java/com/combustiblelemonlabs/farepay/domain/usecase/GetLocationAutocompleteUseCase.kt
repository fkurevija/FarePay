package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.repository.LocationAutocompleteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case for fetching location address autocomplete suggestions.
 */
class GetLocationAutocompleteUseCase @Inject constructor(
    private val locationAutocompleteRepository: LocationAutocompleteRepository,
) {

    /**
     * Searches for location address suggestions for the query string.
     *
     * @param query the search query entered by the user
     * @return a list of location address suggestions
     */
    suspend operator fun invoke(query: String): List<String> =
        withContext(Dispatchers.Default) {
            val trimmed = query.trim()
            if (trimmed.length < 2) {
                emptyList()
            } else {
                locationAutocompleteRepository.searchLocations(trimmed)
            }
        }
}
