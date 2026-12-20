package dev.martinvergara.recetas.core.dough

import kotlinx.serialization.Serializable

/**
 * Starting points for each style. The values are common middle-of-the-road numbers from
 * pizzaiolo and baking references (to be checked against the user's own doughs); all are editable.
 */
@Serializable
enum class DoughStyle {
    NEAPOLITAN, NEW_YORK, ROMAN_TEGLIA, PAN_PIZZA, FOCACCIA, BREAD, SOURDOUGH_BREAD, FRESH_PASTA, EMPANADAS, CUSTOM;

    /** Default parameters for the style. */
    fun defaults(): DoughParams = when (this) {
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
            hydration = 70.0, salt = 2.0, fat = 2.0, sugar = 1.0, yeastType = YeastType.INSTANT, roomHours = 4.0,
            roomTempC = 23.0, desiredDoughTempC = 25.0,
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
            NEAPOLITAN, NEW_YORK -> listOf(SizeMode.BALLS, SizeMode.ROUND)
            ROMAN_TEGLIA, PAN_PIZZA, FOCACCIA -> listOf(SizeMode.RECTANGLE, SizeMode.ROUND, SizeMode.BALLS)
            BREAD, SOURDOUGH_BREAD -> listOf(SizeMode.TOTAL, SizeMode.BALLS)
            FRESH_PASTA, EMPANADAS -> listOf(SizeMode.BALLS, SizeMode.TOTAL)
            CUSTOM -> SizeMode.entries
        }
}
