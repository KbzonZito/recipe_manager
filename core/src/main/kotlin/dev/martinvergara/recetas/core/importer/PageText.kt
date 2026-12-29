package dev.martinvergara.recetas.core.importer

import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.units.normalize

/** Turns what a camera or a microphone gives into lines the text importer can read. */
object PageText {
    private val bullet = Regex("""^[•·▪◦●○*\-–—]\s*""")
    private val numbered = Regex("""^(\d{1,2})\s*[.)\-]\s+(?=\p{L})""")
    private val amount = Regex("""^(\d|[½⅓⅔¼¾⅛])""")
    private val ingredients = Regex("""^(ingredientes?|ingredients?)\b.{0,24}$""", RegexOption.IGNORE_CASE)
    private val steps = Regex("""^(preparaci[oó]n|procedimiento|instrucciones|elaboraci[oó]n|pasos|m[eé]todo|instructions|directions|method|steps|preparation)\b\s*:?$""", RegexOption.IGNORE_CASE)

    /** What printers and browsers put around a page: its number, the date and time, the address. */
    private val margin = Regex("""\d{1,4}(\s?/\s?\d{1,4})?|(https?://|file://|www\.)\S+(\s+\d+\s?/\s?\d+)?|\d{1,2}[/.-]\d{1,2}[/.-]\d{2,4}(,?\s+[\dIl|]{1,2}:\d{2}.*)?""")

    /**
     * Text read from photos of a page. A printed line ends where the paper does, so lines are joined
     * back: a step until its full stop, an ingredient with the continuation that starts in lower case.
     */
    fun fromPages(pages: List<String>): String {
        val lines = pages.flatMap { it.lines() }.map { it.trim() }.filter { it.isNotEmpty() && !margin.matches(it) }
        val out = mutableListOf<String>()
        var mode = 0 // 0 before, 1 ingredients, 2 steps
        var open = false // the last line may continue in the next one
        for (raw in lines) {
            when {
                ingredients.matches(raw) -> { out += if (raw.length < 16) raw else "Ingredientes"; mode = 1; open = false }
                steps.matches(raw) -> { out += raw; mode = 2; open = false }
                else -> {
                    val number = numbered.containsMatchIn(raw)
                    val starts = bullet.containsMatchIn(raw) || number || (mode != 2 && amount.containsMatchIn(raw))
                    val line = raw.replace(bullet, "")
                    val joins = open && !starts && out.isNotEmpty() && when (mode) {
                        2 -> !ends(out.last())
                        1 -> line.first().isLowerCase()
                        else -> false
                    }
                    if (joins) out[out.lastIndex] = glue(out.last(), line) else out += line
                    open = mode != 0
                }
            }
        }
        return out.joinToString("\n")
    }

    private fun ends(s: String) = s.last() in ".!?:"

    private fun glue(a: String, b: String) = if (a.endsWith("-") && a.length > 1 && a[a.length - 2].isLetter()) a.dropLast(1) + b else "$a $b"

    // ---- Dictation ----

    private val words = mapOf(
        "medio" to "1/2", "media" to "1/2", "half" to "1/2", "un cuarto de" to "1/4", "un cuarto" to "1/4", "tres cuartos de" to "3/4", "tres cuartos" to "3/4",
        "a quarter" to "1/4", "un" to "1", "una" to "1", "uno" to "1", "a" to "1", "an" to "1", "one" to "1", "dos" to "2", "two" to "2", "tres" to "3", "three" to "3",
        "cuatro" to "4", "four" to "4", "cinco" to "5", "five" to "5", "seis" to "6", "six" to "6", "siete" to "7", "seven" to "7", "ocho" to "8", "eight" to "8",
        "nueve" to "9", "nine" to "9", "diez" to "10", "ten" to "10", "doce" to "12", "twelve" to "12", "quince" to "15", "fifteen" to "15", "veinte" to "20", "twenty" to "20",
        "cincuenta" to "50", "fifty" to "50", "cien" to "100", "a hundred" to "100", "one hundred" to "100", "doscientos" to "200", "two hundred" to "200",
        "trescientos" to "300", "three hundred" to "300", "cuatrocientos" to "400", "four hundred" to "400", "quinientos" to "500", "five hundred" to "500",
        "seiscientos" to "600", "setecientos" to "700", "ochocientos" to "800", "novecientos" to "900", "mil" to "1000", "a thousand" to "1000",
    ).entries.sortedByDescending { it.key.length }

    /**
     * What was just said, as lines to add. "Ingredientes" or "preparación" alone become headings, and
     * "siguiente" / "next" starts another line; numbers at the start of an ingredient become digits.
     */
    fun fromSpeech(said: String): List<String> = said.split(Regex("""\b(?:siguiente|próximo|next|new line|nueva línea)\b""", RegexOption.IGNORE_CASE))
        .map { it.trim(' ', ',', '.', ';') }.filter { it.isNotEmpty() }.map { line ->
            val plain = normalize(line)
            when {
                plain == "ingredientes" || plain == "ingredients" -> line.replaceFirstChar { it.uppercase() }
                steps.matches(line) -> line.replaceFirstChar { it.uppercase() }
                else -> words.firstOrNull { (w, _) -> plain.startsWith("$w ") }?.let { (w, n) ->
                    val rest = line.substring(w.length).trim()
                    // "Una cucharada", but not "A fuego lento" nor "Un horno bien caliente"
                    if (measured(rest)) "$n $rest" else null
                } ?: line.replaceFirstChar { it.uppercase() }
            }
        }

    private fun measured(rest: String): Boolean =
        IngredientParser.parse("2 $rest").let { it.unit != dev.martinvergara.recetas.core.units.MetricUnit.PIECE } ||
            dev.martinvergara.recetas.core.units.Catalog.match(rest) != null
}
