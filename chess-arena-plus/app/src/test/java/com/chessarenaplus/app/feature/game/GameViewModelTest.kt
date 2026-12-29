package com.chessarenaplus.app.feature.game

import androidx.lifecycle.SavedStateHandle
import com.chessarenaplus.app.data.chess.LibraryChessRules
import com.chessarenaplus.app.domain.engine.ComputerPlayer
import com.chessarenaplus.app.domain.engine.EngineException
import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.ComputerOpponent
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Square
import com.chessarenaplus.app.domain.repository.GameRepository
import com.chessarenaplus.app.domain.repository.GameSlot
import com.chessarenaplus.app.domain.repository.SavedGame
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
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

    private class FakeRepository(var saved: SavedGame? = null) : GameRepository {
        override suspend fun load(slot: GameSlot) = saved
        override fun save(slot: GameSlot, game: SavedGame) {
            saved = game
        }
    }

    /** Yanıtı test belirler; iptal edilen istekler yanıt alamaz. */
    private class FakeComputer : ComputerPlayer {
        val requests = mutableListOf<Pair<ChessGame, CompletableDeferred<Move>>>()
        override suspend fun chooseMove(game: ChessGame, difficulty: ComputerDifficulty): Move =
            CompletableDeferred<Move>().also { requests += game to it }.await()

        override fun release() = Unit
    }

    private val repository = FakeRepository()
    private val computer = FakeComputer()
    private val dispatcher = UnconfinedTestDispatcher()

    private fun computerReplies(uci: String) {
        computer.requests.last().second.complete(Move.parse(uci))
        dispatcher.scheduler.advanceUntilIdle()
    }

    private fun computerGame(humanColor: PieceColor, moves: String = ""): GameViewModel {
        repository.saved = SavedGame(
            moves.split(' ').filter { it.isNotEmpty() }.map(Move::parse),
            computer = ComputerOpponent(ComputerDifficulty.HARD, humanColor),
        )
        return viewModel()
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): GameViewModel = GameViewModel(LibraryChessRules(), repository, computer, dispatcher, SavedStateHandle()).also { viewModel ->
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

    @Test
    fun `iki kisilik oyunda bilgisayara sorulmaz`() {
        viewModel().play("e2e4 e7e5")

        assertTrue(computer.requests.isEmpty())
    }

    @Test
    fun `bilgisayar yanit verene kadar oynanamaz, sonra sira insana gecer`() {
        val viewModel = computerGame(PieceColor.WHITE)
        viewModel.play("e2e4")
        assertTrue(viewModel.state.isComputerTurn)

        viewModel.play("e7e5")
        assertEquals(listOf("e2e4"), viewModel.moves)

        computerReplies("c7c5")
        assertEquals(listOf("e2e4", "c7c5"), viewModel.moves)
        assertTrue(viewModel.state.canPlay)
        assertEquals(viewModel.moves, repository.saved!!.moves.map { it.uci })
        assertEquals(PieceColor.WHITE, repository.saved!!.computer!!.humanColor)
    }

    @Test
    fun `siyah oynayan icin tahta cevrilir ve ilk hamleyi bilgisayar yapar`() {
        val viewModel = computerGame(PieceColor.BLACK)
        assertFalse(viewModel.state.whiteAtBottom)

        computerReplies("d2d4")

        assertEquals(listOf("d2d4"), viewModel.moves)
        assertFalse(viewModel.state.canUndo)
        viewModel.undo()
        assertEquals(listOf("d2d4"), viewModel.moves)
    }

    @Test
    fun `kayit bilgisayarin sirasinda kaldiysa dusunme yeniden baslar`() {
        val viewModel = computerGame(PieceColor.WHITE, "e2e4")

        computerReplies("e7e5")

        assertEquals(listOf("e2e4", "e7e5"), viewModel.moves)
    }

    @Test
    fun `geri alma insanin son hamlesine doner`() {
        val viewModel = computerGame(PieceColor.WHITE)
        viewModel.play("e2e4")
        computerReplies("e7e5")
        viewModel.play("g1f3")
        computerReplies("b8c6")

        viewModel.undo()

        assertEquals(listOf("e2e4", "e7e5"), viewModel.moves)
        assertTrue(viewModel.state.canPlay)
    }

    @Test
    fun `dusunurken geri alinirsa gec gelen yanit yok sayilir`() {
        val viewModel = computerGame(PieceColor.WHITE)
        viewModel.play("e2e4")

        viewModel.undo()
        computerReplies("e7e5")

        assertTrue(viewModel.moves.isEmpty())
        assertTrue(viewModel.state.canPlay)
    }

    @Test
    fun `bilgisayar dusunurken terk eden yine insandir`() {
        val viewModel = computerGame(PieceColor.WHITE)
        viewModel.play("e2e4")

        viewModel.resign()
        computerReplies("e7e5")

        assertEquals(GameOutcome(PieceColor.BLACK, GameEndReason.RESIGNATION), viewModel.state.outcome)
        assertEquals(listOf("e2e4"), viewModel.moves)
    }

    @Test
    fun `bilgisayara karsi beraberlik yalnizca talep hakkiyla alinir`() {
        val fresh = computerGame(PieceColor.WHITE)
        assertFalse(fresh.state.canDraw)
        fresh.draw()
        assertNull(fresh.state.outcome)

        val repeated = computerGame(PieceColor.WHITE, "g1f3 g8f6 f3g1 f6g8 g1f3 g8f6 f3g1 f6g8")
        repeated.draw()
        assertEquals(GameEndReason.THREEFOLD_REPETITION, repeated.state.outcome?.reason)
    }

    @Test
    fun `motor hatasi bildirilir ve yeniden denenebilir`() {
        val viewModel = computerGame(PieceColor.WHITE)
        viewModel.play("e2e4")
        computer.requests.last().second.completeExceptionally(EngineException("deneme"))
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.state.engineFailed)

        viewModel.retryComputerMove()
        assertFalse(viewModel.state.engineFailed)
        computerReplies("e7e5")

        assertEquals(listOf("e2e4", "e7e5"), viewModel.moves)
    }

    @Test
    fun `bilgisayar hamlesinin kural hesabi arka planda yapilir`() {
        val background = StandardTestDispatcher(TestCoroutineScheduler())
        repository.saved = SavedGame(emptyList(), computer = ComputerOpponent(ComputerDifficulty.HARD, PieceColor.WHITE))
        val viewModel = GameViewModel(LibraryChessRules(), repository, computer, background, SavedStateHandle())
        background.scheduler.advanceUntilIdle()
        viewModel.play("e2e4")
        background.scheduler.advanceUntilIdle()

        computerReplies("e7e5")
        assertEquals(listOf("e2e4"), viewModel.moves)

        viewModel.undo()
        background.scheduler.advanceUntilIdle()
        assertTrue("geri alınan oyuna eski yanıt gelmemeli", viewModel.moves.isEmpty())

        viewModel.play("d2d4")
        background.scheduler.advanceUntilIdle()
        computerReplies("d7d5")
        background.scheduler.advanceUntilIdle()
        assertEquals(listOf("d2d4", "d7d5"), viewModel.moves)
        assertTrue(viewModel.state.canPlay)
    }
}
