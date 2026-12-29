package com.chessarenaplus.app.feature.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.PieceIcon
import com.chessarenaplus.app.core.designsystem.theme.Wood
import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType

@Composable
internal fun PromotionDialog(color: PieceColor, onChosen: (PieceType) -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.promotion_title)) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Move.promotionTypes.forEach { type ->
                    val piece = Piece(color, type)
                    Surface(color = Wood, shape = MaterialTheme.shapes.small, modifier = Modifier.weight(1f)) {
                        PieceIcon(
                            piece,
                            contentDescription = describePiece(piece),
                            modifier = Modifier.clickable(role = Role.Button) { onChosen(type) },
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onCancel) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
internal fun ConfirmationDialog(
    dialog: GameDialog,
    uiState: GameUiState,
    game: ChessGame,
    actions: GameActions,
    onClose: () -> Unit,
) {
    val claim = game.claimableDraw
    val title: Int
    val body: String
    val confirmLabel: Int
    val onConfirm: () -> Unit
    when (dialog) {
        GameDialog.DRAW -> {
            title = R.string.draw_title
            body = if (claim != null) {
                stringResource(R.string.draw_claim_body, stringResource(claim.label))
            } else {
                stringResource(R.string.draw_agreement_body)
            }
            confirmLabel = R.string.action_draw
            onConfirm = actions.onDraw
        }
        GameDialog.RESIGN -> {
            title = R.string.resign_title
            body = stringResource(
                when {
                    uiState.computer != null -> R.string.resign_computer_body
                    game.sideToMove == PieceColor.WHITE -> R.string.resign_white_body
                    else -> R.string.resign_black_body
                },
            )
            confirmLabel = R.string.action_resign
            onConfirm = actions.onResign
        }
        GameDialog.NEW_GAME -> {
            title = R.string.new_game_title
            body = stringResource(R.string.new_game_body)
            confirmLabel = R.string.action_new_game
            onConfirm = actions.onNewGame
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(title)) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                onClick = {
                    onClose()
                    onConfirm()
                },
            ) { Text(stringResource(confirmLabel)) }
        },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.action_cancel)) } },
    )
}
