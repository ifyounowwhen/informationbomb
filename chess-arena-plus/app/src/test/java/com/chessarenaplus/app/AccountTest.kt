package com.chessarenaplus.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.repository.AuthLink
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Hesap akışları; ağ yerine FakeAccountServer vardır. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w360dp-h740dp")
class AccountTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var server: FakeAccountServer

    @Before
    fun setUp() = hiltRule.inject()

    @Test
    fun `misafir kayit olur, e-postasini dogrular ve yerel oyunu durur`() {
        playE4()
        val game = savedGame()
        assertTrue(game.contains("e2e4"))

        click(R.string.account_guest_title)
        click(R.string.action_create_account)
        type(R.string.account_username, "Ali")
        type(R.string.account_email, "ali@ornek.com")
        type(R.string.account_password, "Sifre-123456")
        click(R.string.action_create_account)
        waitFor(R.string.check_email_title)

        server.link = AuthLink.CONFIRMED
        openLink("com.chessarenaplus.app://auth/confirm?code=1") { server.openSession("id-Ali") }
        waitFor(R.string.link_confirmed_body)
        click(R.string.action_ok)

        // Doğrulama ekranı kapanır, ana sayfada artık oyuncunun adı yazar.
        waitForText("Ali")
        assertEquals(game, savedGame())

        composeRule.onNodeWithText("Ali").performScrollTo().performClick()
        click(R.string.action_sign_out)
        composeRule.onNodeWithText(text(R.string.sign_out_body)).assertIsDisplayed()
        composeRule.onAllNodesWithText(text(R.string.action_sign_out))[1].performClick()
        waitFor(R.string.account_guest_heading)
        assertEquals(game, savedGame())
    }

    @Test
    fun `yanlis sifre Turkce hata verir, dogrusu ekrani kapatir`() {
        server.addUser("a", "ali@ornek.com", "Ali")
        click(R.string.account_guest_title)
        type(R.string.account_email, "ali@ornek.com")
        type(R.string.account_password, "yanlis")
        click(R.string.action_sign_in)
        waitFor(R.string.error_invalid_credentials)

        composeRule.onNode(hasSetTextAction() and hasText(text(R.string.account_password)))
            .performTextReplacement("Sifre-123456")
        click(R.string.action_sign_in)
        waitForText("Ali")
        waitFor(R.string.home_opening_label)
    }

    @Test
    fun `profil duzenlenir ve hesap silinir, oyunlar kalir`() {
        playE4()
        val game = savedGame()
        server.addUser("a", "ali@ornek.com", "Ali")
        server.addUser("b", "veli@ornek.com", "Veli")
        server.openSession("a")
        waitForText("Ali")
        composeRule.onNodeWithText("Ali").performScrollTo().performClick()
        click(R.string.edit_profile_title)

        composeRule.onNode(hasSetTextAction()).performTextReplacement("Veli")
        click(R.string.action_save)
        waitFor(R.string.error_username_taken)
        composeRule.onNode(hasSetTextAction()).performTextReplacement("Ali_1")
        click(R.string.action_save)
        waitFor(R.string.edit_profile_saved)
        composeRule.onNodeWithContentDescription(text(R.string.piece_knight)).performScrollTo().performClick()
        waitFor(R.string.action_remove_avatar)
        assertEquals("Ali_1", server.users["a"]?.profile?.username)
        assertEquals(Avatar.Piece(PieceType.KNIGHT), server.users["a"]?.profile?.avatar)

        click(R.string.delete_account_title)
        type(R.string.account_password, "Sifre-123456")
        click(R.string.action_delete_account)
        waitFor(R.string.account_guest_heading)
        assertEquals(setOf("b"), server.users.keys)
        assertEquals(game, savedGame())
    }

    @Test
    fun `sifre sifirlama baglantisi yeni sifre ekranini acar`() {
        server.addUser("a", "ali@ornek.com", "Ali")
        server.link = AuthLink.PASSWORD_RECOVERY
        openLink("com.chessarenaplus.app://auth/reset?code=1") { server.openSession("a") }
        waitFor(R.string.new_password_intro)

        composeRule.onNode(hasSetTextAction()).performTextInput("kisa")
        click(R.string.action_save)
        waitFor(R.string.error_password_invalid)
        composeRule.onNode(hasSetTextAction()).performTextReplacement("Yeni-sifre-1")
        click(R.string.action_save)
        waitFor(R.string.new_password_done)
        assertEquals("Yeni-sifre-1", server.users["a"]?.password)
    }

    private fun playE4() {
        click(R.string.local_game_title)
        waitFor(R.string.turn_white)
        listOf("e2, ", "e4, ").forEach { square ->
            composeRule.onNode(hasContentDescription(square, substring = true)).performClick()
        }
        waitFor(R.string.turn_black)
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor(R.string.home_opening_label)
    }

    private fun savedGame(): String = composeRule.activity
        .getSharedPreferences("local_game", Context.MODE_PRIVATE).all.toString()

    private fun openLink(link: String, beforeOpen: () -> Unit) {
        beforeOpen()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link))
        composeRule.runOnUiThread {
            InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(composeRule.activity, intent)
        }
    }

    private fun click(id: Int) {
        val node = composeRule.onNode(hasText(text(id)) and hasClickAction() and !hasSetTextAction())
        // İletişim kutusu ve oyun ekranı kaydırılmaz.
        runCatching { node.performScrollTo() }
        node.performClick()
        composeRule.waitForIdle()
    }

    private fun type(label: Int, value: String) {
        composeRule.onNode(hasSetTextAction() and hasText(text(label))).performScrollTo().performTextInput(value)
        composeRule.waitForIdle()
    }

    private fun waitFor(id: Int) = waitForText(text(id))

    private fun waitForText(value: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodesWithText(value, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun text(id: Int): String = composeRule.activity.getString(id)
}
