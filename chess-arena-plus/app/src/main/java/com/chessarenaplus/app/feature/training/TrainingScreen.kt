package com.chessarenaplus.app.feature.training

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.PlannedRow
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.core.designsystem.component.ScreenHeader

@Composable
fun TrainingScreen() {
    ScreenColumn {
        ScreenHeader(stringResource(R.string.nav_training), stringResource(R.string.training_intro))
        PlannedRow(
            title = stringResource(R.string.training_lessons_title),
            body = stringResource(R.string.training_lessons_body),
        )
        PlannedRow(
            title = stringResource(R.string.training_puzzles_title),
            body = stringResource(R.string.training_puzzles_body),
        )
    }
}
