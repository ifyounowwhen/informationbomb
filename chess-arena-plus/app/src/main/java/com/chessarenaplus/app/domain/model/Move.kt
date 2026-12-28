package com.chessarenaplus.app.domain.model

/** [file] 0 = a dikeyi, [rank] 0 = 1. yatay. */
data class Square(val file: Int, val rank: Int) {

    init {
        require(file in 0..7 && rank in 0..7) { "Geçersiz kare: $file,$rank" }
    }

    /** Cebirsel ad, örneğin "e4". */
    val name: String get() = "${'a' + file}${rank + 1}"

    companion object {
        fun parse(name: String): Square {
            require(name.length == 2) { "Geçersiz kare adı: $name" }
            return Square(name[0] - 'a', name[1] - '1')
        }
    }
}

data class Move(val from: Square, val to: Square, val promotion: PieceType? = null) {

    /** UCI gösterimi: "e2e4", terfide "e7e8q". */
    val uci: String get() = from.name + to.name + (promotion?.let { PROMOTION_LETTERS.getValue(it) } ?: "")

    companion object {
        private val PROMOTION_LETTERS = mapOf(
            PieceType.QUEEN to "q",
            PieceType.ROOK to "r",
            PieceType.BISHOP to "b",
            PieceType.KNIGHT to "n",
        )

        val promotionTypes: List<PieceType> = PROMOTION_LETTERS.keys.toList()

        fun parse(uci: String): Move {
            require(uci.length in 4..5) { "Geçersiz UCI hamlesi: $uci" }
            val promotion = uci.drop(4).takeIf { it.isNotEmpty() }?.let { letter ->
                requireNotNull(PROMOTION_LETTERS.entries.find { it.value == letter }) {
                    "Geçersiz terfi: $uci"
                }.key
            }
            return Move(Square.parse(uci.substring(0, 2)), Square.parse(uci.substring(2, 4)), promotion)
        }
    }
}
