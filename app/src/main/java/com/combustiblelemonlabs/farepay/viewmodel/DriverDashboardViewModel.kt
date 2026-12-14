package com.combustiblelemonlabs.farepay.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.domain.model.MarketRateSummary
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.GetMarketRateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class RideSortOption {
    HIGHEST_FARE,
    LOWEST_FARE,
    NEWEST
}

enum class RideFilterOption {
    ALL,
    PENDING,
    ACCEPTED,
    COUNTER_OFFERED
}

data class DriverDashboardState(
    val rides: List<RideRequest> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val sortOption: RideSortOption = RideSortOption.NEWEST,
    val filterOption: RideFilterOption = RideFilterOption.ALL,
    val marketRates: Map<String, MarketRateSummary> = emptyMap(),
)

@HiltViewModel
class DriverDashboardViewModel @Inject constructor(
    private val rideRepository: RideRepository,
    private val getMarketRateUseCase: GetMarketRateUseCase,
) : ViewModel() {

    private companion object {
        const val TAG = "DriverDashboardVM"
    }

    private val _uiState = MutableStateFlow(DriverDashboardState())
    val uiState: StateFlow<DriverDashboardState> = _uiState.asStateFlow()

    private var allRides: List<RideRequest> = emptyList()

    init {
        loadRides()
    }

    fun loadRides() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                allRides = rideRepository.getRides()
                updateFilteredAndSortedRides()
                computeMarketRates()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load rides", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to load rides. Please try again.",
                )
            }
        }
    }

    private suspend fun computeMarketRates() {
        try {
            val marketMap = mutableMapOf<String, MarketRateSummary>()
            for (ride in allRides) {
                val summary = getMarketRateUseCase(
                    pickup = ride.pickup,
                    dropoff = ride.dropoff,
                    proposedFare = ride.proposedFare,
                )
                marketMap[ride.id] = summary
            }
            _uiState.value = _uiState.value.copy(marketRates = marketMap)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to compute market rates for dashboard rides", e)
        }
    }

    fun setSortOption(sortOption: RideSortOption) {
        _uiState.value = _uiState.value.copy(sortOption = sortOption)
        updateFilteredAndSortedRides()
    }

    fun setFilterOption(filterOption: RideFilterOption) {
        _uiState.value = _uiState.value.copy(filterOption = filterOption)
        updateFilteredAndSortedRides()
    }

    private fun updateFilteredAndSortedRides() {
        val currentState = _uiState.value
        val filtered = when (currentState.filterOption) {
            RideFilterOption.ALL -> allRides
            RideFilterOption.PENDING -> allRides.filter {
                it.status.equals("PENDING", ignoreCase = true) || it.status.equals(
                    "REQUESTED",
                    ignoreCase = true
                )
            }

            RideFilterOption.ACCEPTED -> allRides.filter {
                it.status.equals("ACCEPTED", ignoreCase = true)
            }

            RideFilterOption.COUNTER_OFFERED -> allRides.filter {
                it.status.equals("COUNTER_OFFERED", ignoreCase = true)
            }
        }

        val sorted = when (currentState.sortOption) {
            RideSortOption.HIGHEST_FARE -> filtered.sortedByDescending { it.proposedFare }
            RideSortOption.LOWEST_FARE -> filtered.sortedBy { it.proposedFare }
            RideSortOption.NEWEST -> filtered.sortedByDescending { it.createdAt }
        }

        _uiState.value = currentState.copy(
            rides = sorted,
            isLoading = false,
        )
    }
}
