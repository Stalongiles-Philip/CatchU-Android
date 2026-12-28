package com.catchu.app.feature.splash

import com.catchu.app.core.session.AuthState
import com.catchu.app.core.session.SessionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** The part of the app that fits the user's [AuthState]. [Name] is the name step, before onboarding. */
enum class StartDestination { Auth, Name, Onboarding, Main }

fun AuthState.toStartDestination(): StartDestination = when (this) {
    AuthState.SignedOut -> StartDestination.Auth
    // The server finishes onboarding only for an account with a name, so a name comes first.
    is AuthState.SignedIn -> when {
        needsName -> StartDestination.Name
        onboardingCompleted -> StartDestination.Main
        else -> StartDestination.Onboarding
    }
}

/** Decides where the app opens. May throw [java.io.IOException] if stored state can't be read. */
fun interface StartDestinationResolver {
    suspend fun resolve(): StartDestination
}

/** Uses only the stored session, so the app opens offline. An expired token is refreshed by the first API call. */
class SessionStartDestinationResolver @Inject constructor(private val sessionRepository: SessionRepository) :
    StartDestinationResolver {
    override suspend fun resolve(): StartDestination = sessionRepository.authState.first().toStartDestination()
}

@Module
@InstallIn(SingletonComponent::class)
interface SplashModule {
    @Binds
    fun bindStartDestinationResolver(impl: SessionStartDestinationResolver): StartDestinationResolver
}
