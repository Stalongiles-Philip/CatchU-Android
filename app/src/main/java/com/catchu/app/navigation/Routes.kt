package com.catchu.app.navigation

import kotlinx.serialization.Serializable

// Type-safe routes. Objects are destinations without arguments; data classes carry arguments.
// A "Graph" route is a nested navigation graph that groups the destinations of one flow.

@Serializable data object SplashRoute

@Serializable data object AuthGraph

@Serializable data object SignInRoute

@Serializable data object PhoneRoute

@Serializable data class OtpRoute(val phoneNumber: String)

@Serializable data object OnboardingGraph

@Serializable data object ProfileSetupRoute

@Serializable data object MainGraph

@Serializable data object FriendsRoute

@Serializable data object MeetingsRoute

@Serializable data object ProfileRoute

@Serializable data object DeleteAccountRoute
