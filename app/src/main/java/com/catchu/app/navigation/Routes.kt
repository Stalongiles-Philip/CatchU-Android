package com.catchu.app.navigation

import kotlinx.serialization.Serializable

// Type-safe routes. Objects are destinations without arguments; data classes carry arguments.
// A "Graph" route is a nested navigation graph that groups the destinations of one flow.

@Serializable data object SplashRoute

@Serializable data object AuthGraph

@Serializable data object WelcomeRoute

@Serializable data object SignInRoute

@Serializable data object PhoneRoute

/** [phoneNumber] is E.164; another code may be asked for after [resendAfterSeconds]. */
@Serializable data class OtpRoute(val phoneNumber: String, val resendAfterSeconds: Int)

/** The name step, for accounts without a name. Outside the onboarding graph: Back from it leaves the app. */
@Serializable data object NameRoute

@Serializable data object OnboardingGraph

@Serializable data object ContactSyncRoute

@Serializable data object LocationAccessRoute

@Serializable data object AvailabilityRoute

@Serializable data object AllSetRoute

@Serializable data object MainGraph

@Serializable data object FriendsRoute

@Serializable data object MeetingsRoute

@Serializable data object ProfileRoute

@Serializable data object DeleteAccountRoute
