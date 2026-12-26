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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

/** App shell: the navigation host, plus the bottom bar while a Main-graph tab is showing. */
@Composable
fun CatchUApp(modifier: Modifier = Modifier, navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination.isInGraph(MainGraph::class)

    Scaffold(
        modifier = modifier,
        // Each screen handles system bar insets itself through its own Scaffold.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                CatchUNavigationBar(
                    currentDestination = currentDestination,
                    onNavigate = navController::navigateToTopLevelDestination
                )
            }
        }
    ) { innerPadding ->
        CatchUNavHost(
            navController = navController,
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

private fun NavDestination?.isInGraph(route: kotlin.reflect.KClass<*>): Boolean =
    this?.hierarchy?.any { it.hasRoute(route) } == true
