package com.chessarenaplus.app.feature.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chessarenaplus.app.domain.chess.ChessRules
import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Square
import com.chessarenaplus.app.domain.repository.LocalGameRepository
import com.chessarenaplus.app.domain.repository.SavedGame
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * @property game kayıtlı oyun yüklenene kadar null'dır
 * @property agreedOutcome terk, anlaşma veya talep edilen beraberlik
 * @property pendingPromotion taş seçimi bekleyen terfi hamlesi (terfi taşı henüz boş)
 */
data class GameUiState(
    val game: ChessGame? = null,
    val agreedOutcome: GameOutcome? = null,
    val selected: Square? = null,
    val pendingPromotion: Move? = null,
    val whiteAtBottom: Boolean = true,
) {
    val outcome: GameOutcome? get() = agreedOutcome ?: game?.outcome
    val canPlay: Boolean get() = game != null && outcome == null
    val canUndo: Boolean get() = canPlay && game?.history?.isNotEmpty() == true
    val targets: Set<Square>
        get() = game?.legalMoves.orEmpty().filter { canPlay && it.from == selected }.map { it.to }.toSet()
}

@HiltViewModel
class GameViewModel @Inject constructor(
    private val rules: ChessRules,
    private val repository: LocalGameRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    /** Oyunun her adımı; geri alma son adımı atar. */
    private var timeline: List<ChessGame> = emptyList()

    init {
        viewModelScope.launch {
            val saved = repository.load()
            timeline = withContext(Dispatchers.Default) { replay(saved?.moves.orEmpty()) }
            val restoredFully = timeline.last().history.size == saved?.moves?.size
            _uiState.value = GameUiState(
                game = timeline.last(),
                agreedOutcome = saved?.agreedOutcome.takeIf { restoredFully },
            )
        }
    }

    /** Kayıtta yasal olmayan bir hamle varsa ondan önceki konumda durur. */
    private fun replay(moves: List<Move>): List<ChessGame> {
        val games = mutableListOf(rules.newGame())
        for (move in moves) {
            games += rules.play(games.last(), move) ?: break
        }
        return games
    }

    fun onSquareTapped(square: Square) {
        val state = _uiState.value
        when {
            !state.canPlay -> return
            square in state.targets -> tryMove(square)
            square == state.selected -> select(null)
            else -> select(square)
        }
    }

    /** Sürükleme başladı: taş zaten seçiliyse seçim kaldırılmaz. */
    fun onPieceGrabbed(square: Square) {
        if (_uiState.value.canPlay) select(square)
    }

    fun onPieceDropped(square: Square) {
        if (square in _uiState.value.targets) tryMove(square)
    }

    private fun select(square: Square?) = _uiState.update { state ->
        val ownPiece = square != null && state.game?.board?.pieceAt(square)?.color == state.game?.sideToMove
        state.copy(selected = square.takeIf { ownPiece })
    }

    private fun tryMove(to: Square) {
        val state = _uiState.value
        val game = state.game ?: return
        val from = state.selected ?: return
        val candidates = game.legalMoves.filter { it.from == from && it.to == to }
        if (candidates.any { it.promotion != null }) {
            _uiState.update { it.copy(pendingPromotion = Move(from, to)) }
        } else {
            candidates.firstOrNull()?.let(::play)
        }
    }

    fun onPromotionChosen(type: PieceType) {
        _uiState.value.pendingPromotion?.let { play(it.copy(promotion = type)) }
    }

    fun onPromotionCancelled() = _uiState.update { it.copy(pendingPromotion = null, selected = null) }

    private fun play(move: Move) {
        if (!_uiState.value.canPlay) return
        val next = rules.play(timeline.last(), move) ?: return
        show(timeline + next)
    }

    fun undo() {
        if (_uiState.value.canUndo) show(timeline.dropLast(1))
    }

    fun newGame() = show(listOf(rules.newGame()))

    fun resign() = endWith { game -> GameOutcome(game.sideToMove.opposite, GameEndReason.RESIGNATION) }

    /** Talep hakkı varsa onu kullanır, yoksa iki oyuncunun anlaşması sayılır. */
    fun draw() = endWith { game -> GameOutcome(null, game.claimableDraw ?: GameEndReason.AGREEMENT) }

    fun flipBoard() = _uiState.update { it.copy(whiteAtBottom = !it.whiteAtBottom) }

    private fun endWith(outcomeFor: (ChessGame) -> GameOutcome) {
        val state = _uiState.value
        val game = state.game?.takeIf { state.canPlay } ?: return
        show(timeline, outcomeFor(game))
    }

    private fun show(newTimeline: List<ChessGame>, agreedOutcome: GameOutcome? = null) {
        timeline = newTimeline
        val game = newTimeline.last()
        _uiState.update {
            it.copy(game = game, agreedOutcome = agreedOutcome, selected = null, pendingPromotion = null)
        }
        repository.save(SavedGame(game.history.map { it.move }, agreedOutcome))
    }
}

/** Bir tarafın aldığı taşlar (değerli olan önce) ve tahtadaki materyal üstünlüğü. */
data class CapturedPieces(val pieces: List<Piece>, val advantage: Int)

fun ChessGame.capturedBy(color: PieceColor): CapturedPieces {
    val balance = board.pieces().sumOf { (_, piece) ->
        if (piece.color == color) piece.type.value else -piece.type.value
    }
    return CapturedPieces(
        pieces = history.mapNotNull { it.captured }
            .filter { it.color != color }
            .sortedByDescending { it.type.ordinal },
        advantage = balance.coerceAtLeast(0),
    )
}

private val PieceType.value: Int
    get() = when (this) {
        PieceType.PAWN -> 1
        PieceType.KNIGHT, PieceType.BISHOP -> 3
        PieceType.ROOK -> 5
        PieceType.QUEEN -> 9
        PieceType.KING -> 0
    }
