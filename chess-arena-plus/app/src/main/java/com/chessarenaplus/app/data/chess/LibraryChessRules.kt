package com.chessarenaplus.app.data.chess

import com.chessarenaplus.app.domain.chess.ChessRules
import com.chessarenaplus.app.domain.chess.DrawRules
import com.chessarenaplus.app.domain.model.BoardPosition
import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.PlayedMove
import io.github.wolfraam.chessgame.notation.NotationType
import javax.inject.Inject
import io.github.wolfraam.chessgame.ChessGame as LibraryGame
import io.github.wolfraam.chessgame.board.Side as LibrarySide
import io.github.wolfraam.chessgame.move.Move as LibraryMove

/**
 * Yasal hamleler ve SAN için chessgame kütüphanesini kullanır. Beraberlik kurallarını kütüphaneden
 * değil [DrawRules]'tan alır: kütüphane talep edilen ve otomatik beraberlikleri ayırmaz.
 */
class LibraryChessRules @Inject constructor() : ChessRules {

    override fun newGame(fen: String): ChessGame = snapshot(LibraryGame(fen), emptyList(), emptyList())

    override fun play(game: ChessGame, move: Move): ChessGame? {
        if (game.outcome != null || move !in game.legalMoves) return null

        // Durum FEN'den kurulur; böylece her hamlenin maliyeti oyunun uzunluğundan bağımsızdır.
        val library = LibraryGame(game.fen)
        val libraryMove = LibraryMove.fromUci(move.uci)
        val san = library.getNotation(NotationType.SAN, libraryMove)
        val captured = library.playMove(libraryMove)?.let {
            Piece(it.side.toColor(), PieceType.valueOf(it.pieceType.name))
        }
        return snapshot(library, game.history + PlayedMove(move, san, captured), game.positionKeys)
    }

    private fun snapshot(
        library: LibraryGame,
        history: List<PlayedMove>,
        previousKeys: List<String>,
    ): ChessGame {
        val fen = library.fen
        val board = BoardPosition.fromFen(fen)
        val sideToMove = library.sideToMove.toColor()
        val legalMoves = library.legalMoves.map { Move.parse(it.toUci()) }
        val isCheck = library.isKingAttacked
        val key = positionKey(fen, board, legalMoves)
        val repetitions = previousKeys.count { it == key } + 1
        val halfMoveClock = library.halfMoveClock

        val outcome = when {
            legalMoves.isEmpty() && isCheck -> GameOutcome(sideToMove.opposite, GameEndReason.CHECKMATE)
            legalMoves.isEmpty() -> GameOutcome(null, GameEndReason.STALEMATE)
            DrawRules.isInsufficientMaterial(board) -> GameOutcome(null, GameEndReason.INSUFFICIENT_MATERIAL)
            else -> DrawRules.automatic(repetitions, halfMoveClock)?.let { GameOutcome(null, it) }
        }
        return ChessGame(
            fen = fen,
            board = board,
            sideToMove = sideToMove,
            legalMoves = if (outcome == null) legalMoves else emptyList(),
            isCheck = isCheck,
            history = history,
            outcome = outcome,
            claimableDraw = if (outcome == null) DrawRules.claimable(repetitions, halfMoveClock) else null,
            positionKeys = previousKeys + key,
        )
    }

    /** Dizilim, sıra, rok hakları ve yalnızca gerçekten yapılabiliyorsa geçerken alma karesi. */
    private fun positionKey(fen: String, board: BoardPosition, legalMoves: List<Move>): String {
        val enPassant = legalMoves.firstOrNull {
            board.pieceAt(it.from)?.type == PieceType.PAWN &&
                it.from.file != it.to.file &&
                board.pieceAt(it.to) == null
        }
        return fen.split(' ').take(3).joinToString(" ") + " " + (enPassant?.to?.name ?: "-")
    }

    private fun LibrarySide.toColor() = if (this == LibrarySide.WHITE) PieceColor.WHITE else PieceColor.BLACK
}
