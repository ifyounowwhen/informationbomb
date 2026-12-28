package com.chessarenaplus.app.feature.computer

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.BackHeader
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.core.designsystem.component.SectionTitle
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.PieceColor

@Composable
fun ComputerSetupRoute(
    onBack: () -> Unit,
    onOpenGame: () -> Unit,
    viewModel: ComputerSetupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refresh() }
    ComputerSetupScreen(
        uiState = uiState,
        onBack = onBack,
        onDifficultySelected = viewModel::onDifficultySelected,
        onColorSelected = viewModel::onColorSelected,
        onContinue = onOpenGame,
        onStart = {
            viewModel.startGame()
            onOpenGame()
        },
    )
}

@Composable
fun ComputerSetupScreen(
    uiState: ComputerSetupUiState,
    onBack: () -> Unit,
    onDifficultySelected: (ComputerDifficulty) -> Unit,
    onColorSelected: (PieceColor?) -> Unit,
    onContinue: () -> Unit,
    onStart: () -> Unit,
) {
    ScreenColumn {
        BackHeader(stringResource(R.string.home_computer_title), onBack)
        Text(
            stringResource(R.string.computer_setup_intro),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (uiState.hasUnfinishedGame) {
            Button(onContinue, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_continue))
            }
        }

        SectionTitle(stringResource(R.string.computer_level_title), Modifier.padding(top = 8.dp))
        Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
            ComputerDifficulty.entries.forEach { difficulty ->
                ChoiceRow(
                    title = stringResource(difficulty.title),
                    body = stringResource(difficulty.body),
                    selected = difficulty == uiState.difficulty,
                    onSelect = { onDifficultySelected(difficulty) },
                )
            }
        }

        SectionTitle(stringResource(R.string.computer_color_title), Modifier.padding(top = 8.dp))
        Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
            listOf(
                PieceColor.WHITE to R.string.color_white,
                PieceColor.BLACK to R.string.color_black,
                null to R.string.color_random,
            ).forEach { (color, label) ->
                ChoiceRow(
                    title = stringResource(label),
                    selected = color == uiState.color,
                    onSelect = { onColorSelected(color) },
                )
            }
        }

        val startModifier = Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 48.dp)
        if (uiState.hasUnfinishedGame) {
            OutlinedButton(onStart, startModifier) { Text(stringResource(R.string.action_start)) }
            Text(
                stringResource(R.string.computer_replace_warning),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Button(onStart, startModifier) { Text(stringResource(R.string.action_start)) }
        }
    }
}

@Composable
private fun ChoiceRow(title: String, selected: Boolean, onSelect: () -> Unit, body: String? = null) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            RadioButton(selected = selected, onClick = null)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@get:StringRes
private val ComputerDifficulty.title: Int
    get() = when (this) {
        ComputerDifficulty.EASY -> R.string.difficulty_easy
        ComputerDifficulty.HARD -> R.string.difficulty_hard
        ComputerDifficulty.MASTER -> R.string.difficulty_master
    }

@get:StringRes
private val ComputerDifficulty.body: Int
    get() = when (this) {
        ComputerDifficulty.EASY -> R.string.difficulty_easy_body
        ComputerDifficulty.HARD -> R.string.difficulty_hard_body
        ComputerDifficulty.MASTER -> R.string.difficulty_master_body
    }
