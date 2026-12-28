package com.catchu.app.feature.auth.phone

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** `prod` flavor: Firebase Authentication texts and checks the codes. */
@Module
@InstallIn(SingletonComponent::class)
interface PhoneVerifierModule {
    @Binds
    fun bindPhoneVerifier(verifier: FirebasePhoneVerifier): PhoneVerifier
}
