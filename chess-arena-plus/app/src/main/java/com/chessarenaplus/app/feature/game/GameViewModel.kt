package com.chessarenaplus.app.feature.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chessarenaplus.app.domain.chess.ChessRules
import com.chessarenaplus.app.domain.engine.ComputerPlayer
import com.chessarenaplus.app.domain.engine.EngineException
import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.ComputerOpponent
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Square
import com.chessarenaplus.app.domain.repository.GameRepository
import com.chessarenaplus.app.domain.repository.GameSlot
import com.chessarenaplus.app.domain.repository.SavedGame
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * @property game kayıtlı oyun yüklenene kadar null'dır
 * @property computer bilgisayara karşı oynanıyorsa rakip, iki kişilik oyunda null
 * @property engineFailed bilgisayar hamle yapamadı; kullanıcı yeniden deneyebilir
 * @property agreedOutcome terk, anlaşma veya talep edilen beraberlik
 * @property pendingPromotion taş seçimi bekleyen terfi hamlesi (terfi taşı henüz boş)
 */
data class GameUiState(
    val game: ChessGame? = null,
    val computer: ComputerOpponent? = null,
    val engineFailed: Boolean = false,
    val agreedOutcome: GameOutcome? = null,
    val selected: Square? = null,
    val pendingPromotion: Move? = null,
    val whiteAtBottom: Boolean = true,
) {
    val outcome: GameOutcome? get() = agreedOutcome ?: game?.outcome
    val isOngoing: Boolean get() = game != null && outcome == null
    val isComputerTurn: Boolean
        get() = isOngoing && computer != null && game?.sideToMove != computer.humanColor
    val canPlay: Boolean get() = isOngoing && !isComputerTurn

    /** Bilgisayara karşı, insanın en az bir hamlesi yapılmış olmalıdır. */
    val canUndo: Boolean
        get() = isOngoing && game!!.history.size > (if (computer?.humanColor == PieceColor.BLACK) 1 else 0)

    /** Bilgisayar anlaşma yapmaz; ona karşı yalnızca kuralların verdiği beraberlik alınabilir. */
    val canDraw: Boolean get() = canPlay && (computer == null || game?.claimableDraw != null)
    val targets: Set<Square>
        get() = game?.legalMoves.orEmpty().filter { canPlay && it.from == selected }.map { it.to }.toSet()
}

@HiltViewModel
class GameViewModel @Inject constructor(
    private val rules: ChessRules,
    private val repository: GameRepository,
    private val computerPlayer: ComputerPlayer,
    private val background: CoroutineDispatcher,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val slot = GameSlot.valueOf(savedStateHandle.get<String>(SLOT_ARGUMENT) ?: GameSlot.LOCAL.name)
    private var thinking: Job? = null

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    /** Oyunun her adımı; geri alma son adımı atar. */
    private var timeline: List<ChessGame> = emptyList()

    init {
        viewModelScope.launch {
            val saved = repository.load(slot)
            timeline = withContext(background) { replay(saved?.moves.orEmpty()) }
            val restoredFully = timeline.last().history.size == saved?.moves?.size
            _uiState.value = GameUiState(
                game = timeline.last(),
                computer = saved?.computer,
                agreedOutcome = saved?.agreedOutcome.takeIf { restoredFully },
                whiteAtBottom = saved?.computer?.humanColor != PieceColor.BLACK,
            )
            letComputerPlay()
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

    /** Bilgisayara karşı, sıra yeniden insana gelene kadar geri alır. */
    fun undo() {
        val state = _uiState.value
        if (!state.canUndo) return
        val human = state.computer?.humanColor
        show(timeline.dropLast(1).dropLastWhile { human != null && it.sideToMove != human })
    }

    fun newGame() = show(listOf(rules.newGame()))

    fun resign() = endWith { game ->
        val resigning = _uiState.value.computer?.humanColor ?: game.sideToMove
        GameOutcome(resigning.opposite, GameEndReason.RESIGNATION)
    }

    /** Talep hakkı varsa onu kullanır, yoksa iki oyuncunun anlaşması sayılır. */
    fun draw() {
        if (_uiState.value.canDraw) endWith { game -> GameOutcome(null, game.claimableDraw ?: GameEndReason.AGREEMENT) }
    }

    fun flipBoard() = _uiState.update { it.copy(whiteAtBottom = !it.whiteAtBottom) }

    private fun endWith(outcomeFor: (ChessGame) -> GameOutcome) {
        val state = _uiState.value
        val game = state.game?.takeIf { state.isOngoing } ?: return
        show(timeline, outcomeFor(game))
    }

    private fun show(newTimeline: List<ChessGame>, agreedOutcome: GameOutcome? = null) {
        timeline = newTimeline
        val game = newTimeline.last()
        _uiState.update {
            it.copy(
                game = game,
                agreedOutcome = agreedOutcome,
                selected = null,
                pendingPromotion = null,
                engineFailed = false,
            )
        }
        repository.save(slot, SavedGame(game.history.map { it.move }, agreedOutcome, _uiState.value.computer))
        letComputerPlay()
    }

    fun retryComputerMove() = letComputerPlay()

    /** Sıra bilgisayardaysa düşünmeyi başlatır; konum değiştiği için süren düşünmeyi her durumda bırakır. */
    private fun letComputerPlay() {
        thinking?.cancel()
        val state = _uiState.value
        val computer = state.computer
        val game = state.game
        if (!state.isComputerTurn || computer == null || game == null) return

        _uiState.update { it.copy(engineFailed = false) }
        thinking = viewModelScope.launch {
            try {
                // Yeni konumun yasal hamleleri de arka planda hesaplanır; ekrana hazır durum gelir.
                val next = coroutineScope {
                    val reply = async(background) {
                        rules.play(game, computerPlayer.chooseMove(game, computer.difficulty))
                    }
                    // Anında gelen yanıt oyuncunun kendi hamlesini görmesini engeller.
                    delay(MIN_THINKING_MILLIS)
                    reply.await()
                }
                next?.let { show(timeline + it) }
            } catch (_: EngineException) {
                _uiState.update { it.copy(engineFailed = true) }
            }
        }
    }

    override fun onCleared() = computerPlayer.release()

    companion object {
        const val SLOT_ARGUMENT = "slot"
        private const val MIN_THINKING_MILLIS = 600L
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
