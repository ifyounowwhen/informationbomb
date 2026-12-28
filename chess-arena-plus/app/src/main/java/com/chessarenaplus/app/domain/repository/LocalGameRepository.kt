package com.chessarenaplus.app.domain.repository

import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move

/** [agreedOutcome] tahtadan çıkarılamayan sonuçtur: terk, anlaşma veya talep edilen beraberlik. */
data class SavedGame(val moves: List<Move>, val agreedOutcome: GameOutcome? = null)

/** Aynı cihazda oynanan tek oyunu saklar; uygulama kapansa da oyun kaybolmaz. */
interface LocalGameRepository {
    /** Kayıt yoksa veya okunamıyorsa null döner. */
    suspend fun load(): SavedGame?

    fun save(game: SavedGame)
}
