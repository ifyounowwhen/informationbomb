package com.chessarenaplus.app.data.game

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chessarenaplus.app.domain.model.ComputerDifficulty
import com.chessarenaplus.app.domain.model.ComputerOpponent
import com.chessarenaplus.app.domain.model.GameEndReason
import com.chessarenaplus.app.domain.model.GameOutcome
import com.chessarenaplus.app.domain.model.Move
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.repository.GameSlot
import com.chessarenaplus.app.domain.repository.SavedGame
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class)
class PreferencesGameRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val repository = PreferencesGameRepository(context)

    private suspend fun reload() = PreferencesGameRepository(context).load(GameSlot.LOCAL)

    @Test
    fun `kayit yokken null doner`() = runTest { assertNull(repository.load(GameSlot.LOCAL)) }

    @Test
    fun `hamleler ve sonuc aynen geri okunur`() = runTest {
        val saved = SavedGame(
            listOf(Move.parse("e2e4"), Move.parse("a7a8q")),
            GameOutcome(PieceColor.BLACK, GameEndReason.RESIGNATION),
        )

        repository.save(GameSlot.LOCAL, saved)

        assertEquals(saved, reload())
    }

    @Test
    fun `yeni kayit onceki sonucu siler`() = runTest {
        repository.save(GameSlot.LOCAL, SavedGame(listOf(Move.parse("e2e4")), GameOutcome(null, GameEndReason.AGREEMENT)))
        repository.save(GameSlot.LOCAL, SavedGame(emptyList()))

        assertEquals(SavedGame(emptyList()), reload())
    }

    @Test
    fun `bilgisayar oyunu ayri saklanir ve ayariyla geri okunur`() = runTest {
        val local = SavedGame(listOf(Move.parse("d2d4")))
        val computer = SavedGame(
            listOf(Move.parse("e2e4")),
            computer = ComputerOpponent(ComputerDifficulty.HARD, PieceColor.BLACK),
        )

        repository.save(GameSlot.LOCAL, local)
        repository.save(GameSlot.COMPUTER, computer)

        assertEquals(local, repository.load(GameSlot.LOCAL))
        assertEquals(computer, repository.load(GameSlot.COMPUTER))
    }

    @Test
    fun `bozuk kayit uygulamayi cokertmez`() = runTest {
        context.getSharedPreferences("local_game", Context.MODE_PRIVATE).edit { putString("moves", "e2e4 xx") }

        assertNull(reload())
    }
}
