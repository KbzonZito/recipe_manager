package dev.martinvergara.recetas.core.parse

/** A duration found in a step's text, e.g. "10–12 min" → 600..720 s, with where it is. */
data class FoundDuration(val seconds: Long, val maxSeconds: Long?, val range: IntRange, val text: String)

object Durations {
    private val num = """(\d+(?:[.,]\d+)?|½|un|una|one|a|an|media|medio|half)"""
    private val unitWords = """(segundos?|seconds?|secs?|s|minutos?|minutes?|mins?|m|horas?|hours?|hrs?|h|d[ií]as?|days?)"""
    private val regex = Regex(
        """(?<![\w.])$num(?:\s*(?:-|–|—|a|to|o|or)\s*$num)?\s*$unitWords\b(?:\s*(?:y|and)?\s*(\d+)\s*(minutos?|minutes?|mins?|m)\b)?""",
        RegexOption.IGNORE_CASE,
    )

    /** Every duration in [text], in order. Bare numbers ("bake at 250") are not durations. */
    fun find(text: String): List<FoundDuration> = regex.findAll(text).mapNotNull { m ->
        val a = value(m.groupValues[1]) ?: return@mapNotNull null
        val b = m.groupValues[2].takeIf { it.isNotEmpty() }?.let { value(it) }
        val unit = unitSeconds(m.groupValues[3]) ?: return@mapNotNull null
        // Single letters are units only right after the number ("10m", "2 h"), never "a m"
        if (m.groupValues[3].length == 1 && m.groupValues[1].first().isLetter()) return@mapNotNull null
        val extra = m.groupValues[4].takeIf { it.isNotEmpty() }?.toLongOrNull()?.times(60) ?: 0
        val seconds = (a * unit).toLong() + extra
        if (seconds <= 0) return@mapNotNull null
        FoundDuration(seconds, b?.let { (it * unit).toLong() + extra }, m.range, m.value)
    }.toList()

    private fun value(raw: String): Double? = when (raw.lowercase()) {
        "un", "una", "one", "a", "an" -> 1.0
        "media", "medio", "half", "½" -> 0.5
        else -> raw.replace(',', '.').toDoubleOrNull()
    }

    private fun unitSeconds(raw: String): Long? {
        val u = raw.lowercase()
        return when {
            u.startsWith("s") -> 1
            u.startsWith("mi") || u == "m" -> 60
            u.startsWith("h") -> 3600
            u.startsWith("d") -> 86_400
            else -> null
        }
    }

    /** ISO 8601 durations as used by schema.org ("PT1H30M", "P1DT2H"). Null if not one. */
    fun iso8601(raw: String?): Long? {
        val s = raw?.trim()?.uppercase() ?: return null
        val m = Regex("""^P(?:(\d+(?:\.\d+)?)D)?(?:T(?:(\d+(?:\.\d+)?)H)?(?:(\d+(?:\.\d+)?)M)?(?:(\d+(?:\.\d+)?)S)?)?$""").find(s)
            ?: return null
        val (d, h, min, sec) = m.destructured
        val total = (d.toDoubleOrNull() ?: 0.0) * 86_400 + (h.toDoubleOrNull() ?: 0.0) * 3600 +
            (min.toDoubleOrNull() ?: 0.0) * 60 + (sec.toDoubleOrNull() ?: 0.0)
        return total.toLong().takeIf { it > 0 }
    }

    /** "1 h 30 min", "45 min", "20 s". */
    fun format(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return buildList {
            if (h > 0) add("$h h")
            if (m > 0) add("$m min")
            if (s > 0 && h == 0L) add("$s s")
        }.joinToString(" ").ifEmpty { "0 min" }
    }

    /** "12:05" or "1:02:05", for running timers. */
    fun clock(seconds: Long): String {
        val s = maxOf(0, seconds)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
    }
}
