package com.chessarenaplus.app.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import com.chessarenaplus.app.core.designsystem.theme.Anthracite
import com.chessarenaplus.app.core.designsystem.theme.ClubGreen
import com.chessarenaplus.app.core.designsystem.theme.Cream
import com.chessarenaplus.app.core.designsystem.theme.Gold
import com.chessarenaplus.app.core.designsystem.theme.Wood
import com.chessarenaplus.app.domain.model.BoardPosition
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Square
import kotlin.math.abs

private const val MOVE_ANIMATION_MS = 180
private const val DRAGGED_PIECE_SCALE = 1.5f
private val CheckRed = Color(0xFFB3261E)

/** Tahtanın çizilecek hâli. [ply] oynanan yarım hamle sayısıdır; artması canlandırmayı başlatır. */
data class BoardState(
    val position: BoardPosition,
    val ply: Int,
    val lastMove: Move?,
    val selected: Square?,
    val targets: Set<Square>,
    val checkedKing: Square?,
    val movableColor: PieceColor?,
    val whiteAtBottom: Boolean,
)

/**
 * Dokunarak veya sürükleyerek oynanan tahta. Kuralları bilmez; hangi karelere gidilebildiği
 * [BoardState.targets] ile verilir. [describeSquare] kare başına çağrılır; aynı nesne olarak kalmalıdır,
 * yoksa her değişiklikte 64 karenin hepsi yeniden oluşturulur.
 */
@Composable
fun PlayableChessBoard(
    state: BoardState,
    describeSquare: (Square, Piece?, isTarget: Boolean) -> String,
    onSquareTapped: (Square) -> Unit,
    onPieceGrabbed: (Square) -> Unit,
    onPieceDropped: (Square) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentState by rememberUpdatedState(state)
    val tapped by rememberUpdatedState(onSquareTapped)
    val grabbed by rememberUpdatedState(onPieceGrabbed)
    val dropped by rememberUpdatedState(onPieceDropped)
    var drag by remember { mutableStateOf<Drag?>(null) }
    val animation = remember { MoveAnimation(state.ply) }
    val progress = animation.progressFor(state.ply)
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(MOVE_ANIMATION_MS, easing = FastOutSlowInEasing))
    }
    val isSliding by remember(progress) { derivedStateOf { progress.value < 1f } }
    val draggedFrom by remember { derivedStateOf { drag?.from } }
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier
            .aspectRatio(1f)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val squareSize = size.width / BoardPosition.SIZE.toFloat()
                    val from = squareAt(down.position, squareSize, currentState.whiteAtBottom)
                        ?: return@awaitEachGesture
                    var position = down.position
                    val dragStart = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                        change.consume()
                        position = change.position
                    }
                    if (dragStart == null) {
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && !up.pressed && !up.isConsumed) tapped(from)
                        return@awaitEachGesture
                    }
                    val piece = currentState.position.pieceAt(from)
                    if (piece == null || piece.color != currentState.movableColor) {
                        // Aceleyle dokunan parmak biraz kayar; aynı karede kalktıysa bu yine dokunmadır.
                        val released = drag(dragStart.id) { change ->
                            change.consume()
                            position = change.position
                        }
                        if (released && squareAt(position, squareSize, currentState.whiteAtBottom) == from) tapped(from)
                        return@awaitEachGesture
                    }

                    grabbed(from)
                    drag = Drag(from, position)
                    val completed = drag(dragStart.id) { change ->
                        change.consume()
                        position = change.position
                        drag = Drag(from, position)
                    }
                    drag = null
                    val target = squareAt(position, squareSize, currentState.whiteAtBottom)
                    if (completed && target != null) {
                        // Taş zaten parmağın altında; yerine ikinci kez kaymasın.
                        animation.skipNext()
                        dropped(target)
                    }
                }
            },
    ) {
        // Kareler, duran taşlar ve hareketli taş ayrı katmandadır: kayan veya sürüklenen taş her karede
        // yalnızca kendini yeniden çizdirir.
        Spacer(
            Modifier.fillMaxSize().graphicsLayer().drawWithCache {
                val labels = BoardLabels(textMeasurer, squareSize = size.minDimension / BoardPosition.SIZE, density = this)
                onDrawBehind { drawSquares(currentState, size.minDimension / BoardPosition.SIZE, labels) }
            },
        )
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawRestingPieces(state, size.minDimension / BoardPosition.SIZE, isSliding, draggedFrom)
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawMovingPieces(state, size.minDimension / BoardPosition.SIZE, progress.value, drag)
        }
        SquareSemantics(state, describeSquare, onSquareTapped = { tapped(it) })
    }
}

