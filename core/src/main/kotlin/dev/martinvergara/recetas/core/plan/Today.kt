package dev.martinvergara.recetas.core.plan

/** What the suggestions need to know about a recipe. Days are counted from any fixed day. */
data class Candidate(
    val id: Long,
    val createdDay: Long,
    val lastCookedDay: Long? = null,
    val rating: Int = 0,
    val favorite: Boolean = false,
    val activeMinutes: Int? = null,
    /** Ingredients that are not at home; null when nobody said what there is. */
    val missing: Int? = null,
    val ingredients: Int = 0,
)

enum class Why { HAVE_IT, QUICK, LONG_AGO, NEVER, LOVED, ANY }

data class Suggestion(val id: Long, val why: Why, val value: Int = 0)

object Today {
    /**
     * Up to [n] recipes for [day], each for a different reason when possible: what you can make with
     * what there is, something quick, something not made in a while. The same all day, different tomorrow.
     */
    fun suggest(all: List<Candidate>, day: Long, n: Int = 3, quickMinutes: Int = 30): List<Suggestion> {
        // Nobody wants last night's dinner again
        val fresh = all.filter { it.lastCookedDay == null || day - it.lastCookedDay >= 4 }.ifEmpty { all }
        val out = mutableListOf<Suggestion>()
        fun luck(c: Candidate): Double = java.util.Random(c.id * 7919 + day * 104729).also { it.nextInt() }.nextDouble()
        fun taste(c: Candidate) = c.rating * 0.12 + (if (c.favorite) 0.25 else 0.0) + luck(c)
        fun add(why: Why, value: (Candidate) -> Int = { 0 }, pick: (Candidate) -> Double?) {
            if (out.size >= n) return
            fresh.filter { c -> out.none { it.id == c.id } }.mapNotNull { c -> pick(c)?.let { c to it } }.maxByOrNull { it.second }?.let { (c, _) -> out += Suggestion(c.id, why, value(c)) }
        }
        add(Why.HAVE_IT, { it.missing ?: 0 }) { c -> c.missing?.takeIf { it <= 2 && c.ingredients >= 2 }?.let { taste(c) - it * 0.6 } }
        add(Why.LONG_AGO, { (day - (it.lastCookedDay ?: day)).toInt() }) { c -> c.lastCookedDay?.takeIf { day - it >= 30 }?.let { taste(c) + minOf(day - it, 180) / 180.0 } }
        add(Why.QUICK, { it.activeMinutes ?: 0 }) { c -> c.activeMinutes?.takeIf { it in 1..quickMinutes }?.let { taste(c) } }
        add(Why.NEVER) { c -> if (c.lastCookedDay == null && day - c.createdDay >= 2) taste(c) else null }
        add(Why.LOVED) { c -> if (c.rating >= 4 || c.favorite) taste(c) else null }
        while (out.size < minOf(n, fresh.size)) add(Why.ANY) { taste(it) }
        return out
    }
}
