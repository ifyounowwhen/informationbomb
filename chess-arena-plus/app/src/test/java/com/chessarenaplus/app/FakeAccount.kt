package com.chessarenaplus.app

import com.chessarenaplus.app.di.AccountModule
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.model.Profile
import com.chessarenaplus.app.domain.repository.AuthLink
import com.chessarenaplus.app.domain.repository.AuthRepository
import com.chessarenaplus.app.domain.repository.AuthSession
import com.chessarenaplus.app.domain.repository.PhotoEncoder
import com.chessarenaplus.app.domain.repository.ProfileRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull

/** Bellekte çalışan küçük hesap sunucusu; [failure] doluyken her istek o hatayla biter. */
class FakeAccountServer : AuthRepository, ProfileRepository {

    data class User(val email: String, var password: String, var profile: Profile, var confirmed: Boolean)

    val users = mutableMapOf<String, User>()
    val sentEmails = mutableListOf<String>()
    var failure: AccountError? = null
    var link: AuthLink? = null

    /** null: kayıtlı oturum henüz okunmadı. */
    val current = MutableStateFlow<AuthSession?>(AuthSession.SignedOut)
    override val session = current.filterNotNull()

    fun addUser(id: String, email: String, username: String, password: String = "Sifre-123456", confirmed: Boolean = true) {
        users[id] = User(email, password, Profile(username, null), confirmed)
    }

    fun openSession(id: String) {
        current.value = AuthSession.Active(id, users.getValue(id).email)
    }

    private fun check(problem: Boolean = false, error: AccountError = AccountError.SERVER) {
        failure?.let { throw AccountException(it) }
        if (problem) throw AccountException(error)
    }

    private fun signedInId() = (current.value as AuthSession.Active).userId

    override suspend fun signUp(email: String, password: String, username: String) {
        check()
        addUser("id-$username", email, username, password, confirmed = false)
        sentEmails += email
    }

    override suspend fun resendConfirmation(email: String) {
        check()
        sentEmails += email
    }

    override suspend fun signIn(email: String, password: String) {
        val (id, user) = users.entries.find { it.value.email == email && it.value.password == password }
            ?: run {
                check(true, AccountError.INVALID_CREDENTIALS)
                return
            }
        check(!user.confirmed, AccountError.EMAIL_NOT_CONFIRMED)
        openSession(id)
    }

    override suspend fun signOut() {
        current.value = AuthSession.SignedOut
    }

    override suspend fun requestPasswordReset(email: String) {
        check()
        sentEmails += email
    }

    override suspend fun updatePassword(newPassword: String) {
        check()
        users.getValue(signedInId()).password = newPassword
    }

    override suspend fun deleteAccount(password: String) {
        val id = signedInId()
        check(users.getValue(id).password != password, AccountError.INVALID_CREDENTIALS)
        users -= id
        current.value = AuthSession.SignedOut
    }

    override suspend fun openLink(link: String): AuthLink? {
        check()
        return this.link
    }

    override suspend fun load(userId: String): Profile {
        check()
        return users.getValue(userId).profile
    }

    override suspend fun isUsernameAvailable(username: String): Boolean {
        check()
        return users.values.none { it.profile.username.equals(username, ignoreCase = true) }
    }

    override suspend fun updateUsername(userId: String, username: String): Profile {
        val taken = users.any { (id, user) -> id != userId && user.profile.username.equals(username, true) }
        check(taken, AccountError.USERNAME_TAKEN)
        return change(userId) { it.copy(username = username) }
    }

    override suspend fun updateAvatar(userId: String, avatar: Avatar?, previous: Avatar?): Profile {
        check()
        return change(userId) { it.copy(avatar = avatar) }
    }

    private fun change(userId: String, block: (Profile) -> Profile): Profile {
        val user = users.getValue(userId)
        user.profile = block(user.profile)
        return user.profile
    }

    override suspend fun uploadPhoto(userId: String, jpeg: ByteArray) = Avatar.Photo("$userId/foto.jpg")

    override suspend fun loadPhoto(photo: Avatar.Photo): ByteArray {
        check()
        return photo.path.toByteArray()
    }
}

/** Arayüz testlerinde ağa çıkan modülün yerini alır. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [AccountModule::class])
object FakeAccountModule {
    @Provides
    @Singleton
    fun provideServer() = FakeAccountServer()

    @Provides
    fun provideAuth(server: FakeAccountServer): AuthRepository = server

    @Provides
    fun provideProfiles(server: FakeAccountServer): ProfileRepository = server

    @Provides
    fun providePhotoEncoder(): PhotoEncoder = PhotoEncoder { it.toByteArray() }
}
