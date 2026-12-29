package dev.martinvergara.recetas.plan

import dev.martinvergara.recetas.core.plan.AtHome
import dev.martinvergara.recetas.core.plan.Candidate
import dev.martinvergara.recetas.core.plan.Suggestion
import dev.martinvergara.recetas.core.plan.Today
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.data.RecipeCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

fun dayOf(at: Long): Long = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

/** Ingredients of a recipe that are not at home (staples and "to taste" don't count). */
fun missing(card: RecipeCard, have: List<String>): List<String> =
    card.ingredientNames.filter { name -> !Shopping.isStaple(name) && have.none { AtHome.covers(it, name) } }.distinct()

/** What to cook today, for the list and the widget. */
fun suggestions(cards: List<RecipeCard>, pantry: List<String>, n: Int = 3): List<Suggestion> = Today.suggest(
    cards.map { c ->
        val r = c.recipe
        Candidate(
            r.id, dayOf(r.createdAt), r.lastCookedAt?.let(::dayOf), r.rating, r.favorite, r.activeMinutes,
            if (pantry.isEmpty()) null else missing(c, pantry).size, c.ingredientNames.count { !Shopping.isStaple(it) },
        )
    },
    LocalDate.now().toEpochDay(), n,
)
