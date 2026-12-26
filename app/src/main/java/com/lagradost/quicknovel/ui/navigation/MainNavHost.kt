package com.lagradost.quicknovel.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.lagradost.cloudstream4.rememberAppSettings
import com.lagradost.cloudstream4.state.ObserveEffect
import com.lagradost.quicknovel.CommonActivity
import com.lagradost.quicknovel.MainActivity
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ui.download.DownloadScreen
import com.lagradost.quicknovel.ui.history.HistoryScreen
import com.lagradost.quicknovel.ui.home.HomeScreen
import com.lagradost.quicknovel.ui.home.HomeViewModel
import com.lagradost.quicknovel.ui.mainpage.MainPageEffect
import com.lagradost.quicknovel.ui.mainpage.MainPageScreen
import com.lagradost.quicknovel.ui.mainpage.MainPageViewModel2
import com.lagradost.quicknovel.ui.opds.OpdsEffect
import com.lagradost.quicknovel.ui.opds.OpdsScreen
import com.lagradost.quicknovel.ui.opds.OpdsViewModel
import com.lagradost.quicknovel.ui.result.ResultScreen
import com.lagradost.quicknovel.ui.result.ResultViewModel2
import com.lagradost.quicknovel.ui.search.SearchScreen
import com.lagradost.quicknovel.ui.settings.SettingsCategory
import com.lagradost.quicknovel.ui.settings.SettingsCategoryDestination
import com.lagradost.quicknovel.ui.settings.SettingsMainScreen
import com.lagradost.quicknovel.ui.settings.search.SettingsSearchScreen
import com.lagradost.quicknovel.ui.updates.UpdatesScreen
import com.lagradost.quicknovel.util.UIHelper.colorFromAttribute

private const val NAV_ANIM_MS = 150

private val navEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    fadeIn(tween(NAV_ANIM_MS))
}

private val navExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    fadeOut(tween(NAV_ANIM_MS))
}

private val pageEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    fadeIn(tween(NAV_ANIM_MS)) + scaleIn(tween(NAV_ANIM_MS), initialScale = 0.9f)
}

private val pageExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    fadeOut(tween(NAV_ANIM_MS)) + scaleOut(tween(NAV_ANIM_MS), targetScale = 0.9f)
}

@Composable
fun MainNavHost(
    navController: NavHostController,
    onReady: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = MainRoutes.DOWNLOAD,
        modifier = modifier,
        enterTransition = navEnter,
        exitTransition = navExit,
        popEnterTransition = navEnter,
        popExitTransition = navExit,
    ) {
        composable(MainRoutes.DOWNLOAD) { DownloadScreen.Content() }
        composable(MainRoutes.UPDATES) { UpdatesScreen.Content() }
        composable(MainRoutes.HISTORY) { HistoryScreen.Content() }
        composable(MainRoutes.SEARCH) { SearchScreen.Content() }
        composable(MainRoutes.SETTINGS) {
            SettingsMainScreen(
                onCategoryClick = { category -> navController.navigate(category.route) },
                onSearchClick = { navController.navigate(MainRoutes.SETTINGS_SEARCH) },
            )
        }
        composable(MainRoutes.SETTINGS_APPEARANCE) {
            SettingsCategoryDestination(
                SettingsCategory.APPEARANCE,
                onNavigateUp = { navController.navigateUp() },
            )
        }
        composable(MainRoutes.SETTINGS_GENERAL) {
            SettingsCategoryDestination(
                SettingsCategory.GENERAL,
                onNavigateUp = { navController.navigateUp() },
            )
        }
        composable(MainRoutes.SETTINGS_READER) {
            SettingsCategoryDestination(
                SettingsCategory.READER,
                onNavigateUp = { navController.navigateUp() },
            )
        }
        composable(MainRoutes.SETTINGS_DOWNLOADS) {
            SettingsCategoryDestination(
                SettingsCategory.DOWNLOADS,
                onNavigateUp = { navController.navigateUp() },
            )
        }
        composable(MainRoutes.SETTINGS_NETWORK) {
            SettingsCategoryDestination(
                SettingsCategory.NETWORK,
                onNavigateUp = { navController.navigateUp() },
            )
        }
        composable(MainRoutes.SETTINGS_ADVANCED) {
            SettingsCategoryDestination(
                SettingsCategory.ADVANCED,
                onNavigateUp = { navController.navigateUp() },
            )
        }
        composable(MainRoutes.SETTINGS_ABOUT) {
            SettingsCategoryDestination(
                SettingsCategory.ABOUT,
                onNavigateUp = { navController.navigateUp() },
            )
        }
        composable(MainRoutes.SETTINGS_SEARCH) {
            SettingsSearchScreen(
                onNavigateUp = { navController.navigateUp() },
                onOpenCategory = { category ->
                    navController.navigate(category.route) {
                        popUpTo(MainRoutes.SETTINGS_SEARCH) { inclusive = true }
                    }
                },
            )
        }
        composable(MainRoutes.HOME) { HomeDestination() }

        composable(
            route = MainRoutes.MAIN_PAGE,
            arguments = listOf(
                navArgument(MainRoutes.API_NAME) { type = NavType.StringType },
                navArgument(MainRoutes.MAIN_CATEGORY) {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument(MainRoutes.ORDER_BY) {
                    type = NavType.IntType
                    defaultValue = 0
                },
                navArgument(MainRoutes.TAG) {
                    type = NavType.IntType
                    defaultValue = 0
                },
            ),
            enterTransition = pageEnter,
            exitTransition = pageExit,
            popEnterTransition = pageEnter,
            popExitTransition = pageExit,
        ) { entry ->
            MainPageDestination(entry)
        }

        composable(
            route = MainRoutes.OPDS,
            arguments = listOf(navArgument(MainRoutes.API_NAME) { type = NavType.StringType }),
            enterTransition = pageEnter,
            exitTransition = pageExit,
            popEnterTransition = pageEnter,
            popExitTransition = pageExit,
        ) { entry ->
            OpdsDestination(entry, onNavigateUp = { navController.navigateUp() })
        }

        composable(
            route = MainRoutes.RESULT,
            arguments = listOf(
                navArgument(MainRoutes.URL) { type = NavType.StringType },
                navArgument(MainRoutes.API_NAME) { type = NavType.StringType },
            ),
            enterTransition = pageEnter,
            exitTransition = pageExit,
            popEnterTransition = pageEnter,
            popExitTransition = pageExit,
        ) { entry ->
            ResultDestination(entry, onNavigateUp = { navController.navigateUp() })
        }
    }

    LaunchedEffect(navController) { onReady() }
}

