package com.chessarenaplus.app.data.profile

import com.chessarenaplus.app.data.account.signedInCall
import com.chessarenaplus.app.data.account.supabaseCall
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Profile
import com.chessarenaplus.app.domain.repository.ProfileRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.PostgrestUpdate
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.util.UUID
import javax.inject.Inject
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseProfileRepository @Inject constructor(private val supabase: SupabaseClient) : ProfileRepository {

    /** Sütun adları veritabanındakiyle aynıdır; Avatar_url büyük harfle başlar. */
    @Serializable
    private data class Row(val username: String? = null, @SerialName(AVATAR) val avatar: String? = null)

    private val bucket get() = supabase.storage.from("avatars")

    override suspend fun load(userId: String): Profile = supabase.signedInCall {
        supabase.from(TABLE)
            .select(Columns.list(USERNAME, AVATAR)) { filter { eq(ID, userId) } }
            .decodeSingleOrNull<Row>()
            .toProfile()
    }

    override suspend fun isUsernameAvailable(username: String): Boolean = supabaseCall {
        supabase.postgrest.rpc("username_available", buildJsonObject { put("name", username) }).decodeAs()
    }

    override suspend fun updateUsername(userId: String, username: String): Profile =
        update(userId) { set(USERNAME, username) }

    override suspend fun updateAvatar(userId: String, avatar: Avatar?, previous: Avatar?): Profile {
        val profile = try {
            update(userId) { set(AVATAR, avatar?.toColumn()) }
        } catch (e: AccountException) {
            // Kaydedilemeyen fotoğraf depoda sahipsiz kalmasın.
            if (avatar is Avatar.Photo) deletePhoto(avatar)
            throw e
        }
        if (previous is Avatar.Photo && previous != avatar) deletePhoto(previous)
        return profile
    }

    override suspend fun uploadPhoto(userId: String, jpeg: ByteArray): Avatar.Photo = supabase.signedInCall {
        // Her yüklemede yeni ad: eski fotoğraf önbellekten gelmez.
        val path = "$userId/${UUID.randomUUID()}.jpg"
        bucket.upload(path, jpeg) { contentType = ContentType.Image.JPEG }
        Avatar.Photo(path)
    }

    override suspend fun loadPhoto(photo: Avatar.Photo): ByteArray = supabase.signedInCall {
        bucket.downloadPublic(photo.path)
    }

    private suspend fun deletePhoto(photo: Avatar.Photo) {
        try {
            supabase.signedInCall { bucket.delete(photo.path) }
        } catch (_: AccountException) {
            // Profil doğru; artakalan dosya hesap silinirken temizlenir.
        }
    }

    private suspend fun update(userId: String, change: PostgrestUpdate.() -> Unit): Profile = supabase.signedInCall {
        supabase.from(TABLE)
            .update(change) {
                select(Columns.list(USERNAME, AVATAR))
                filter { eq(ID, userId) }
            }
            .decodeSingleOrNull<Row>()
            .toProfile()
    }

    private fun Row?.toProfile(): Profile {
        if (this == null) throw AccountException(AccountError.SERVER_NOT_READY)
        return Profile(username.orEmpty(), avatar.toAvatar())
    }

    private fun Avatar.toColumn(): String = when (this) {
        is Avatar.Piece -> PIECE_PREFIX + type.name
        is Avatar.Photo -> path
    }

    private fun String?.toAvatar(): Avatar? = when {
        isNullOrEmpty() -> null
        startsWith(PIECE_PREFIX) ->
            PieceType.entries.find { it.name == removePrefix(PIECE_PREFIX) }?.let(Avatar::Piece)
        // Eski veya elle yazılmış bir dış bağlantı asla açılmaz.
        ":" in this -> null
        else -> Avatar.Photo(this)
    }

    private companion object {
        const val TABLE = "User Profiles"
        const val ID = "id"
        const val USERNAME = "username"
        const val AVATAR = "Avatar_url"
        const val PIECE_PREFIX = "piece:"
    }
}
