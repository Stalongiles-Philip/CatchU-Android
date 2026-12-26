package com.catchu.app.feature.splash

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject

/** Where the app opens after the splash screen. */
enum class StartDestination { Auth, Onboarding, Main }

/** Decides the [StartDestination]. May throw [java.io.IOException] if stored state can't be read. */
fun interface StartDestinationResolver {
    suspend fun resolve(): StartDestination
}

/** Until sessions exist, every launch starts at sign-in. Day 4 replaces this with a session check. */
class DefaultStartDestinationResolver @Inject constructor() : StartDestinationResolver {
    override suspend fun resolve(): StartDestination = StartDestination.Auth
}

@Module
@InstallIn(SingletonComponent::class)
interface SplashModule {
    @Binds
    fun bindStartDestinationResolver(impl: DefaultStartDestinationResolver): StartDestinationResolver
}
