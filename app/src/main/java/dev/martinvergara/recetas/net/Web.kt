package dev.martinvergara.recetas.net

import dev.martinvergara.recetas.core.importer.PageBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Downloads for the importer: a page's HTML and its images. */
object Web {
    // A regular browser user agent: many recipe sites serve their structured data only to browsers.
    // Sites that block automatic downloads anyway fall back to "paste the text".
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0 Mobile Safari/537.36"

    class HttpError(val code: Int) : Exception("HTTP $code")

    suspend fun text(url: String): String = withContext(Dispatchers.IO) {
        PageBytes.decode(bytes(url, maxBytes = 6 * 1024 * 1024))
    }

    suspend fun bytes(url: String, maxBytes: Int = 10 * 1024 * 1024): ByteArray = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "text/html,application/xhtml+xml,image/avif,image/webp,*/*;q=0.8")
            setRequestProperty("Accept-Language", "es,en;q=0.8")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw HttpError(code)
            connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > maxBytes) break
                }
                out.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    /** Every different link in a text. */
    fun urls(text: String): List<String> = Regex("""https?://\S+""").findAll(text).map { it.value.trimEnd('.', ',', ')', '"', '\'') }.distinct().toList()

    /** The first http(s) link in a shared text ("Mira esta receta https://…"). */
    fun firstUrl(text: String): String? = urls(text).firstOrNull()
}
