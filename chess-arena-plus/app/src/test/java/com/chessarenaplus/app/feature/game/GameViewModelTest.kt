package com.chessarenaplus.app.feature.game

import com.chessarenaplus.app.data.chess.LibraryChessRules
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Square
import com.chessarenaplus.app.domain.repository.LocalGameRepository
import com.chessarenaplus.app.domain.repository.SavedGame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private class FakeRepository(var saved: SavedGame? = null) : LocalGameRepository {
        override suspend fun load() = saved
        override fun save(game: SavedGame) {
            saved = game
        }
    }

    private val repository = FakeRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): GameViewModel = GameViewModel(LibraryChessRules(), repository).also { viewModel ->
        runBlocking { viewModel.uiState.first { it.game != null } }
    }

    private fun GameViewModel.play(moves: String) = moves.split(' ').forEach {
        onSquareTapped(Square.parse(it.substring(0, 2)))
        onSquareTapped(Square.parse(it.substring(2, 4)))
    }

    private val GameViewModel.state get() = uiState.value
    private val GameViewModel.moves get() = state.game!!.history.map { it.move.uci }

    private fun savedGame(moves: String, outcome: GameOutcome? = null) =
        SavedGame(moves.split(' ').map(Move::parse), outcome)

    @Test
    fun `dokunarak secilir, hedefler gosterilir ve oynanir`() {
        val viewModel = viewModel()

        viewModel.onSquareTapped(Square.parse("g1"))
        assertEquals(setOf(Square.parse("f3"), Square.parse("h3")), viewModel.state.targets)

        viewModel.onSquareTapped(Square.parse("f3"))
        assertEquals(listOf("g1f3"), viewModel.moves)
        assertNull(viewModel.state.selected)
    }

    @Test
    fun `rakip tas ve bos kare secilemez, secim degistirilip kaldirilabilir`() {
        val viewModel = viewModel()
        viewModel.onSquareTapped(Square.parse("e7"))
        assertNull(viewModel.state.selected)

        viewModel.onSquareTapped(Square.parse("e2"))
        viewModel.onSquareTapped(Square.parse("d2"))
        assertEquals(Square.parse("d2"), viewModel.state.selected)

        viewModel.onSquareTapped(Square.parse("d2"))
        assertNull(viewModel.state.selected)
    }

    @Test
    fun `surukleyip yasal olmayan kareye birakmak hamle yapmaz`() {
        val viewModel = viewModel()

        viewModel.onPieceGrabbed(Square.parse("e2"))
        viewModel.onPieceDropped(Square.parse("e5"))
        assertTrue(viewModel.moves.isEmpty())

        viewModel.onPieceDropped(Square.parse("e4"))
        assertEquals(listOf("e2e4"), viewModel.moves)
    }

    @Test
    fun `terfi secilene kadar bekler, vazgecilebilir`() {
        repository.saved = savedGame("h2h4 g7g5 h4g5 h7h6 g5h6 a7a6 h6h7 a6a5")
        val viewModel = viewModel()

        viewModel.play("h7g8")
        assertEquals(8, viewModel.moves.size)
        viewModel.onPromotionCancelled()
        assertNull(viewModel.state.pendingPromotion)

        viewModel.play("h7g8")
        viewModel.onPromotionChosen(PieceType.QUEEN)
        assertEquals("h7g8q", viewModel.moves.last())
        assertNull(viewModel.state.pendingPromotion)
    }

    @Test
    fun `geri alma son hamleyi siler ve kaydeder`() {
        val viewModel = viewModel()
        assertFalse(viewModel.state.canUndo)
        viewModel.play("e2e4 e7e5")

        viewModel.undo()

        assertEquals(listOf("e2e4"), viewModel.moves)
        assertEquals(PieceColor.BLACK, viewModel.state.game!!.sideToMove)
        assertEquals(savedGame("e2e4"), repository.saved)
    }

    @Test
    fun `terk eden sirasi gelen oyuncudur ve oyun kilitlenir`() {
        val viewModel = viewModel()
        viewModel.play("e2e4")

        viewModel.resign()

        assertEquals(GameOutcome(PieceColor.WHITE, GameEndReason.RESIGNATION), viewModel.state.outcome)
        viewModel.play("e7e5")
        viewModel.undo()
        viewModel.draw()
        assertEquals(listOf("e2e4"), viewModel.moves)
        assertEquals(GameEndReason.RESIGNATION, viewModel.state.outcome?.reason)
    }

    @Test
    fun `beraberlik talep hakki varsa onun nedeniyle biter`() {
        val agreed = viewModel()
        agreed.draw()
        assertEquals(GameEndReason.AGREEMENT, agreed.state.outcome?.reason)

        agreed.newGame()
        agreed.play("g1f3 g8f6 f3g1 f6g8 g1f3 g8f6 f3g1 f6g8")
        agreed.draw()
        assertEquals(GameEndReason.THREEFOLD_REPETITION, agreed.state.outcome?.reason)
    }

    @Test
    fun `kayitli oyun kaldigi yerden surer`() {
        repository.saved = savedGame("e2e4 e7e5")
        val viewModel = viewModel()

        assertEquals(listOf("e2e4", "e7e5"), viewModel.moves)
        viewModel.undo()
        assertEquals(listOf("e2e4"), viewModel.moves)
    }

    @Test
    fun `bitmis oyun sonucuyla geri gelir`() {
        val outcome = GameOutcome(PieceColor.BLACK, GameEndReason.RESIGNATION)
        repository.saved = savedGame("e2e4 e7e5", outcome)

        assertEquals(outcome, viewModel().state.outcome)
    }

    @Test
    fun `kayitta yasal olmayan hamle varsa oncesinden devam eder`() {
        repository.saved = savedGame("e2e4 e2e4 e7e5", GameOutcome(null, GameEndReason.AGREEMENT))
        val viewModel = viewModel()

        assertEquals(listOf("e2e4"), viewModel.moves)
        assertNull(viewModel.state.outcome)
    }

    @Test
    fun `alinan taslar ve ustunluk dogru hesaplanir`() {
        val viewModel = viewModel()
        viewModel.play("e2e4 d7d5 e4d5 d8d5 b1c3 d5a5 c3b5 a5b5 f1b5")
        val game = viewModel.state.game!!

        val white = game.capturedBy(PieceColor.WHITE)
        assertEquals(listOf(PieceType.QUEEN, PieceType.PAWN), white.pieces.map { it.type })
        assertEquals(6, white.advantage) // vezir + piyon - (piyon + at)

        val black = game.capturedBy(PieceColor.BLACK)
        assertEquals(listOf(PieceType.KNIGHT, PieceType.PAWN), black.pieces.map { it.type })
        assertEquals(0, black.advantage)
    }

    @Test
    fun `turkce gosterim yalnizca tas harflerini cevirir`() {
        assertEquals("Af3", turkishNotation("Nf3"))
        assertEquals("bxa8=V+", turkishNotation("bxa8=Q+"))
        assertEquals("O-O-O", turkishNotation("O-O-O"))
        assertEquals(listOf("Şe2", "Ke1", "Fb5"), listOf("Ke2", "Re1", "Bb5").map(::turkishNotation))
    }
}
