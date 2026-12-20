package dev.martinvergara.recetas.core.units

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Units a quantity is stored in. Everything is metric: mass in grams, volume in millilitres,
 * countable things in pieces ("3 eggs"), plus the two qualitative amounts recipes use.
 */
@Serializable
enum class MetricUnit { G, ML, PIECE, PINCH, TO_TASTE }

/** How big a cup and a tablespoon are where a recipe comes from. */
@Serializable
data class VolumeSystem(val cupMl: Double = 240.0, val tablespoonMl: Double = 15.0) {
    companion object {
        /** US cup as used in nutrition labels and recipes (legal cup). */
        val US = VolumeSystem(240.0, 15.0)
        /** Metric cup (Canada, NZ, South Africa, most of Latin America). */
        val METRIC = VolumeSystem(250.0, 15.0)
        /** Australia: metric cup and 20 ml tablespoon. */
        val AUSTRALIA = VolumeSystem(250.0, 20.0)
    }
}

/** A unit as written in a recipe (any system) and how to turn it into a metric one. */
enum class SourceUnit(val kind: Kind, val factor: Double) {
    MILLIGRAM(Kind.MASS, 0.001),
    GRAM(Kind.MASS, 1.0),
    KILOGRAM(Kind.MASS, 1000.0),
    OUNCE(Kind.MASS, 28.349523125),
    POUND(Kind.MASS, 453.59237),
    /** US stick of butter. */
    STICK(Kind.MASS, 113.0),
    MILLILITRE(Kind.VOLUME, 1.0),
    CENTILITRE(Kind.VOLUME, 10.0),
    DECILITRE(Kind.VOLUME, 100.0),
    LITRE(Kind.VOLUME, 1000.0),
    TEASPOON(Kind.VOLUME, 5.0),
    /** Depends on the [VolumeSystem]. */
    TABLESPOON(Kind.VOLUME, 15.0),
    /** Depends on the [VolumeSystem]. */
    CUP(Kind.VOLUME, 240.0),
    FLUID_OUNCE(Kind.VOLUME, 29.5735295625),
    PINT(Kind.VOLUME, 473.176473),
    QUART(Kind.VOLUME, 946.352946),
    GALLON(Kind.VOLUME, 3785.411784),
    PINCH(Kind.PINCH, 1.0),
    ;

    enum class Kind { MASS, VOLUME, PINCH }

    /** Size in grams (mass) or millilitres (volume) of one of these. */
    fun metricFactor(system: VolumeSystem): Double = when (this) {
        TABLESPOON -> system.tablespoonMl
        CUP -> system.cupMl
        else -> factor
    }

    /** True for units that are not metric (they get converted and the original is kept). */
    val isForeign: Boolean
        get() = this in setOf(OUNCE, POUND, STICK, TEASPOON, TABLESPOON, CUP, FLUID_OUNCE, PINT, QUART, GALLON)

