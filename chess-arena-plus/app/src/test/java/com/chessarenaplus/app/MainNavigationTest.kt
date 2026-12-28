package com.chessarenaplus.app

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Gerçek Activity, gerçek Hilt grafiği ve gerçek gezinme ile çalışır. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w320dp-h568dp")
class MainNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `uygulama ana sayfada gunun acilisiyla baslar`() {
        tab(R.string.nav_home).assertIsSelected()
        composeRule.onNodeWithText(text(R.string.home_opening_label)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `bes sekmenin hepsi kendi ekranini acar`() {
        listOf(
            R.string.nav_play to R.string.play_intro,
            R.string.nav_training to R.string.training_intro,
            R.string.nav_leaderboard to R.string.leaderboard_intro,
            R.string.nav_profile to R.string.profile_intro,
            R.string.nav_home to R.string.home_opening_label,
        ).forEach { (label, content) ->
            tab(label).performClick()
            tab(label).assertIsSelected()
            composeRule.onNodeWithText(text(content)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `ana sayfadaki kart ilgili sekmeye goturur`() {
        composeRule.onNodeWithText(text(R.string.home_online_title)).performScrollTo().performClick()

        tab(R.string.nav_play).assertIsSelected()
        composeRule.onNodeWithText(text(R.string.play_intro)).assertIsDisplayed()
    }

    @Test
    fun `lisans ekrani GPL metnini ve kaynak adresini gosterir`() {
        tab(R.string.nav_profile).performClick()
        composeRule.onNodeWithText(text(R.string.licenses_title)).performScrollTo().performClick()

        composeRule.onNodeWithText("github.com/ifyounowwhen/informationbomb").assertExists()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("GNU GENERAL PUBLIC LICENSE", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `geri tusu alt sekmeden ana sayfaya doner`() {
        tab(R.string.nav_profile).performClick()
        tab(R.string.nav_profile).assertIsSelected()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        tab(R.string.nav_home).assertIsSelected()
    }

    private fun text(id: Int): String = composeRule.activity.getString(id)

    private fun tab(label: Int) = composeRule.onNode(
        hasText(text(label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
    )
}
