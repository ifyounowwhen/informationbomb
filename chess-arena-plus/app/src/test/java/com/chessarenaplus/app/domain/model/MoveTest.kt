package com.chessarenaplus.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MoveTest {

    @Test
    fun `UCI okunur ve aynen geri yazilir`() {
        listOf("e2e4", "a7a8q", "h2h1n", "e1g1").forEach { assertEquals(it, Move.parse(it).uci) }
        assertEquals(Move(Square(0, 6), Square(0, 7), PieceType.ROOK), Move.parse("a7a8r"))
    }

    @Test
    fun `bozuk UCI reddedilir`() {
        listOf("", "e2", "e2e9", "i2e4", "a7a8k", "a7a8qq").forEach { uci ->
            assertThrows(uci, IllegalArgumentException::class.java) { Move.parse(uci) }
        }
    }
}
