package com.chessarenaplus.app.data.game

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.ComputerOpponent
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.repository.GameRepository
import com.chessarenaplus.app.domain.repository.GameSlot
import com.chessarenaplus.app.domain.repository.SavedGame
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PreferencesGameRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : GameRepository {

    private fun preferences(slot: GameSlot): SharedPreferences {
        val name = when (slot) {
            GameSlot.LOCAL -> "local_game"
            GameSlot.COMPUTER -> "computer_game"
        }
        return context.getSharedPreferences(name, Context.MODE_PRIVATE)
    }

    override suspend fun load(slot: GameSlot): SavedGame? = withContext(Dispatchers.IO) {
        val preferences = preferences(slot)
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
                computer = preferences.getString(KEY_DIFFICULTY, null)?.let { difficulty ->
                    ComputerOpponent(
                        difficulty = ComputerDifficulty.valueOf(difficulty),
                        humanColor = PieceColor.valueOf(preferences.getString(KEY_HUMAN_COLOR, null).orEmpty()),
                    )
                },
            )
        } catch (_: IllegalArgumentException) {
            null // Bozuk kayıt: yeni oyunla devam edilir.
        }
    }

    // apply() belleği hemen günceller, diske sırayla yazar; ana iş parçacığını bekletmez.
    override fun save(slot: GameSlot, game: SavedGame) = preferences(slot).edit {
        putString(KEY_MOVES, game.moves.joinToString(" ") { it.uci })
        putString(KEY_REASON, game.agreedOutcome?.reason?.name)
        putString(KEY_WINNER, game.agreedOutcome?.winner?.name)
        putString(KEY_DIFFICULTY, game.computer?.difficulty?.name)
        putString(KEY_HUMAN_COLOR, game.computer?.humanColor?.name)
    }

    private companion object {
        const val KEY_MOVES = "moves"
        const val KEY_REASON = "outcome_reason"
        const val KEY_WINNER = "outcome_winner"
        const val KEY_DIFFICULTY = "computer_difficulty"
        const val KEY_HUMAN_COLOR = "human_color"
    }
}
