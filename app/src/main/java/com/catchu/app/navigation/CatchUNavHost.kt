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
import com.catchu.app.feature.auth.SocialSignInScreen
import com.catchu.app.feature.friends.FriendsScreen
import com.catchu.app.feature.meetings.MeetingsScreen
import com.catchu.app.feature.onboarding.OnboardingScreen
import com.catchu.app.feature.profile.ProfileScreen
import com.catchu.app.feature.splash.SplashScreen
import com.catchu.app.feature.splash.StartDestination

/**
 * The whole navigation graph: Splash, then Auth -> Onboarding -> Main.
 *
 * Screens never see the NavController. They expose callbacks such as `onVerified`, and this file
 * decides where each callback leads and which back stack entries to clear.
 */
@Composable
fun CatchUNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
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
        mainGraph(navController)
    }
}

private fun NavGraphBuilder.authGraph(navController: NavHostController) {
    navigation<AuthGraph>(startDestination = PhoneRoute) {
        composable<PhoneRoute> {
            PhoneScreen(
                onSendCode = { phoneNumber -> navController.navigate(OtpRoute(phoneNumber)) },
                onOtherSignInOptions = { navController.navigate(SocialSignInRoute) }
            )
        }
        composable<OtpRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<OtpRoute>()
            OtpScreen(
                phoneNumber = route.phoneNumber,
                onVerified = navController::navigateToOnboarding,
                onNavigateBack = navController::navigateUp
            )
        }
        composable<SocialSignInRoute> {
            SocialSignInScreen(
                onSignedIn = navController::navigateToOnboarding,
                onNavigateBack = navController::navigateUp
            )
        }
    }
}

private fun NavGraphBuilder.onboardingGraph(navController: NavHostController) {
    navigation<OnboardingGraph>(startDestination = ProfileSetupRoute) {
        composable<ProfileSetupRoute> {
            OnboardingScreen(onFinished = navController::navigateToMain)
        }
    }
}

private fun NavGraphBuilder.mainGraph(navController: NavHostController) {
    navigation<MainGraph>(startDestination = FriendsRoute) {
        composable<FriendsRoute> { FriendsScreen() }
        composable<MeetingsRoute> { MeetingsScreen() }
        composable<ProfileRoute> {
            val buildInfo = remember { BuildInfo.current() }
            ProfileScreen(buildInfo = buildInfo, onSignOut = navController::navigateToAuthClearingBackStack)
        }
    }
}

private fun StartDestination.toGraphRoute(): Any = when (this) {
    StartDestination.Auth -> AuthGraph
    StartDestination.Onboarding -> OnboardingGraph
    StartDestination.Main -> MainGraph
}

/** After sign-in, Back must not return to the sign-in screens. */
private fun NavHostController.navigateToOnboarding() {
    navigate(OnboardingGraph) { popUpTo<AuthGraph> { inclusive = true } }
}

private fun NavHostController.navigateToMain() {
    navigate(MainGraph) { popUpTo<OnboardingGraph> { inclusive = true } }
}

private fun NavHostController.navigateToAuthClearingBackStack() {
    navigate(AuthGraph) { popUpTo(graph.id) { inclusive = true } }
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
