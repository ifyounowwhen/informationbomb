package com.chessarenaplus.app.data.account

import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** Supabase'e yapılan her çağrı buradan geçer; dışarı yalnızca AccountException çıkar. */
internal suspend fun <T> supabaseCall(block: suspend () -> T): T = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: AccountException) {
    throw e
} catch (e: Exception) {
    throw AccountException(e.toAccountError(), e)
}

/**
 * Oturum isteyen çağrılar. SDK, uygulama arka plandayken (fotoğraf seçici açıkken de) oturumu bellekten
 * bırakır ve dönünce yeniden okur; beklemeden yapılan istek oturumsuz giderdi.
 */
internal suspend fun <T> SupabaseClient.signedInCall(block: suspend () -> T): T = supabaseCall {
    auth.awaitInitialization()
    when (auth.sessionStatus.value) {
        is SessionStatus.RefreshFailure -> throw AccountException(AccountError.NO_CONNECTION)
        is SessionStatus.NotAuthenticated -> throw AccountException(AccountError.SESSION_EXPIRED)
        else -> block()
    }
}

private fun Exception.toAccountError(): AccountError = when (this) {
    is AuthRestException -> errorCode.toAccountError() ?: errorForStatus(statusCode)
    is PostgrestRestException -> when (code) {
        "23505" -> AccountError.USERNAME_TAKEN
        "23514" -> AccountError.USERNAME_INVALID
        // Yetki, tablo veya fonksiyon yok: migration çalıştırılmamış.
        "42501", "42703", "PGRST202", "PGRST205" -> AccountError.SERVER_NOT_READY
        "PGRST301", "PGRST303" -> AccountError.SESSION_EXPIRED
        else -> errorForStatus(statusCode)
    }
    is RestException -> errorForStatus(statusCode)
    is IOException -> AccountError.NO_CONNECTION
    else -> AccountError.SERVER
}

private fun errorForStatus(status: Int) = when (status) {
    401 -> AccountError.SESSION_EXPIRED
    429 -> AccountError.RATE_LIMITED
    else -> AccountError.SERVER
}

private fun AuthErrorCode?.toAccountError(): AccountError? = when (this) {
    AuthErrorCode.InvalidCredentials -> AccountError.INVALID_CREDENTIALS
    AuthErrorCode.EmailNotConfirmed -> AccountError.EMAIL_NOT_CONFIRMED
    AuthErrorCode.EmailAddressInvalid, AuthErrorCode.ValidationFailed -> AccountError.EMAIL_INVALID
    AuthErrorCode.EmailAddressNotAuthorized -> AccountError.EMAIL_NOT_ALLOWED
    AuthErrorCode.WeakPassword -> AccountError.PASSWORD_WEAK
    AuthErrorCode.SamePassword -> AccountError.PASSWORD_SAME
    AuthErrorCode.OverRequestRateLimit, AuthErrorCode.OverEmailSendRateLimit -> AccountError.RATE_LIMITED
    AuthErrorCode.SignupDisabled, AuthErrorCode.EmailProviderDisabled -> AccountError.SIGNUP_DISABLED
    AuthErrorCode.OtpExpired, AuthErrorCode.FlowStateExpired, AuthErrorCode.FlowStateNotFound ->
        AccountError.LINK_EXPIRED
    AuthErrorCode.BadCodeVerifier -> AccountError.LINK_OTHER_DEVICE
    AuthErrorCode.SessionNotFound, AuthErrorCode.SessionExpired, AuthErrorCode.BadJwt,
    AuthErrorCode.NoAuthorization, AuthErrorCode.UserNotFound, AuthErrorCode.RefreshTokenNotFound,
    AuthErrorCode.ReauthenticationNeeded -> AccountError.SESSION_EXPIRED
    else -> null
}
