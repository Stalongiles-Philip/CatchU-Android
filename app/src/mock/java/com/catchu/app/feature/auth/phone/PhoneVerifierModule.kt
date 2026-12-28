package com.catchu.app.feature.auth.phone

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/** `mock` flavor: no SMS goes out, and the code is always [FakePhoneVerifier.CODE]. */
@Module
@InstallIn(SingletonComponent::class)
object PhoneVerifierModule {
    @Provides
    @Singleton
    fun providePhoneVerifier(): PhoneVerifier = FakePhoneVerifier(latency = 400.milliseconds)
}
