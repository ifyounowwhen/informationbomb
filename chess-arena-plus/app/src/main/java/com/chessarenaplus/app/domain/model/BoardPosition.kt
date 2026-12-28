package com.chessarenaplus.app.domain.model

enum class PieceColor {
    WHITE,
    BLACK,
    ;

    val opposite: PieceColor get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType { PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING }

data class Piece(val color: PieceColor, val type: PieceType)

/**
 * Taş dizilimi. Hamle kurallarını bilmez; onlar ChessRules arayüzünün arkasındadır.
 *
 * Kareler a8'den h1'e, FEN sırasıyla tutulur.
 */
class BoardPosition private constructor(private val squares: List<Piece?>) {

    /** [row] 0 = 8. yatay, [column] 0 = a dikeyi. */
    fun pieceAt(row: Int, column: Int): Piece? {
        require(row in 0 until SIZE && column in 0 until SIZE) { "Geçersiz kare: $row,$column" }
        return squares[row * SIZE + column]
    }

    fun pieceAt(square: Square): Piece? = pieceAt(row = SIZE - 1 - square.rank, column = square.file)

    fun pieces(): List<Pair<Square, Piece>> = squares.mapIndexedNotNull { index, piece ->
        piece?.let { Square(file = index % SIZE, rank = SIZE - 1 - index / SIZE) to it }
    }

    override fun equals(other: Any?): Boolean = other is BoardPosition && other.squares == squares

    override fun hashCode(): Int = squares.hashCode()

    companion object {
        const val SIZE = 8

        /**
         * FEN metninin taş dizilimi alanını okur; diğer alanlar yok sayılır.
         *
         * @throws IllegalArgumentException dizilim 8x8 bir tahtayı tarif etmiyorsa
         */
        fun fromFen(fen: String): BoardPosition {
            val rows = fen.trim().substringBefore(' ').split('/')
            require(rows.size == SIZE) { "FEN 8 yatay içermeli: $fen" }
            return BoardPosition(rows.flatMap { parseRow(it, fen) })
        }

        private fun parseRow(row: String, fen: String): List<Piece?> {
            val squares = buildList {
                for (symbol in row) {
                    if (symbol in '1'..'8') {
                        repeat(symbol.digitToInt()) { add(null) }
                    } else {
                        add(pieceFor(symbol, fen))
                    }
                }
            }
            require(squares.size == SIZE) { "FEN yatayı 8 kare olmalı: $row" }
            return squares
        }

        private fun pieceFor(symbol: Char, fen: String): Piece {
            val type = when (symbol.lowercaseChar()) {
                'p' -> PieceType.PAWN
                'n' -> PieceType.KNIGHT
                'b' -> PieceType.BISHOP
                'r' -> PieceType.ROOK
                'q' -> PieceType.QUEEN
                'k' -> PieceType.KING
                else -> throw IllegalArgumentException("FEN içinde bilinmeyen sembol '$symbol': $fen")
            }
            return Piece(if (symbol.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK, type)
        }
    }
}
