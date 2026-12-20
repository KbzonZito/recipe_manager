package dev.martinvergara.recetas.core.scale

import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.units.Amounts
import dev.martinvergara.recetas.core.units.MetricUnit
import kotlin.math.PI
import kotlin.math.pow

/** A baking pan, to scale a recipe from one size to another by area. */
sealed interface Pan {
    val areaCm2: Double

    data class Round(val diameterCm: Double) : Pan {
        override val areaCm2 get() = PI * (diameterCm / 2).pow(2)
    }

    data class Rectangle(val widthCm: Double, val lengthCm: Double) : Pan {
        override val areaCm2 get() = widthCm * lengthCm
    }
}

object Scaler {
    fun byServings(from: Double, to: Double): Double = if (from <= 0) 1.0 else to / from

    fun byPan(from: Pan, to: Pan): Double = if (from.areaCm2 <= 0) 1.0 else to.areaCm2 / from.areaCm2

    /** "I have 3 eggs": factor so that [ingredient] becomes [have] (same unit). */
    fun byIngredient(ingredient: IngredientData, have: Double): Double {
        val amount = ingredient.amount ?: return 1.0
        return if (amount <= 0) 1.0 else have / amount
    }

    /** Scales one ingredient and rounds it sensibly for its unit. */
    fun scale(ingredient: IngredientData, factor: Double): IngredientData {
        if (factor == 1.0) return ingredient
        fun round(v: Double): Double = when (ingredient.unit) {
            MetricUnit.G -> if (v < 10) (Math.round(v * 2) / 2.0).coerceAtLeast(0.5) else Amounts.roundGrams(v)
            MetricUnit.ML -> Amounts.roundMl(v)
            MetricUnit.PIECE -> Amounts.roundPieces(v)
            MetricUnit.PINCH -> Amounts.roundPieces(v)
            MetricUnit.TO_TASTE -> v
        }
        return ingredient.copy(
            amount = ingredient.amount?.let { round(it * factor) },
            amountMax = ingredient.amountMax?.let { round(it * factor) },
        )
    }

    /** True when rounding a counted ingredient changed it noticeably (e.g. 1.5 eggs → "1½"). */
    fun isFractionalPiece(ingredient: IngredientData): Boolean =
        ingredient.unit == MetricUnit.PIECE && (ingredient.amount ?: 0.0) % 1.0 != 0.0
}
