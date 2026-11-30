package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.island.localization.AppStrings
import com.example.island.localization.LocalAppStrings
import com.example.island.model.IslandPresentationMode
import com.example.island.ui.AllEventsFullScreenOverlay
import com.example.island.ui.LocalIslandBoundsReporter
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.TestLabScreen
import com.example.ui.theme.DynamicIslandTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.MainViewModel

private enum class AppDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TEST("test", Icons.Rounded.Science, Icons.Outlined.Science, "nav_test"),
    SETTINGS("settings", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_settings");

    fun label(strings: AppStrings): String = when (this) {
        HOME -> strings.navHome
        TEST -> strings.navTest
        SETTINGS -> strings.navSettings
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DynamicIslandTheme {
                DynamicIslandCompanionApp()
            }
        }
    }
}

@Composable
private fun DynamicIslandCompanionApp(
    viewModel: MainViewModel = viewModel()
) {
    val islandState by viewModel.islandState.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()

    // Automatically refresh permission statuses whenever user returns from Android Settings
    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose {}
    }

    val appStrings = AppStrings.forLanguage(islandState.settings.appLanguage)

    var islandWindowBounds by remember { mutableStateOf<Rect?>(null) }
    var rootOriginInWindow by remember { mutableStateOf<Rect?>(null) }

    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        LocalIslandBoundsReporter provides { rect -> islandWindowBounds = rect }
    ) {
        when {
            !islandState.isSettingsLoaded -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBackground)
                )
            }
            !islandState.settings.hasSelectedLanguage -> {
                LanguageSelectionScreen(
                    onSelectLanguage = viewModel::selectAppLanguage
                )
            }
            else -> {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                val destinations = AppDestination.entries

                val navigateTo: (String) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBackground)
                        .onGloballyPositioned { coords ->
                            rootOriginInWindow = coords.boundsInWindow()
                        }
                        .pointerInput(islandState.presentationMode, islandState.isAllEventsOpen) {
                            if (islandState.presentationMode != IslandPresentationMode.EXPANDED || islandState.isAllEventsOpen) {
                                return@pointerInput
                            }
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val pillRect = islandWindowBounds
                                val rootRect = rootOriginInWindow
                                if (pillRect != null && rootRect != null) {
                                    val touchWindowX = rootRect.left + down.position.x
                                    val touchWindowY = rootRect.top + down.position.y
                                    if (touchWindowX < pillRect.left ||
                                        touchWindowX > pillRect.right ||
                                        touchWindowY < pillRect.top ||
                                        touchWindowY > pillRect.bottom
                                    ) {
                                        viewModel.islandCallbacks.onCollapse()
                                    }
                                }
                            }
                        }
                ) {
                    val useRail = maxWidth >= 640.dp

                    Scaffold(
                        containerColor = ObsidianBackground,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = SurfaceElevated,
                                    tonalElevation = 0.dp
                                ) {
                                    destinations.forEach { dest ->
                                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                        val destLabel = dest.label(appStrings)
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTo(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = destLabel
                                                )
                                            },
                                            label = { Text(destLabel) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = ElectricBlue,
                                                selectedTextColor = ElectricBlue,
                                                indicatorColor = ElectricBlueSoft,
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted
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
                            if (useRail) {
                                NavigationRail(
                                    containerColor = SurfaceElevated,
                                    contentColor = Color.White
                                ) {
                                    destinations.forEach { dest ->
                                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                        val destLabel = dest.label(appStrings)
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateTo(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = destLabel
                                                )
                                            },
                                            label = { Text(destLabel) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = ElectricBlue,
                                                selectedTextColor = ElectricBlue,
                                                indicatorColor = ElectricBlueSoft,
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted
                                            ),
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = AppDestination.HOME.route,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(AppDestination.HOME.route) {
                                    HomeScreen(
                                        islandState = islandState,
                                        permissions = permissions,
                                        callbacks = viewModel.islandCallbacks,
                                        onToggleOverlay = viewModel::toggleMasterOverlay,
                                        onRefreshPermissions = viewModel::refreshPermissions,
                                        onOpenTestLab = { navigateTo(AppDestination.TEST.route) }
                                    )
                                }
                                composable(AppDestination.TEST.route) {
                                    TestLabScreen(
                                        islandState = islandState,
                                        callbacks = viewModel.islandCallbacks,
                                        viewModel = viewModel
                                    )
                                }
                                composable(AppDestination.SETTINGS.route) {
                                    CustomizationScreen(
                                        settings = islandState.settings,
                                        observedAppPackages = islandState.observedAppPackages,
                                        onUpdateSettings = viewModel::updateSettings,
                                        onResetGeometry = viewModel::resetGeometry
                                    )
                                }
                            }
                        }
                    }

                    val isSystemOverlayActive = islandState.settings.isEnabled &&
                        (islandState.isOverlayRunning || islandState.isAccessibilityRunning)

                    if (!isSystemOverlayActive) {
                        BackHandler(enabled = islandState.isAllEventsOpen) {
                            viewModel.islandCallbacks.onCloseAllEvents()
                        }
                        AnimatedVisibility(
                            visible = islandState.isAllEventsOpen,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            AllEventsFullScreenOverlay(
                                state = islandState,
                                callbacks = viewModel.islandCallbacks
                            )
                        }
                    }
                }
            }
        }
    }
}
