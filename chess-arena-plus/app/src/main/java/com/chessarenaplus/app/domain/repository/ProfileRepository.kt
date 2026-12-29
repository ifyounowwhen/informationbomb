package com.chessarenaplus.app.domain.repository

import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.model.Profile

/** Bütün işlemler başarısız olduğunda AccountException fırlatır. */
interface ProfileRepository {

    suspend fun load(userId: String): Profile

    /** Oturum açmadan da sorulabilir. */
    suspend fun isUsernameAvailable(username: String): Boolean

    suspend fun updateUsername(userId: String, username: String): Profile

    /** Varsa eski fotoğrafı depodan siler. */
    suspend fun updateAvatar(userId: String, avatar: Avatar?, previous: Avatar?): Profile

    suspend fun uploadPhoto(userId: String, jpeg: ByteArray): Avatar.Photo

    suspend fun loadPhoto(photo: Avatar.Photo): ByteArray
}

/** Seçilen fotoğrafı küçük, kare bir JPEG'e çevirir; konum gibi ek bilgiler atılır. */
fun interface PhotoEncoder {
    suspend fun encode(uri: String): ByteArray
}
