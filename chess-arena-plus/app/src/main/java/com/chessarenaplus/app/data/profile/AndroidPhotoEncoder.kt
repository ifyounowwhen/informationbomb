package com.chessarenaplus.app.data.profile

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.core.net.toUri
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import com.chessarenaplus.app.domain.repository.PhotoEncoder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Yalnızca yön okunur; Android 8 ve sonrasında platform sınıfı bunun için yeterlidir.
@SuppressLint("ExifInterface")
class AndroidPhotoEncoder @Inject constructor(@ApplicationContext private val context: Context) : PhotoEncoder {

    override suspend fun encode(uri: String): ByteArray = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open(uri) { BitmapFactory.decodeStream(it, null, bounds) }
            val shortSide = minOf(bounds.outWidth, bounds.outHeight)
            if (shortSide <= 0) throw AccountException(AccountError.PHOTO_UNREADABLE)

            // Büyük fotoğraf belleğe küçültülerek alınır.
            val options = BitmapFactory.Options().apply {
                inSampleSize = Integer.highestOneBit((shortSide / SIZE).coerceAtLeast(1))
            }
            val decoded = open(uri) { BitmapFactory.decodeStream(it, null, options) }
                ?: throw AccountException(AccountError.PHOTO_UNREADABLE)
            val square = cropSquare(decoded, rotation = open(uri, ::readRotation))
            ByteArrayOutputStream().also { square.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }.toByteArray()
        } catch (e: IOException) {
            throw AccountException(AccountError.PHOTO_UNREADABLE, e)
        } catch (e: SecurityException) {
            throw AccountException(AccountError.PHOTO_UNREADABLE, e)
        }
    }

    private fun <T> open(uri: String, read: (InputStream) -> T): T {
        val input = context.contentResolver.openInputStream(uri.toUri()) ?: throw IOException("Açılamadı")
        return input.use(read)
    }

    private fun cropSquare(source: Bitmap, rotation: Float): Bitmap {
        val side = minOf(source.width, source.height)
        val scale = minOf(1f, SIZE / side.toFloat())
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postRotate(rotation)
        }
        return Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side, matrix, true)
    }

    /** Telefonlar dik fotoğrafı çoğunlukla yatık kaydedip yönünü EXIF'e yazar. */
    private fun readRotation(input: InputStream): Float = try {
        when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } catch (_: IOException) {
        0f // PNG gibi EXIF taşımayan biçimler.
    }

    private companion object {
        const val SIZE = 512
        const val QUALITY = 85
    }
}
