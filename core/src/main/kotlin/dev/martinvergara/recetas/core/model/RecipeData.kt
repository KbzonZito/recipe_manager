package dev.martinvergara.recetas.core.model

import dev.martinvergara.recetas.core.units.MetricUnit
import kotlinx.serialization.Serializable

/**
 * A recipe as plain data: what the importer produces and what backups store. The app's database
 * maps to and from it.
 */
@Serializable
data class RecipeData(
    val title: String,
    val description: String = "",
    val servings: Double? = null,
    val yieldText: String = "",
    val prepMinutes: Int? = null,
    val cookMinutes: Int? = null,
    val restMinutes: Int? = null,
    val sourceUrl: String = "",
    val sourceName: String = "",
    val imageUrls: List<String> = emptyList(),
    val ingredients: List<IngredientData> = emptyList(),
    val steps: List<StepData> = emptyList(),
    val tags: List<String> = emptyList(),
    val notes: String = "",
)

@Serializable
data class IngredientData(
    val amount: Double?,
    val unit: MetricUnit,
    val name: String,
    val note: String = "",
    val amountMax: Double? = null,
    val section: String = "",
    val original: String = "",
    val converted: Boolean = false,
)

@Serializable
data class StepData(val text: String, val section: String = "")
