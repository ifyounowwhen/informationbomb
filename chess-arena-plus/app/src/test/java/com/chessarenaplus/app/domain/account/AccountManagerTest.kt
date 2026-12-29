package com.chessarenaplus.app.domain.account

import com.chessarenaplus.app.FakeAccountServer
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import com.chessarenaplus.app.domain.model.AccountState
import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Profile
import com.chessarenaplus.app.domain.repository.AuthLink
import com.chessarenaplus.app.domain.repository.AuthSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountManagerTest {

    private val server = FakeAccountServer().apply {
        addUser("a", "ali@ornek.com", "Ali")
        addUser("b", "veli@ornek.com", "Veli")
    }

    private fun manager() = AccountManager(server, server, { it.toByteArray() }, UnconfinedTestDispatcher())

    @Test
    fun `kayitli oturum okunana kadar misafir denmez`() {
        server.current.value = null
        val manager = manager()
        assertEquals(AccountState.Loading, manager.state.value)

        server.current.value = AuthSession.SignedOut
        assertEquals(AccountState.Guest, manager.state.value)
    }

    @Test
    fun `kayitli oturum profiliyle birlikte acilir ve cikista silinir`() {
        server.openSession("a")
        val manager = manager()
        assertEquals(AccountState.SignedIn("a", "ali@ornek.com", Profile("Ali", null)), manager.state.value)

        server.openSession("b")
        assertEquals("Veli", (manager.state.value as AccountState.SignedIn).profile?.username)

        runBlocking { server.signOut() }
        assertEquals(AccountState.Guest, manager.state.value)
    }

    @Test
    fun `profil yuklenemezse oturum kapanmaz ve yeniden denenebilir`() {
        server.failure = AccountError.NO_CONNECTION
        server.openSession("a")
        val manager = manager()
        assertEquals(
            AccountState.SignedIn("a", "ali@ornek.com", null, AccountError.NO_CONNECTION),
            manager.state.value,
        )

        server.failure = null
        runBlocking { manager.loadProfile() }
        assertEquals(AccountState.SignedIn("a", "ali@ornek.com", Profile("Ali", null)), manager.state.value)
    }

    @Test
    fun `profil degisikligi hemen yansir, basarisiz degisiklik eskiyi bozmaz`() = runBlocking {
        server.openSession("a")
        val manager = manager()
        fun profile() = (manager.state.value as AccountState.SignedIn).profile

        manager.updateUsername("Ali_1")
        manager.chooseAvatar(Avatar.Piece(PieceType.QUEEN))
        assertEquals(Profile("Ali_1", Avatar.Piece(PieceType.QUEEN)), profile())

        val error = runCatching { manager.updateUsername("VELI") }.exceptionOrNull() as AccountException
        assertEquals(AccountError.USERNAME_TAKEN, error.error)
        assertEquals("Ali_1", profile()?.username)
    }

    @Test
    fun `yuklenen fotograf gosterilir`() = runBlocking {
        server.openSession("a")
        val manager = manager()

        manager.uploadPhoto("content://foto")

        assertEquals("a/foto.jpg", manager.photo.filterNotNull().first().decodeToString())
    }

    @Test
    fun `baglanti sonucu bir kez gosterilir, yabanci baglanti yok sayilir`() {
        val manager = manager()
        manager.openLink("https://ornek.com")
        assertNull(manager.link.value)

        server.link = AuthLink.CONFIRMED
        manager.openLink("com.chessarenaplus.app://auth/confirm?code=1")
        assertEquals(LinkResult.Opened(AuthLink.CONFIRMED), manager.link.value)
        manager.onLinkShown()
        assertNull(manager.link.value)

        server.failure = AccountError.LINK_EXPIRED
        manager.openLink("com.chessarenaplus.app://auth/confirm?code=1")
        assertEquals(LinkResult.Failed(AccountError.LINK_EXPIRED), manager.link.value)
    }
}
