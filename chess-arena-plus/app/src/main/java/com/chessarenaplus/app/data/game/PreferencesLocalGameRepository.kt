package com.chessarenaplus.app.data.game

import android.content.Context
import androidx.core.content.edit
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.repository.LocalGameRepository
import com.chessarenaplus.app.domain.repository.SavedGame
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PreferencesLocalGameRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : LocalGameRepository {

    private val preferences by lazy { context.getSharedPreferences("local_game", Context.MODE_PRIVATE) }

    override suspend fun load(): SavedGame? = withContext(Dispatchers.IO) {
        val moves = preferences.getString(KEY_MOVES, null) ?: return@withContext null
        try {
            SavedGame(
                moves = moves.split(' ').filter { it.isNotEmpty() }.map(Move::parse),
                agreedOutcome = preferences.getString(KEY_REASON, null)?.let { reason ->
                    GameOutcome(
                        winner = preferences.getString(KEY_WINNER, null)?.let(PieceColor::valueOf),
                        reason = GameEndReason.valueOf(reason),
                    )
                },
            )
        } catch (_: IllegalArgumentException) {
            null // Bozuk kayıt: yeni oyunla devam edilir.
        }
    }

    // apply() belleği hemen günceller, diske sırayla yazar; ana iş parçacığını bekletmez.
    override fun save(game: SavedGame) = preferences.edit {
        putString(KEY_MOVES, game.moves.joinToString(" ") { it.uci })
        putString(KEY_REASON, game.agreedOutcome?.reason?.name)
        putString(KEY_WINNER, game.agreedOutcome?.winner?.name)
    }

    private companion object {
        const val KEY_MOVES = "moves"
        const val KEY_REASON = "outcome_reason"
        const val KEY_WINNER = "outcome_winner"
    }
}
