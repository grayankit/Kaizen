package me.ankitgrai.kaizen.navigation

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import me.ankitgrai.kaizen.ui.components.CurrentScreen
import me.ankitgrai.kaizen.ui.components.FloatingNavigationBar
import me.ankitgrai.kaizen.ui.components.floatingNavBarBottomSpace
import me.ankitgrai.kaizen.ui.design.LocalTabBarClearance
import me.ankitgrai.kaizen.ui.design.WindowWidthClass
import me.ankitgrai.kaizen.ui.design.windowWidthClassFor
import me.ankitgrai.kaizen.ui.screens.AppDetailsScreen
import me.ankitgrai.kaizen.ui.screens.AppsScreen
import me.ankitgrai.kaizen.ui.screens.HistoryScreen
import me.ankitgrai.kaizen.ui.screens.ManageCategoriesScreen
import me.ankitgrai.kaizen.ui.screens.OverviewScreen
import me.ankitgrai.kaizen.ui.screens.ReelDetailScreen
import me.ankitgrai.kaizen.ui.screens.SettingsPage
import me.ankitgrai.kaizen.ui.screens.SettingsScreen
import me.ankitgrai.kaizen.ui.screens.SplashScreen
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.viewmodel.UsageViewModel

private object Routes {
    const val SPLASH = "splash"
    const val OVERVIEW = "overview"
    const val APPS = "apps"
    const val HISTORY = "history"
    const val APP_DETAILS = "app_details/{packageName}"
    const val SETTINGS = "settings"
    const val SETTINGS_SCREEN_TIME = "settings/screen_time"
    const val SETTINGS_CATEGORY_GOALS = "settings/category_goals"
    const val SETTINGS_ALERTS = "settings/alerts"
    const val SETTINGS_REELS = "settings/reels"
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_GRAPH = "settings/graph"
    const val SETTINGS_WIDGETS = "settings/widgets"
    const val SETTINGS_BACKUP = "settings/backup"
    const val REELS = "reels"
    const val MANAGE_CATEGORIES = "manage_categories"

    fun settings(page: SettingsPage): String = when (page) {
        SettingsPage.Menu -> SETTINGS
        SettingsPage.ScreenTime -> SETTINGS_SCREEN_TIME
        SettingsPage.CategoryGoals -> SETTINGS_CATEGORY_GOALS
        SettingsPage.Alerts -> SETTINGS_ALERTS
        SettingsPage.Reels -> SETTINGS_REELS
        SettingsPage.Appearance -> SETTINGS_APPEARANCE
        SettingsPage.Graph -> SETTINGS_GRAPH
        SettingsPage.Widgets -> SETTINGS_WIDGETS
        SettingsPage.Backup -> SETTINGS_BACKUP
    }
}

