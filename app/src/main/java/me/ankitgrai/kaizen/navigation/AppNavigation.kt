package me.ankitgrai.kaizen.navigation

import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import me.ankitgrai.kaizen.ui.components.CurrentScreen
import me.ankitgrai.kaizen.ui.components.FloatingNavigationBar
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

private object Routes{
    const val SPLASH = "splash"
    const val OVERVIEW = "overview"
    const val APPS = "apps"
    const val HISTORY = "history"
    const val APP_DETAILS = "app_details/{packageName}"
    const val SETTINGS = "settings"
    const val SETTINGS_SCREEN_TIME = "settings/screen_time"
    const val SETTINGS_REELS = "settings/reels"
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_WIDGETS = "settings/widgets"
    const val REELS = "reels"
    const val MANAGE_CATEGORIES = "manage_categories"

    fun settings(page: SettingsPage): String = when (page) {
        SettingsPage.Menu -> SETTINGS
        SettingsPage.ScreenTime -> SETTINGS_SCREEN_TIME
        SettingsPage.Reels -> SETTINGS_REELS
        SettingsPage.Appearance -> SETTINGS_APPEARANCE
        SettingsPage.Widgets -> SETTINGS_WIDGETS
    }
}

@Composable
fun AppNavigation(){
    val navController  = rememberNavController()
    val usageViewModel: UsageViewModel = viewModel()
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
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.navigationBars)
    ) {
        innerPadding ->
        val backSlide = rememberBackSlide(navController)
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { tabEnter(initialState, targetState) },
            exitTransition = { tabExit(initialState, targetState) },
            // scaleOut is what keeps a hold in preview. A plain slide runs to the end and
            // looks like the page already changed. The visible motion is the progress slide.
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { revealAnchor() },
            predictivePopEnterTransition = { EnterTransition.None },
            predictivePopExitTransition = { revealAnchor() },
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
                    }
                )
            }
            composable(Routes.OVERVIEW) { entry ->
                ScreenSurface(entry.id, backSlide) {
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
                        onSeeReelHistory = {
                            navController.navigate(Routes.REELS)
                        },
                    )
                }
                }
            }
            composable(Routes.REELS) { entry ->
                ScreenSurface(entry.id, backSlide) {
                    ReelDetailScreen(
                        onBack = { navController.popBackStack() },
                        usageViewModel = usageViewModel,
                    )
                }
            }
            for ((route, page) in listOf(
                Routes.SETTINGS to SettingsPage.Menu,
                Routes.SETTINGS_SCREEN_TIME to SettingsPage.ScreenTime,
                Routes.SETTINGS_REELS to SettingsPage.Reels,
                Routes.SETTINGS_APPEARANCE to SettingsPage.Appearance,
                Routes.SETTINGS_WIDGETS to SettingsPage.Widgets,
            )) {
                composable(route) { entry ->
                    ScreenSurface(entry.id, backSlide) {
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
            composable(Routes.MANAGE_CATEGORIES) { entry ->
                ScreenSurface(entry.id, backSlide) {
                    ManageCategoriesScreen(
                        onBack = { navController.popBackStack() },
                        usageViewModel = usageViewModel,
                    )
                }
            }
            composable(Routes.APPS) { entry ->
                ScreenSurface(entry.id, backSlide) {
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

                ScreenSurface(backStackEntry.id, backSlide) {
                    AppDetailsScreen(
                        packageName = packageName,
                        onBack = {
                            navController.popBackStack()
                        },
                        usageViewModel = usageViewModel
                    )
                }
            }
            composable(Routes.HISTORY) { entry ->
                ScreenSurface(entry.id, backSlide) {
                    TabDestination(CurrentScreen.History, openTab) {
                        HistoryScreen(usageViewModel = usageViewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabDestination(
    selected: CurrentScreen,
    onScreenSelected: (CurrentScreen) -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        content()
        FloatingNavigationBar(
            selectedDestination = selected,
            onScreenSelected = onScreenSelected,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
        )
    }
}
private fun tabIndex(route: String?): Int? = when (route) {
    Routes.OVERVIEW -> 0
    Routes.APPS -> 1
    Routes.HISTORY -> 2
    else -> null
}

private fun tabEnter(
    initial: NavBackStackEntry,
    target: NavBackStackEntry
): EnterTransition {
    val from = tabIndex(initial.destination.route)
    val to = tabIndex(target.destination.route)
    if (from == null || to == null) return fadeIn(tween(220))
    val forward = to > from
    return slideInHorizontally(
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        initialOffsetX = { fullWidth -> if (forward) fullWidth / 5 else -fullWidth / 5 }
    ) + fadeIn(tween(200))
}

private fun tabExit(
    initial: NavBackStackEntry,
    target: NavBackStackEntry
): ExitTransition {
    val from = tabIndex(initial.destination.route)
    val to = tabIndex(target.destination.route)
    if (from == null || to == null) return fadeOut(tween(180))
    val forward = to > from
    return slideOutHorizontally(
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        targetOffsetX = { fullWidth -> if (forward) -fullWidth / 6 else fullWidth / 6 }
    ) + fadeOut(tween(160))
}

@Composable
private fun ScreenSurface(
    entryId: String,
    slide: BackSlide,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (entryId == slide.entryId && slide.fraction != 0f) {
                    translationX = slide.sign * slide.fraction * size.width * 0.28f
                }
            }
            .background(MaterialTheme.colorScheme.background)
    ) {
        content()
    }
}

private fun revealAnchor(): ExitTransition = scaleOut(
    targetScale = 0.94f,
    transformOrigin = TransformOrigin(pivotFractionX = 1f, pivotFractionY = 0.5f),
)

private class BackSlide(
    val entryId: String?,
    val fraction: Float,
    val sign: Int,
)

@Composable
private fun rememberBackSlide(navController: androidx.navigation.NavHostController): BackSlide {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val gesture = if (dispatcher == null) {
        NavigationEventTransitionState.Idle
    } else {
        dispatcher.transitionState.collectAsStateWithLifecycle().value
    }
    val currentId = navController.currentBackStackEntryAsState().value?.id
    var ownerId by remember { mutableStateOf<String?>(null) }
    var sign by remember { mutableIntStateOf(1) }
    val tracking = gesture is NavigationEventTransitionState.InProgress &&
        gesture.direction == NavigationEventTransitionState.TRANSITIONING_BACK &&
        navController.previousBackStackEntry != null
    val progress = if (tracking) {
        ownerId = currentId
        sign = if (gesture.latestEvent.swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1
        gesture.latestEvent.progress
    } else {
        0f
    }
    val fraction by animateFloatAsState(
        targetValue = progress,
        animationSpec = if (tracking) snap() else tween(180),
        label = "predictiveSlide",
    )
    if (!tracking && fraction == 0f) ownerId = null
    return BackSlide(ownerId, fraction, sign)
}

@RequiresApi(Build.VERSION_CODES.S)
@Preview
@Composable
private fun AppNavigationPreview() {
    KaizenTheme(darkTheme = true) {
        AppNavigation()
    }
}

