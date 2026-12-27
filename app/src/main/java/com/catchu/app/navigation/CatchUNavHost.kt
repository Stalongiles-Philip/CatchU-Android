package com.catchu.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.catchu.app.BuildInfo
import com.catchu.app.feature.auth.OtpScreen
import com.catchu.app.feature.auth.PhoneScreen
import com.catchu.app.feature.auth.SignInScreen
import com.catchu.app.feature.auth.WelcomeScreen
import com.catchu.app.feature.friends.FriendsScreen
import com.catchu.app.feature.meetings.MeetingsScreen
import com.catchu.app.feature.onboarding.OnboardingScreen
import com.catchu.app.feature.profile.DeleteAccountScreen
import com.catchu.app.feature.profile.ProfileScreen
import com.catchu.app.feature.splash.SplashScreen
import com.catchu.app.feature.splash.StartDestination

/**
 * The whole navigation graph: Splash, then Auth -> Onboarding -> Main.
 *
 * Screens never see the NavController. They expose callbacks such as `onFinished`, and this file
 * decides where each callback leads and which back stack entries to clear. Signing in and out has no
 * callback: those screens change the session, and [CatchUApp] reacts to it.
 */
@Composable
fun CatchUNavHost(navController: NavHostController, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    NavHost(navController = navController, startDestination = SplashRoute, modifier = modifier) {
        composable<SplashRoute> {
            SplashScreen(
                onStartDestinationResolved = { destination ->
                    navController.navigate(destination.toGraphRoute()) {
                        popUpTo<SplashRoute> { inclusive = true }
                    }
                }
            )
        }
        authGraph(navController)
        onboardingGraph(navController)
        mainGraph(navController, onSignOut)
    }
}

/** Steps 2 to 4 of the storyboard: Welcome, the sign-in methods, then a mobile number and its code. */
private fun NavGraphBuilder.authGraph(navController: NavHostController) {
    navigation<AuthGraph>(startDestination = WelcomeRoute) {
        composable<WelcomeRoute> {
            WelcomeScreen(onGetStarted = { navController.navigate(SignInRoute) })
        }
        composable<SignInRoute> {
            SignInScreen(onContinueWithPhone = { navController.navigate(PhoneRoute) })
        }
        composable<PhoneRoute> {
            PhoneScreen(
                onCodeSent = { sent -> navController.navigate(OtpRoute(sent.phoneNumber, sent.resendAfterSeconds)) },
                onNavigateBack = navController::navigateUp
            )
        }
        composable<OtpRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<OtpRoute>()
            OtpScreen(
                phoneNumber = route.phoneNumber,
                resendAfterSeconds = route.resendAfterSeconds,
                onNavigateBack = navController::navigateUp
            )
        }
    }
}

private fun NavGraphBuilder.onboardingGraph(navController: NavHostController) {
    navigation<OnboardingGraph>(startDestination = ProfileSetupRoute) {
        composable<ProfileSetupRoute> {
            OnboardingScreen(onFinished = { navController.navigateToMain() })
        }
    }
}

private fun NavGraphBuilder.mainGraph(navController: NavHostController, onSignOut: () -> Unit) {
    navigation<MainGraph>(startDestination = FriendsRoute) {
        composable<FriendsRoute> { FriendsScreen() }
        composable<MeetingsRoute> { MeetingsScreen() }
        composable<ProfileRoute> {
            val buildInfo = remember { BuildInfo.current() }
            ProfileScreen(
                buildInfo = buildInfo,
                onSignOut = onSignOut,
                onDeleteAccount = { navController.navigate(DeleteAccountRoute) }
            )
        }
        // Deleting the account ends the session, and CatchUApp then leaves this graph by itself.
        composable<DeleteAccountRoute> { DeleteAccountScreen(onNavigateBack = navController::navigateUp) }
    }
}

private fun StartDestination.toGraphRoute(): Any = when (this) {
    StartDestination.Auth -> AuthGraph
    StartDestination.Onboarding -> OnboardingGraph
    StartDestination.Main -> MainGraph
}

private fun NavHostController.navigateToMain() {
    navigate(MainGraph) { popUpTo<OnboardingGraph> { inclusive = true } }
}

/** After signing in or out, Back must not return to the screens from before. */
fun NavHostController.navigateClearingBackStack(destination: StartDestination) {
    if (currentDestination.isInGraph(MainGraph::class)) {
        // The other tabs are saved outside the back stack, and must not be restored for the next user.
        clearBackStack(MeetingsRoute)
        clearBackStack(ProfileRoute)
    }
    navigate(destination.toGraphRoute()) { popUpTo(graph.id) { inclusive = true } }
}

/**
 * Switches bottom-bar tabs. Friends always stays at the bottom of the stack, so Back from another
 * tab returns to Friends and then leaves the app. Each tab's own back stack is saved and restored.
 */
fun NavHostController.navigateToTopLevelDestination(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo<FriendsRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