private data class Drag(val from: Square, val position: Offset)

/** Son hamlenin ilerlemesini tutar; ilk gösterimde, geri almada ve sürüklemede canlandırma yapmaz. */
private class MoveAnimation(private var ply: Int) {
    private var progress = Animatable(1f)
    private var skip = false

    fun skipNext() {
        skip = true
    }

    fun progressFor(newPly: Int): Animatable<Float, *> {
        if (newPly != ply) {
            progress = Animatable(if (newPly == ply + 1 && !skip) 0f else 1f)
            ply = newPly
        }
        skip = false
        return progress
    }
}

private fun squareAt(position: Offset, squareSize: Float, whiteAtBottom: Boolean): Square? {
    val column = (position.x / squareSize).toInt()
    val row = (position.y / squareSize).toInt()
    if (position.x < 0 || position.y < 0 || column > 7 || row > 7) return null
    return squareFor(row, column, whiteAtBottom)
}

private fun squareFor(row: Int, column: Int, whiteAtBottom: Boolean): Square =
    if (whiteAtBottom) Square(column, 7 - row) else Square(7 - column, row)

private fun Square.origin(squareSize: Float, whiteAtBottom: Boolean): Offset =
    if (whiteAtBottom) {
        Offset(file * squareSize, (7 - rank) * squareSize)
    } else {
        Offset((7 - file) * squareSize, rank * squareSize)
    }

/** Kenardaki koordinat yazıları. Ölçmek pahalıdır; tahtanın boyutu değişmedikçe yeniden ölçülmez. */
private class BoardLabels(textMeasurer: TextMeasurer, squareSize: Float, density: Density) {
    private val style = with(density) { TextStyle(fontSize = (squareSize * 0.2f).toSp(), fontWeight = FontWeight.Bold) }
    val ranks = List(BoardPosition.SIZE) { textMeasurer.measure("${it + 1}", style) }
    val files = List(BoardPosition.SIZE) { textMeasurer.measure("${'a' + it}", style) }
}

private fun DrawScope.drawSquares(state: BoardState, size: Float, labels: BoardLabels) {
    for (row in 0..7) {
        for (column in 0..7) {
            val square = squareFor(row, column, state.whiteAtBottom)
            val origin = Offset(column * size, row * size)
            val area = Size(size, size)
            val isLight = (row + column) % 2 == 0
            drawRect(if (isLight) Cream else Wood, origin, area)

            if (square == state.lastMove?.from || square == state.lastMove?.to) {
                drawRect(Gold.copy(alpha = 0.5f), origin, area)
            }
            if (square == state.selected) drawRect(ClubGreen.copy(alpha = 0.55f), origin, area)
            if (square == state.checkedKing) {
                val center = origin + Offset(size / 2, size / 2)
                drawRect(
                    Brush.radialGradient(
                        0.3f to CheckRed,
                        1f to CheckRed.copy(alpha = 0f),
                        center = center,
                        radius = size * 0.7f,
                    ),
                    origin,
                    area,
                )
            }

            val labelColor = if (isLight) Color(0xFF7A5230) else Cream
            if (column == 0) {
                drawText(labels.ranks[square.rank], labelColor, origin + Offset(size * 0.05f, size * 0.01f))
            }
            if (row == 7) {
                val label = labels.files[square.file]
                drawText(
                    label,
                    labelColor,
                    origin + Offset(size * 0.95f - label.size.width, size * 0.99f - label.size.height),
                )
            }
        }
    }
}

