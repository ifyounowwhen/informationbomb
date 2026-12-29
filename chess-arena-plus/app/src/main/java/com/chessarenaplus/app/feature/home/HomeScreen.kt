package com.chessarenaplus.app.feature.home

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.ChessBoard
import com.chessarenaplus.app.core.designsystem.component.NavigationRow
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.core.designsystem.component.SectionTitle
import com.chessarenaplus.app.core.designsystem.theme.ChessArenaTheme
import com.chessarenaplus.app.core.designsystem.theme.ClubGreen
import com.chessarenaplus.app.core.designsystem.theme.Cream
import com.chessarenaplus.app.core.designsystem.theme.Gold
import com.chessarenaplus.app.core.navigation.TopLevelDestination
import com.chessarenaplus.app.domain.model.AccountState
import com.chessarenaplus.app.domain.model.BoardPosition
import com.chessarenaplus.app.domain.model.OpeningId
import com.chessarenaplus.app.feature.account.AccountRow
import com.chessarenaplus.app.feature.account.AccountViewModel

@Composable
fun HomeRoute(
    onNavigate: (TopLevelDestination) -> Unit,
    onPlayLocalGame: () -> Unit,
    onPlayComputer: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    accountViewModel: AccountViewModel = hiltViewModel(),
) {
    val account by accountViewModel.state.collectAsStateWithLifecycle()
    val photo by accountViewModel.photo.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refresh() }
    HomeScreen(uiState, onNavigate, onPlayLocalGame, onPlayComputer) {
        AccountRow(account, photo, onSignIn, onOpenProfile = { onNavigate(TopLevelDestination.PROFILE) })
    }
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onNavigate: (TopLevelDestination) -> Unit,
    onPlayLocalGame: () -> Unit,
    onPlayComputer: () -> Unit,
    accountRow: @Composable () -> Unit,
) {
    ScreenColumn {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        accountRow()
        OpeningCard(uiState.opening)

        SectionTitle(stringResource(R.string.home_play_title), Modifier.padding(top = 12.dp))
        NavigationRow(
            icon = R.drawable.ic_two_players,
            title = stringResource(R.string.local_game_title),
            body = stringResource(R.string.local_game_body),
            onClick = onPlayLocalGame,
        )
        NavigationRow(
            icon = R.drawable.ic_computer,
            title = stringResource(R.string.home_computer_title),
            body = stringResource(R.string.home_computer_body),
            onClick = onPlayComputer,
        )
        NavigationRow(
            icon = R.drawable.ic_nav_play,
            title = stringResource(R.string.home_online_title),
            body = stringResource(R.string.home_online_body),
            onClick = { onNavigate(TopLevelDestination.PLAY) },
        )

        SectionTitle(stringResource(R.string.home_discover_title), Modifier.padding(top = 12.dp))
        NavigationRow(
            icon = R.drawable.ic_nav_training,
            title = stringResource(R.string.home_training_title),
            body = stringResource(R.string.home_training_body),
            onClick = { onNavigate(TopLevelDestination.TRAINING) },
        )
        NavigationRow(
            icon = R.drawable.ic_nav_leaderboard,
            title = stringResource(R.string.home_leaderboard_title),
            body = stringResource(R.string.home_leaderboard_body),
            onClick = { onNavigate(TopLevelDestination.LEADERBOARD) },
        )
    }
}

/** Kulüp yeşili zemin iki temada da aynıdır; bu yüzden marka renkleri doğrudan kullanılır. */
@Composable
private fun OpeningCard(opening: OpeningOfTheDay?) {
    Surface(
        color = ClubGreen,
        contentColor = Cream,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            // Yer, içerik gelmeden ayrılır; böylece yükleme sırasında düzen zıplamaz.
            Box(
                Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .border(2.dp, Gold)
                    .padding(2.dp),
            ) {
                if (opening != null) {
                    ChessBoard(
                        position = opening.position,
                        contentDescription = stringResource(
                            R.string.board_description,
                            stringResource(opening.id.texts.name),
                        ),
                    )
                }
            }
            if (opening != null) {
                OpeningDescription(opening.id.texts)
            }
        }
    }
}

@Composable
private fun OpeningDescription(texts: OpeningTexts) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(R.string.home_opening_label),
            style = MaterialTheme.typography.labelLarge,
            color = Gold,
        )
        Text(stringResource(texts.name), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(texts.moves), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(texts.idea), style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(showBackground = true, heightDp = 1000)
@Composable
private fun HomeScreenPreview() {
    ChessArenaTheme {
        HomeScreen(
            HomeUiState(
                OpeningOfTheDay(
                    OpeningId.SICILIAN,
                    BoardPosition.fromFen("rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR"),
                ),
            ),
            onNavigate = {},
            onPlayLocalGame = {},
            onPlayComputer = {},
            accountRow = { AccountRow(AccountState.Guest, null, {}, {}) },
        )
    }
}
