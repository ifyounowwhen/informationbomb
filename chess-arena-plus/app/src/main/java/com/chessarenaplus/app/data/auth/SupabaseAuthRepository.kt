package com.chessarenaplus.app.data.auth

import androidx.core.net.toUri
import com.chessarenaplus.app.data.account.signedInCall
import com.chessarenaplus.app.data.account.supabaseCall
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import com.chessarenaplus.app.domain.repository.AuthLink
import com.chessarenaplus.app.domain.repository.AuthRepository
import com.chessarenaplus.app.domain.repository.AuthSession
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.functions
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Singleton
class SupabaseAuthRepository @Inject constructor(private val supabase: SupabaseClient) : AuthRepository {

    private val auth get() = supabase.auth

    override val session: Flow<AuthSession> = auth.sessionStatus.mapNotNull { status ->
        when (status) {
            // Uygulama arka plana her geçtiğinde de gelir; son bilinen durum korunur.
            SessionStatus.Initializing -> null
            is SessionStatus.Authenticated -> status.session.user.toSession()
            // Bağlantı yokken oturum yenilenemedi; kayıt hâlâ geçerlidir ve SDK yeniden dener.
            is SessionStatus.RefreshFailure -> storedUser().toSession()
            is SessionStatus.NotAuthenticated -> AuthSession.SignedOut
        }
    }.distinctUntilChanged()

    private suspend fun storedUser(): UserInfo? = try {
        auth.sessionManager.loadSession().user
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun UserInfo?.toSession(): AuthSession =
        if (this == null) AuthSession.SignedOut else AuthSession.Active(id, email.orEmpty())

    override suspend fun signUp(email: String, password: String, username: String): Unit = supabaseCall {
        auth.signUpWith(Email, redirectUrl = CONFIRM_LINK) {
            this.email = email
            this.password = password
            data = buildJsonObject { put("username", username) }
        }
    }

    override suspend fun resendConfirmation(email: String) = supabaseCall {
        auth.resendEmail(OtpType.Email.SIGNUP, email, redirectUrl = CONFIRM_LINK)
    }

    override suspend fun signIn(email: String, password: String) = supabaseCall {
        auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    override suspend fun signOut() {
        try {
            auth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // SDK bağlantı hatasında oturumu cihazda bırakır; kullanıcı çıkmak istediyse kalmamalıdır.
            supabaseCall { auth.clearSession() }
        }
    }

    override suspend fun requestPasswordReset(email: String) = supabaseCall {
        auth.resetPasswordForEmail(email, redirectUrl = RESET_LINK)
    }

    override suspend fun updatePassword(newPassword: String) {
        supabase.signedInCall { auth.updateUser { password = newPassword } }
        try {
            auth.signOut(SignOutScope.OTHERS)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Şifre değişti; diğer oturumların kapanmaması işlemi başarısız saymaz.
        }
    }

    override suspend fun deleteAccount(password: String) = withContext(NonCancellable) {
        // Yarıda kesilirse sunucuda silinen hesabın oturumu telefonda kalırdı.
        supabase.signedInCall { deleteOnServer(password) }
        supabaseCall { auth.clearSession() }
    }

    private suspend fun deleteOnServer(password: String) {
        try {
            supabase.functions.invoke("delete-account") {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject { put("password", password) })
            }
        } catch (e: RestException) {
            // Fonksiyonun yanıtı {"code": "..."} biçimindedir ve SDK onu error alanında verir.
            if (AuthErrorCode.InvalidCredentials.value in e.error) {
                throw AccountException(AccountError.INVALID_CREDENTIALS, e)
            }
            if (e.statusCode == 404) throw AccountException(AccountError.SERVER_NOT_READY, e)
            throw e
        }
    }

    override suspend fun openLink(link: String): AuthLink? {
        val uri = link.toUri()
        val isReset = when ("${uri.scheme}://${uri.host}${uri.path}") {
            CONFIRM_LINK -> false
            RESET_LINK -> true
            else -> return null
        }
        // Sunucu hatayı sorguda veya # sonrasında verebilir.
        val fragment = ("?" + uri.encodedFragment.orEmpty()).toUri()
        val errorCode = uri.getQueryParameter("error_code") ?: fragment.getQueryParameter("error_code")
        val hasError = errorCode != null || uri.getQueryParameter("error") != null
        if (hasError) {
            val expired = errorCode == null || errorCode == AuthErrorCode.OtpExpired.value
            throw AccountException(if (expired) AccountError.LINK_EXPIRED else AccountError.SERVER)
        }

        // Yalnızca PKCE kodu kabul edilir: kod, isteği başlatan cihazdaki gizli değer olmadan işe yaramaz.
        // Bağlantının içinde hazır gelen oturum anahtarları yok sayılır, yoksa başkasının gönderdiği bir
        // bağlantı kullanıcıyı yabancı bir hesaba sokabilirdi.
        val code = uri.getQueryParameter("code")
            ?: return if (isReset) throw AccountException(AccountError.LINK_EXPIRED) else AuthLink.CONFIRMED_SIGN_IN_NEEDED

        auth.awaitInitialization()
        try {
            supabaseCall {
                if (auth.codeVerifierCache.loadCodeVerifier() == null) {
                    throw AccountException(AccountError.LINK_OTHER_DEVICE)
                }
                auth.exchangeCodeForSession(code)
            }
        } catch (e: AccountException) {
            // Kod ancak e-posta doğrulandıktan sonra verilir; başka cihazda açılsa da doğrulama tamamdır.
            if (!isReset && e.error != AccountError.NO_CONNECTION) return AuthLink.CONFIRMED_SIGN_IN_NEEDED
            throw e
        }
        return if (isReset) AuthLink.PASSWORD_RECOVERY else AuthLink.CONFIRMED
    }

    private companion object {
        // Supabase panelindeki "Redirect URLs" listesinde ve AndroidManifest.xml içinde de yazılıdır.
        const val CONFIRM_LINK = "com.chessarenaplus.app://auth/confirm"
        const val RESET_LINK = "com.chessarenaplus.app://auth/reset"
    }
}