    companion object {
        /** Spellings in English and Spanish (lowercase, no accents, no trailing dot). */
        val aliases: Map<String, SourceUnit> = buildMap {
            fun add(unit: SourceUnit, vararg names: String) = names.forEach { put(it, unit) }
            add(MILLIGRAM, "mg", "miligramo", "miligramos", "milligram", "milligrams")
            add(GRAM, "g", "gr", "grs", "grm", "gramo", "gramos", "gram", "grams", "gramme", "grammes")
            add(KILOGRAM, "kg", "kgs", "kilo", "kilos", "kilogramo", "kilogramos", "kilogram", "kilograms")
            add(OUNCE, "oz", "onza", "onzas", "ounce", "ounces")
            add(POUND, "lb", "lbs", "libra", "libras", "pound", "pounds")
            add(STICK, "stick", "sticks", "barra", "barras")
            add(MILLILITRE, "ml", "mls", "cc", "mililitro", "mililitros", "milliliter", "milliliters", "millilitre", "millilitres")
            add(CENTILITRE, "cl", "centilitro", "centilitros", "centiliter", "centiliters", "centilitre", "centilitres")
            add(DECILITRE, "dl", "decilitro", "decilitros", "deciliter", "deciliters", "decilitre", "decilitres")
            add(LITRE, "l", "lt", "lts", "litro", "litros", "liter", "liters", "litre", "litres")
            add(
                TEASPOON, "tsp", "tsps", "t", "teaspoon", "teaspoons", "cdta", "cdtas", "cdita", "cditas", "cucharadita",
                "cucharaditas", "cuchta", "c/c",
            )
            add(
                TABLESPOON, "tbsp", "tbsps", "tbs", "tbl", "tablespoon", "tablespoons", "cda", "cdas", "cucharada",
                "cucharadas", "c/s", "cs",
            )
            add(CUP, "cup", "cups", "c", "taza", "tazas", "tz")
            add(FLUID_OUNCE, "fl oz", "fl. oz", "floz", "fluid ounce", "fluid ounces", "onza liquida", "onzas liquidas")
            add(PINT, "pt", "pint", "pints", "pinta", "pintas")
            add(QUART, "qt", "quart", "quarts", "cuarto de galon", "cuartos de galon")
            add(GALLON, "gal", "gallon", "gallons", "galon", "galones")
            add(PINCH, "pizca", "pizcas", "pinch", "pinches", "dash", "dashes", "chorrito", "punta")
        }
    }
}

/** An amount in a metric unit, possibly a range ("2–3"). */
@Serializable
data class Quantity(val amount: Double?, val unit: MetricUnit, val amountMax: Double? = null) {
    fun times(factor: Double) = copy(amount = amount?.times(factor), amountMax = amountMax?.times(factor))
}

object Convert {
    fun fahrenheitToCelsius(f: Double) = (f - 32.0) * 5.0 / 9.0
    fun celsiusToFahrenheit(c: Double) = c * 9.0 / 5.0 + 32.0
    fun inchesToCm(inches: Double) = inches * 2.54

    private val fahrenheitRegex = Regex("""(\d{2,3})\s*(?:°|º|degrees\s+|grados\s+)?\s*F\b(?!\s*\()""", RegexOption.IGNORE_CASE)

    /** "350°F" → "175 °C (350 °F)", rounded to 5 °C like oven dials. Leaves text with no °F alone. */
    fun fahrenheitInText(text: String): String = fahrenheitRegex.replace(text) { m ->
        val f = m.groupValues[1].toInt()
        if (f < 90 || f > 600) return@replace m.value
        val c = (Math.round(fahrenheitToCelsius(f.toDouble()) / 5.0) * 5).toInt()
        "$c °C ($f °F)"
    }

    /** UK gas marks and their usual oven temperature in °C. */
    val gasMarks: List<Pair<String, Int>> = listOf(
        "¼" to 110, "½" to 120, "1" to 140, "2" to 150, "3" to 160, "4" to 180,
        "5" to 190, "6" to 200, "7" to 220, "8" to 230, "9" to 240,
    )

    fun gasMarkFor(celsius: Double): String? =
        gasMarks.minByOrNull { abs(it.second - celsius) }?.takeIf { abs(it.second - celsius) <= 10 }?.first

    /**
     * Converts a source amount to metric. Volumes become grams only when [density] (g/ml) is
     * known and [preferMass] says the ingredient is better weighed (flour, sugar…).
     */
    fun toMetric(
        amount: Double,
        unit: SourceUnit,
        system: VolumeSystem = VolumeSystem.US,
        density: Double? = null,
        preferMass: Boolean = false,
    ): Pair<Double, MetricUnit> {
        val metric = amount * unit.metricFactor(system)
        return when (unit.kind) {
            SourceUnit.Kind.MASS -> metric to MetricUnit.G
            SourceUnit.Kind.PINCH -> amount to MetricUnit.PINCH
            SourceUnit.Kind.VOLUME ->
                if (density != null && preferMass) metric * density to MetricUnit.G else metric to MetricUnit.ML
        }
    }

