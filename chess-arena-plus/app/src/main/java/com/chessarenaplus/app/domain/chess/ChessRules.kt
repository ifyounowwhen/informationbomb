package com.chessarenaplus.app.domain.chess

import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.Move

/** Satranç kurallarının tek kaynağı. Kütüphane değişse de bu arayüz sabit kalır. */
interface ChessRules {

    fun newGame(fen: String = INITIAL_FEN): ChessGame

    /** Hamle yasal değilse veya oyun bitmişse null döner. */
    fun play(game: ChessGame, move: Move): ChessGame?

    companion object {
        const val INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    }
}
