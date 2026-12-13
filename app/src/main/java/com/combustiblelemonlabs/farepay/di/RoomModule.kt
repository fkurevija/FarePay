package com.combustiblelemonlabs.farepay.di

import android.content.Context
import com.combustiblelemonlabs.farepay.data.local.AppDatabase
import com.combustiblelemonlabs.farepay.data.local.RoomRideDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
class RoomModule {

    @Provides
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        AppDatabase.getInstance(context)

    @Provides
    fun provideRideDao(database: AppDatabase): RoomRideDao =
        database.rideDao()
}
