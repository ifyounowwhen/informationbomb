package com.chessarenaplus.app.domain.repository

import com.chessarenaplus.app.domain.model.ComputerOpponent
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move

/** Her oyun türünün kendi kaydı vardır; biri diğerini silmez. */
enum class GameSlot { LOCAL, COMPUTER }

/**
 * @property agreedOutcome tahtadan çıkarılamayan sonuç: terk, anlaşma veya talep edilen beraberlik
 * @property computer bilgisayara karşı oyunda rakibin ayarı, iki kişilik oyunda null
 */
data class SavedGame(
    val moves: List<Move>,
    val agreedOutcome: GameOutcome? = null,
    val computer: ComputerOpponent? = null,
)

/** Cihazda oynanan oyunları saklar; uygulama kapansa da oyun kaybolmaz. */
interface GameRepository {
    /** Kayıt yoksa veya okunamıyorsa null döner. */
    suspend fun load(slot: GameSlot): SavedGame?

    fun save(slot: GameSlot, game: SavedGame)
}
