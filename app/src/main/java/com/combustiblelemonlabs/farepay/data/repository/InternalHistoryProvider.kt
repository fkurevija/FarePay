package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate
import com.combustiblelemonlabs.farepay.domain.repository.TransitRateProvider
import com.combustiblelemonlabs.farepay.domain.usecase.GetMarketRateUseCase
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Option C fallback provider leveraging internal historical accepted ride averages.
 */
@Singleton
class InternalHistoryProvider @Inject constructor(
    private val getMarketRateUseCase: GetMarketRateUseCase,
) : TransitRateProvider {

    override val providerName: String = "FarePay Market Avg"

    override suspend fun getRateEstimate(pickup: String, dropoff: String): TransitRateEstimate? {
        val summary = getMarketRateUseCase(pickup = pickup, dropoff = dropoff)
        return TransitRateEstimate(
            providerName = providerName,
            estimatedFare = summary.averageFare,
            minFare = summary.minFare,
            maxFare = summary.maxFare,
            isEstimatedFallback = true,
        )
    }
}