@Composable
fun AppNavigation(
    requestedShortcut: ShortcutTarget? = null,
    onShortcutHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val usageViewModel: UsageViewModel = viewModel()
    var splashFinished by rememberSaveable { mutableStateOf(false) }
    val darkBackground = MaterialTheme.colorScheme.background.luminance() < 0.5f
    SystemBarAppearance(darkBackground = darkBackground)
    val openTab: (CurrentScreen) -> Unit = { destination ->
        val route = when (destination) {
            CurrentScreen.Overview -> Routes.OVERVIEW
            CurrentScreen.Apps -> Routes.APPS
            CurrentScreen.History -> Routes.HISTORY
        }
        if (route != navController.currentDestination?.route) {
            navController.navigate(route) {
                popUpTo(Routes.OVERVIEW) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    LaunchedEffect(requestedShortcut, splashFinished) {
        val target = requestedShortcut ?: return@LaunchedEffect
        if (!splashFinished) return@LaunchedEffect
        when (target) {
            ShortcutTarget.Overview -> openTab(CurrentScreen.Overview)
            ShortcutTarget.History -> openTab(CurrentScreen.History)
            ShortcutTarget.Reels -> navController.navigate(Routes.REELS) {
                popUpTo(Routes.OVERVIEW) { saveState = true }
                launchSingleTop = true
            }
            ShortcutTarget.Settings -> navController.navigate(Routes.SETTINGS) {
                popUpTo(Routes.OVERVIEW) { saveState = true }
                launchSingleTop = true
            }
        }
        onShortcutHandled()
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.navigationBars)
    ) { innerPadding ->
        BackPreviewHost(navController) {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                enterTransition = { pageEnter(isForward(initialState, targetState)) },
                exitTransition = { pageExit(isForward(initialState, targetState)) },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { backExit() },
                predictivePopEnterTransition = { EnterTransition.None },
                predictivePopExitTransition = { backExit() },
            ) {
                // Splash is the first screen shown. No top/bottom bar on it.
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onSplashFinished = {
                            navController.navigate(Routes.OVERVIEW) {
                                // Remove splash from the back stack so pressing Back
                                // from Overview exits the app instead of returning here
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                            splashFinished = true
                        }
                    )
                }
                composable(Routes.OVERVIEW) {
                    ScreenSurface(centerContent = false) {
                        TabDestination(CurrentScreen.Overview, openTab) {
                            OverviewScreen(
                                usageViewModel = usageViewModel,
                                onAppClick = { packageName ->
                                    navController.navigate(
                                        "app_details/${Uri.encode(packageName)}"
                                    )
                                },
                                onOpenSettings = {
                                    navController.navigate(Routes.SETTINGS)
                                },
                                onEditCategoryGoals = {
                                    navController.navigate(Routes.SETTINGS_CATEGORY_GOALS) {
                                        launchSingleTop = true
                                    }
                                },
                                onSeeReelHistory = {
                                    navController.navigate(Routes.REELS)
                                },
                                onSetupReels = {
                                    navController.navigate(Routes.SETTINGS_REELS) {
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }
                    }
                }
                composable(Routes.REELS) {
                    ScreenSurface {
                        ReelDetailScreen(
                            onBack = { navController.popBackStack() },
                            onSetupReels = {
                                navController.navigate(Routes.SETTINGS_REELS) {
                                    launchSingleTop = true
                                }
                            },
                            usageViewModel = usageViewModel,
                        )
                    }
                }
                for ((route, page) in listOf(
                    Routes.SETTINGS to SettingsPage.Menu,
                    Routes.SETTINGS_SCREEN_TIME to SettingsPage.ScreenTime,
                    Routes.SETTINGS_CATEGORY_GOALS to SettingsPage.CategoryGoals,
                    Routes.SETTINGS_ALERTS to SettingsPage.Alerts,
                    Routes.SETTINGS_REELS to SettingsPage.Reels,
                    Routes.SETTINGS_APPEARANCE to SettingsPage.Appearance,
                    Routes.SETTINGS_GRAPH to SettingsPage.Graph,
                    Routes.SETTINGS_WIDGETS to SettingsPage.Widgets,
                    Routes.SETTINGS_BACKUP to SettingsPage.Backup,
                )) {
                    composable(route) {
                        ScreenSurface {
                            SettingsScreen(
                                page = page,
                                onBack = { navController.popBackStack() },
                                onOpenPage = { next ->
                                    navController.navigate(Routes.settings(next)) {
                                        launchSingleTop = true
                                    }
                                },
                                onManageCategories = {
                                    navController.navigate(Routes.MANAGE_CATEGORIES)
                                },
                                usageViewModel = usageViewModel,
                            )
                        }
                    }
                }
                composable(Routes.MANAGE_CATEGORIES) {
                    ScreenSurface {
                        ManageCategoriesScreen(
                            onBack = { navController.popBackStack() },
                            usageViewModel = usageViewModel,
                        )
                    }
                }
                composable(Routes.APPS) {
                    ScreenSurface(centerContent = false) {
                        TabDestination(CurrentScreen.Apps, openTab) {
                            AppsScreen(
                                usageViewModel = usageViewModel,
                                onAppClick = { packageName ->
                                    navController.navigate(
                                        "app_details/${Uri.encode(packageName)}"
                                    )
                                }
                            )
                        }
                    }
                }
                composable(
                    route = Routes.APP_DETAILS,
                    arguments = listOf(
                        navArgument("packageName") {
                            type = NavType.StringType
                        }
                    )
                ) { backStackEntry ->
                    val packageName = Uri.decode(
                        backStackEntry.arguments?.getString("packageName").orEmpty()
                    )

                    ScreenSurface {
                        AppDetailsScreen(
                            packageName = packageName,
                            onBack = {
                                navController.popBackStack()
                            },
                            usageViewModel = usageViewModel
                        )
                    }
                }
                composable(Routes.HISTORY) {
                    ScreenSurface(centerContent = false) {
                        TabDestination(CurrentScreen.History, openTab) {
                            HistoryScreen(
                                usageViewModel = usageViewModel,
                                onAppClick = { packageName ->
                                    navController.navigate(
                                        "app_details/${Uri.encode(packageName)}"
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemBarAppearance(darkBackground: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val activity = view.context as? ComponentActivity ?: return
    SideEffect {
        val statusStyle = SystemBarStyle.auto(
            AndroidColor.TRANSPARENT,
            AndroidColor.TRANSPARENT,
        ) { _ -> darkBackground }
        val navigationStyle = SystemBarStyle.auto(
            AndroidColor.argb(0xe6, 0xff, 0xff, 0xff),
            AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b),
        ) { _ -> darkBackground }
        activity.enableEdgeToEdge(
            statusBarStyle = statusStyle,
            navigationBarStyle = navigationStyle,
        )
    }
}

@Composable
private fun TabDestination(
    selected: CurrentScreen,
    onScreenSelected: (CurrentScreen) -> Unit,
    content: @Composable () -> Unit,
) {
    when (windowWidthClassFor(LocalConfiguration.current.screenWidthDp)) {
        WindowWidthClass.Compact -> CompactTabDestination(selected, onScreenSelected, content)
        WindowWidthClass.Medium,
        WindowWidthClass.Expanded -> ExpandedTabDestination(selected, onScreenSelected, content)
    }
}

@Composable
private fun CompactTabDestination(
    selected: CurrentScreen,
    onScreenSelected: (CurrentScreen) -> Unit,
    content: @Composable () -> Unit,
) {
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val bottomSpace = floatingNavBarBottomSpace()
    val clearance = bottomSpace + 20.dp
    val scrimHeight = bottomSpace + 28.dp
    CompositionLocalProvider(LocalTabBarClearance provides clearance) {
        Box(Modifier.fillMaxSize()) {
            content()
            if (!imeVisible) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(scrimHeight)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.12f to MaterialTheme.colorScheme.background,
                                    1f to MaterialTheme.colorScheme.background,
                                ),
                            ),
                        ),
                )
                FloatingNavigationBar(
                    selectedDestination = selected,
                    onScreenSelected = onScreenSelected,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun ExpandedTabDestination(
    selected: CurrentScreen,
    onScreenSelected: (CurrentScreen) -> Unit,
    content: @Composable () -> Unit,
) {
    val navBars = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    CompositionLocalProvider(LocalTabBarClearance provides navBars + 24.dp) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(
                modifier = Modifier
                    .fillMaxHeight()
                    .navigationBarsPadding(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                windowInsets = WindowInsets(0.dp),
            ) {
                CurrentScreen.entries.forEach { screen ->
                    val (label, icon) = when (screen) {
                        CurrentScreen.Overview ->
                            stringResource(R.string.nav_overview) to Icons.Outlined.Dashboard
                        CurrentScreen.Apps ->
                            stringResource(R.string.nav_apps) to Icons.Outlined.Apps
                        CurrentScreen.History ->
                            stringResource(R.string.nav_history) to Icons.Outlined.History
                    }
                    NavigationRailItem(
                        selected = selected == screen,
                        onClick = { onScreenSelected(screen) },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        },
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize(),
                ) {
                    content()
                }
            }
        }
    }
}

private fun tabIndex(route: String?): Int? = when (route) {
    Routes.OVERVIEW -> 0
    Routes.APPS -> 1
    Routes.HISTORY -> 2
    else -> null
}

// Tab switches move in the direction of the tab bar; pushes and deeper navigation
// always move forward.
private fun isForward(initial: NavBackStackEntry, target: NavBackStackEntry): Boolean {
    val from = tabIndex(initial.destination.route)
    val to = tabIndex(target.destination.route)
    return from == null || to == null || to >= from
}

// Every navigation in the app uses the same horizontal page slide. Pushing moves the
// new page in from the trailing edge while the old page exits to the leading edge.
// Going back slides the current page out to the trailing edge, uncovering the previous
// page from the leading edge. Back transitions are seekable, so predictive back holds
// the slide at the gesture progress.
private const val PAGE_DURATION_MS = 280

// Predictive back reports progress up to 1.0 even while the gesture is still held.
// Mapping that onto the first part of the back slide keeps both pages visible during a
// hold; releasing then finishes the same slide.
private const val BACK_PREVIEW_PROGRESS = 0.35f

private fun pageEnter(forward: Boolean): EnterTransition = slideInHorizontally(
    animationSpec = tween(PAGE_DURATION_MS, easing = FastOutSlowInEasing),
    initialOffsetX = { fullWidth -> if (forward) fullWidth else -fullWidth },
)

private fun pageExit(forward: Boolean): ExitTransition = slideOutHorizontally(
    animationSpec = tween(PAGE_DURATION_MS, easing = FastOutSlowInEasing),
    targetOffsetX = { fullWidth -> if (forward) -fullWidth else fullWidth },
)

private fun backExit(): ExitTransition = slideOutHorizontally(
    animationSpec = tween(PAGE_DURATION_MS, easing = FastOutSlowInEasing),
    targetOffsetX = { fullWidth -> fullWidth },
)

// NavHost receives back events through a root dispatcher fed by a bridge, so the
// progress can be capped for the held predictive back preview without changing how
// the system decides to complete or cancel the gesture.
@Composable
private fun BackPreviewHost(
    navController: NavHostController,
    content: @Composable () -> Unit,
) {
    val parentOwner = checkNotNull(LocalNavigationEventDispatcherOwner.current) {
        "No NavigationEventDispatcherOwner provided via LocalNavigationEventDispatcherOwner"
    }
    val previewOwner = rememberNavigationEventDispatcherOwner(parent = null)
    val backStack by navController.currentBackStack.collectAsStateWithLifecycle()
    // The graph root is a synthetic entry with a null route, so a single real
    // destination still reports size 2. Only destinations the user navigated to count.
    val hasBackEntry = backStack.count { it.destination.route != null } > 1
    val bridge = remember(
        parentOwner.navigationEventDispatcher,
        previewOwner.navigationEventDispatcher,
    ) {
        BackPreviewBridge(
            source = parentOwner.navigationEventDispatcher,
            target = previewOwner.navigationEventDispatcher,
        )
    }
    DisposableEffect(bridge) {
        bridge.install()
        onDispose { bridge.uninstall() }
    }
    SideEffect {
        bridge.isEnabled = hasBackEntry
    }
    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides previewOwner) {
        content()
    }
}

private class BackPreviewBridge(
    private val source: NavigationEventDispatcher,
    private val target: NavigationEventDispatcher,
) {
    private val input = object : NavigationEventInput() {
        fun started(event: NavigationEvent) = dispatchOnBackStarted(event.scaledForPreview())
        fun progressed(event: NavigationEvent) = dispatchOnBackProgressed(event.scaledForPreview())
        fun completed() = dispatchOnBackCompleted()
        fun cancelled() = dispatchOnBackCancelled()
    }

    private val handler = object : NavigationEventHandler<NavigationEventInfo>(
        initialInfo = NavigationEventInfo.None,
        isBackEnabled = false,
    ) {
        override fun onBackStarted(event: NavigationEvent) = input.started(event)
        override fun onBackProgressed(event: NavigationEvent) = input.progressed(event)
        override fun onBackCompleted() = input.completed()
        override fun onBackCancelled() = input.cancelled()
    }

    var isEnabled: Boolean
        get() = handler.isBackEnabled
        set(value) {
            handler.isBackEnabled = value
        }

    fun install() {
        target.addInput(input, NavigationEventDispatcher.PRIORITY_DEFAULT)
        source.addHandler(handler, NavigationEventDispatcher.PRIORITY_DEFAULT)
    }

    fun uninstall() {
        handler.remove()
        target.removeInput(input)
    }
}

private fun NavigationEvent.scaledForPreview(): NavigationEvent = NavigationEvent(
    swipeEdge = swipeEdge,
    progress = progress.coerceIn(0f, BACK_PREVIEW_PROGRESS),
    touchX = touchX,
    touchY = touchY,
    frameTimeMillis = frameTimeMillis,
)

// Screens are transparent, so each destination paints its own opaque background to
// stay solid while it slides over the previous page.
@Composable
private fun ScreenSurface(
    centerContent: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (centerContent) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize(),
                ) {
                    content()
                }
            }
        } else {
            content()
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@Preview
@Composable
private fun AppNavigationPreview() {
    KaizenTheme(darkTheme = true) {
        AppNavigation()
    }
}
