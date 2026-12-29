package com.chessarenaplus.app.feature.account

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import com.chessarenaplus.app.domain.model.AccountRules
import com.chessarenaplus.app.domain.repository.AuthRepository
import com.chessarenaplus.app.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode { SIGN_IN, SIGN_UP, FORGOT_PASSWORD, CONFIRM_EMAIL, RESET_SENT }

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val email: String = "",
    val username: String = "",
    val password: String = "",
    val busy: Boolean = false,
    val error: AccountError? = null,
    val emailResent: Boolean = false,
)

/** Giriş, kayıt ve şifremi unuttum adımları. Oturum açılınca ekranı hesap durumu kapatır. */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val profiles: ProfileRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    // Kullanıcı e-posta uygulamasına geçince sistem uygulamayı kapatabilir; adım ve e-posta saklanır.
    // Şifre bilerek yalnızca bellekte durur.
    private val _uiState = MutableStateFlow(
        AuthUiState(
            mode = savedState[MODE] ?: AuthMode.SIGN_IN,
            email = savedState[EMAIL] ?: "",
        ),
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        savedState[EMAIL] = value
        _uiState.update { it.copy(email = value, error = null) }
    }

    fun onUsernameChange(value: String) = _uiState.update { it.copy(username = value, error = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }

    fun showMode(mode: AuthMode) {
        savedState[MODE] = mode
        _uiState.update { AuthUiState(mode = mode, email = it.email) }
    }

    fun submit() {
        val state = _uiState.value
        val email = state.email.trim()
        val invalid = state.firstProblem(email)
        if (invalid != null) {
            _uiState.update { it.copy(error = invalid) }
            return
        }
        when (state.mode) {
            AuthMode.SIGN_IN -> run {
                try {
                    auth.signIn(email, state.password)
                } catch (e: AccountException) {
                    if (e.error != AccountError.EMAIL_NOT_CONFIRMED) throw e
                    showMode(AuthMode.CONFIRM_EMAIL)
                }
            }
            AuthMode.SIGN_UP -> run {
                if (!profiles.isUsernameAvailable(state.username)) {
                    throw AccountException(AccountError.USERNAME_TAKEN)
                }
                auth.signUp(email, state.password, state.username)
                showMode(AuthMode.CONFIRM_EMAIL)
            }
            AuthMode.FORGOT_PASSWORD -> run {
                auth.requestPasswordReset(email)
                showMode(AuthMode.RESET_SENT)
            }
            AuthMode.CONFIRM_EMAIL -> run {
                auth.resendConfirmation(email)
                _uiState.update { it.copy(emailResent = true) }
            }
            AuthMode.RESET_SENT -> Unit
        }
    }

    private fun AuthUiState.firstProblem(email: String): AccountError? = when {
        !AccountRules.isValidEmail(email) -> AccountError.EMAIL_INVALID
        mode == AuthMode.SIGN_IN && password.isEmpty() -> AccountError.INVALID_CREDENTIALS
        mode != AuthMode.SIGN_UP -> null
        !AccountRules.isValidUsername(username) -> AccountError.USERNAME_INVALID
        password.length < AccountRules.MIN_PASSWORD_LENGTH -> AccountError.PASSWORD_TOO_SHORT
        else -> null
    }

    private fun run(action: suspend () -> Unit) {
        if (_uiState.value.busy) return
        _uiState.update { it.copy(busy = true, error = null, emailResent = false) }
        viewModelScope.launch {
            val error = accountErrorOf(action)
            _uiState.update { it.copy(busy = false, error = error) }
        }
    }

    private companion object {
        const val MODE = "mode"
        const val EMAIL = "email"
    }
}

/** Başarılıysa null döner. */
internal suspend fun accountErrorOf(action: suspend () -> Unit): AccountError? = try {
    action()
    null
} catch (e: AccountException) {
    e.error
}
