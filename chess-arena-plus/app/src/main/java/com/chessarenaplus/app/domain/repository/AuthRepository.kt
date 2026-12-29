package com.chessarenaplus.app.domain.repository

import kotlinx.coroutines.flow.Flow

sealed interface AuthSession {
    data object SignedOut : AuthSession
    data class Active(val userId: String, val email: String) : AuthSession
}

/** E-postadaki bağlantının sonucu. */
enum class AuthLink {
    /** E-posta doğrulandı ve oturum açıldı. */
    CONFIRMED,

    /** E-posta doğrulandı ama oturum için giriş yapmak gerekiyor. */
    CONFIRMED_SIGN_IN_NEEDED,

    /** Şifre sıfırlama: oturum açıldı, yeni şifre belirlenmeli. */
    PASSWORD_RECOVERY,
}

/** Bütün işlemler başarısız olduğunda AccountException fırlatır. */
interface AuthRepository {

    /** Kayıtlı oturum okununca ilk değerini verir. */
    val session: Flow<AuthSession>

    /** Oturum açmaz; önce e-postadaki bağlantı onaylanmalıdır. */
    suspend fun signUp(email: String, password: String, username: String)

    suspend fun resendConfirmation(email: String)

    suspend fun signIn(email: String, password: String)

    /** Bağlantı olmasa da bu cihazdaki oturumu kapatır. */
    suspend fun signOut()

    suspend fun requestPasswordReset(email: String)

    /** Diğer cihazlardaki oturumları da kapatır. */
    suspend fun updatePassword(newPassword: String)

    /** Hesabı sunucuda kalıcı olarak siler; cihazdaki oyunlara dokunmaz. */
    suspend fun deleteAccount(password: String)

    /** Uygulamaya ait bir bağlantı değilse null döner. */
    suspend fun openLink(link: String): AuthLink?
}
