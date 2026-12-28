package com.chessarenaplus.app.data.chess

import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryChessRulesTest {

    private val rules = LibraryChessRules()

    private fun ChessGame.play(moves: String): ChessGame =
        moves.split(' ').fold(this) { game, uci ->
            requireNotNull(rules.play(game, Move.parse(uci))) { "$uci yasal değil: ${game.fen}" }
        }

    private fun ChessGame.allows(uci: String) = Move.parse(uci) in legalMoves

    @Test
    fun `bagimsiz satranc kutuphanesiyle ayni sonuclari verir`() {
        val lines = javaClass.getResource("/reference_games.txt")!!.readText().lines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
        assertEquals(60, lines.size)

        for (line in lines) {
            val (moves, san, legalCounts, fen, ending) = line.split('|')
            val counts = legalCounts.split(' ').map { it.toInt() }
            var game = rules.newGame()
            moves.split(' ').forEachIndexed { index, uci ->
                assertEquals(game.fen, counts[index], game.legalMoves.size)
                game = game.play(uci)
            }
            assertEquals(san, game.history.joinToString(" ") { it.san })
            assertEquals(fen, game.fen.split(' ').take(3).joinToString(" "))
            assertEquals(ending, game.outcome?.reason?.name ?: "-")
        }
    }

    @Test
    fun `yasal olmayan hamle reddedilir`() {
        val game = rules.newGame()

        assertNull(rules.play(game, Move.parse("e2e5")))
        assertNull(rules.play(game, Move.parse("e7e5")))
        assertNull(rules.play(game, Move.parse("e4e5")))
    }

    @Test
    fun `aciga alinan sah birakilamaz`() {
        val pinned = rules.newGame("4r2k/8/8/8/8/8/4N3/4K3 w - - 0 1")

        assertTrue(pinned.legalMoves.none { it.from == Square.parse("e2") })
    }

    @Test
    fun `rok iki tarafa da yapilir ve kale de oynar`() {
        val game = rules.newGame("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")

        val short = game.play("e1g1")
        assertEquals("O-O", short.history.last().san)
        assertEquals(PieceType.ROOK, short.board.pieceAt(Square.parse("f1"))?.type)
        assertEquals("O-O-O", game.play("e1c1").history.last().san)
    }

    @Test
    fun `rok sah tehdit altindayken veya tehdit edilen kareden gecerken yapilamaz`() {
        assertFalse(rules.newGame("4r2k/8/8/8/8/8/8/R3K2R w KQ - 0 1").allows("e1g1"))
        val throughCheck = rules.newGame("5r1k/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        assertFalse(throughCheck.allows("e1g1"))
        assertTrue(throughCheck.allows("e1c1"))
    }

    @Test
    fun `b karesinin tehdit altinda olmasi uzun roka engel degildir`() {
        assertTrue(rules.newGame("1r5k/8/8/8/8/8/8/R3K3 w Q - 0 1").allows("e1c1"))
    }

    @Test
    fun `oynayip geri donen sah rok hakkini kaybeder`() {
        val game = rules.newGame("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1").play("e1e2 a8b8 e2e1 b8a8")

        assertFalse(game.allows("e1g1"))
        assertFalse(game.allows("e1c1"))
    }

    @Test
    fun `gecerken alma yalnizca hemen sonraki hamlede yapilir`() {
        val game = rules.newGame().play("e2e4 a7a6 e4e5 d7d5")
        assertTrue(game.allows("e5d6"))

        val taken = game.play("e5d6")
        assertEquals(Piece(PieceColor.BLACK, PieceType.PAWN), taken.history.last().captured)
        assertNull(taken.board.pieceAt(Square.parse("d5")))

        assertFalse(game.play("h2h3 a6a5").allows("e5d6"))
    }

    @Test
    fun `terfi tas secimi ister`() {
        val game = rules.newGame("7k/P7/8/8/8/8/8/K7 w - - 0 1")

        assertNull(rules.play(game, Move.parse("a7a8")))
        val promoted = game.play("a7a8n")
        assertEquals(Piece(PieceColor.WHITE, PieceType.KNIGHT), promoted.board.pieceAt(Square.parse("a8")))
    }

    @Test
    fun `coban mati oyunu bitirir`() {
        val game = rules.newGame().play("e2e4 e7e5 f1c4 b8c6 d1h5 g8f6 h5f7")

        assertEquals("Qxf7#", game.history.last().san)
        assertEquals(GameOutcome(PieceColor.WHITE, GameEndReason.CHECKMATE), game.outcome)
        assertTrue(game.legalMoves.isEmpty())
        assertNull(rules.play(game, Move.parse("e8f7")))
    }

    @Test
    fun `pat beraberliktir`() {
        val game = rules.newGame("7k/8/5KQ1/8/8/8/8/8 w - - 0 1").play("g6f7")

        assertEquals(GameOutcome(null, GameEndReason.STALEMATE), game.outcome)
    }

    @Test
    fun `uclu tekrar talep edilir, besli tekrar otomatik bitirir`() {
        val shuffle = "g1f3 g8f6 f3g1 f6g8"
        val twice = rules.newGame().play(shuffle)
        assertNull(twice.claimableDraw)

        val three = twice.play(shuffle)
        assertEquals(GameEndReason.THREEFOLD_REPETITION, three.claimableDraw)
        assertNull(three.outcome)

        val five = three.play(shuffle).play(shuffle)
        assertEquals(GameOutcome(null, GameEndReason.FIVEFOLD_REPETITION), five.outcome)
    }

    @Test
    fun `kullanilamayan gecerken alma karesi tekrar sayimini bozmaz`() {
        // 1.e4 sonrası konum: siyahın e3'e alabilecek piyonu yok, bu yüzden sonraki tekrarlarla aynıdır.
        val shuffle = "g8f6 g1f3 f6g8 f3g1"
        val game = rules.newGame().play("e2e4").play(shuffle).play(shuffle)

        assertEquals(GameEndReason.THREEFOLD_REPETITION, game.claimableDraw)
    }

    @Test
    fun `elli hamle talep edilir, yetmis bes hamle otomatik bitirir`() {
        val fifty = rules.newGame("7k/8/8/8/8/8/R7/K7 w - - 99 80").play("a2b2")
        assertEquals(GameEndReason.FIFTY_MOVE_RULE, fifty.claimableDraw)
        assertNull(fifty.outcome)

        val seventyFive = rules.newGame("7k/8/8/8/8/8/R7/K7 w - - 149 105").play("a2b2")
        assertEquals(GameOutcome(null, GameEndReason.SEVENTY_FIVE_MOVE_RULE), seventyFive.outcome)
    }

    @Test
    fun `mat, yetmis bes hamle kuralindan once gelir`() {
        val game = rules.newGame("6k1/5ppp/8/8/8/8/8/R5K1 w - - 149 105").play("a1a8")

        assertEquals(GameEndReason.CHECKMATE, game.outcome?.reason)
    }

    @Test
    fun `yetersiz materyal`() {
        fun reason(fen: String) = rules.newGame(fen).outcome?.reason

        val draws = listOf(
            "7k/8/8/8/8/8/8/K7 w - - 0 1",
            "7k/8/8/8/8/8/8/KB6 w - - 0 1",
            "7k/8/8/8/8/8/8/KN6 w - - 0 1",
            "5b1k/8/8/8/8/8/8/K1B5 w - - 0 1", // c1 ve f8 aynı renk
        )
        val playable = listOf(
            "2b4k/8/8/8/8/8/8/K1B5 w - - 0 1", // filler farklı renkte
            "7k/8/8/8/8/8/8/KNN5 w - - 0 1",
            "7k/8/8/8/8/8/P7/K7 w - - 0 1",
        )
        draws.forEach { assertEquals(it, GameEndReason.INSUFFICIENT_MATERIAL, reason(it)) }
        playable.forEach { assertNull(it, reason(it)) }
    }

    @Test
    fun `sah durumu bildirilir`() {
        val game = rules.newGame().play("e2e4 f7f6 d1h5")

        assertTrue(game.isCheck)
        assertNotNull(rules.play(game, Move.parse("g7g6")))
    }
}