    /** Small volumes expressed back in spoons, as a hint ("≈ 1 tbsp"). Null when it is not close. */
    fun spoonHint(ml: Double, system: VolumeSystem = VolumeSystem.US): SpoonHint? {
        if (ml <= 0) return null
        val tbsp = ml / system.tablespoonMl
        val tsp = ml / 5.0
        val cup = ml / system.cupMl
        fun near(x: Double): Double? {
            val quarter = (x * 4).roundToLong() / 4.0
            return quarter.takeIf { it > 0 && abs(x - it) <= 0.08 * maxOf(1.0, it) }
        }
        return when {
            ml >= system.cupMl / 4 - 1 -> near(cup)?.let { SpoonHint(it, SourceUnit.CUP) }
            ml >= system.tablespoonMl - 0.5 -> near(tbsp)?.let { SpoonHint(it, SourceUnit.TABLESPOON) }
            else -> near(tsp)?.let { SpoonHint(it, SourceUnit.TEASPOON) }
        }
    }

    data class SpoonHint(val count: Double, val unit: SourceUnit)
}

/** Number formatting shared by every screen: no "37.4 g" noise where it does not help. */
object Amounts {
    /** Rounds grams the way a kitchen scale reads: 0.1 below 10 g, 1 g above. */
    fun roundGrams(g: Double): Double = when {
        g < 10 -> (g * 10).roundToLong() / 10.0
        else -> g.roundToLong().toDouble()
    }

    fun roundMl(ml: Double): Double = when {
        ml < 10 -> (ml * 2).roundToLong() / 2.0
        else -> ml.roundToLong().toDouble()
    }

    /** Pieces: whole numbers, or halves when it really is a half. */
    fun roundPieces(n: Double): Double {
        val half = (n * 2).roundToLong() / 2.0
        return if (half == 0.0) 0.5 else half
    }

    /**
     * Formats a number with at most [decimals] decimals, trimming zeros, using [decimalSeparator].
     * Halves, quarters and thirds of pieces are shown as fractions.
     */
    fun number(value: Double, decimals: Int = 2, decimalSeparator: Char = '.'): String {
        val factor = Math.pow(10.0, decimals.toDouble())
        val rounded = (value * factor).roundToLong() / factor
        if (rounded == floor(rounded)) return rounded.toLong().toString()
        val text = "%.${decimals}f".format(java.util.Locale.ROOT, rounded).trimEnd('0').trimEnd('.')
        return text.replace('.', decimalSeparator)
    }

    fun fraction(value: Double): String {
        val whole = floor(value).toLong()
        val rest = value - whole
        val frac = when {
            abs(rest) < 0.04 -> ""
            abs(rest - 0.25) < 0.04 -> "¼"
            abs(rest - 1.0 / 3) < 0.04 -> "⅓"
            abs(rest - 0.5) < 0.04 -> "½"
            abs(rest - 2.0 / 3) < 0.04 -> "⅔"
            abs(rest - 0.75) < 0.04 -> "¾"
            rest > 0.96 -> return (whole + 1).toString()
            else -> return number(value, 2)
        }
        return when {
            whole == 0L && frac.isNotEmpty() -> frac
            frac.isEmpty() -> whole.toString()
            else -> "$whole$frac"
        }
    }

    /**
     * A metric quantity as text, without the unit label for PINCH/TO_TASTE (the UI localizes those).
     * Grams ≥ 1000 become kg and millilitres ≥ 1000 become l.
     */
    fun format(amount: Double, unit: MetricUnit, decimalSeparator: Char = '.'): Pair<String, String> = when (unit) {
        MetricUnit.G -> if (amount >= 1000) number(amount / 1000, 2, decimalSeparator) to "kg"
            else number(roundGrams(amount), 1, decimalSeparator) to "g"
        MetricUnit.ML -> if (amount >= 1000) number(amount / 1000, 2, decimalSeparator) to "l"
            else number(roundMl(amount), 1, decimalSeparator) to "ml"
        MetricUnit.PIECE -> fraction(amount) to ""
        MetricUnit.PINCH -> fraction(amount) to ""
        MetricUnit.TO_TASTE -> "" to ""
    }
}
