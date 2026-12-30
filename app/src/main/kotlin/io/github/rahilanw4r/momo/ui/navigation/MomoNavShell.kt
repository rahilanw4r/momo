package io.github.rahilanw4r.momo.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.rahilanw4r.momo.ui.assistant.AssistantScreen
import io.github.rahilanw4r.momo.ui.automations.AutomationsScreen
import io.github.rahilanw4r.momo.ui.onboarding.OnboardingScreen
import io.github.rahilanw4r.momo.ui.settings.AboutScreen
import io.github.rahilanw4r.momo.ui.settings.GeneralSettingsScreen
import io.github.rahilanw4r.momo.ui.settings.PrivacySettingsScreen
import io.github.rahilanw4r.momo.ui.settings.ProviderConfigScreen
import io.github.rahilanw4r.momo.ui.settings.ProvidersScreen
import io.github.rahilanw4r.momo.ui.settings.SettingsRootScreen
import io.github.rahilanw4r.momo.ui.settings.SettingsViewModel
import io.github.rahilanw4r.momo.ui.tasks.TasksScreen
import kotlinx.serialization.Serializable

@Serializable data object OnboardingRoute
@Serializable data object AssistantRoute
@Serializable data object TasksRoute
@Serializable data object AutomationsRoute
@Serializable data object SettingsRoute
@Serializable data object ProvidersRoute
@Serializable data object ProviderConfigRoute
@Serializable data object PrivacyRoute
@Serializable data object GeneralRoute
@Serializable data object AboutRoute

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(AssistantRoute, "Assistant", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    TopLevelDestination(TasksRoute, "Tasks", Icons.Filled.Checklist, Icons.Outlined.Checklist),
    TopLevelDestination(AutomationsRoute, "Automations", Icons.Filled.Repeat, Icons.Outlined.Repeat),
    TopLevelDestination(SettingsRoute, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
fun MomoAppRoot(
    onboardingCompleted: Boolean,
) {
    val navController = rememberNavController()
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isTopLevel = currentDestination != null && (
        currentDestination.hasRoute<AssistantRoute>() ||
            currentDestination.hasRoute<TasksRoute>() ||
            currentDestination.hasRoute<AutomationsRoute>() ||
            currentDestination.hasRoute<SettingsRoute>()
        )

    val useRail = LocalConfiguration.current.screenWidthDp >= 600

    val navigateTopLevel: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val startDestination: Any = if (onboardingCompleted) AssistantRoute else OnboardingRoute

    Scaffold(
        bottomBar = {
            if (isTopLevel && !useRail) {
                NavigationBar {
                    topLevelDestinations.forEach { dest ->
                        val selected = when (dest.route) {
                            AssistantRoute -> currentDestination?.hasRoute<AssistantRoute>() == true
                            TasksRoute -> currentDestination?.hasRoute<TasksRoute>() == true
                            AutomationsRoute -> currentDestination?.hasRoute<AutomationsRoute>() == true
                            SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                            else -> false
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                )
                            },
                            label = { Text(dest.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (isTopLevel && useRail) {
                NavigationRail {
                    topLevelDestinations.forEach { dest ->
                        val selected = when (dest.route) {
                            AssistantRoute -> currentDestination?.hasRoute<AssistantRoute>() == true
                            TasksRoute -> currentDestination?.hasRoute<TasksRoute>() == true
                            AutomationsRoute -> currentDestination?.hasRoute<AutomationsRoute>() == true
                            SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                            else -> false
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                )
                            },
                            label = { Text(dest.label) },
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                ) {
                    composable<OnboardingRoute> {
                        OnboardingScreen(
                            onFinish = {
                                settingsViewModel.setOnboardingCompleted(true)
                                navController.navigate(AssistantRoute) {
                                    popUpTo<OnboardingRoute> { inclusive = true }
                                }
                            },
                            onAddProvider = {
                                settingsViewModel.startNewProvider()
                                navController.navigate(ProviderConfigRoute)
                            },
                        )
                    }
                    composable<AssistantRoute> {
                        AssistantScreen(
                            onOpenProviders = { navController.navigate(ProvidersRoute) },
                        )
                    }
                    composable<TasksRoute> {
                        TasksScreen()
                    }
                    composable<AutomationsRoute> {
                        AutomationsScreen()
                    }
                    composable<SettingsRoute> {
                        SettingsRootScreen(
                            onOpenProviders = { navController.navigate(ProvidersRoute) },
                            onOpenPrivacy = { navController.navigate(PrivacyRoute) },
                            onOpenGeneral = { navController.navigate(GeneralRoute) },
                            onOpenAbout = { navController.navigate(AboutRoute) },
                        )
                    }
                    composable<ProvidersRoute> {
                        ProvidersScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() },
                            onAddProvider = { navController.navigate(ProviderConfigRoute) },
                            onEditProvider = { navController.navigate(ProviderConfigRoute) },
                        )
                    }
                    composable<ProviderConfigRoute> {
                        ProviderConfigScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable<PrivacyRoute> {
                        PrivacySettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable<GeneralRoute> {
                        GeneralSettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable<AboutRoute> {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
