package com.chessarenaplus.app.feature.game

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.chessarenaplus.app.R
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.ComputerOpponent
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Square

private val TurkishPieceLetters = mapOf('K' to 'Ş', 'Q' to 'V', 'R' to 'K', 'B' to 'F', 'N' to 'A')

/** SAN'ı Türkçe taş harfleriyle gösterir: Nf3 → Af3. */
internal fun turkishNotation(san: String): String =
    san.map { TurkishPieceLetters[it] ?: it }.joinToString("")

@get:StringRes
internal val PieceColor.label: Int
    get() = when (this) {
        PieceColor.WHITE -> R.string.color_white
        PieceColor.BLACK -> R.string.color_black
    }

@get:StringRes
private val PieceType.label: Int
    get() = when (this) {
        PieceType.PAWN -> R.string.piece_pawn
        PieceType.KNIGHT -> R.string.piece_knight
        PieceType.BISHOP -> R.string.piece_bishop
        PieceType.ROOK -> R.string.piece_rook
        PieceType.QUEEN -> R.string.piece_queen
        PieceType.KING -> R.string.piece_king
    }

@StringRes
internal fun GameOutcome.title(computer: ComputerOpponent?): Int = when {
    winner == null -> R.string.result_draw
    computer != null && winner == computer.humanColor -> R.string.result_you_win
    computer != null -> R.string.result_computer_wins
    winner == PieceColor.WHITE -> R.string.result_white_wins
    else -> R.string.result_black_wins
}

@get:StringRes
internal val ComputerDifficulty.label: Int
    get() = when (this) {
        ComputerDifficulty.EASY -> R.string.difficulty_easy
        ComputerDifficulty.HARD -> R.string.difficulty_hard
        ComputerDifficulty.MASTER -> R.string.difficulty_master
    }

/** İki kişilik oyunda taş rengi; bilgisayara karşı "Sen" veya "Bilgisayar (Zor)". */
@Composable
internal fun playerName(computer: ComputerOpponent?, color: PieceColor): String = when {
    computer == null -> stringResource(color.label)
    color == computer.humanColor -> stringResource(R.string.player_you)
    else -> stringResource(R.string.player_computer, stringResource(computer.difficulty.label))
}

@get:StringRes
internal val GameEndReason.label: Int
    get() = when (this) {
        GameEndReason.CHECKMATE -> R.string.reason_checkmate
        GameEndReason.RESIGNATION -> R.string.reason_resignation
        GameEndReason.STALEMATE -> R.string.reason_stalemate
        GameEndReason.INSUFFICIENT_MATERIAL -> R.string.reason_insufficient_material
        GameEndReason.THREEFOLD_REPETITION -> R.string.reason_threefold
        GameEndReason.FIVEFOLD_REPETITION -> R.string.reason_fivefold
        GameEndReason.FIFTY_MOVE_RULE -> R.string.reason_fifty_move
        GameEndReason.SEVENTY_FIVE_MOVE_RULE -> R.string.reason_seventy_five_move
        GameEndReason.AGREEMENT -> R.string.reason_agreement
    }

@Composable
internal fun describePiece(piece: Piece): String =
    stringResource(R.string.piece_with_color, stringResource(piece.color.label), stringResource(piece.type.label))

/** Ekran okuyucu metni, örneğin "e4, Beyaz piyon, oynanabilir". */
internal fun Resources.describeSquare(square: Square, piece: Piece?, isTarget: Boolean): String {
    val content = if (piece == null) {
        getString(R.string.square_empty, square.name)
    } else {
        val name = getString(R.string.piece_with_color, getString(piece.color.label), getString(piece.type.label))
        getString(R.string.square_with_piece, square.name, name)
    }
    return if (isTarget) content + ", " + getString(R.string.square_target) else content
}
