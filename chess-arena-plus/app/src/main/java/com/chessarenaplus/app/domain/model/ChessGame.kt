package com.chessarenaplus.app.domain.model

enum class GameEndReason {
    CHECKMATE,
    RESIGNATION,
    STALEMATE,
    INSUFFICIENT_MATERIAL,
    THREEFOLD_REPETITION,
    FIVEFOLD_REPETITION,
    FIFTY_MOVE_RULE,
    SEVENTY_FIVE_MOVE_RULE,
    AGREEMENT,
}

/** [winner] null ise oyun berabere bitmiştir. */
data class GameOutcome(val winner: PieceColor?, val reason: GameEndReason)

/** [san] İngilizce harflidir (Nf3); Türkçe gösterim arayüzde üretilir. */
data class PlayedMove(val move: Move, val san: String, val captured: Piece?)

/**
 * Bir oyunun belirli bir andaki değişmez durumu. Yalnızca ChessRules tarafından üretilir.
 *
 * @property outcome tahtadaki kurallarla kesinleşen sonuç; terk ve anlaşma burada yer almaz
 * @property claimableDraw sırası gelen oyuncunun talep edebileceği beraberlik
 * @property positionKeys tekrar sayımı için oyunda görülen konumlar
 */
data class ChessGame(
    val fen: String,
    val board: BoardPosition,
    val sideToMove: PieceColor,
    val legalMoves: List<Move>,
    val isCheck: Boolean,
    val history: List<PlayedMove>,
    val outcome: GameOutcome?,
    val claimableDraw: GameEndReason?,
    val positionKeys: List<String>,
)
