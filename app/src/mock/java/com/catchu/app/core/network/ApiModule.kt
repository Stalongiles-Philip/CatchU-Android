package com.catchu.app.core.network

import com.catchu.app.core.network.fake.FakeCatchUApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** `mock` flavor: the API is an in-memory fake. Nothing leaves the device. */
@Module
@InstallIn(SingletonComponent::class)
object ApiModule {
    @Provides
    @Singleton
    fun provideCatchUApi(): CatchUApi = FakeCatchUApi()
}
