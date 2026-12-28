package com.chessarenaplus.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.chessarenaplus.app.core.designsystem.theme.Anthracite
import com.chessarenaplus.app.core.designsystem.theme.Cream
import com.chessarenaplus.app.core.designsystem.theme.Wood
import com.chessarenaplus.app.domain.model.BoardPosition
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor

private val WhitePiece = Color(0xFFFFFBF2)

/** Salt okunur tahta: verilen dizilimi beyazın gözünden çizer. Açık ve koyu temada aynıdır. */
@Composable
fun ChessBoard(position: BoardPosition, contentDescription: String, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .aspectRatio(1f)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val square = size.minDimension / BoardPosition.SIZE
        for (row in 0 until BoardPosition.SIZE) {
            for (column in 0 until BoardPosition.SIZE) {
                val origin = Offset(column * square, row * square)
                val isLight = (row + column) % 2 == 0
                drawRect(if (isLight) Cream else Wood, origin, Size(square, square))
                position.pieceAt(row, column)?.let { drawPiece(it, origin, square) }
            }
        }
    }
}

internal fun DrawScope.drawPiece(piece: Piece, origin: Offset, square: Float) {
    val shape = shapeOf(piece.type)
    val fill = if (piece.color == PieceColor.WHITE) WhitePiece else Anthracite
    val detail = if (piece.color == PieceColor.WHITE) Anthracite else Cream
    translate(origin.x, origin.y) {
        scale(square / PIECE_VIEWPORT, pivot = Offset.Zero) {
            // Kontur önce çizilir; dolgu iç içe geçen parçaların iç çizgilerini örter.
            drawPath(shape.body, Anthracite, style = Stroke(width = 2.6f, join = StrokeJoin.Round))
            drawPath(shape.body, fill)
            shape.detail?.let {
                drawPath(it, detail, style = Stroke(width = 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** Tahta dışında (alınan taşlar, terfi seçimi) tek taş gösterir. */
@Composable
fun PieceIcon(piece: Piece, contentDescription: String?, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .aspectRatio(1f)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
    ) {
        drawPiece(piece, Offset.Zero, size.minDimension)
    }
}

@Preview
@Composable
private fun ChessBoardPreview() {
    ChessBoard(BoardPosition.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR"), "Başlangıç konumu")
}