@Composable
private fun HomeDestination() {
    val viewModel: HomeViewModel = viewModel()
    HomeScreen(apis = viewModel.homeApis) { api -> MainActivity.openMainPage(api.name) }
}

@Composable
private fun MainPageDestination(entry: NavBackStackEntry) {
    val arguments = entry.arguments
    val viewModel: MainPageViewModel2 = viewModel(
        factory = MainPageViewModel2.provideFactory(
            apiName = arguments?.getString(MainRoutes.API_NAME).orEmpty(),
            mainCategory = arguments?.getInt(MainRoutes.MAIN_CATEGORY) ?: 0,
            orderBy = arguments?.getInt(MainRoutes.ORDER_BY) ?: 0,
            tag = arguments?.getInt(MainRoutes.TAG) ?: 0,
        )
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffect(viewModel.effect) { effect ->
        when (effect) {
            is MainPageEffect.ErrorLoading -> CommonActivity.showToast(effect.error.toString())
        }
    }

    MainPageScreen(state, viewModel::onAction)
}

@Composable
private fun OpdsDestination(entry: NavBackStackEntry, onNavigateUp: () -> Unit) {
    val context = LocalContext.current
    val viewModel: OpdsViewModel = viewModel(
        factory = OpdsViewModel.provideFactory(entry.arguments?.getString(MainRoutes.API_NAME))
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffect(viewModel.effect) { effect ->
        when (effect) {
            is OpdsEffect.Downloading -> CommonActivity.showToast(
                context.getString(R.string.opds_downloading, effect.name)
            )

            is OpdsEffect.Failed -> CommonActivity.showToast(effect.error.toString())

            OpdsEffect.NoSearch -> CommonActivity.showToast(
                context.getString(R.string.opds_no_search)
            )
        }
    }

    OpdsScreen(
        state = state,
        action = viewModel::onAction,
        onNavigateUp = onNavigateUp,
    )
}

@Composable
private fun ResultDestination(entry: NavBackStackEntry, onNavigateUp: () -> Unit) {
    val settings = rememberAppSettings()
    val viewModel: ResultViewModel2 = viewModel(
        factory = ResultViewModel2.provideFactory(
            url = entry.arguments?.getString(MainRoutes.URL).orEmpty(),
            apiName = entry.arguments?.getString(MainRoutes.API_NAME).orEmpty(),
            settings = settings,
        )
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        val activity = CommonActivity.activity ?: return@LaunchedEffect
        activity.window?.navigationBarColor =
            activity.colorFromAttribute(R.attr.primaryBlackBackground)
    }

    ResultScreen.ResultScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateUp = onNavigateUp,
    )
}
