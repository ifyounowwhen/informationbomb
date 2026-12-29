package com.chessarenaplus.app.data.profile

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.AccountException
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AndroidPhotoEncoderTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val encoder = AndroidPhotoEncoder(ApplicationProvider.getApplicationContext())

    private fun encode(file: File) = runBlocking { encoder.encode("file://" + file.path) }

    /** Sol yarısı kırmızı, sağ yarısı mavi. */
    private fun photo(width: Int, height: Int): File {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawColor(Color.BLUE)
            drawRect(0f, 0f, width / 2f, height.toFloat(), Paint().apply { color = Color.RED })
        }
        return folder.newFile().also { file ->
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        }
    }

    private fun isRed(pixel: Int) = Color.red(pixel) > 200 && Color.blue(pixel) < 60

    @Test
    fun `buyuk fotograf kucuk kareye cevrilir`() {
        val jpeg = encode(photo(3000, 2000))
        val result = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)

        assertEquals(512, result.width)
        assertEquals(512, result.height)
        assertTrue(jpeg.size < 200_000)
        assertTrue(isRed(result.getPixel(20, 256)))
    }

    @Test
    fun `yatik kaydedilen fotograf dondurulur ve konumu silinir`() {
        val file = photo(800, 600)
        ExifInterface(file.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "41/1,0/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            saveAttributes()
        }

        val jpeg = encode(file)
        val result = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)

        // Saat yönünde 90 derece: sol taraf üste gelir.
        assertTrue(isRed(result.getPixel(256, 20)))
        assertTrue(!isRed(result.getPixel(256, 490)))
        assertNull(ExifInterface(jpeg.inputStream()).getAttribute(ExifInterface.TAG_GPS_LATITUDE))
    }

    @Test
    fun `fotograf olmayan dosya anlasilir hata verir`() {
        val file = folder.newFile().apply { writeText("fotoğraf değil") }
        val error = runCatching { encode(file) }.exceptionOrNull() as AccountException
        assertEquals(AccountError.PHOTO_UNREADABLE, error.error)
    }
}
