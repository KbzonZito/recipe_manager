package dev.martinvergara.recetas.intake

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.graphics.createBitmap
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dev.martinvergara.recetas.Graph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Printed text in a picture, read on the phone by the reader Google Play installs. */
object Ocr {
    /** The reader is still on its way from Google Play. */
    class NotReady : Exception()

    suspend fun read(file: File): String = withContext(Dispatchers.IO) {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { d, _, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE }
        val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            suspendCancellableCoroutine { c ->
                reader.process(InputImage.fromBitmap(bitmap, 0))
                    .addOnSuccessListener { text -> c.resume(text.textBlocks.joinToString("\n") { b -> b.lines.joinToString("\n") { it.text } }) }
                    .addOnFailureListener { e -> c.resumeWithException(if (e is MlKitException && e.errorCode == MlKitException.UNAVAILABLE) NotReady() else e) }
            }
        } finally {
            reader.close()
        }
    }
}

/** A PDF copied to the cache, page by page. */
class Pdf private constructor(private val renderer: PdfRenderer) : AutoCloseable {
    val pages: Int = renderer.pageCount

    /** The renderer opens one page at a time. */
    @Synchronized
    fun render(index: Int, width: Int): Bitmap = renderer.openPage(index).use { page ->
        val height = (width.toLong() * page.height / page.width.coerceAtLeast(1)).toInt().coerceIn(1, width * 4)
        createBitmap(width, height).also {
            it.eraseColor(android.graphics.Color.WHITE)
            page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        }
    }

    @Synchronized
    override fun close() = renderer.close()

    companion object {
        fun open(file: File): Pdf = Pdf(PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)))
    }
}

object Files {
    fun name(uri: Uri): String = runCatching {
        Graph.app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: uri.lastPathSegment.orEmpty().substringAfterLast('/')

    fun type(uri: Uri): String = runCatching { Graph.app.contentResolver.getType(uri) }.getOrNull().orEmpty()

    fun isPdf(uri: Uri) = type(uri) == "application/pdf" || name(uri).endsWith(".pdf", true)

    fun isImage(uri: Uri) = type(uri).startsWith("image/")

    fun bytes(uri: Uri, max: Int = 60 * 1024 * 1024): ByteArray = Graph.app.contentResolver.openInputStream(uri)!!.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            require(out.size() <= max) { "File too big" }
        }
        out.toByteArray()
    }

    /** A copy that outlives the permission the other app gave. */
    fun toCache(uri: Uri): File = File(Graph.app.cacheDir, "shared").apply { mkdirs() }.let { dir ->
        File(dir, "shared.pdf").apply { writeBytes(bytes(uri)) }
    }

    /** A page as the assistant takes it: no bigger than what it looks at. */
    fun jpeg(file: File, side: Int = 1568): ByteArray {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { d, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > side) d.setTargetSize((info.size.width.toLong() * side / longest).toInt().coerceAtLeast(1), (info.size.height.toLong() * side / longest).toInt().coerceAtLeast(1))
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it); bitmap.recycle() }.toByteArray()
    }
}
