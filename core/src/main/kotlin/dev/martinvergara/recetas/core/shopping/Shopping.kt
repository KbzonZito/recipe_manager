package dev.martinvergara.recetas.core.shopping

import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.units.Aisle
import dev.martinvergara.recetas.core.units.Catalog
import dev.martinvergara.recetas.core.units.MetricUnit

/** A line of the shopping list before it is stored. */
data class ShoppingEntry(
    val name: String,
    val amount: Double?,
    val unit: MetricUnit,
    val aisle: Aisle,
    val recipes: List<String> = emptyList(),
)

object Shopping {
    /**
     * Adds [incoming] to [existing], summing the same ingredient when units are compatible
     * (200 g + 0.5 kg are both grams). Qualitative amounts ("to taste") are kept once.
     */
    fun merge(existing: List<ShoppingEntry>, incoming: List<ShoppingEntry>): List<ShoppingEntry> {
        val result = existing.toMutableList()
        for (item in incoming) {
            val key = IngredientParser.key(item.name)
            val index = result.indexOfFirst { IngredientParser.key(it.name) == key && compatible(it.unit, item.unit) }
            if (index < 0) {
                result += item
                continue
            }
            val current = result[index]
            val sum = when {
                current.unit == MetricUnit.TO_TASTE || item.unit == MetricUnit.TO_TASTE -> current.amount ?: item.amount
                else -> (current.amount ?: 0.0) + (item.amount ?: 0.0)
            }
            result[index] = current.copy(
                amount = sum,
                unit = if (current.unit == MetricUnit.TO_TASTE) item.unit else current.unit,
                recipes = (current.recipes + item.recipes).distinct(),
            )
        }
        return result
    }

    private fun compatible(a: MetricUnit, b: MetricUnit) =
        a == b || a == MetricUnit.TO_TASTE || b == MetricUnit.TO_TASTE

    fun entry(name: String, amount: Double?, unit: MetricUnit, recipe: String? = null) =
        ShoppingEntry(name, amount, unit, Catalog.aisleFor(name), listOfNotNull(recipe))

    /** Staples (salt, oil, water…) the list can hide. */
    fun isStaple(name: String): Boolean = Catalog.match(name)?.staple == true
}
