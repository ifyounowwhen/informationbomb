package com.chessarenaplus.app.feature.account

import androidx.lifecycle.SavedStateHandle
import com.chessarenaplus.app.FakeAccountServer
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.repository.AuthSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val server = FakeAccountServer()
    private val savedState = SavedStateHandle()
    private val viewModel by lazy { AuthViewModel(server, server, savedState) }
    private val state get() = viewModel.uiState.value

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun fill(email: String = "ali@ornek.com", username: String = "Ali", password: String = "Sifre-123456") {
        viewModel.onEmailChange(email)
        viewModel.onUsernameChange(username)
        viewModel.onPasswordChange(password)
    }

    @Test
    fun `gecersiz bilgiler sunucuya gitmeden reddedilir`() {
        server.failure = AccountError.SERVER
        viewModel.showMode(AuthMode.SIGN_UP)
        listOf(
            { fill(email = "ali") } to AccountError.EMAIL_INVALID,
            { fill(username = "a") } to AccountError.USERNAME_INVALID,
            { fill(username = "Çağrı") } to AccountError.USERNAME_INVALID,
            { fill(password = "Sifre-12345") } to AccountError.PASSWORD_INVALID,
            { fill(password = "sifre-123456") } to AccountError.PASSWORD_INVALID,
            { fill(password = "SIFRE-123456") } to AccountError.PASSWORD_INVALID,
            { fill(password = "Sifre-abcdef") } to AccountError.PASSWORD_INVALID,
            { fill(password = "Sifre1234567") } to AccountError.PASSWORD_INVALID,
        ).forEach { (input, expected) ->
            input()
            viewModel.submit()
            assertEquals(expected, state.error)
        }
    }

    @Test
    fun `kayit oturum acmaz, dogrulama adimina gecer ve sifreyi unutur`() {
        viewModel.showMode(AuthMode.SIGN_UP)
        fill(email = " ali@ornek.com ")
        viewModel.submit()

        assertEquals(AuthMode.CONFIRM_EMAIL, state.mode)
        assertEquals("", state.password)
        assertEquals(listOf("ali@ornek.com"), server.sentEmails)
        assertEquals(AuthSession.SignedOut, server.current.value)
    }

    @Test
    fun `alinmis kullanici adiyla kayit yapilmaz`() {
        server.addUser("a", "baska@ornek.com", "ali")
        viewModel.showMode(AuthMode.SIGN_UP)
        fill()
        viewModel.submit()

        assertEquals(AccountError.USERNAME_TAKEN, state.error)
        assertEquals(AuthMode.SIGN_UP, state.mode)
        assertTrue(server.sentEmails.isEmpty())
    }

    @Test
    fun `dogrulanmamis hesapla giris yeniden gonderme adimina goturur`() {
        server.addUser("a", "ali@ornek.com", "Ali", confirmed = false)
        fill()
        viewModel.submit()
        assertEquals(AuthMode.CONFIRM_EMAIL, state.mode)

        viewModel.submit()
        assertTrue(state.emailResent)
        assertEquals(listOf("ali@ornek.com"), server.sentEmails)
    }

    @Test
    fun `yanlis sifre hatasi yazmaya baslayinca kalkar`() {
        server.addUser("a", "ali@ornek.com", "Ali")
        fill(password = "yanlis")
        viewModel.submit()
        assertEquals(AccountError.INVALID_CREDENTIALS, state.error)
        assertFalse(state.busy)

        viewModel.onPasswordChange("Sifre-123456")
        assertEquals(null, state.error)
        viewModel.submit()
        assertEquals(AuthSession.Active("a", "ali@ornek.com"), server.current.value)
    }

    @Test
    fun `uygulama yeniden kurulunca adim ve e-posta kalir, sifre kalmaz`() {
        viewModel.showMode(AuthMode.FORGOT_PASSWORD)
        fill()
        viewModel.submit()
        assertEquals(AuthMode.RESET_SENT, state.mode)

        val restored = AuthViewModel(server, server, savedState).uiState.value
        assertEquals(AuthUiState(mode = AuthMode.RESET_SENT, email = "ali@ornek.com"), restored)
        assertFalse(savedState.keys().any { savedState.get<Any>(it) == "Sifre-123456" })
    }
}
