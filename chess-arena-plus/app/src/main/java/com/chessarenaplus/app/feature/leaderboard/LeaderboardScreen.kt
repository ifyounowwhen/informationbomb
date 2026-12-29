package com.chessarenaplus.app.feature.leaderboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.PlannedRow
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.core.designsystem.component.ScreenHeader

@Composable
fun LeaderboardScreen() {
    ScreenColumn {
        ScreenHeader(stringResource(R.string.nav_leaderboard), stringResource(R.string.leaderboard_intro))
        PlannedRow(
            title = stringResource(R.string.leaderboard_rating_title),
            body = stringResource(R.string.leaderboard_rating_body),
        )
        PlannedRow(
            title = stringResource(R.string.leaderboard_xp_title),
            body = stringResource(R.string.leaderboard_xp_body),
        )
    }
}
