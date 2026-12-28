package dev.martinvergara.recetas.core.dough

import kotlinx.serialization.Serializable

/**
 * Starting points for each style. The values are common middle-of-the-road numbers from
 * pizzaiolo and baking references (to be checked against the user's own doughs); all are editable.
 */
@Serializable
enum class DoughStyle {
    PIZZA, NEAPOLITAN, NEW_YORK, ROMAN_TEGLIA, PAN_PIZZA, FOCACCIA, BREAD, SOURDOUGH_BREAD, FRESH_PASTA, EMPANADAS, CUSTOM;

    /** Default parameters for the style. */
    fun defaults(): DoughParams = when (this) {
        // Cold-rested pizza dough: always the same proportions, thickness only changes the weight.
        // The yeast is fixed for 2–4 days in the fridge (the time model gives far too little there).
        PIZZA -> DoughParams(
            style = this, sizeMode = SizeMode.ROUND, count = 4, diameterCm = 30.0, thickness = 0.370, ballWeight = 260.0,
            hydration = 62.0, fat = 3.3, fatType = FatType.OLIVE_OIL, salt = 2.5, sugar = 2.0,
            yeastType = YeastType.ACTIVE_DRY, yeastPercent = 0.4, autoYeast = false,
            roomHours = 4.0, roomTempC = 21.0, coldHours = 72.0, desiredDoughTempC = 24.0,
        )
        NEAPOLITAN -> DoughParams(
            style = this, sizeMode = SizeMode.BALLS, count = 4, ballWeight = 250.0, diameterCm = 30.0, thickness = 0.33,
            hydration = 62.0, salt = 2.8, yeastType = YeastType.FRESH, roomHours = 8.0, roomTempC = 21.0,
            desiredDoughTempC = 24.0,
        )
        NEW_YORK -> DoughParams(
            style = this, sizeMode = SizeMode.ROUND, count = 2, diameterCm = 35.0, ballWeight = 290.0, thickness = 0.30,
            hydration = 63.0, salt = 2.0, fat = 2.5, fatType = FatType.OIL, sugar = 1.5, yeastType = YeastType.INSTANT,
            roomHours = 3.0, roomTempC = 22.0, coldHours = 48.0, desiredDoughTempC = 22.0,
        )
        ROMAN_TEGLIA -> DoughParams(
            style = this, sizeMode = SizeMode.RECTANGLE, count = 1, widthCm = 30.0, lengthCm = 40.0, thickness = 0.55,
            hydration = 80.0, salt = 2.4, fat = 2.5, yeastType = YeastType.INSTANT, roomHours = 3.0, roomTempC = 22.0,
            coldHours = 24.0, desiredDoughTempC = 22.0,
        )
        PAN_PIZZA -> DoughParams(
            style = this, sizeMode = SizeMode.RECTANGLE, count = 1, widthCm = 25.0, lengthCm = 35.0, thickness = 0.50,
            hydration = 62.0, fat = 3.3, fatType = FatType.OLIVE_OIL, salt = 2.5, sugar = 2.0,
            yeastType = YeastType.ACTIVE_DRY, yeastPercent = 0.4, autoYeast = false,
            roomHours = 4.0, roomTempC = 21.0, coldHours = 72.0, desiredDoughTempC = 24.0,
        )
        FOCACCIA -> DoughParams(
            style = this, sizeMode = SizeMode.RECTANGLE, count = 1, widthCm = 30.0, lengthCm = 40.0, thickness = 0.60,
            hydration = 80.0, salt = 2.4, fat = 3.0, yeastType = YeastType.INSTANT, roomHours = 3.0, roomTempC = 22.0,
            coldHours = 18.0, desiredDoughTempC = 24.0,
        )
        BREAD -> DoughParams(
            style = this, sizeMode = SizeMode.TOTAL, count = 1, totalWeight = 900.0, hydration = 68.0, salt = 2.0,
            yeastType = YeastType.INSTANT, roomHours = 3.0, roomTempC = 24.0, desiredDoughTempC = 25.0,
        )
        SOURDOUGH_BREAD -> DoughParams(
            style = this, sizeMode = SizeMode.TOTAL, count = 1, totalWeight = 900.0, hydration = 75.0, salt = 2.0,
            yeastType = YeastType.SOURDOUGH, preferment = PrefermentType.LEVAIN, prefermentFlour = 10.0,
            prefermentHydration = 100.0, prefermentHours = 6.0, roomHours = 6.0, roomTempC = 24.0, coldHours = 14.0,
            desiredDoughTempC = 25.0,
            flours = listOf(FlourPart("", 90.0), FlourPart("integral", 10.0)),
        )
        FRESH_PASTA -> DoughParams(
            style = this, sizeMode = SizeMode.BALLS, count = 4, ballWeight = 150.0, hydration = 50.0,
            liquid = LiquidType.EGG, salt = 0.0, yeastType = YeastType.NONE, roomHours = 0.5, roomTempC = 21.0,
        )
        EMPANADAS -> DoughParams(
            style = this, sizeMode = SizeMode.BALLS, count = 12, ballWeight = 80.0, hydration = 45.0,
            liquid = LiquidType.WATER, salt = 1.8, fat = 20.0, fatType = FatType.LARD, sugar = 1.0,
            yeastType = YeastType.NONE, roomHours = 0.5, roomTempC = 21.0,
        )
        CUSTOM -> DoughParams(style = this, sizeMode = SizeMode.TOTAL, totalWeight = 1000.0, hydration = 65.0, salt = 2.0, yeastType = YeastType.INSTANT, roomHours = 4.0)
    }

