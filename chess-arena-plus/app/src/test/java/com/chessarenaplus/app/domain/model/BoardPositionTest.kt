package com.chessarenaplus.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BoardPositionTest {

    @Test
    fun `baslangic konumu dogru okunur`() {
        val board = BoardPosition.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")

        assertEquals(Piece(PieceColor.BLACK, PieceType.ROOK), board.pieceAt(0, 0))
        assertEquals(Piece(PieceColor.BLACK, PieceType.QUEEN), board.pieceAt(0, 3))
        assertEquals(Piece(PieceColor.WHITE, PieceType.PAWN), board.pieceAt(6, 7))
        assertEquals(Piece(PieceColor.WHITE, PieceType.KING), board.pieceAt(7, 4))
        assertEquals(Piece(PieceColor.WHITE, PieceType.KNIGHT), board.pieceAt(7, 6))
        assertNull(board.pieceAt(4, 4))
    }

    @Test
    fun `bos kare sayilari sutunlari dogru kaydirir`() {
        val board = BoardPosition.fromFen("8/8/8/2p5/4P3/8/8/8")

        assertEquals(Piece(PieceColor.BLACK, PieceType.PAWN), board.pieceAt(3, 2))
        assertEquals(Piece(PieceColor.WHITE, PieceType.PAWN), board.pieceAt(4, 4))
    }

    @Test
    fun `bozuk FEN reddedilir`() {
        val invalid = listOf(
            "",
            "8/8/8/8/8/8/8",
            "8/8/8/8/8/8/8/9",
            "8/8/8/8/8/8/8/7",
            "8/8/8/8/8/8/8/7pp",
            "8/8/8/8/8/8/8/7x",
        )

        invalid.forEach { fen ->
            assertThrows(fen, IllegalArgumentException::class.java) { BoardPosition.fromFen(fen) }
        }
    }
}
