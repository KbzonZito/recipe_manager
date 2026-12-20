package dev.martinvergara.recetas.data

import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.core.shopping.ShoppingEntry
import dev.martinvergara.recetas.core.units.Aisle
import dev.martinvergara.recetas.core.units.MetricUnit

object ShoppingActions {
    /** Adds ingredients to the list, summing what is already there (unchecked items only). */
    suspend fun add(items: List<IngredientData>, recipeTitle: String?) {
        val dao = Graph.db.shopping()
        val current = dao.all()
        val open = current.filter { !it.checked }
        val existing = open.map { it.toEntry() }
        val incoming = items.filter { it.name.isNotBlank() }.map { Shopping.entry(it.name, it.amount, it.unit, recipeTitle) }
        val merged = Shopping.merge(existing, incoming)
        val rows = merged.mapIndexed { i, e ->
            val old = open.getOrNull(i)
            ShoppingItemEntity(
                id = old?.id ?: 0,
                name = e.name,
                // You can't buy half a banana: whole pieces, rounded up
                amount = if (e.unit == MetricUnit.PIECE) e.amount?.let { kotlin.math.ceil(it - 0.01) } else e.amount,
                unit = e.unit.name,
                aisle = e.aisle.name,
                recipes = e.recipes.joinToString("\n"),
                createdAt = old?.createdAt ?: (System.currentTimeMillis() + i),
            )
        }
        dao.upsert(rows)
    }

    private fun ShoppingItemEntity.toEntry() = ShoppingEntry(
        name, amount, runCatching { MetricUnit.valueOf(unit) }.getOrDefault(MetricUnit.TO_TASTE),
        runCatching { Aisle.valueOf(aisle) }.getOrDefault(Aisle.OTHER), recipes.split('\n').filter { it.isNotBlank() },
    )
}
