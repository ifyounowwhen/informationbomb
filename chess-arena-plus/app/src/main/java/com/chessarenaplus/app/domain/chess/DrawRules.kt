package com.chessarenaplus.app.domain.chess

import com.chessarenaplus.app.domain.model.BoardPosition
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.PieceType

/** Beraberlik kuralları; açıklamaları GAME_RULES.md içindedir. */
object DrawRules {

    /** İki tarafın da hiçbir hamle dizisiyle mat edemeyeceği kesin olan dizilimler. */
    fun isInsufficientMaterial(board: BoardPosition): Boolean {
        val others = board.pieces().filter { (_, piece) -> piece.type != PieceType.KING }
        if (others.isEmpty()) return true
        if (others.size == 1) return others.single().second.type in setOf(PieceType.KNIGHT, PieceType.BISHOP)
        return others.all { (_, piece) -> piece.type == PieceType.BISHOP } &&
            others.map { (square, _) -> (square.file + square.rank) % 2 }.distinct().size == 1
    }

    /** Talep gerekmeden oyunu bitiren beraberlik. */
    fun automatic(repetitions: Int, halfMoveClock: Int): GameEndReason? = when {
        halfMoveClock >= 150 -> GameEndReason.SEVENTY_FIVE_MOVE_RULE
        repetitions >= 5 -> GameEndReason.FIVEFOLD_REPETITION
        else -> null
    }

    /** Sırası gelen oyuncunun isterse alabileceği beraberlik. */
    fun claimable(repetitions: Int, halfMoveClock: Int): GameEndReason? = when {
        repetitions >= 3 -> GameEndReason.THREEFOLD_REPETITION
        halfMoveClock >= 100 -> GameEndReason.FIFTY_MOVE_RULE
        else -> null
    }
}
