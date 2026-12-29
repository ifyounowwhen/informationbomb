package com.chessarenaplus.app.feature.computer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chessarenaplus.app.domain.chess.ChessRules
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.ComputerOpponent
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.repository.GameRepository
import com.chessarenaplus.app.domain.repository.GameSlot
import com.chessarenaplus.app.domain.repository.SavedGame
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [color] null ise renk rastgele belirlenir. */
data class ComputerSetupUiState(
    val difficulty: ComputerDifficulty = ComputerDifficulty.EASY,
    val color: PieceColor? = PieceColor.WHITE,
    val hasUnfinishedGame: Boolean = false,
)

@HiltViewModel
class ComputerSetupViewModel @Inject constructor(
    private val repository: GameRepository,
    private val rules: ChessRules,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ComputerSetupUiState())
    val uiState: StateFlow<ComputerSetupUiState> = _uiState.asStateFlow()

    /** Oyundan geri dönüldüğünde de çağrılır; oyun o sırada bitmiş olabilir. */
    fun refresh() {
        viewModelScope.launch {
            val saved = repository.load(GameSlot.COMPUTER)
            _uiState.update { it.copy(hasUnfinishedGame = saved != null && isUnfinished(saved)) }
        }
    }

    private fun isUnfinished(saved: SavedGame): Boolean {
        if (saved.agreedOutcome != null || saved.moves.isEmpty()) return false
        val last = saved.moves.fold(rules.newGame()) { game, move -> rules.play(game, move) ?: return false }
        return last.outcome == null
    }

    fun onDifficultySelected(difficulty: ComputerDifficulty) = _uiState.update { it.copy(difficulty = difficulty) }

    fun onColorSelected(color: PieceColor?) = _uiState.update { it.copy(color = color) }

    /** Oyun ekranı bu kaydı açarak başlar. */
    fun startGame() {
        val state = _uiState.value
        val opponent = ComputerOpponent(state.difficulty, state.color ?: PieceColor.entries.random())
        repository.save(GameSlot.COMPUTER, SavedGame(emptyList(), computer = opponent))
    }
}
