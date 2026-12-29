package dev.martinvergara.recetas.core.dough

import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

/**
 * Starting points for each style. The values are common middle-of-the-road numbers from
 * pizzaiolo and baking references (to be checked against the user's own doughs); all are editable.
 */
@Serializable
enum class DoughStyle {
    PIZZA, NEAPOLITAN, NEW_YORK, ROMAN_TEGLIA, PAN_PIZZA, FOCACCIA, BREAD, SOURDOUGH_BREAD, FRESH_PASTA, EMPANADAS, CUSTOM;

    /** Default parameters for the style. */
    fun defaults(): DoughParams = base().copy(yeastModel = 2)

    private fun base(): DoughParams = when (this) {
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
            hydration = 62.0, salt = 2.8, yeastType = YeastType.ACTIVE_DRY, yeastPercent = 0.4, autoYeast = false,
            roomHours = 4.0, roomTempC = 21.0, coldHours = 72.0, desiredDoughTempC = 24.0,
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
    val coldRested: Boolean get() = this == PIZZA || this == NEAPOLITAN || this == PAN_PIZZA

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

/** An unsaved dough from before 0.4 gets today's yeast; the same-day Neapolitan becomes the 2–4 day one. */
fun DoughParams.withCurrentYeast(): DoughParams {
    if (yeastModel >= 2 || !autoYeast) return copy(yeastModel = 2)
    val base = style.defaults()
    return if (style == DoughStyle.NEAPOLITAN && roomHours == 8.0 && coldHours == 0.0 && preferment == PrefermentType.NONE)
        copy(yeastModel = 2, autoYeast = false, roomHours = base.roomHours, coldHours = base.coldHours, yeastPercent = base.yeastPercent, yeastType = base.yeastType, yeastFactor = 1.0).withYeast(if (yeastType.perFresh > 0) yeastType else base.yeastType)
    else copy(yeastModel = 2)
}

/** Gluten-free flour drinks more water; going back restores the style's own hydration. */
fun DoughParams.withGlutenFree(on: Boolean): DoughParams =
    if (on == glutenFree) this else copy(glutenFree = on, hydration = if (on) 80.0 else style.defaults().hydration)

/** Whole days in the fridge of a cold-rested dough; 0 is the same day. */
val DoughParams.daysCold: Int get() = (coldHours / 24).roundToInt()

/**
 * The same dough for another day. 2 to 4 days share the reference yeast; sooner than that it is an
 * estimate of the hours model, and any change the user made to the yeast is kept in proportion.
 */
fun DoughParams.readyIn(days: Int): DoughParams {
    if (!style.coldRested) return this
    fun strength(room: Double, d: Int) = if (d >= 2) 1.0 else DoughCalculator.freshYeastPercent(room, 21.0, d * 24.0, 4.0)
    val room = if (days == 0) SAME_DAY_HOURS else style.defaults().roomHours
    val factor = strength(room, days) / strength(roomHours, daysCold)
    return copy(roomHours = room, coldHours = days * 24.0, yeastPercent = if (autoYeast) yeastPercent else (yeastPercent * factor * 1000).roundToInt() / 1000.0)
}

/** From mixing to the oven when there is no fridge. */
private const val SAME_DAY_HOURS = 5.0

/** The style's own proportions again, keeping the size, how many and the day. */
fun DoughParams.backToBase(): DoughParams = style.defaults().copy(
    sizeMode = sizeMode, count = count, ballWeight = ballWeight, diameterCm = diameterCm,
    widthCm = widthCm, lengthCm = lengthCm, thickness = thickness, totalWeight = totalWeight,
).let { if (style.coldRested) it.readyIn(daysCold) else it.copy(coldHours = coldHours) }
