package com.chessarenaplus.app.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chessarenaplus.app.domain.chess.ChessRules
import com.chessarenaplus.app.domain.model.BoardPosition
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.Square
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, qualifiers = "w360dp-h740dp")
class PlayableChessBoardTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(
        BoardState(
            position = BoardPosition.fromFen(ChessRules.INITIAL_FEN),
            ply = 0,
            lastMove = null,
            selected = null,
            targets = emptySet(),
            checkedKing = null,
            movableColor = PieceColor.WHITE,
            whiteAtBottom = true,
        ),
    )
    private val described = mutableListOf<String>()
    private val tapped = mutableListOf<String>()

    @Before
    fun setUp() = composeRule.setContent {
        PlayableChessBoard(
            state = state,
            describeSquare = { square, _, _ -> square.name.also { described += it } },
            onSquareTapped = { tapped += it.name },
            onPieceGrabbed = {},
            onPieceDropped = {},
            modifier = Modifier.size(320.dp).testTag("board"),
        )
    }

    @Test
    fun `secimde yalnizca degisen kareler yeniden olusturulur`() {
        composeRule.waitForIdle()
        assertEquals(64, described.size)
        described.clear()

        composeRule.runOnUiThread {
            state = state.copy(selected = Square.parse("e2"), targets = setOf(Square.parse("e3"), Square.parse("e4")))
        }
        composeRule.waitForIdle()

        assertEquals(setOf("e2", "e3", "e4"), described.toSet())
    }

    @Test
    fun `parmak ayni karede kayarsa dokunma sayilir, baska karede kalkarsa sayilmaz`() {
        composeRule.runOnUiThread { state = state.copy(movableColor = null) }

        composeRule.onNodeWithTag("board").performTouchInput { swipe(center(4, 4) - slip, center(4, 4) + slip) }
        composeRule.waitForIdle()
        assertEquals(listOf("e4"), tapped)

        composeRule.onNodeWithTag("board").performTouchInput { swipe(center(4, 4), center(4, 2)) }
        composeRule.waitForIdle()
        assertEquals(listOf("e4"), tapped)
    }

    private val TouchInjectionScope.slip get() = Offset(width / 20f, 0f)

    private fun TouchInjectionScope.center(column: Int, row: Int) =
        Offset(width * (column + 0.5f) / 8, height * (row + 0.5f) / 8)

    private fun TouchInjectionScope.swipe(from: Offset, to: Offset) {
        down(from)
        repeat(4) { moveBy((to - from) / 4f) }
        up()
    }
}
