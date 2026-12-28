package com.chessarenaplus.app.data.engine

import com.chessarenaplus.app.domain.engine.ComputerPlayer
import com.chessarenaplus.app.domain.engine.EngineException
import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.Move
import kotlin.math.exp
import kotlin.random.Random

/**
 * Seviyeler:
 * - Kolay: Stockfish'in en düşük resmî gücü (1350) yeni başlayan için fazladır. Bu yüzden sığ bir
 *   aramanın ilk [EASY_CANDIDATES] hamlesinden biri, iyi olana ağırlık vererek rastgele seçilir.
 * - Zor: UCI_Elo ile sınırlanır.
 * - Usta: tam güç.
 */
class StockfishPlayer(private val engine: UciEngine, private val random: Random = Random.Default) : ComputerPlayer {

    override suspend fun chooseMove(game: ChessGame, difficulty: ComputerDifficulty): Move {
        val result = engine.search(
            moves = game.history.map { it.move.uci },
            options = mapOf(
                "MultiPV" to if (difficulty == ComputerDifficulty.EASY) "$EASY_CANDIDATES" else "1",
                "UCI_LimitStrength" to "${difficulty == ComputerDifficulty.HARD}",
                "UCI_Elo" to HARD_ELO,
            ),
            limit = when (difficulty) {
                ComputerDifficulty.EASY -> "depth 2"
                ComputerDifficulty.HARD -> "movetime 500"
                ComputerDifficulty.MASTER -> "movetime 1000"
            },
            timeoutMillis = TIMEOUT_MILLIS,
        )
        val uci = if (difficulty == ComputerDifficulty.EASY) {
            pickWeighted(result.candidates, random) ?: result.bestMove
        } else {
            result.bestMove
        }
        return game.legalMoves.find { it.uci == uci } ?: throw EngineException("Motor geçersiz hamle verdi: $uci")
    }

    override fun release() = engine.release()

    companion object {
        private const val EASY_CANDIDATES = 8
        private const val EASY_TEMPERATURE = 200.0
        private const val HARD_ELO = "1800"
        private const val TIMEOUT_MILLIS = 10_000L

        val startupOptions = mapOf("Use NNUE" to "false", "Threads" to "1", "Hash" to "16")

        /** En iyi hamleden ne kadar kötüyse seçilme olasılığı o kadar (üstel) azalır. */
        internal fun pickWeighted(candidates: List<Candidate>, random: Random): String? {
            val best = candidates.maxOfOrNull { it.score } ?: return null
            val weights = candidates.map { exp((it.score - best) / EASY_TEMPERATURE) }
            var remaining = random.nextDouble() * weights.sum()
            candidates.forEachIndexed { index, candidate ->
                remaining -= weights[index]
                if (remaining < 0) return candidate.uci
            }
            return candidates.last().uci
        }
    }
}
