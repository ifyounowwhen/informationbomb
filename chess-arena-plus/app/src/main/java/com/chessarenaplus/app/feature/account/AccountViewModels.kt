package com.chessarenaplus.app.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chessarenaplus.app.domain.account.AccountManager
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountRules
import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [done] işlem bitince true olur. */
data class ActionState(val busy: Boolean = false, val error: AccountError? = null, val done: Boolean = false)

/** Tek düğmeli hesap işlemleri: aynı anda bir işlem, sonunda hata veya başarı. */
abstract class AccountActionViewModel : ViewModel() {

    private val _action = MutableStateFlow(ActionState())
    val action: StateFlow<ActionState> = _action.asStateFlow()

    protected fun run(problem: AccountError? = null, action: suspend () -> Unit) {
        if (_action.value.busy) return
        if (problem != null) {
            _action.value = ActionState(error = problem)
            return
        }
        _action.value = ActionState(busy = true)
        viewModelScope.launch {
            val error = accountErrorOf(action)
            _action.value = ActionState(error = error, done = error == null)
        }
    }
}

/** Hesap durumunu gösteren ekranlar (ana sayfa, profil). */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val account: AccountManager,
    private val auth: AuthRepository,
) : AccountActionViewModel() {
    val state = account.state
    val photo = account.photo
    val link = account.link

    fun onLinkShown() = account.onLinkShown()
    fun retry() = run { account.loadProfile() }
    fun signOut() = run { auth.signOut() }
}

@HiltViewModel
class EditProfileViewModel @Inject constructor(private val account: AccountManager) : AccountActionViewModel() {
    val state = account.state
    val photo = account.photo

    fun saveUsername(username: String) = run(
        problem = AccountError.USERNAME_INVALID.takeUnless { AccountRules.isValidUsername(username) },
    ) { account.updateUsername(username) }

    fun chooseAvatar(avatar: Avatar.Piece?) = run { account.chooseAvatar(avatar) }

    fun uploadPhoto(uri: String) = run { account.uploadPhoto(uri) }
}

@HiltViewModel
class NewPasswordViewModel @Inject constructor(private val auth: AuthRepository) : AccountActionViewModel() {
    fun save(password: String) = run(
        problem = AccountError.PASSWORD_TOO_SHORT.takeIf { password.length < AccountRules.MIN_PASSWORD_LENGTH },
    ) { auth.updatePassword(password) }
}

@HiltViewModel
class DeleteAccountViewModel @Inject constructor(private val auth: AuthRepository) : AccountActionViewModel() {
    fun delete(password: String) = run { auth.deleteAccount(password) }
}
