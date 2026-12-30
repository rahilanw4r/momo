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
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.rahilanw4r.momo.core.designsystem.components.MomoNavDestination
import io.github.rahilanw4r.momo.core.designsystem.components.MomoNavigationBar
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoMotion
import io.github.rahilanw4r.momo.ui.assistant.AssistantScreen
import io.github.rahilanw4r.momo.ui.automations.AutomationsScreen
import io.github.rahilanw4r.momo.ui.onboarding.OnboardingScreen
import io.github.rahilanw4r.momo.ui.settings.AboutScreen
import io.github.rahilanw4r.momo.ui.settings.GeneralSettingsScreen
import io.github.rahilanw4r.momo.ui.settings.PermissionsScreen
import io.github.rahilanw4r.momo.ui.settings.PrivacySettingsScreen
import io.github.rahilanw4r.momo.ui.settings.ProviderConfigScreen
import io.github.rahilanw4r.momo.ui.settings.ProvidersScreen
import io.github.rahilanw4r.momo.ui.settings.SettingsRootScreen
import io.github.rahilanw4r.momo.ui.settings.SettingsViewModel
import io.github.rahilanw4r.momo.ui.tasks.ApprovalScreen
import io.github.rahilanw4r.momo.ui.tasks.TaskDetailsScreen
import io.github.rahilanw4r.momo.ui.tasks.TasksScreen
import kotlinx.serialization.Serializable

@Serializable data object OnboardingRoute
@Serializable data object AssistantRoute
@Serializable data object TasksRoute
@Serializable data class TaskDetailsRoute(val taskId: String)
@Serializable data class ApprovalRoute(val approvalId: String)
@Serializable data object AutomationsRoute
@Serializable data object SettingsRoute
@Serializable data object ProvidersRoute
@Serializable data object ProviderConfigRoute
@Serializable data object PrivacyRoute
@Serializable data object PermissionsRoute
@Serializable data object GeneralRoute
@Serializable data object AboutRoute

private val topLevelDestinations = listOf(
    MomoNavDestination("assistant", "Assistant", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    MomoNavDestination("tasks", "Tasks", Icons.Filled.Checklist, Icons.Outlined.Checklist),
    MomoNavDestination("automations", "Automations", Icons.Filled.Repeat, Icons.Outlined.Repeat),
    MomoNavDestination("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
)

private fun routeForId(id: String): Any = when (id) {
    "assistant" -> AssistantRoute
    "tasks" -> TasksRoute
    "automations" -> AutomationsRoute
    "settings" -> SettingsRoute
    else -> AssistantRoute
}

@Composable
fun MomoAppRoot(
    onboardingCompleted: Boolean,
) {
    val navController = rememberNavController()
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val selectedTopLevelId = when {
        currentDestination?.hasRoute<AssistantRoute>() == true -> "assistant"
        currentDestination?.hasRoute<TasksRoute>() == true -> "tasks"
        currentDestination?.hasRoute<AutomationsRoute>() == true -> "automations"
        currentDestination?.hasRoute<SettingsRoute>() == true -> "settings"
        else -> null
    }
    val isTopLevel = selectedTopLevelId != null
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
                MomoNavigationBar(
                    destinations = topLevelDestinations,
                    selectedId = selectedTopLevelId,
                    onSelect = { dest -> navigateTopLevel(routeForId(dest.id)) },
                )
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
                        val selected = dest.id == selectedTopLevelId
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(routeForId(dest.id)) },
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
                    enterTransition = { MomoMotion.screenEnter() },
                    exitTransition = { MomoMotion.screenExit() },
                    popEnterTransition = { MomoMotion.screenPopEnter() },
                    popExitTransition = { MomoMotion.screenPopExit() },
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
                            onOpenTask = { taskId -> navController.navigate(TaskDetailsRoute(taskId)) },
                        )
                    }
                    composable<TasksRoute> {
                        TasksScreen(
                            onOpenTask = { taskId -> navController.navigate(TaskDetailsRoute(taskId)) },
                        )
                    }
                    composable<TaskDetailsRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<TaskDetailsRoute>()
                        TaskDetailsScreen(
                            taskId = route.taskId,
                            onBack = { navController.popBackStack() },
                            onOpenApproval = { approvalId -> navController.navigate(ApprovalRoute(approvalId)) },
                        )
                    }
                    composable<ApprovalRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<ApprovalRoute>()
                        ApprovalScreen(
                            approvalId = route.approvalId,
                            onBack = { navController.popBackStack() },
                            onDecisionComplete = { navController.popBackStack() },
                        )
                    }
                    composable<AutomationsRoute> {
                        AutomationsScreen()
                    }
                    composable<SettingsRoute> {
                        SettingsRootScreen(
                            viewModel = settingsViewModel,
                            onOpenProviders = { navController.navigate(ProvidersRoute) },
                            onOpenPrivacy = { navController.navigate(PrivacyRoute) },
                            onOpenPermissions = { navController.navigate(PermissionsRoute) },
                            onOpenGeneral = { navController.navigate(GeneralRoute) },
                            onOpenAbout = { navController.navigate(AboutRoute) },
                        )
                    }
                    composable<PermissionsRoute> {
                        PermissionsScreen(onBack = { navController.popBackStack() })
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
