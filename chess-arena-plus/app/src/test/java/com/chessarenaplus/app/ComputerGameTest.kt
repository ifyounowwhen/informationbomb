package com.chessarenaplus.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.io.File
import java.nio.file.Files
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Seviye seçiminden başlayarak gerçek Stockfish'e karşı ekrana dokunarak oynar. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w360dp-h740dp")
class ComputerGameTest {

    private val nativeDir = Files.createTempDirectory("native").toFile()

    /** Android'in motoru çıkardığı klasörün yerini tutar. */
    @get:Rule(order = 0)
    val nativeLibraryDir = object : ExternalResource() {
        override fun before() {
            ApplicationProvider.getApplicationContext<Context>().applicationInfo.nativeLibraryDir = nativeDir.path
        }

        override fun after() {
            nativeDir.deleteRecursively()
        }
    }

    @get:Rule(order = 1)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun installEngine() {
        val engine = File(System.getProperty("stockfish.path").orEmpty())
        assumeTrue("Motor derlenmemiş", engine.canExecute())
        engine.copyTo(File(nativeDir, "libstockfish.so")).setExecutable(true)
    }

    @Test
    fun `bilgisayar hamleye yanit verir, geri alinir ve oyuna geri donulur`() {
        installEngine()
        startGame(R.string.difficulty_easy, R.string.color_white)
        composeRule.onNodeWithText(text(R.string.action_draw)).assertIsNotEnabled()

        tapMove("e2", "e4")
        waitForText(R.string.turn_yours)
        square("e4").assertExists()
        composeRule.onNodeWithText("2.").assertDoesNotExist()

        composeRule.onNodeWithContentDescription(text(R.string.action_back)).performClick()
        waitForText(R.string.action_continue)
        composeRule.onNodeWithText(text(R.string.action_continue)).performClick()
        waitForText(R.string.action_undo)
        composeRule.onNodeWithText("e4").assertIsDisplayed()

        composeRule.onNodeWithText(text(R.string.action_undo)).performClick()
        composeRule.onNodeWithText(text(R.string.history_empty)).assertIsDisplayed()
    }

    @Test
    fun `siyah secilince ilk hamleyi bilgisayar yapar`() {
        installEngine()
        startGame(R.string.difficulty_master, R.string.color_black)

        waitForText(R.string.turn_yours)
        composeRule.onNodeWithText("1.").assertIsDisplayed()
    }

    @Test
    fun `motor calismazsa hata gosterilir ve yeniden denenebilir`() {
        startGame(R.string.difficulty_hard, R.string.color_black)
        waitForText(R.string.computer_failed)

        installEngine()
        composeRule.onNodeWithText(text(R.string.action_retry)).performClick()

        waitForText(R.string.turn_yours)
    }

    private fun startGame(level: Int, color: Int) {
        composeRule.onNodeWithText(text(R.string.home_computer_title)).performScrollTo().performClick()
        listOf(level, color, R.string.action_start).forEach {
            composeRule.onNodeWithText(text(it)).performScrollTo().performClick()
        }
        waitForText(R.string.action_undo)
    }

    private fun waitForText(id: Int) = composeRule.waitUntil(10_000) {
        composeRule.onAllNodesWithText(text(id)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tapMove(from: String, to: String) {
        square(from).performClick()
        square(to).performClick()
    }

    private fun square(name: String) = composeRule.onNode(hasContentDescription("$name, ", substring = true))

    private fun text(id: Int): String = composeRule.activity.getString(id)
}
