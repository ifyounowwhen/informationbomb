package com.chessarenaplus.app.domain.account

import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import com.chessarenaplus.app.domain.model.AccountState
import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.model.Profile
import com.chessarenaplus.app.domain.repository.AuthLink
import com.chessarenaplus.app.domain.repository.AuthRepository
import com.chessarenaplus.app.domain.repository.AuthSession
import com.chessarenaplus.app.domain.repository.PhotoEncoder
import com.chessarenaplus.app.domain.repository.ProfileRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Açılan e-posta bağlantısının arayüzde bir kez gösterilecek sonucu. */
sealed interface LinkResult {
    data class Opened(val link: AuthLink) : LinkResult
    data class Failed(val error: AccountError) : LinkResult
}

/** Oturum ve profilin tek kaynağı. Yerel oyunları bilmez; oturum değişince onlara dokunulmaz. */
@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class AccountManager @Inject constructor(
    private val auth: AuthRepository,
    private val profiles: ProfileRepository,
    private val photoEncoder: PhotoEncoder,
    background: CoroutineDispatcher,
) {
    private val scope = CoroutineScope(SupervisorJob() + background)

    private val _state = MutableStateFlow<AccountState>(AccountState.Loading)
    val state: StateFlow<AccountState> = _state.asStateFlow()

    private val _link = MutableStateFlow<LinkResult?>(null)
    val link: StateFlow<LinkResult?> = _link.asStateFlow()

    /** Avatar fotoğrafının içeriği; hazır taş seçiliyse veya yüklenemediyse null. */
    val photo: StateFlow<ByteArray?> = _state
        .map { (it as? AccountState.SignedIn)?.profile?.avatar as? Avatar.Photo }
        .distinctUntilChanged()
        .transformLatest { photo ->
            emit(null)
            if (photo != null) {
                try {
                    emit(profiles.loadPhoto(photo))
                } catch (_: AccountException) {
                    // Fotoğraf yerine baş harf gösterilir.
                }
            }
        }
        .stateIn(scope, SharingStarted.Lazily, null)

    init {
        scope.launch {
            auth.session.collectLatest { session ->
                when (session) {
                    AuthSession.SignedOut -> _state.value = AccountState.Guest
                    is AuthSession.Active -> {
                        _state.value = AccountState.SignedIn(session.userId, session.email)
                        loadProfile()
                    }
                }
            }
        }
    }

    suspend fun loadProfile() {
        val userId = signedIn()?.userId ?: return
        updateSignedIn(userId) { it.copy(profileError = null) }
        try {
            val profile = profiles.load(userId)
            updateSignedIn(userId) { it.copy(profile = profile) }
        } catch (e: AccountException) {
            updateSignedIn(userId) { it.copy(profileError = e.error) }
        }
    }

    suspend fun updateUsername(username: String) = changeProfile { account, _ ->
        profiles.updateUsername(account.userId, username)
    }

    suspend fun chooseAvatar(avatar: Avatar.Piece?) = changeProfile { account, profile ->
        profiles.updateAvatar(account.userId, avatar, previous = profile.avatar)
    }

    suspend fun uploadPhoto(uri: String) = changeProfile { account, profile ->
        val photo = profiles.uploadPhoto(account.userId, photoEncoder.encode(uri))
        profiles.updateAvatar(account.userId, photo, previous = profile.avatar)
    }

    private suspend fun changeProfile(change: suspend (AccountState.SignedIn, Profile) -> Profile) {
        val account = signedIn() ?: throw AccountException(AccountError.SESSION_EXPIRED)
        val profile = account.profile ?: throw AccountException(AccountError.SERVER)
        val changed = change(account, profile)
        updateSignedIn(account.userId) { it.copy(profile = changed) }
    }

    /** Ekran kapansa da tamamlanır; sonuç [link] üzerinden gelir. */
    fun openLink(link: String) {
        scope.launch {
            _link.value = try {
                auth.openLink(link)?.let(LinkResult::Opened) ?: return@launch
            } catch (e: AccountException) {
                LinkResult.Failed(e.error)
            }
        }
    }

    fun onLinkShown() {
        _link.value = null
    }

    private fun signedIn() = _state.value as? AccountState.SignedIn

    /** Geç gelen yanıt, o arada değişen hesabın durumuna yazılmaz. */
    private fun updateSignedIn(userId: String, change: (AccountState.SignedIn) -> AccountState.SignedIn) =
        _state.update { if (it is AccountState.SignedIn && it.userId == userId) change(it) else it }
}
