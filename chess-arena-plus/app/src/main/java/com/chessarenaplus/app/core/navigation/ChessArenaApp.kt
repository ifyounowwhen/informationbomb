package com.chessarenaplus.app.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chessarenaplus.app.feature.game.GameRoute
import com.chessarenaplus.app.feature.home.HomeRoute
import com.chessarenaplus.app.feature.leaderboard.LeaderboardScreen
import com.chessarenaplus.app.feature.play.PlayScreen
import com.chessarenaplus.app.feature.profile.ProfileScreen
import com.chessarenaplus.app.feature.training.TrainingScreen

private const val LOCAL_GAME_ROUTE = "local_game"

@Composable
fun ChessArenaApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()

    Scaffold(
        bottomBar = {
            // Oyun ekranı tüm yüksekliği kullanır; sekme çubuğu yalnızca ana bölümlerde görünür.
            val currentRoute = backStackEntry?.destination?.route
            if (currentRoute != LOCAL_GAME_ROUTE) {
                MainNavigationBar(currentRoute, onSelect = navController::navigateToTopLevel)
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.HOME.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(TopLevelDestination.HOME.route) {
                HomeRoute(
                    onNavigate = navController::navigateToTopLevel,
                    onPlayLocalGame = navController::navigateToLocalGame,
                )
            }
            composable(TopLevelDestination.PLAY.route) {
                PlayScreen(onPlayLocalGame = navController::navigateToLocalGame)
            }
            composable(TopLevelDestination.TRAINING.route) { TrainingScreen() }
            composable(TopLevelDestination.LEADERBOARD.route) { LeaderboardScreen() }
            composable(TopLevelDestination.PROFILE.route) { ProfileScreen() }
            composable(LOCAL_GAME_ROUTE) { GameRoute(onBack = navController::popBackStack) }
        }
    }
}

@Composable
private fun MainNavigationBar(currentRoute: String?, onSelect: (TopLevelDestination) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentRoute == destination.route,
                onClick = { onSelect(destination) },
                icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                label = {
                    // Dar ekran ve büyük yazı ayarında etiket kesilmek yerine küçülür.
                    Text(
                        stringResource(destination.label),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 12.sp),
                    )
                },
            )
        }
    }
}

/** Sekmeler arasında geçişte her sekmenin durumunu korur ve geri yığınını büyütmez. */
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavHostController.navigateToLocalGame() {
    navigate(LOCAL_GAME_ROUTE) { launchSingleTop = true }
}
