package com.chessarenaplus.app.core.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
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
import com.chessarenaplus.app.domain.repository.GameSlot
import com.chessarenaplus.app.feature.about.LicensesScreen
import com.chessarenaplus.app.feature.account.AccountLinkDialog
import com.chessarenaplus.app.feature.account.AuthRoute
import com.chessarenaplus.app.feature.account.DeleteAccountRoute
import com.chessarenaplus.app.feature.account.EditProfileRoute
import com.chessarenaplus.app.feature.account.NewPasswordRoute
import com.chessarenaplus.app.feature.computer.ComputerSetupRoute
import com.chessarenaplus.app.feature.game.GameRoute
import com.chessarenaplus.app.feature.game.GameViewModel
import com.chessarenaplus.app.feature.home.HomeRoute
import com.chessarenaplus.app.feature.leaderboard.LeaderboardScreen
import com.chessarenaplus.app.feature.play.PlayScreen
import com.chessarenaplus.app.feature.profile.ProfileRoute
import com.chessarenaplus.app.feature.training.TrainingScreen

private const val GAME_ROUTE = "game/{${GameViewModel.SLOT_ARGUMENT}}"
private const val COMPUTER_SETUP_ROUTE = "computer_setup"
private const val LICENSES_ROUTE = "licenses"
private const val AUTH_ROUTE = "auth"
private const val NEW_PASSWORD_ROUTE = "new_password"
private const val EDIT_PROFILE_ROUTE = "edit_profile"
private const val DELETE_ACCOUNT_ROUTE = "delete_account"

/** Tüm yüksekliği kullanan veya klavye açan ekranlarda sekme çubuğu görünmez. */
private val ROUTES_WITHOUT_TABS =
    setOf(GAME_ROUTE, AUTH_ROUTE, NEW_PASSWORD_ROUTE, EDIT_PROFILE_ROUTE, DELETE_ACCOUNT_ROUTE)

@Composable
fun ChessArenaApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()

    Scaffold(
        bottomBar = {
            val currentRoute = backStackEntry?.destination?.route
            if (currentRoute !in ROUTES_WITHOUT_TABS) {
                MainNavigationBar(currentRoute, onSelect = navController::navigateToTopLevel)
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.HOME.route,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            composable(TopLevelDestination.HOME.route) {
                HomeRoute(
                    onNavigate = navController::navigateToTopLevel,
                    onPlayLocalGame = { navController.navigateToGame(GameSlot.LOCAL) },
                    onPlayComputer = navController::navigateToComputerSetup,
                    onSignIn = { navController.navigateOnce(AUTH_ROUTE) },
                )
            }
            composable(TopLevelDestination.PLAY.route) {
                PlayScreen(
                    onPlayLocalGame = { navController.navigateToGame(GameSlot.LOCAL) },
                    onPlayComputer = navController::navigateToComputerSetup,
                )
            }
            composable(TopLevelDestination.TRAINING.route) { TrainingScreen() }
            composable(TopLevelDestination.LEADERBOARD.route) { LeaderboardScreen() }
            composable(TopLevelDestination.PROFILE.route) {
                ProfileRoute(
                    onSignIn = { navController.navigateOnce(AUTH_ROUTE) },
                    onEditProfile = { navController.navigateOnce(EDIT_PROFILE_ROUTE) },
                    onOpenLicenses = { navController.navigateOnce(LICENSES_ROUTE) },
                )
            }
            composable(COMPUTER_SETUP_ROUTE) {
                ComputerSetupRoute(
                    onBack = navController::popBackStack,
                    onOpenGame = { navController.navigateToGame(GameSlot.COMPUTER) },
                )
            }
            composable(LICENSES_ROUTE) { LicensesScreen(onBack = navController::popBackStack) }
            composable(AUTH_ROUTE) { AuthRoute(onClose = { navController.close(AUTH_ROUTE) }) }
            composable(NEW_PASSWORD_ROUTE) {
                NewPasswordRoute(onClose = { navController.close(NEW_PASSWORD_ROUTE) })
            }
            composable(EDIT_PROFILE_ROUTE) {
                EditProfileRoute(
                    onBack = { navController.close(EDIT_PROFILE_ROUTE) },
                    onDeleteAccount = { navController.navigateOnce(DELETE_ACCOUNT_ROUTE) },
                )
            }
            composable(DELETE_ACCOUNT_ROUTE) {
                DeleteAccountRoute(
                    onBack = navController::popBackStack,
                    onDeleted = { navController.close(EDIT_PROFILE_ROUTE) },
                )
            }
            composable(GAME_ROUTE) { GameRoute(onBack = navController::popBackStack) }
        }
    }
    AccountLinkDialog(
        onNewPassword = { navController.navigateOnce(NEW_PASSWORD_ROUTE) },
        onSignIn = { navController.navigateOnce(AUTH_ROUTE) },
    )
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

private fun NavHostController.navigateToGame(slot: GameSlot) = navigateOnce("game/${slot.name}")

private fun NavHostController.navigateToComputerSetup() = navigateOnce(COMPUTER_SETUP_ROUTE)

private fun NavHostController.navigateOnce(route: String) = navigate(route) { launchSingleTop = true }

/** Ekranı üstündekilerle birlikte kapatır; zaten kapanmışsa alttaki ekrana dokunmaz. */
private fun NavHostController.close(route: String) {
    popBackStack(route, inclusive = true)
}
