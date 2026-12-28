package com.chessarenaplus.app.feature.computer

import com.chessarenaplus.app.data.chess.LibraryChessRules
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.ComputerOpponent
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.repository.GameRepository
import com.chessarenaplus.app.domain.repository.GameSlot
import com.chessarenaplus.app.domain.repository.SavedGame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ComputerSetupViewModelTest {

    private val saved = mutableMapOf<GameSlot, SavedGame>()
    private val repository = object : GameRepository {
        override suspend fun load(slot: GameSlot) = saved[slot]
        override fun save(slot: GameSlot, game: SavedGame) {
            saved[slot] = game
        }
    }
    private val viewModel = ComputerSetupViewModel(repository, LibraryChessRules())

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun hasUnfinished(moves: String, outcome: GameOutcome? = null): Boolean {
        saved[GameSlot.COMPUTER] = SavedGame(moves.split(' ').map(Move::parse), outcome)
        viewModel.refresh()
        return viewModel.uiState.value.hasUnfinishedGame
    }

    @Test
    fun `yalnizca bitmemis oyun icin devam onerilir`() {
        viewModel.refresh()
        assertEquals(false, viewModel.uiState.value.hasUnfinishedGame)
        assertEquals(true, hasUnfinished("e2e4 e7e5"))
        assertEquals(false, hasUnfinished("e2e4", GameOutcome(PieceColor.BLACK, GameEndReason.RESIGNATION)))
        assertEquals(false, hasUnfinished("f2f3 e7e5 g2g4 d8h4"))
    }

    @Test
    fun `secilen ayarla yeni oyun kaydedilir`() {
        viewModel.onDifficultySelected(ComputerDifficulty.MASTER)
        viewModel.onColorSelected(PieceColor.BLACK)

        viewModel.startGame()

        val opponent = ComputerOpponent(ComputerDifficulty.MASTER, PieceColor.BLACK)
        assertEquals(SavedGame(emptyList(), computer = opponent), saved[GameSlot.COMPUTER])
    }

    @Test
    fun `rastgele secim iki rengi de verir`() {
        viewModel.onColorSelected(null)

        val colors = List(60) {
            viewModel.startGame()
            saved.getValue(GameSlot.COMPUTER).computer!!.humanColor
        }

        assertEquals(PieceColor.entries.toSet(), colors.toSet())
    }
}
