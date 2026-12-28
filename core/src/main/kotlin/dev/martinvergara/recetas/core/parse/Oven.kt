package dev.martinvergara.recetas.core.parse

/** The oven temperature a recipe asks for, in °C. */
object Oven {
    private val celsius = Regex("""(\d{2,3})\s*(?:[°º]\s*[Cc]?(?![A-Za-z])|[Cc]\b|grados(?!\s*(?:F\b|Fahrenheit)))""")
    private val oven = Regex("""\b(horno|hornea\w*|hornee|precal\w*|oven|bak(?:e|ed|ing)|preheat\w*|roast\w*|broil\w*)\b""", RegexOption.IGNORE_CASE)

    /** The first one in a step that talks about the oven; oil for frying or a syrup don't count. */
    fun find(steps: List<String>): Int? = steps.filter { oven.containsMatchIn(it) }.firstNotNullOfOrNull { step ->
        celsius.findAll(step).map { it.groupValues[1].toInt() }.firstOrNull { it in 90..320 }
    }
}
