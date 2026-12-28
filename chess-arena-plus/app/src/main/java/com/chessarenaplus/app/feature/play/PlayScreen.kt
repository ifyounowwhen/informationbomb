package com.chessarenaplus.app.feature.play

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.NavigationRow
import com.chessarenaplus.app.core.designsystem.component.PlannedRow
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.core.designsystem.component.ScreenHeader
import com.chessarenaplus.app.core.designsystem.component.SectionTitle
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.RatingCategory
import com.chessarenaplus.app.domain.model.TimeControl

@Composable
fun PlayScreen(onPlayLocalGame: () -> Unit) {
    ScreenColumn {
        ScreenHeader(stringResource(R.string.nav_play), stringResource(R.string.play_intro))

        NavigationRow(
            icon = R.drawable.ic_two_players,
            title = stringResource(R.string.local_game_title),
            body = stringResource(R.string.local_game_body),
            onClick = onPlayLocalGame,
        )

        SectionTitle(stringResource(R.string.play_online_title), Modifier.padding(top = 12.dp))
        TimeControl.presets.groupBy { it.category }.forEach { (category, controls) ->
            PlannedRow(
                title = stringResource(category.label),
                body = controls.joinToString("   ") { it.notation },
            )
        }
        PlannedRow(stringResource(R.string.play_custom_time))

        SectionTitle(stringResource(R.string.play_computer_title), Modifier.padding(top = 12.dp))
        ComputerDifficulty.entries.forEach { PlannedRow(stringResource(it.label)) }
    }
}

@get:StringRes
private val RatingCategory.label: Int
    get() = when (this) {
        RatingCategory.BULLET -> R.string.category_bullet
        RatingCategory.BLITZ -> R.string.category_blitz
        RatingCategory.RAPID -> R.string.category_rapid
    }

@get:StringRes
private val ComputerDifficulty.label: Int
    get() = when (this) {
        ComputerDifficulty.EASY -> R.string.difficulty_easy
        ComputerDifficulty.HARD -> R.string.difficulty_hard
        ComputerDifficulty.MASTER -> R.string.difficulty_master
    }