    /** Pizza and flatbreads are sized by area; breads by total weight. */
    val sizeModes: List<SizeMode>
        get() = when (this) {
            PIZZA -> listOf(SizeMode.ROUND, SizeMode.BALLS)
            NEAPOLITAN, NEW_YORK -> listOf(SizeMode.BALLS, SizeMode.ROUND)
            ROMAN_TEGLIA, PAN_PIZZA, FOCACCIA -> listOf(SizeMode.RECTANGLE, SizeMode.ROUND, SizeMode.BALLS)
            BREAD, SOURDOUGH_BREAD -> listOf(SizeMode.TOTAL, SizeMode.BALLS)
            FRESH_PASTA, EMPANADAS -> listOf(SizeMode.BALLS, SizeMode.TOTAL)
            CUSTOM -> SizeMode.entries
        }

    /** Thin, regular and thick, in g/cm²; null when the style has a single thickness. */
    val thicknesses: List<Double>?
        get() = when (this) {
            PIZZA -> listOf(0.315, 0.370, 0.482)
            PAN_PIZZA -> listOf(0.425, 0.500, 0.650)
            else -> null
        }

    /** Fixed proportions and yeast, made for 2–4 days in the fridge. */
    val coldRested: Boolean get() = this == PIZZA || this == PAN_PIZZA

    /** Only offered in advanced mode. */
    val advancedOnly: Boolean
        get() = this == NEW_YORK || this == ROMAN_TEGLIA || this == SOURDOUGH_BREAD || this == CUSTOM
}

/** True when a dough uses something the simple screen has no control for, so it must open in advanced mode. */
val DoughParams.needsAdvanced: Boolean
    get() = style.advancedOnly || preferment != PrefermentType.NONE || yeastType == YeastType.SOURDOUGH ||
        malt > 0 || wastePercent > 0 || flours.size > 1 || flours.any { it.name.isNotBlank() } || sizeMode !in style.sizeModes

/** Changes the yeast keeping its strength: 0.4 % active dry becomes 1 % fresh. */
fun DoughParams.withYeast(type: YeastType): DoughParams {
    val from = yeastType.perFresh
    val to = type.perFresh
    return copy(yeastType = type, yeastPercent = if (from > 0 && to > 0) yeastPercent * to / from else yeastPercent)
}

/** Gluten-free flour drinks more water; going back restores the style's own hydration. */
fun DoughParams.withGlutenFree(on: Boolean): DoughParams =
    if (on == glutenFree) this else copy(glutenFree = on, hydration = if (on) 80.0 else style.defaults().hydration)

/** The style's own proportions again, keeping the size and how many. */
fun DoughParams.backToBase(): DoughParams = style.defaults().copy(
    sizeMode = sizeMode, count = count, ballWeight = ballWeight, diameterCm = diameterCm,
    widthCm = widthCm, lengthCm = lengthCm, thickness = thickness, totalWeight = totalWeight, coldHours = coldHours,
)
