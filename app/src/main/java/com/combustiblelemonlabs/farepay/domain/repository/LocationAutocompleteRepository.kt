package com.combustiblelemonlabs.farepay.domain.repository

/**
 * Repository for fetching location address autocomplete suggestions.
 */
interface LocationAutocompleteRepository {

    /**
     * Searches for location address suggestions matching the given query string.
     *
     * @param query search query entered by the user
     * @return a list of formatted location address strings
     */
    suspend fun searchLocations(query: String): List<String>
}
