package com.catchu.app.core.network

import androidx.datastore.core.DataStore
import com.catchu.app.BuildConfig
import com.catchu.app.core.session.Session
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** `prod` flavor: the API is the real backend over HTTP. */
@Module
@InstallIn(SingletonComponent::class)
object ApiModule {
    @Provides
    @Singleton
    fun provideCatchUApi(sessionStore: DataStore<Session?>): CatchUApi =
        createSessionCatchUApi(BuildConfig.BASE_URL, sessionStore, logBodies = BuildConfig.DEBUG)
}
