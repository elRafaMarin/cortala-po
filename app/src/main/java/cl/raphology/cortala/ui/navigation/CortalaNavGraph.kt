package cl.raphology.cortala.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cl.raphology.cortala.di.AppContainer
import cl.raphology.cortala.ui.screens.history.HistoryFilter
import cl.raphology.cortala.ui.screens.history.HistoryScreen
import cl.raphology.cortala.ui.screens.history.HistoryViewModel
import cl.raphology.cortala.ui.screens.home.HomeScreen
import cl.raphology.cortala.ui.screens.home.HomeViewModel
import cl.raphology.cortala.ui.screens.permissions.PermissionsScreen
import cl.raphology.cortala.ui.screens.permissions.PermissionsViewModel
import cl.raphology.cortala.ui.screens.rules.RulesScreen
import cl.raphology.cortala.ui.screens.rules.RulesTab
import cl.raphology.cortala.ui.screens.rules.RulesViewModel
import cl.raphology.cortala.ui.screens.settings.SettingsScreen
import cl.raphology.cortala.ui.screens.settings.SettingsViewModel

const val PERMISSIONS_ROUTE = "permissions"

enum class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME(
        route = "home",
        label = "Inicio",
        icon = Icons.Rounded.Shield
    ),
    RULES(
        route = "rules",
        label = "Reglas",
        icon = Icons.Rounded.Block
    ),
    HISTORY(
        route = "history",
        label = "Historial",
        icon = Icons.Rounded.History
    ),
    SETTINGS(
        route = "settings",
        label = "Configuración",
        icon = Icons.Rounded.Settings
    )
}

@Composable
fun CortalaPoApp(appContainer: AppContainer) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.provideFactory(
            observeDashboardMetricsUseCase = appContainer.observeDashboardMetricsUseCase,
            callBlockerRepository = appContainer.callBlockerRepository,
            getDeviceInfoUseCase = appContainer.getDeviceInfoUseCase
        )
    )
    val rulesViewModel: RulesViewModel = viewModel(
        factory = RulesViewModel.provideFactory(
            manageRulesUseCase = appContainer.manageRulesUseCase,
            manageAllowedNumbersUseCase = appContainer.manageAllowedNumbersUseCase
        )
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.provideFactory(
            manageHistoryUseCase = appContainer.manageHistoryUseCase,
            manageAllowedNumbersUseCase = appContainer.manageAllowedNumbersUseCase
        )
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.provideFactory(
            getDeviceInfoUseCase = appContainer.getDeviceInfoUseCase,
            callBlockerRepository = appContainer.callBlockerRepository,
            backupRestoreUseCase = appContainer.backupRestoreUseCase
        )
    )
    val permissionsViewModel: PermissionsViewModel = viewModel(
        factory = PermissionsViewModel.provideFactory()
    )

    val navigateToPermissions: () -> Unit = {
        navController.navigate(PERMISSIONS_ROUTE) {
            launchSingleTop = true
        }
    }

    val navigateToBottomTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentRoute != PERMISSIONS_ROUTE) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    BottomNavDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true

                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToBottomTab(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = {
                                Text(
                                    text = destination.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { rootPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavDestination.HOME.route,
            modifier = Modifier.padding(bottom = rootPadding.calculateBottomPadding())
        ) {
            composable(BottomNavDestination.HOME.route) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onNavigateToPermissions = navigateToPermissions,
                    onOpenTodayHistory = {
                        historyViewModel.selectFilter(HistoryFilter.TODAY)
                        navigateToBottomTab(BottomNavDestination.HISTORY.route)
                    },
                    onOpenAllHistory = {
                        historyViewModel.selectFilter(HistoryFilter.ALL)
                        navigateToBottomTab(BottomNavDestination.HISTORY.route)
                    },
                    onOpenBlacklist = {
                        rulesViewModel.selectTab(RulesTab.BLACKLIST)
                        navigateToBottomTab(BottomNavDestination.RULES.route)
                    },
                    onOpenWhitelist = {
                        rulesViewModel.selectTab(RulesTab.WHITELIST)
                        navigateToBottomTab(BottomNavDestination.RULES.route)
                    }
                )
            }
            composable(BottomNavDestination.RULES.route) {
                RulesScreen(viewModel = rulesViewModel)
            }
            composable(BottomNavDestination.HISTORY.route) {
                HistoryScreen(viewModel = historyViewModel)
            }
            composable(BottomNavDestination.SETTINGS.route) {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onNavigateToPermissions = navigateToPermissions
                )
            }
            composable(PERMISSIONS_ROUTE) {
                PermissionsScreen(
                    viewModel = permissionsViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