private fun DrawScope.drawRestingPieces(state: BoardState, size: Float, isSliding: Boolean, draggedFrom: Square?) {
    val sliding = if (isSliding) slidingPieces(state) else emptyMap()
    state.position.pieces().forEach { (square, piece) ->
        if (square !in sliding && square != draggedFrom) {
            drawPiece(piece, square.origin(size, state.whiteAtBottom), size)
        }
    }

    // Hedef işaretleri alınacak taşın üstünde de görünmelidir.
    state.targets.forEach { square ->
        val center = square.origin(size, state.whiteAtBottom) + Offset(size / 2, size / 2)
        if (state.position.pieceAt(square) == null) {
            drawCircle(ClubGreen.copy(alpha = 0.6f), size * 0.15f, center)
        } else {
            drawCircle(ClubGreen.copy(alpha = 0.8f), size * 0.45f, center, style = Stroke(size * 0.07f))
        }
    }
}

private fun DrawScope.drawMovingPieces(state: BoardState, size: Float, progress: Float, drag: Drag?) {
    if (progress < 1f) {
        slidingPieces(state).forEach { (to, from) ->
            val piece = state.position.pieceAt(to) ?: return@forEach
            val start = from.origin(size, state.whiteAtBottom)
            val end = to.origin(size, state.whiteAtBottom)
            drawPiece(piece, start + (end - start) * progress, size)
        }
    }

    if (drag != null) {
        state.position.pieceAt(drag.from)?.let { piece ->
            val draggedSize = size * DRAGGED_PIECE_SCALE
            drawCircle(Anthracite.copy(alpha = 0.12f), size, drag.position)
            // Taş parmağın altında kalmasın diye biraz yukarıda çizilir.
            drawPiece(piece, drag.position - Offset(draggedSize / 2, draggedSize * 0.8f), draggedSize)
        }
    }
}

/** Son hamlede yer değiştiren taşlar: varış karesi → çıkış karesi. Rokta kale de kayar. */
private fun slidingPieces(state: BoardState): Map<Square, Square> {
    val move = state.lastMove ?: return emptyMap()
    val isCastling = state.position.pieceAt(move.to)?.type == PieceType.KING &&
        abs(move.to.file - move.from.file) == 2
    if (!isCastling) return mapOf(move.to to move.from)

    val rank = move.to.rank
    val rook = if (move.to.file == 6) Square(5, rank) to Square(7, rank) else Square(3, rank) to Square(0, rank)
    return mapOf(move.to to move.from, rook)
}

/**
 * Ekran okuyucular için her kareyi ayrı ve etkinleştirilebilir bir öğe yapar; çizim ve dokunma alttadır.
 * Bir hamlede yalnızca içeriği değişen kareler yeniden oluşturulur.
 */
@Composable
private fun SquareSemantics(
    state: BoardState,
    describeSquare: (Square, Piece?, isTarget: Boolean) -> String,
    onSquareTapped: (Square) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        for (row in 0..7) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                for (column in 0..7) {
                    val square = squareFor(row, column, state.whiteAtBottom)
                    SquareNode(
                        square = square,
                        piece = state.position.pieceAt(square),
                        isTarget = square in state.targets,
                        isSelected = square == state.selected,
                        describeSquare = describeSquare,
                        onSquareTapped = onSquareTapped,
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.SquareNode(
    square: Square,
    piece: Piece?,
    isTarget: Boolean,
    isSelected: Boolean,
    describeSquare: (Square, Piece?, isTarget: Boolean) -> String,
    onSquareTapped: (Square) -> Unit,
) {
    val description = describeSquare(square, piece, isTarget)
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics {
                contentDescription = description
                selected = isSelected
                onClick {
                    onSquareTapped(square)
                    true
                }
            },
    )
}
