package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.i18n.stringsFor
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LogsRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SurfingRoute
import com.example.ui.navigation.TasksRoute
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SurfingScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.DarkNavBg
import com.example.ui.theme.DarkNavPill
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import kotlin.reflect.KClass

private data class NavEntry(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val routeClass: KClass<*>
)

@Composable
fun PRSocialApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.snapshot.settings
    val strings = remember(settings.language) { stringsFor(settings.language) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navItems = remember(strings) {
        listOf(
            NavEntry(HomeRoute, strings.navHome, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, HomeRoute::class),
            NavEntry(TasksRoute, strings.navTasks, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, TasksRoute::class),
            NavEntry(SurfingRoute, strings.navSurfing, Icons.Filled.Explore, Icons.Outlined.Explore, SurfingRoute::class),
            NavEntry(LogsRoute, strings.navLogs, Icons.Filled.History, Icons.Outlined.History, LogsRoute::class),
            NavEntry(SettingsRoute, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings, SettingsRoute::class)
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navContainerColor = if (settings.darkMode) DarkNavBg else MaterialTheme.colorScheme.surface
    val navIndicatorColor = if (settings.darkMode) DarkNavPill else MaterialTheme.colorScheme.primaryContainer

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = navContainerColor) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.routeClass) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = navIndicatorColor,
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                if (useRail) {
                    NavigationRail(
                        containerColor = navContainerColor,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.routeClass) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            uiState = uiState,
                            strings = strings,
                            onStart = viewModel::startSimulator,
                            onStop = viewModel::stopSimulator,
                            onRefresh = viewModel::syncNow,
                            onOpenTasks = { navigateTopLevel(TasksRoute) },
                            onOpenSurfing = { navigateTopLevel(SurfingRoute) }
                        )
                    }
                    composable<TasksRoute> {
                        TasksScreen(
                            uiState = uiState,
                            strings = strings,
                            onStart = viewModel::startSimulator,
                            onStop = viewModel::stopSimulator,
                            onRefillQueue = viewModel::refillInstagramTasks
                        )
                    }
                    composable<SurfingRoute> {
                        SurfingScreen(
                            uiState = uiState,
                            strings = strings,
                            onStartWatch = viewModel::startSurfWatcher,
                            onStopWatch = viewModel::stopSurfWatcher,
                            onResetVideos = viewModel::resetSurfVideos
                        )
                    }
                    composable<LogsRoute> {
                        LogsScreen(
                            uiState = uiState,
                            strings = strings,
                            onClearLogs = viewModel::clearLogs
                        )
                    }
                    composable<SettingsRoute> {
                        SettingsScreen(
                            settings = settings,
                            strings = strings,
                            onSaveSpeed = viewModel::saveSpeedSettings,
                            onSaveBreaks = viewModel::saveBreakSettings,
                            onDarkModeChange = viewModel::setDarkMode,
                            onLanguageChange = viewModel::setLanguage,
                            onNotificationsChange = viewModel::updateNotifications,
                            onSaveSyncInterval = viewModel::saveSyncInterval,
                            onLogoutClearSession = viewModel::clearPrSocialSession
                        )
                    }
                }
            }
        }
    }
}
