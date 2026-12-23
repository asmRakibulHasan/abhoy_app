package com.example.abhoy.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.R
import com.example.abhoy.ui.about.AboutScreen
import com.example.abhoy.ui.history.HistoryScreen
import com.example.abhoy.ui.home.AlertScreen
import com.example.abhoy.ui.home.HomeScreen
import com.example.abhoy.ui.profile.ProfileScreen
import kotlinx.coroutines.launch

private const val ABOUT_ROUTE = "about"

private enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    Home("home", R.string.nav_home, R.drawable.ic_home),
    History("history", R.string.nav_history, R.drawable.ic_history),
    Profile("profile", R.string.nav_profile, R.drawable.ic_profile),
}

@Composable
fun AbhoyApp() {
    val navController = rememberNavController()
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }
    val openTab: (Tab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val alerts = (LocalContext.current.applicationContext as AbhoyApplication).alerts
    alerts.alert.collectAsStateWithLifecycle().value?.let {
        AlertScreen(it, onCancel = alerts::cancel, onRetry = alerts::retry, onClose = alerts::close)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (route != ABOUT_ROUTE) {
                AbhoyNavigationBar(selectedRoute = route, onSelect = openTab)
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            composable(Tab.Home.route) { HomeScreen(onOpenProfile = { openTab(Tab.Profile) }, showMessage = showMessage) }
            composable(Tab.History.route) {
                HistoryScreen(
                    onBack = { openTab(Tab.Home) },
                    onOpenProfile = { openTab(Tab.Profile) }
                )
            }
            composable(Tab.Profile.route) {
                ProfileScreen(
                    onOpenAbout = { navController.navigate(ABOUT_ROUTE) { launchSingleTop = true } },
                    showMessage = showMessage
                )
            }
            composable(ABOUT_ROUTE) {
                AboutScreen(onClose = { navController.popBackStack(ABOUT_ROUTE, inclusive = true) })
            }
        }
    }
}

@Composable
private fun AbhoyNavigationBar(selectedRoute: String?, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selectedRoute == tab.route,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null, Modifier.size(24.dp)) },
                label = { Text(stringResource(tab.label)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}
