package com.chessarenaplus.app.data.engine

import com.chessarenaplus.app.data.chess.LibraryChessRules
import com.chessarenaplus.app.domain.engine.EngineException
import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.PieceColor
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** Uygulamadakiyle aynı kaynaktan derlenen gerçek Stockfish'i ayrı süreç olarak çalıştırır. */
class StockfishPlayerTest {

    private val executable = File(System.getProperty("stockfish.path").orEmpty())
    private val engine = UciEngine(executable, StockfishPlayer.startupOptions)
    private val player = StockfishPlayer(engine, Random(1))
    private val rules = LibraryChessRules()

    @Before
    fun requireEngine() = assumeTrue("Motor derlenmemiş: $executable", executable.canExecute())

    @After
    fun tearDown() = player.release()

    private fun gameAfter(moves: String): ChessGame =
        moves.split(' ').fold(rules.newGame()) { game, uci -> rules.play(game, Move.parse(uci))!! }

    @Test
    fun `zor ve usta tek hamlede mati bulur`() = runBlocking {
        val game = gameAfter("e2e4 e7e5 f1c4 b8c6 d1h5 g8f6")

        assertEquals("h5f7", player.chooseMove(game, ComputerDifficulty.MASTER).uci)
        assertEquals("h5f7", player.chooseMove(game, ComputerDifficulty.HARD).uci)
    }

    @Test
    fun `kolay seviye butun bir oyunu yasal hamlelerle oynar ve ustaya yenilir`() = runBlocking {
        var game = rules.newGame()
        while (game.outcome == null && game.history.size < 160) {
            val level = if (game.sideToMove == PieceColor.WHITE) ComputerDifficulty.EASY else ComputerDifficulty.MASTER
            val move = if (level == ComputerDifficulty.EASY) {
                player.chooseMove(game, level)
            } else {
                Move.parse(engine.search(game.history.map { it.move.uci }, fullStrength, "movetime 30", 5_000).bestMove)
            }
            game = checkNotNull(rules.play(game, move)) { move.uci }
        }

        assertEquals(GameEndReason.CHECKMATE, game.outcome?.reason)
        assertEquals(PieceColor.BLACK, game.outcome?.winner)
    }

    private val fullStrength = mapOf("MultiPV" to "1", "UCI_LimitStrength" to "false")

    @Test
    fun `iptal edilen aramadan sonra yeni arama dogru yanit verir`() = runBlocking {
        repeat(5) { round ->
            val search = async(Dispatchers.Default) {
                engine.search(listOf("e2e4"), fullStrength, "infinite", 60_000)
            }
            delay(round * 30L) // İlk turda iptal, süreç daha başlarken gelir.
            search.cancel()
            assertThrows(CancellationException::class.java) { runBlocking { search.await() } }

            val move = player.chooseMove(gameAfter("e2e4 e7e5 f1c4 b8c6 d1h5 g8f6"), ComputerDifficulty.HARD)
            assertEquals("h5f7", move.uci)
        }
        assertTrue(engineProcesses() <= 1)
    }

    @Test
    fun `kapatilan motor sonraki istekte yeniden baslar`() = runBlocking {
        player.chooseMove(rules.newGame(), ComputerDifficulty.EASY)
        player.release()
        while (engineProcesses() > 0) delay(10)

        assertTrue(player.chooseMove(rules.newGame(), ComputerDifficulty.EASY) in rules.newGame().legalMoves)
    }

    @Test
    fun `zaman asimi ve eksik motor anlasilir hata verir`() {
        assertThrows(EngineException::class.java) {
            runBlocking { engine.search(emptyList(), fullStrength, "infinite", 200) }
        }
        val missing = StockfishPlayer(UciEngine(File("/yok/stockfish"), emptyMap()))
        assertThrows(EngineException::class.java) {
            runBlocking { missing.chooseMove(rules.newGame(), ComputerDifficulty.EASY) }
        }
    }

    private fun engineProcesses(): Long =
        ProcessHandle.current().children().filter { it.isAlive }.count()
}

class UciParsingTest {

    @Test
    fun `puan, mat ve sira okunur`() {
        assertEquals(
            UciInfo(2, Candidate("e2e4", -31)),
            UciInfo.parse("info depth 5 seldepth 6 multipv 2 score cp -31 nodes 10 pv e2e4 e7e5"),
        )
        assertEquals(9_997, UciInfo.parse("info depth 5 multipv 1 score mate 3 pv a1a8")?.candidate?.score)
        assertEquals(-9_998, UciInfo.parse("info depth 5 multipv 1 score mate -2 pv a1a8")?.candidate?.score)
        assertNull(UciInfo.parse("info string NNUE kapalı"))
        assertNull(UciInfo.parse("readyok"))
    }

    @Test
    fun `kolay secim iyi hamleyi yegler, agir hatayi neredeyse hic yapmaz`() {
        val candidates = listOf(Candidate("iyi", 50), Candidate("orta", -50), Candidate("felaket", -2_000))
        val random = Random(7)

        val counts = List(5_000) { StockfishPlayer.pickWeighted(candidates, random)!! }.groupingBy { it }.eachCount()

        assertTrue(counts.getValue("iyi") > counts.getValue("orta"))
        assertTrue(counts.getValue("orta") > 1_000)
        assertTrue((counts["felaket"] ?: 0) < 5)
        assertNull(StockfishPlayer.pickWeighted(emptyList(), random))
    }
}
