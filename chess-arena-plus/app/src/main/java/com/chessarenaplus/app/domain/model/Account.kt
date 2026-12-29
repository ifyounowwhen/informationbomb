package com.chessarenaplus.app.domain.model

/** Hesabın uygulama genelindeki durumu. Misafir de oynayabilir; oyunlar hesaba bağlı değildir. */
sealed interface AccountState {

    /** Kayıtlı oturum okunuyor. */
    data object Loading : AccountState

    data object Guest : AccountState

    /** [profile] yüklenene kadar veya [profileError] varsa null'dır. */
    data class SignedIn(
        val userId: String,
        val email: String,
        val profile: Profile? = null,
        val profileError: AccountError? = null,
    ) : AccountState
}

data class Profile(val username: String, val avatar: Avatar?)

sealed interface Avatar {
    data class Piece(val type: PieceType) : Avatar

    /** [path] avatar deposundaki dosyadır; dış bağlantı olamaz. */
    data class Photo(val path: String) : Avatar
}

object AccountRules {
    private const val MIN_PASSWORD_LENGTH = 12
    private const val PASSWORD_SYMBOLS = "!@#\$%^&*()_+-=[]{};'\\:\"|<>?,./`~"
    const val MAX_USERNAME_LENGTH = 20
    private val username = Regex("[A-Za-z0-9_]{3,$MAX_USERNAME_LENGTH}")
    private val email = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

    /** Veritabanındaki user_profiles_username_format kuralıyla aynıdır. */
    fun isValidUsername(value: String) = username.matches(value)

    /** Supabase panelindeki şifre kuralıyla aynıdır; orada değişirse burada da değişmelidir. */
    fun isValidPassword(value: String) = value.length >= MIN_PASSWORD_LENGTH &&
        value.any { it in 'a'..'z' } &&
        value.any { it in 'A'..'Z' } &&
        value.any { it in '0'..'9' } &&
        value.any { it in PASSWORD_SYMBOLS }

    fun isValidEmail(value: String) = email.matches(value)
}

enum class AccountError {
    NO_CONNECTION,
    SERVER,

    /** Migration veya Edge Function henüz kurulmamış. */
    SERVER_NOT_READY,
    INVALID_CREDENTIALS,
    EMAIL_NOT_CONFIRMED,
    EMAIL_INVALID,
    EMAIL_NOT_ALLOWED,
    PASSWORD_INVALID,
    PASSWORD_WEAK,
    PASSWORD_SAME,
    USERNAME_INVALID,
    USERNAME_TAKEN,
    RATE_LIMITED,
    SIGNUP_DISABLED,
    SESSION_EXPIRED,
    LINK_EXPIRED,
    LINK_OTHER_DEVICE,
    PHOTO_UNREADABLE,
}

/** Hesap işlemlerinin tek hata türü; arayüz [error] değerini metne çevirir. */
class AccountException(val error: AccountError, cause: Throwable? = null) : Exception(error.name, cause)
