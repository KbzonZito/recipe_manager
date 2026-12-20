package dev.martinvergara.recetas.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.util.UUID

/** Recipe photos: downscaled WebP files in the app's private storage. */
class PhotoStore(private val context: Context) {
    val dir: File get() = File(context.filesDir, "photos").apply { mkdirs() }

    fun file(name: String) = File(dir, name)

    fun allFiles(): List<String> = dir.list()?.toList().orEmpty()

    fun delete(name: String) {
        file(name).delete()
    }

    suspend fun fromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching { save(ImageDecoder.createSource(context.contentResolver, uri)) }.getOrNull()
    }

    suspend fun fromBytes(bytes: ByteArray): String? = withContext(Dispatchers.IO) {
        runCatching { save(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) }.getOrNull()
    }

    /** Copies a file as is (backup restore); returns its new name. */
    fun importRaw(name: String, bytes: ByteArray): String {
        val target = if (file(name).exists()) "${UUID.randomUUID()}.webp" else name
        file(target).writeBytes(bytes)
        return target
    }

    private fun save(source: ImageDecoder.Source): String {
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_SIDE) {
                val scale = MAX_SIDE.toFloat() / longest
                decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val name = "${UUID.randomUUID()}.webp"
        file(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 85, it) }
        bitmap.recycle()
        return name
    }

    companion object {
        private const val MAX_SIDE = 1600
    }
}
