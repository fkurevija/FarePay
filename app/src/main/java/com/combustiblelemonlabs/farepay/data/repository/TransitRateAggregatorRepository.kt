package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/**
 * Aggregated transit and rideshare rate result container.
 *
 * @param estimates list of rate estimates from available providers
 * @param hasReducedIntegrity true if one or more external providers timed out or failed, requiring Option C fallback
 */
data class AggregatedTransitResult(
    val estimates: List<TransitRateEstimate>,
    val hasReducedIntegrity: Boolean,
)

/**
 * Repository responsible for querying external rideshare providers (Uber, Lyft) in parallel with timeout,
 * and seamlessly falling back to Option C providers (Taxi metered heuristics and internal historical averages)
 * with integrity flagging in case of unreachability.
 */
@Singleton
class TransitRateAggregatorRepository @Inject constructor(
    private val uberProvider: UberTransitProvider,
    private val lyftProvider: LyftTransitProvider,
    private val taxiProvider: TaxiMeteredProvider,
    private val internalHistoryProvider: InternalHistoryProvider,
) {

    private companion object {
        private const val PROVIDER_TIMEOUT_MS = 1200L
    }

    /**
     * Fetches aggregated rate estimates from external providers, falling back to Option C on failure or timeout.
     *
     * @param pickup pickup location
     * @param dropoff dropoff location
     * @return [AggregatedTransitResult] containing estimates and integrity status
     */
    suspend fun getAggregatedRates(pickup: String, dropoff: String): AggregatedTransitResult =
        coroutineScope {
            if (pickup.isBlank() || dropoff.isBlank()) {
                return@coroutineScope AggregatedTransitResult(emptyList(), false)
            }

            val uberDeferred = async {
                withTimeoutOrNull(PROVIDER_TIMEOUT_MS.milliseconds) {
                    try {
                        uberProvider.getRateEstimate(pickup, dropoff)
                    } catch (_: Exception) {
                        null
                    }
                }
            }

            val lyftDeferred = async {
                withTimeoutOrNull(PROVIDER_TIMEOUT_MS.milliseconds) {
                    try {
                        lyftProvider.getRateEstimate(pickup, dropoff)
                    } catch (_: Exception) {
                        null
                    }
                }
            }

            val uberResult = uberDeferred.await()
            val lyftResult = lyftDeferred.await()

            val estimates = mutableListOf<TransitRateEstimate>()
            var reducedIntegrity = false

            if (uberResult != null) {
                estimates.add(uberResult)
            } else {
                reducedIntegrity = true
            }

            if (lyftResult != null) {
                estimates.add(lyftResult)
            } else {
                reducedIntegrity = true
            }

            // Always include Option C fallback providers for comprehensive comparison
            val taxiResult = try { taxiProvider.getRateEstimate(pickup, dropoff) } catch (_: Exception) { null }
            val historyResult = try { internalHistoryProvider.getRateEstimate(pickup, dropoff) } catch (_: Exception) { null }

            if (taxiResult != null) estimates.add(taxiResult)
            if (historyResult != null) estimates.add(historyResult)

            AggregatedTransitResult(
                estimates = estimates,
                hasReducedIntegrity = reducedIntegrity,
            )
        }
}
