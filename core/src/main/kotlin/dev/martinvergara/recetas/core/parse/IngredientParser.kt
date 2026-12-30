package dev.martinvergara.recetas.core.parse

import dev.martinvergara.recetas.core.units.Catalog
import dev.martinvergara.recetas.core.units.Convert
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.core.units.SourceUnit
import dev.martinvergara.recetas.core.units.VolumeSystem
import dev.martinvergara.recetas.core.units.normalize
import kotlinx.serialization.Serializable

/** One ingredient line understood: always metric. [original] keeps what was written. */
@Serializable
data class ParsedIngredient(
    val amount: Double?,
    val unit: MetricUnit,
    val name: String,
    val note: String = "",
    val amountMax: Double? = null,
    val original: String = "",
    /** The amount was converted from a non-metric unit (cups, oz…). */
    val converted: Boolean = false,
    /** A non-metric unit could not be converted to grams because the density is unknown. */
    val approximate: Boolean = false,
    val catalogId: String? = null,
)

/** A line of a recipe's ingredient text: a section title ("Masa:") or an ingredient. */
sealed interface IngredientLine {
    data class Section(val title: String) : IngredientLine
    data class Item(val ingredient: ParsedIngredient) : IngredientLine
}

/**
 * Understands ingredient lines in Spanish and English: "200 g harina 00", "2 cdas de aceite",
 * "1 ½ cups (190 g) flour, sifted", "3 huevos", "sal a gusto", "2–3 dientes de ajo".
 */
object IngredientParser {
    private val unicodeFractions = mapOf(
        '½' to 0.5, '⅓' to 1.0 / 3, '⅔' to 2.0 / 3, '¼' to 0.25, '¾' to 0.75, '⅕' to 0.2,
        '⅛' to 0.125, '⅜' to 0.375, '⅝' to 0.625, '⅞' to 0.875, '⅙' to 1.0 / 6,
    )

    private val wordNumbers = mapOf(
        "un" to 1.0, "una" to 1.0, "uno" to 1.0, "a" to 1.0, "an" to 1.0, "one" to 1.0,
        "medio" to 0.5, "media" to 0.5, "half" to 0.5,
        "dos" to 2.0, "two" to 2.0, "tres" to 3.0, "three" to 3.0, "cuatro" to 4.0, "four" to 4.0,
        "cinco" to 5.0, "five" to 5.0, "seis" to 6.0, "six" to 6.0, "siete" to 7.0, "seven" to 7.0,
        "ocho" to 8.0, "eight" to 8.0, "nueve" to 9.0, "nine" to 9.0, "diez" to 10.0, "ten" to 10.0,
        "doce" to 12.0, "twelve" to 12.0, "docena" to 12.0, "dozen" to 12.0,
    )

    private val toTaste = listOf(
        "a gusto", "al gusto", "to taste", "c/n", "cantidad necesaria", "as needed", "as required", "opcional a gusto",
    )

    private val number = """(\d+[.,]\d+|\d+\s+\d+/\d+|\d+/\d+|\d+\s*[½⅓⅔¼¾⅕⅛⅜⅝⅞⅙]|[½⅓⅔¼¾⅕⅛⅜⅝⅞⅙]|\d+)"""
    private val rangeRegex = Regex("""^$number\s*(?:-|–|—|a|to|o|or)\s*$number(?=\s|[a-zA-Z]|$)""")
    private val numberRegex = Regex("""^$number""")

