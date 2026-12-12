package com.example.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AddEditLocationScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.PlacesScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.SettingsScreen
import com.example.utils.AppContainer
import com.example.viewmodel.AddEditLocationViewModel
import com.example.viewmodel.DashboardViewModel
import com.example.viewmodel.MuteMapViewModelFactory
import com.example.viewmodel.PermissionsViewModel
import com.example.viewmodel.PlacesViewModel
import com.example.viewmodel.SettingsViewModel

object MuteMapRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_PLACES = "places"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_ADD_LOCATION = "add_location"
    const val ROUTE_EDIT_LOCATION = "edit_location/{locationId}"
    const val ROUTE_PERMISSIONS = "permissions"
    const val ROUTE_PRIVACY = "privacy"
    const val ROUTE_ABOUT = "about"

    fun editLocationRoute(id: Long): String = "edit_location/$id"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = MuteMapRoutes.ROUTE_DASHBOARD,
        label = "Dashboard",
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    TopLevelDestination(
        route = MuteMapRoutes.ROUTE_PLACES,
        label = "My Places",
        selectedIcon = Icons.Rounded.Place,
        unselectedIcon = Icons.Outlined.Place,
        testTag = "nav_places"
    ),
    TopLevelDestination(
        route = MuteMapRoutes.ROUTE_SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun MuteMapAppShell(
    container: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevelRoute = topLevelDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevelRoute && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = MuteMapRoutes.ROUTE_DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(MuteMapRoutes.ROUTE_DASHBOARD) {
                        val vm: DashboardViewModel = viewModel(
                            factory = MuteMapViewModelFactory(container)
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        val lifecycleOwner = LocalLifecycleOwner.current
                        DisposableEffect(lifecycleOwner) {
                            val observer = LifecycleEventObserver { _, event ->
                                if (event == Lifecycle.Event.ON_RESUME) {
                                    vm.refreshSystemState()
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                        }

                        DashboardScreen(
                            uiState = uiState,
                            onToggleAutoControl = vm::toggleAutoControl,
                            onSelectQuickSoundMode = vm::setQuickSoundMode,
                            onNavigateToSettings = { navigateTopLevel(MuteMapRoutes.ROUTE_SETTINGS) },
                            onNavigateToPermissions = { navController.navigate(MuteMapRoutes.ROUTE_PERMISSIONS) },
                            onNavigateToAddPlace = { navController.navigate(MuteMapRoutes.ROUTE_ADD_LOCATION) },
                            onNavigateToPlaces = { navigateTopLevel(MuteMapRoutes.ROUTE_PLACES) },
                            onDismissDndDialog = vm::dismissDndExplanationDialog,
                            onConfirmDndSettings = vm::openDndAccessSettings,
                            onDismissFeedback = vm::clearFeedback,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        )
                    }

                    composable(MuteMapRoutes.ROUTE_PLACES) {
                        val vm: PlacesViewModel = viewModel(
                            factory = MuteMapViewModelFactory(container)
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        PlacesScreen(
                            uiState = uiState,
                            onSearchQueryChanged = vm::onSearchQueryChanged,
                            onAddLocation = { navController.navigate(MuteMapRoutes.ROUTE_ADD_LOCATION) },
                            onEditLocation = { id ->
                                navController.navigate(MuteMapRoutes.editLocationRoute(id))
                            },
                            onToggleEnabled = vm::toggleLocationEnabled,
                            onDeleteLocation = vm::deleteLocation,
                            onDismissFeedback = vm::clearFeedback,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        )
                    }

                    composable(MuteMapRoutes.ROUTE_SETTINGS) {
                        val vm: SettingsViewModel = viewModel(
                            factory = MuteMapViewModelFactory(container)
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        val lifecycleOwner = LocalLifecycleOwner.current
                        DisposableEffect(lifecycleOwner) {
                            val observer = LifecycleEventObserver { _, event ->
                                if (event == Lifecycle.Event.ON_RESUME) {
                                    vm.refreshStatus()
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                        }

                        SettingsScreen(
                            uiState = uiState,
                            onAutoControlChanged = vm::setAutoControlEnabled,
                            onDefaultSoundModeChanged = vm::setDefaultSoundMode,
                            onDefaultRadiusChanged = vm::setDefaultRadiusMeters,
                            onEntryNotificationsChanged = vm::setEntryNotificationsEnabled,
                            onExitNotificationsChanged = vm::setExitNotificationsEnabled,
                            onThemeChanged = vm::setThemePreference,
                            onOpenPermissions = { navController.navigate(MuteMapRoutes.ROUTE_PERMISSIONS) },
                            onOpenBatterySettings = vm::openBatteryOptimizationSettings,
                            onOpenPrivacyPolicy = { navController.navigate(MuteMapRoutes.ROUTE_PRIVACY) },
                            onOpenAbout = { navController.navigate(MuteMapRoutes.ROUTE_ABOUT) },
                            onDismissFeedback = vm::clearFeedback,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        )
                    }

                    composable(MuteMapRoutes.ROUTE_ADD_LOCATION) {
                        val vm: AddEditLocationViewModel = viewModel(
                            factory = MuteMapViewModelFactory(container, editLocationId = 0L)
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        AddEditLocationScreen(
                            uiState = uiState,
                            onNameChanged = vm::onNameChanged,
                            onCategorySelected = vm::onCategorySelected,
                            onSoundModeSelected = vm::onSoundModeSelected,
                            onRadiusChanged = vm::onRadiusChanged,
                            onMapCoordinatePicked = vm::onMapCoordinatePicked,
                            onManualLatitudeChanged = vm::onManualLatitudeChanged,
                            onManualLongitudeChanged = vm::onManualLongitudeChanged,
                            onFetchCurrentGps = vm::fetchCurrentGpsLocation,
                            onSaveLocation = vm::saveLocation,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = MuteMapRoutes.ROUTE_EDIT_LOCATION,
                        arguments = listOf(navArgument("locationId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val locationId = backStackEntry.arguments?.getLong("locationId") ?: 0L
                        val vm: AddEditLocationViewModel = viewModel(
                            factory = MuteMapViewModelFactory(container, editLocationId = locationId)
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        AddEditLocationScreen(
                            uiState = uiState,
                            onNameChanged = vm::onNameChanged,
                            onCategorySelected = vm::onCategorySelected,
                            onSoundModeSelected = vm::onSoundModeSelected,
                            onRadiusChanged = vm::onRadiusChanged,
                            onMapCoordinatePicked = vm::onMapCoordinatePicked,
                            onManualLatitudeChanged = vm::onManualLatitudeChanged,
                            onManualLongitudeChanged = vm::onManualLongitudeChanged,
                            onFetchCurrentGps = vm::fetchCurrentGpsLocation,
                            onSaveLocation = vm::saveLocation,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(MuteMapRoutes.ROUTE_PERMISSIONS) {
                        val vm: PermissionsViewModel = viewModel(
                            factory = MuteMapViewModelFactory(container)
                        )
                        val status by vm.status.collectAsStateWithLifecycle()
                        val syncMessage by vm.syncMessage.collectAsStateWithLifecycle()
                        val lifecycleOwner = LocalLifecycleOwner.current
                        DisposableEffect(lifecycleOwner) {
                            val observer = LifecycleEventObserver { _, event ->
                                if (event == Lifecycle.Event.ON_RESUME) {
                                    vm.refresh()
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                        }

                        PermissionsScreen(
                            status = status,
                            syncMessage = syncMessage,
                            onRefresh = vm::refresh,
                            onOpenDndSettings = vm::openDndAccessSettings,
                            onOpenLocationSettings = vm::openLocationSettings,
                            onOpenAppSettings = vm::openAppSettings,
                            onOpenBatterySettings = vm::openBatterySettings,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(MuteMapRoutes.ROUTE_PRIVACY) {
                        PrivacyPolicyScreen(onNavigateBack = { navController.popBackStack() })
                    }

                    composable(MuteMapRoutes.ROUTE_ABOUT) {
                        AboutScreen(onNavigateBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
