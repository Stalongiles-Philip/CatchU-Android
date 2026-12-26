package com.catchu.app.core.network

import com.catchu.app.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import okhttp3.OkHttpClient

/** `prod` flavor: the API is the real backend over HTTP. */
@Module
@InstallIn(SingletonComponent::class)
object ApiModule {
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = createOkHttpClient(logBodies = BuildConfig.DEBUG)

    @Provides
    @Singleton
    fun provideCatchUApi(client: OkHttpClient): CatchUApi = createCatchUApi(BuildConfig.BASE_URL, client)
}