    /** Parses a whole text: one ingredient per line, "Title:" or "# Title" lines start a section. */
    fun parseText(text: String, system: VolumeSystem = VolumeSystem.US): List<IngredientLine> =
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
            sectionTitle(line)?.let { IngredientLine.Section(it) } ?: IngredientLine.Item(parse(line, system))
        }

    fun sectionTitle(line: String): String? {
        val t = line.trim()
        if (t.startsWith("#")) return t.trimStart('#').trim().ifEmpty { null }
        if (t.endsWith(":") && !t.any { it.isDigit() } && t.length <= 40) return t.dropLast(1).trim().ifEmpty { null }
        return null
    }

    fun parse(line: String, system: VolumeSystem = VolumeSystem.US): ParsedIngredient {
        val original = line.trim()
        var text = original.trimStart('-', '•', '*', '·', '–', ' ', '\t', '▢', '□').trim()

        // "a gusto" anywhere: qualitative amount
        val lower = text.lowercase()
        val tasteMatch = toTaste.firstOrNull { lower.contains(it) }

        // Metric amount in parentheses wins over cups ("1 cup (120 g) flour")
        val parenMetric = Regex("""\(\s*(?:about\s+|aprox\.?\s+|unos\s+|~\s*)?$number\s*(g|gr|grams|gramos|kg|ml|l)\b\.?\s*\)""", RegexOption.IGNORE_CASE)
            .find(text)

        var amount: Double? = null
        var amountMax: Double? = null
        var unit: SourceUnit? = null

        rangeRegex.find(text)?.let { m ->
            amount = parseNumber(m.groupValues[1])
            amountMax = parseNumber(m.groupValues[2])
            text = text.substring(m.range.last + 1).trim()
        } ?: numberRegex.find(text)?.let { m ->
            amount = parseNumber(m.value)
            text = text.substring(m.range.last + 1).trim()
        } ?: run {
            val first = text.substringBefore(' ').lowercase()
            val value = wordNumbers[first]
            // "a"/"an" only count before a unit ("a pinch of salt", "an onion")
            if (value != null && text.contains(' ')) {
                amount = value
                text = text.substringAfter(' ').trim()
            }
        }
        // "1 y medio", "1 and a half"
        Regex("""^(?:y|and)\s+(?:a\s+)?(?:medio|media|half)\b""", RegexOption.IGNORE_CASE).find(text)?.let {
            amount = (amount ?: 0.0) + 0.5
            text = text.substring(it.range.last + 1).trim()
        }

        // Unit: longest alias at the start (multi-word first)
        val (foundUnit, rest) = takeUnit(text)
        if (foundUnit != null) {
            unit = foundUnit
            text = rest
            if (amount == null) amount = 1.0
            // "8 cucharadas soperas", "1 cucharada de postre" (10 ml), "1 cucharadita de café"
            spoonKind.find(text)?.takeIf { unit == SourceUnit.TABLESPOON || unit == SourceUnit.TEASPOON }?.let { m ->
                if (unit == SourceUnit.TABLESPOON && m.value.contains("postre", ignoreCase = true)) {
                    unit = SourceUnit.TEASPOON
                    amount = amount?.times(2)
                    amountMax = amountMax?.times(2)
                }
                text = text.substring(m.range.last + 1).trim()
            }
            // "180 g / 6 oz pasta", "1 cup / 250 ml passata": the same amount twice, and the metric one is exact
            otherUnit.find(text)?.let { m ->
                val (second, after) = takeUnit(text.substring(m.range.last + 1).trim())
                if (second != null) {
                    if (unit?.isForeign == true && !second.isForeign) {
                        amount = parseNumber(m.groupValues[1])
                        amountMax = m.groupValues[2].takeIf { it.isNotEmpty() }?.let(::parseNumber)
                        unit = second
                    }
                    text = after
                }
            }
        } else if (amount != null) {
            // "2 x 400g cans": two of them; "8count mandarins"
            text = text.replace(Regex("""^(?:[x×]\s*(?=\d)|(?:count|ct)\b\s*)""", RegexOption.IGNORE_CASE), "")
        }
        text = text.replace(Regex("""^(?:de|del|of)\s+""", RegexOption.IGNORE_CASE), "")

        // Name and note: "cebolla, picada" / "harina (tamizada)"
        var name = text
        var note = ""
        if (parenMetric != null) name = name.replace(parenMetric.value, " ")
        tasteMatch?.let { t -> name = name.replace(Regex(Regex.escape(t), RegexOption.IGNORE_CASE), " ") }
        parenthesis(name)?.let { range ->
            note = name.substring(range).removeSurrounding("(", ")").trim().removeSurrounding("(", ")").trim(' ', ',', ';')
            name = name.replaceRange(range, " ")
        }
        if (name.contains(',')) {
            val extra = name.substringAfter(',').trim()
            name = name.substringBefore(',')
            note = listOf(note, extra).filter { it.isNotBlank() }.joinToString(", ")
        }
        name = name.replace(Regex("\\s+"), " ").trim().trim(',', '.', ';', '-').trim()
        val catalog = Catalog.match(name)

        // To metric
        if (parenMetric != null) {
            val value = parseNumber(parenMetric.groupValues[1])
            val u = SourceUnit.aliases[parenMetric.groupValues[2].lowercase()]
            if (value != null && u != null) {
                val (metric, mu) = Convert.toMetric(value, u, system)
                val ratio = amountMax?.let { max -> amount?.let { if (it > 0) max / it else null } }
                return ParsedIngredient(metric, mu, name, note, ratio?.let { metric * it }, original, converted = unit?.isForeign == true, catalogId = catalog?.id)
            }
        }
        if (tasteMatch != null && amount == null) {
            return ParsedIngredient(null, MetricUnit.TO_TASTE, name, note, null, original, catalogId = catalog?.id)
        }
        val u = unit
        if (u == null) {
            return if (amount != null) {
                ParsedIngredient(amount, MetricUnit.PIECE, name, note, amountMax, original, catalogId = catalog?.id)
            } else {
                ParsedIngredient(null, MetricUnit.TO_TASTE, name.ifEmpty { original }, note, null, original, catalogId = catalog?.id)
            }
        }
        val a = amount ?: 1.0
        val (metric, mu) = Convert.toMetric(a, u, system, catalog?.density, catalog?.preferMass == true)
        val max = amountMax?.let { Convert.toMetric(it, u, system, catalog?.density, catalog?.preferMass == true).first }
        val approximate = u.kind == SourceUnit.Kind.VOLUME && u.isForeign && catalog?.preferMass == true && catalog.density == null
        return ParsedIngredient(metric, mu, name, note, max, original, converted = u.isForeign, approximate = approximate, catalogId = catalog?.id)
    }

    private val spoonKind = Regex("""^(?:(?:de\s+)?(?:postre|caf[eé]|t[eé])(?=\s+de\s)|soperas?\b|rasas?\b|colmadas?\b)""", RegexOption.IGNORE_CASE)
    private val otherUnit = Regex("""^/\s*$number(?:\s*[-–—]\s*$number)?""")

    /** The first parenthesis with everything in it, others included: "(whole (or 1/2 tsp paste))". */
    private fun parenthesis(s: String): IntRange? {
        val start = s.indexOf('(').takeIf { it >= 0 } ?: return null
        var depth = 0
        for (i in start until s.length) {
            if (s[i] == '(') depth++
            if (s[i] == ')' && --depth == 0) return start..i
        }
        return null
    }

    private val unitAliasesByLength = SourceUnit.aliases.keys.sortedByDescending { it.length }

    private fun takeUnit(text: String): Pair<SourceUnit?, String> {
        val lower = text.lowercase()
        val plain = normalizeAccents(lower)
        for (alias in unitAliasesByLength) {
            if (!plain.startsWith(alias)) continue
            val end = alias.length
            val next = plain.getOrNull(end)
            // Whole word only; a dot after an abbreviation is fine ("cda.", "oz.")
            if (next == null || next == ' ' || next == '.' || next == ',' || next == ')' || next == '+') {
                // Single letters are units only when something follows ("1 c flour", not "1 c")
                if (alias.length == 1 && (next == null || text.length <= 2)) continue
                var rest = text.substring(end)
                rest = rest.trimStart('.', ' ', ',', '+')
                return SourceUnit.aliases[alias] to rest
            }
        }
        return null to text
    }

    private fun normalizeAccents(s: String): String =
        java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    fun parseNumber(raw: String): Double? {
        val s = raw.trim()
        if (s.isEmpty()) return null
        unicodeFractions[s.last()]?.let { frac ->
            val whole = s.dropLast(1).trim()
            return (if (whole.isEmpty()) 0.0 else whole.toDoubleOrNull() ?: return null) + frac
        }
        if (s.contains('/')) {
            val parts = s.split(Regex("\\s+"))
            var total = 0.0
            for (p in parts) {
                total += if (p.contains('/')) {
                    val (n, d) = p.split('/').map { it.toDoubleOrNull() ?: return null }
                    if (d == 0.0) return null
                    n / d
                } else p.toDoubleOrNull() ?: return null
            }
            return total
        }
        return s.replace(',', '.').toDoubleOrNull()
    }

    /** Normalized name for merging and searching ("Harina 00" and "harina 00 " are the same). */
    fun key(name: String): String = Catalog.match(name)?.id ?: normalize(name)
}
