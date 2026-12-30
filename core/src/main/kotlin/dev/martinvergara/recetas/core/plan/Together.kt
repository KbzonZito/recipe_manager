package dev.martinvergara.recetas.core.plan

import dev.martinvergara.recetas.core.model.StepData
import dev.martinvergara.recetas.core.parse.Durations
import kotlin.math.roundToInt

/** A recipe to have ready at the same time as others. */
data class Dish(val id: Long, val title: String, val steps: List<StepData>, val prepMinutes: Int? = null)

/** Something to do at [startMinute] (counted back from eating, so negative) with the hands for [hands] minutes and then [waits] minutes alone. */
data class Task(val dish: Long, val title: String, val step: Int, val text: String, val startMinute: Int, val hands: Int, val waits: Int)

/**
 * Several recipes, one cook, everything ready at once. Works backwards from the meal: each step ends
 * when the next one of its recipe starts, the oven works alone, and the hands do one thing at a time.
 */
object Together {
    fun plan(dishes: List<Dish>): List<Task> {
        class State(val dish: Dish, val hands: List<Int>, val waits: List<Int>, var next: Int, var deadline: Int)
        val states = dishes.filter { it.steps.isNotEmpty() }.map { d ->
            val waits = d.steps.map { waiting(it.text) }
            State(d, hands(d, waits), waits, d.steps.lastIndex, 0)
        }
        val out = mutableListOf<Task>()
        var free = 0
        while (true) {
            // The step whose hands-on part has to end the latest goes in first
            val s = states.filter { it.next >= 0 }.maxByOrNull { it.deadline - it.waits[it.next] } ?: break
            val end = minOf(s.deadline - s.waits[s.next], free)
            val start = end - s.hands[s.next]
            out += Task(s.dish.id, s.dish.title, s.next, s.dish.steps[s.next].text, start, s.hands[s.next], s.waits[s.next])
            free = start
            s.deadline = start
            s.next--
        }
        return out.sortedWith(compareBy({ it.startMinute }, { it.step }))
    }

    private val alone = Regex(
        """horn|repos|refriger|enfr[ií]|heladera|nevera|fr[ií]o|levar|leud|dobl[ea]|marin|remoj|hierv|herv|fuego (bajo|lento)|coc[ei]|cuec|bake|oven|roast|rest\b|chill|cool|fridge|refrigerat|rise|proof|marinat|soak|simmer|boil|slow""",
        RegexOption.IGNORE_CASE,
    )

    /** Every time a step names, apart from the ones around it: "knead 10 min and let rest 20 min" is work and then waiting. */
    private fun parts(text: String): List<Pair<String, Int>> = text.split(Regex("""[.;,](?=\s)|\s(?:y|e|and|then|luego)\s"""))
        .map { c -> c to (Durations.find(c).sumOf { it.maxSeconds ?: it.seconds } / 60).toInt() }.filter { it.second > 0 }

    /** Minutes a step goes on by itself: the long times it names, when they are for the oven, the fire or the fridge. */
    fun waiting(text: String): Int = parts(text).filter { (clause, min) -> min >= 5 && (alone.containsMatchIn(clause) || min >= 20) }.sumOf { it.second }

    /** The recipe's preparation time shared among its steps by how much they say; without it, a few minutes each. */
    private fun hands(d: Dish, waits: List<Int>): List<Int> {
        val own = d.steps.mapIndexed { i, s -> (parts(s.text).sumOf { it.second } - waits[i]).coerceAtLeast(0) }
        val weights = d.steps.map { it.text.length.coerceIn(20, 300) }
        val total = d.prepMinutes?.takeIf { it > 0 } ?: weights.sumOf { (it / 25).coerceIn(2, 8) }
        return weights.mapIndexed { i, w -> maxOf(own[i], (total * w.toDouble() / weights.sum()).roundToInt(), 1) }
    }
}
