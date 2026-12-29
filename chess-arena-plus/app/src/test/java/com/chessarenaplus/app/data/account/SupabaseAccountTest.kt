package com.chessarenaplus.app.data.account

import android.app.Application
import android.content.Context
import androidx.startup.AppInitializer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chessarenaplus.app.data.auth.SupabaseAuthRepository
import com.chessarenaplus.app.data.profile.SupabaseProfileRepository
import com.chessarenaplus.app.di.createAccountClient
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.model.Profile
import com.chessarenaplus.app.domain.repository.AuthLink
import com.chessarenaplus.app.domain.repository.AuthSession
import com.russhwolf.settings.SettingsInitializer
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Gerçek SDK, sahte ağ: hataların çevrilmesi ve oturum kuralları. */
@OptIn(SupabaseInternal::class)
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class SupabaseAccountTest {

    private val requests = mutableListOf<HttpRequestData>()
    private var status = 200
    private var body = "{}"
    private var offline = false

    private lateinit var client: SupabaseClient
    private val auth by lazy { SupabaseAuthRepository(client) }
    private val profiles by lazy { SupabaseProfileRepository(client) }

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppInitializer.getInstance(context).initializeComponent(SettingsInitializer::class.java)
        val engine = MockEngine { request ->
            requests += request
            if (offline) throw IOException("bağlantı yok")
            respond(body, HttpStatusCode.fromValue(status), headersOf(HttpHeaders.ContentType, "application/json"))
        }
        client = createAccountClient("https://ornek.supabase.co", "anahtar", engine)
    }

    /** Oturum kaydı süreç boyunca aynı dosyadadır; sonraki teste kalmamalıdır. */
    @After
    fun tearDown() = runBlocking {
        client.auth.clearSession()
        client.close()
    }

    private fun signedOut() = client.auth.setSessionStatus(SessionStatus.NotAuthenticated())

    private suspend fun signedIn() = client.auth.importSession(
        UserSession("erisim", "yenileme", expiresIn = 3600, tokenType = "bearer", user = UserInfo(aud = "", id = "a", email = "ali@ornek.com")),
        autoRefresh = false,
    )

    private fun answer(status: Int, body: String) {
        this.status = status
        this.body = body
    }

    private suspend fun errorOf(block: suspend () -> Unit): AccountError? = try {
        block()
        null
    } catch (e: AccountException) {
        e.error
    }

    @Test
    fun `sunucu hatalari anlasilir hatalara cevrilir`() = runBlocking {
        signedOut()
        fun authError(code: String) = """{"code":400,"error_code":"$code","msg":"x"}"""
        listOf(
            Triple(400, authError("invalid_credentials"), AccountError.INVALID_CREDENTIALS),
            Triple(400, authError("email_not_confirmed"), AccountError.EMAIL_NOT_CONFIRMED),
            Triple(429, authError("over_email_send_rate_limit"), AccountError.RATE_LIMITED),
            Triple(422, authError("weak_password"), AccountError.PASSWORD_WEAK),
            Triple(500, authError("unexpected_failure"), AccountError.SERVER),
            Triple(502, "<html>", AccountError.SERVER),
        ).forEach { (status, body, expected) ->
            answer(status, body)
            assertEquals(body, expected, errorOf { auth.signIn("ali@ornek.com", "Sifre-123456") })
        }
        offline = true
        assertEquals(AccountError.NO_CONNECTION, errorOf { auth.signIn("ali@ornek.com", "Sifre-123456") })
    }

    @Test
    fun `profil hatalari anlasilir hatalara cevrilir`() = runBlocking {
        signedIn()
        fun dbError(code: String) = """{"code":"$code","message":"x","details":null,"hint":null}"""
        listOf(
            Triple(409, "23505", AccountError.USERNAME_TAKEN),
            Triple(400, "23514", AccountError.USERNAME_INVALID),
            Triple(403, "42501", AccountError.SERVER_NOT_READY),
            Triple(404, "PGRST202", AccountError.SERVER_NOT_READY),
        ).forEach { (status, code, expected) ->
            answer(status, dbError(code))
            assertEquals(code, expected, errorOf { profiles.updateUsername("a", "Ali") })
        }
    }

    @Test
    fun `profil okunurken dis baglanti avatar sayilmaz`() = runBlocking {
        signedIn()
        answer(200, """[{"username":"Ali","Avatar_url":"https://kotu.example/x.jpg"}]""")
        assertEquals(Profile("Ali", null), profiles.load("a"))
        answer(200, """[{"username":"Ali","Avatar_url":"a/1.jpg"}]""")
        assertEquals(Profile("Ali", Avatar.Photo("a/1.jpg")), profiles.load("a"))
        assertEquals("Bearer erisim", requests.last().headers[HttpHeaders.Authorization])
    }

    @Test
    fun `oturum isteyen cagri oturum yeniden okunana kadar bekler`() = runBlocking {
        client.auth.setSessionStatus(SessionStatus.Initializing)
        answer(200, """[{"username":"Ali","Avatar_url":null}]""")
        val profile = async { profiles.load("a") }
        repeat(10) { yield() }
        assertTrue(requests.isEmpty())

        signedIn()
        assertEquals("Ali", profile.await().username)
    }

    @Test
    fun `oturum yoksa istek gonderilmez`() = runBlocking {
        signedOut()
        assertEquals(AccountError.SESSION_EXPIRED, errorOf { auth.deleteAccount("sifre") })
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `baglanti yokken cikis cihazdaki oturumu siler`() = runBlocking {
        signedIn()
        offline = true
        auth.signOut()

        assertEquals(AuthSession.SignedOut, auth.session.first())
        assertNull(client.auth.sessionManager.loadSessionOrNull())
    }

    @Test
    fun `yenilenemeyen oturum cikis sayilmaz`() = runBlocking {
        signedIn()
        val cause = RefreshFailureCause.NetworkError(IOException())
        client.auth.setSessionStatus(SessionStatus.RefreshFailure(cause))

        assertEquals(AuthSession.Active("a", "ali@ornek.com"), auth.session.first())
        assertEquals(AccountError.NO_CONNECTION, errorOf { profiles.load("a") })
    }

    @Test
    fun `yanlis sifreyle silme oturumu kapatmaz, dogru sifre kapatir`() = runBlocking {
        signedIn()
        answer(403, """{"code":"invalid_credentials"}""")
        assertEquals(AccountError.INVALID_CREDENTIALS, errorOf { auth.deleteAccount("yanlis") })
        answer(404, """{"code":"NOT_FOUND"}""")
        assertEquals(AccountError.SERVER_NOT_READY, errorOf { auth.deleteAccount("sifre") })
        assertEquals(AuthSession.Active("a", "ali@ornek.com"), auth.session.first())

        answer(200, """{"code":"deleted"}""")
        auth.deleteAccount("Sifre-123456")
        assertEquals("/functions/v1/delete-account", requests.last().url.encodedPath)
        assertEquals(AuthSession.SignedOut, auth.session.first())
    }

    @Test
    fun `baglantinin icindeki hazir oturum anahtari kabul edilmez`() = runBlocking {
        signedOut()
        val tokens = "#access_token=saldirgan&refresh_token=saldirgan&expires_in=3600&token_type=bearer"
        assertEquals(
            AuthLink.CONFIRMED_SIGN_IN_NEEDED,
            auth.openLink("com.chessarenaplus.app://auth/confirm$tokens"),
        )
        assertEquals(
            AccountError.LINK_EXPIRED,
            errorOf { auth.openLink("com.chessarenaplus.app://auth/reset$tokens&type=recovery") },
        )
        assertEquals(AuthSession.SignedOut, auth.session.first())
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `baglanti turleri ve hatalari ayrilir`() = runBlocking {
        signedOut()
        val base = "com.chessarenaplus.app://auth"
        assertNull(auth.openLink("https://ornek.com/confirm?code=1"))
        assertNull(auth.openLink("$base/baska?code=1"))
        assertEquals(
            AccountError.LINK_EXPIRED,
            errorOf { auth.openLink("$base/reset?error=access_denied&error_code=otp_expired") },
        )
        assertEquals(
            AccountError.LINK_EXPIRED,
            errorOf { auth.openLink("$base/confirm#error=access_denied&error_code=otp_expired") },
        )
        // Bu telefondan istenmemiş kod.
        assertEquals(AccountError.LINK_OTHER_DEVICE, errorOf { auth.openLink("$base/reset?code=1") })
        assertEquals(AuthLink.CONFIRMED_SIGN_IN_NEEDED, auth.openLink("$base/confirm?code=1"))
    }
}
