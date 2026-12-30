package dev.martinvergara.recetas.core.importer

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset

/** Text of a downloaded page. Older sites in Spanish still use Latin-1, sometimes without saying so. */
object PageBytes {
    private val declared = Regex("""<meta[^>]+charset\s*=\s*["']?([\w-]+)""", RegexOption.IGNORE_CASE)

    fun decode(bytes: ByteArray): String = try {
        // Valid UTF-8 is UTF-8, whatever the page says
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) {
        val name = declared.find(String(bytes, 0, minOf(bytes.size, 4096), Charsets.ISO_8859_1))?.groupValues?.get(1)
        val said = name?.let { runCatching { Charset.forName(it) }.getOrNull() }
        // A page in UTF-8 with a broken byte is still UTF-8
        String(bytes, said ?: Charset.forName("windows-1252"))
    }
}
