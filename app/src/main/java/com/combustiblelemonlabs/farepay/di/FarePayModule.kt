package com.combustiblelemonlabs.farepay.di

import com.combustiblelemonlabs.farepay.data.remote.FirebaseRideRemoteDataSource
import com.combustiblelemonlabs.farepay.data.remote.FirebaseSessionRemoteDataSource
import com.combustiblelemonlabs.farepay.data.remote.RideRemoteDataSource
import com.combustiblelemonlabs.farepay.data.remote.SessionRemoteDataSource
import com.combustiblelemonlabs.farepay.data.repository.FarePayNegotiationRepository
import com.combustiblelemonlabs.farepay.data.repository.FarePayRideHistoryRepository
import com.combustiblelemonlabs.farepay.data.repository.FarePayRideRepository
import com.combustiblelemonlabs.farepay.data.repository.PhotonLocationAutocompleteRepository
import com.combustiblelemonlabs.farepay.domain.repository.LocationAutocompleteRepository
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Hilt module that binds repository interfaces to their Hilt-injected implementations.
 *
 * All bindings are installed in the [SingletonComponent] so repository instances
 * are scoped to the application lifecycle.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class FarePayModule {

    @Binds
    abstract fun bindRideRemoteDataSource(
        remote: FirebaseRideRemoteDataSource,
    ): RideRemoteDataSource

    @Binds
    abstract fun bindSessionRemoteDataSource(
        remote: FirebaseSessionRemoteDataSource,
    ): SessionRemoteDataSource

    @Binds
    abstract fun bindRideRepository(rideRepository: FarePayRideRepository): RideRepository

    @Binds
    abstract fun bindNegotiationRepository(
        negotiationRepository: FarePayNegotiationRepository,
    ): NegotiationRepository

    @Binds
    abstract fun bindRideHistoryRepository(
        rideHistoryRepository: FarePayRideHistoryRepository,
    ): RideHistoryRepository

    @Binds
    abstract fun bindLocationAutocompleteRepository(
        locationAutocompleteRepository: PhotonLocationAutocompleteRepository,
    ): LocationAutocompleteRepository
}
