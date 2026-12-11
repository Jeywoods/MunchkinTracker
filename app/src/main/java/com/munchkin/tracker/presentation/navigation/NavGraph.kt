package com.munchkin.tracker.presentation.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.munchkin.tracker.presentation.components.AppBottomBar
import com.munchkin.tracker.presentation.components.TableBackground
import com.munchkin.tracker.presentation.game.GameScreen
import com.munchkin.tracker.presentation.history.HistoryScreen
import com.munchkin.tracker.presentation.players.PlayerDetailScreen
import com.munchkin.tracker.presentation.players.PlayerManagementScreen
import com.munchkin.tracker.presentation.settings.SettingsScreen
import com.munchkin.tracker.presentation.statistics.StatisticsScreen

object Routes {
    const val GAME = "game"
    const val HISTORY = "history"
    const val STATISTICS = "statistics"
    const val PLAYER_MANAGEMENT = "player_management"
    const val PLAYER_DETAIL = "player_detail/{playerId}"
    const val SETTINGS = "settings"

    fun playerDetail(id: Long) = "player_detail/$id"
}

private val screenOrder = listOf(
    Routes.GAME,
    Routes.STATISTICS,
    Routes.PLAYER_MANAGEMENT,
    Routes.SETTINGS
)

private const val TRANSITION_MS = 280

private fun isTabRoute(route: String?): Boolean = route != null && route in screenOrder

private fun isForwardTab(initialRoute: String?, targetRoute: String?): Boolean =
    screenOrder.indexOf(targetRoute) > screenOrder.indexOf(initialRoute)

@Composable
fun MunchkinNavGraph() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in screenOrder

    Box(modifier = Modifier.fillMaxSize()) {
        TableBackground()
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) AppBottomBar(navController)
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.GAME,
                    enterTransition = {
                        if (isTabRoute(initialState.destination.route) && isTabRoute(targetState.destination.route)) {
                            val forward = isForwardTab(initialState.destination.route, targetState.destination.route)
                            slideInHorizontally(tween(TRANSITION_MS)) { width -> if (forward) width else -width } +
                                fadeIn(tween(TRANSITION_MS))
                        } else {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                tween(TRANSITION_MS)
                            )
                        }
                    },
                    exitTransition = {
                        if (isTabRoute(initialState.destination.route) && isTabRoute(targetState.destination.route)) {
                            val forward = isForwardTab(initialState.destination.route, targetState.destination.route)
                            slideOutHorizontally(tween(TRANSITION_MS)) { width -> if (forward) -width else width } +
                                fadeOut(tween(TRANSITION_MS))
                        } else {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                tween(TRANSITION_MS)
                            )
                        }
                    },
                    popEnterTransition = {
                        if (isTabRoute(initialState.destination.route) && isTabRoute(targetState.destination.route)) {
                            val forward = isForwardTab(initialState.destination.route, targetState.destination.route)
                            slideInHorizontally(tween(TRANSITION_MS)) { width -> if (forward) width else -width } +
                                fadeIn(tween(TRANSITION_MS))
                        } else {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                tween(TRANSITION_MS)
                            )
                        }
                    },
                    popExitTransition = {
                        if (isTabRoute(initialState.destination.route) && isTabRoute(targetState.destination.route)) {
                            val forward = isForwardTab(initialState.destination.route, targetState.destination.route)
                            slideOutHorizontally(tween(TRANSITION_MS)) { width -> if (forward) -width else width } +
                                fadeOut(tween(TRANSITION_MS))
                        } else {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                tween(TRANSITION_MS)
                            )
                        }
                    }
                ) {
                    composable(Routes.GAME) { GameScreen(navController = navController) }
                    composable(Routes.HISTORY) { HistoryScreen(navController = navController) }
                    composable(Routes.STATISTICS) { StatisticsScreen(navController = navController) }
                    composable(Routes.PLAYER_MANAGEMENT) { PlayerManagementScreen(navController = navController) }
                    composable(
                        route = Routes.PLAYER_DETAIL,
                        arguments = listOf(navArgument("playerId") { type = NavType.LongType })
                    ) { backStack ->
                        val playerId = backStack.arguments?.getLong("playerId") ?: return@composable
                        PlayerDetailScreen(playerId = playerId, navController = navController)
                    }
                    composable(Routes.SETTINGS) { SettingsScreen(navController = navController) }
                }
            }
        }
    }
}
