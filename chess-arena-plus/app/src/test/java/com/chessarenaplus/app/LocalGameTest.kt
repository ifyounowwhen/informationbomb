package com.chessarenaplus.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Ana sayfadan girip ekrana gerçek dokunuşlarla oyun oynar. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w360dp-h740dp")
class LocalGameTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun openGame() {
        composeRule.onNodeWithText(text(R.string.local_game_title)).performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(text(R.string.turn_white)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `coban mati dokunarak oynanir ve sonuc gosterilir`() {
        composeRule.onNodeWithText(text(R.string.action_undo)).assertIsNotEnabled()

        tapMoves("e2e4 e7e5 f1c4 b8c6 d1h5 g8f6 h5f7")

        composeRule.onNodeWithText(text(R.string.result_white_wins), useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.reason_checkmate), useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Vxf7#").assertIsDisplayed()

        composeRule.onNodeWithText(text(R.string.action_new_game)).performClick()
        composeRule.onNodeWithText(text(R.string.turn_white), useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.history_empty)).assertIsDisplayed()
    }

    @Test
    fun `surukleyerek oynanir`() {
        drag("e2", "e4")
        square("e4").assertExists("piyon e4'te olmalı")
        composeRule.onNodeWithText("e4").assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.turn_black), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `cevrilen tahtada dokunma ve surukleme dogru kareye gider`() {
        composeRule.onNodeWithText(text(R.string.action_flip)).performClick()

        tapMoves("g1f3")
        drag("b8", "c6")

        composeRule.onNodeWithText("Af3").assertIsDisplayed()
        composeRule.onNodeWithText("Ac6").assertIsDisplayed()
    }

    @Test
    fun `terfi penceresinden tas secilir`() {
        tapMoves("h2h4 g7g5 h4g5 h7h6 g5h6 a7a6 h6h7 a6a5 h7g8")

        composeRule.onNodeWithContentDescription("Beyaz at").performClick()

        composeRule.onNodeWithText("hxg8=A").assertExists()
    }

    @Test
    fun `terk etme onay ister`() {
        tapMoves("e2e4")
        composeRule.onNodeWithText(text(R.string.action_resign)).performClick()
        composeRule.onNodeWithText(text(R.string.resign_black_body)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.action_cancel)).performClick()
        composeRule.onNodeWithText(text(R.string.turn_black), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `ekrandan cikip donunce oyun surer`() {
        tapMoves("e2e4")
        composeRule.onNodeWithContentDescription(text(R.string.action_back)).performClick()

        openGameAgain()

        composeRule.onNodeWithText("e4").assertIsDisplayed()
    }

    private fun openGameAgain() {
        composeRule.onNodeWithText(text(R.string.local_game_title)).performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(text(R.string.turn_black)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tapMoves(moves: String) = moves.split(' ').forEach {
        square(it.substring(0, 2)).performClick()
        square(it.substring(2, 4)).performClick()
    }

    private fun drag(from: String, to: String) {
        val start = square(from).fetchSemanticsNode().boundsInRoot
        val end = square(to).fetchSemanticsNode().boundsInRoot
        val delta = end.center - start.center
        square(from).performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(delta.x / 10, delta.y / 10)) }
            up()
        }
    }

    private fun square(name: String) =
        composeRule.onNode(hasContentDescription("$name, ", substring = true))

    private fun text(id: Int): String = composeRule.activity.getString(id)
}
