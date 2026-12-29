package com.chessarenaplus.app.domain.engine

import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.Move

/** Motor başlatılamadığında veya geçerli bir yanıt vermediğinde fırlatılır. */
class EngineException(message: String, cause: Throwable? = null) : Exception(message, cause)

interface ComputerPlayer {

    /**
     * Başlangıç konumundan oynanmış [game] için sıradaki tarafın hamlesini seçer. İptal edilebilir.
     *
     * @throws EngineException motor yanıt veremezse
     */
    suspend fun chooseMove(game: ChessGame, difficulty: ComputerDifficulty): Move

    /** Motoru kapatır ve belleğini bırakır; sonraki istek onu yeniden başlatır. */
    fun release()
}
