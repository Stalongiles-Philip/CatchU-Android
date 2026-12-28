package com.catchu.app.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.catchu.app.core.session.AuthState
import com.catchu.app.feature.splash.StartDestination
import com.catchu.app.feature.splash.toStartDestination

/**
 * App shell: the navigation host, plus the bottom bar while a Main-graph tab is showing.
 * Also moves the user to the right screens when they sign in or out, or finish onboarding, wherever
 * that happened.
 */
@Composable
fun CatchUApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val authState by sessionViewModel.authState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val redirect = authState?.redirectFrom(currentDestination)
    LaunchedEffect(redirect) { redirect?.let { navController.navigateClearingBackStack(it) } }
    val showBottomBar = currentDestination.isInGraph(MainGraph::class) &&
        currentDestination?.hasRoute(DeleteAccountRoute::class) != true

    Scaffold(
        modifier = modifier,
        // Each screen handles system bar insets itself through its own Scaffold.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                CatchUNavigationBar(
                    currentDestination = currentDestination,
                    onNavigate = { navController.navigateToTopLevelDestination(it) }
                )
            }
        }
    ) { innerPadding ->
        CatchUNavHost(
            navController = navController,
            onSignOut = { sessionViewModel.onSignOut() },
            modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
        )
    }
}

@Composable
private fun CatchUNavigationBar(currentDestination: NavDestination?, onNavigate: (TopLevelDestination) -> Unit) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentDestination.isInGraph(destination.route::class),
                onClick = { onNavigate(destination) },
                // The label already names the tab, so the icon is decorative for screen readers.
                icon = { Icon(painter = painterResource(destination.icon), contentDescription = null) },
                label = { Text(text = stringResource(destination.label)) }
            )
        }
    }
}

/** Where to go if the screen on display does not fit the session, or null to stay. Splash routes itself. */
private fun AuthState.redirectFrom(current: NavDestination?): StartDestination? {
    val isMisplaced = when (this) {
        AuthState.SignedOut ->
            current.isInGraph(NameRoute::class) ||
                current.isInGraph(OnboardingGraph::class) ||
                current.isInGraph(MainGraph::class)
        is AuthState.SignedIn ->
            current.isInGraph(AuthGraph::class) ||
                (!needsName && current.isInGraph(NameRoute::class)) ||
                ((needsName || onboardingCompleted) && current.isInGraph(OnboardingGraph::class))
    }
    return if (isMisplaced) toStartDestination() else null
}

internal fun NavDestination?.isInGraph(route: kotlin.reflect.KClass<*>): Boolean =
    this?.hierarchy?.any { it.hasRoute(route) } == true
