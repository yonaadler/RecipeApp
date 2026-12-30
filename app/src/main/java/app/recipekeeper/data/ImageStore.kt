package app.recipekeeper.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import java.nio.ByteBuffer
import java.util.UUID
import kotlin.math.max

/** Recipe pictures, kept as reduced JPEG files in the app's private storage. */
class ImageStore(private val context: Context) {
    private val dir = File(context.filesDir, "images").apply { mkdirs() }

    fun file(name: String) = File(dir, name)

    fun save(uri: Uri): String = save(ImageDecoder.createSource(context.contentResolver, uri))

    fun save(bytes: ByteArray): String = save(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))

    private fun save(source: ImageDecoder.Source): String {
        // ImageDecoder also applies the photo's rotation.
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = max(info.size.width, info.size.height)
            if (longest > MAX_SIDE) {
                val scale = MAX_SIDE.toDouble() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }
        val name = "${UUID.randomUUID()}.jpg"
        file(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return name
    }

    /** Removes pictures left behind by deleted recipes and imports that were never saved. */
    fun deleteAllExcept(names: Set<String>) {
        dir.listFiles()?.filter { it.name !in names }?.forEach { it.delete() }
    }

    private companion object {
        /** Large enough to read small print and handwriting. */
        const val MAX_SIDE = 2000
    }
}
