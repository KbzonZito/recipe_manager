package dev.martinvergara.recetas.core.dough

import dev.martinvergara.recetas.core.units.Amounts
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow

@Serializable
enum class YeastType(
    /** Grams of this yeast that do the work of 1 g of fresh yeast. */
    val perFresh: Double,
) {
    FRESH(1.0), ACTIVE_DRY(0.4), INSTANT(1.0 / 3), SOURDOUGH(0.0), NONE(0.0)
}

@Serializable
enum class PrefermentType { NONE, POOLISH, BIGA, LEVAIN }

/** How the amount of dough is decided. */
@Serializable
enum class SizeMode { BALLS, ROUND, RECTANGLE, TOTAL }

@Serializable
enum class LiquidType { WATER, MILK, EGG }

@Serializable
enum class FatType { OLIVE_OIL, OIL, BUTTER, LARD }

@Serializable
data class FlourPart(val name: String, val percent: Double)

/** Everything the calculator needs; saved as a formula. Percentages are of total flour. */
@Serializable
data class DoughParams(
    val style: DoughStyle = DoughStyle.NEAPOLITAN,
    val sizeMode: SizeMode = SizeMode.BALLS,
    val count: Int = 4,
    val ballWeight: Double = 250.0,
    val diameterCm: Double = 30.0,
    val widthCm: Double = 30.0,
    val lengthCm: Double = 40.0,
    /** Grams of dough per cm² of pizza/pan. */
    val thickness: Double = 0.33,
    val totalWeight: Double = 1000.0,
    val hydration: Double = 62.0,
    val liquid: LiquidType = LiquidType.WATER,
    val salt: Double = 2.8,
    val fat: Double = 0.0,
    val fatType: FatType = FatType.OLIVE_OIL,
    val sugar: Double = 0.0,
    val malt: Double = 0.0,
    val yeastType: YeastType = YeastType.FRESH,
    /** Yeast as % of flour, in [yeastType] units; used when [autoYeast] is off. */
    val yeastPercent: Double = 0.2,
    val autoYeast: Boolean = true,
    /**
     * How [autoYeast] counts the hours in the fridge. 1: as a slow room (up to 0.3; far too little yeast);
     * 2: matched to the 0.4 % dry yeast of a 2–4 day dough. Formulas saved before 0.4 have no field and keep 1,
     * so they weigh the same as when they were saved.
     */
    val yeastModel: Int = 1,
    /** Fine-tuning of the yeast estimate (1 = model, 0.5 = half the yeast…). */
    val yeastFactor: Double = 1.0,
    val roomHours: Double = 8.0,
    val roomTempC: Double = 21.0,
    val coldHours: Double = 0.0,
    val coldTempC: Double = 4.0,
    val preferment: PrefermentType = PrefermentType.NONE,
    /** % of the total flour that goes into the preferment. */
    val prefermentFlour: Double = 30.0,
    val prefermentHydration: Double = 100.0,
    val prefermentHours: Double = 14.0,
    val flours: List<FlourPart> = listOf(FlourPart("", 100.0)),
    val wastePercent: Double = 0.0,
    val desiredDoughTempC: Double = 24.0,
    val flourTempC: Double = 21.0,
    val frictionC: Double = 4.0,
    /** Gluten-free flour: pieces sized by area weigh [DoughCalculator.GLUTEN_FREE_WEIGHT] times more. */
    val glutenFree: Boolean = false,
)

data class Line(val kind: LineKind, val grams: Double, val label: String = "", val percent: Double? = null)

enum class LineKind { FLOUR, LIQUID, SALT, FAT, SUGAR, MALT, YEAST, PREFERMENT }

data class PrefermentResult(val type: PrefermentType, val flour: Double, val water: Double, val yeast: Double, val total: Double)

data class DoughResult(
    val totalDough: Double,
    val pieceWeight: Double,
    val pieces: Int,
    val flour: Double,
    /** Total formula, every ingredient once, preferment included. */
    val totals: List<Line>,
    val preferment: PrefermentResult?,
    /** What goes in the bowl on mixing day (preferment as one line). */
    val finalMix: List<Line>,
    /** Yeast % of flour actually used, in the chosen type. */
    val yeastPercent: Double,
    val waterTempC: Double?,
    /** Approximate eggs for egg pasta (50 g each). */
    val eggs: Double?,
    val totalPercent: Double,
)

object DoughCalculator {
    /**
     * Fresh yeast (% of flour) for a fermentation, estimated from the baker's rule that halving the
     * yeast takes noticeably more than double the time. Calibrated to two reference points: ~2 % fresh
     * for a 2 h straight dough at 24 °C, and ~0.15 % for 24 h near 20 °C (the low end of the AVPN
     * Neapolitan rule). Activity doubles every [DOUBLING_C] °C. It is an estimate: the UI says so and
     * offers [DoughParams.yeastFactor] to tune it to the user's kitchen.
     */
    fun freshYeastPercent(roomHours: Double, roomTempC: Double, coldHours: Double, coldTempC: Double, model: Int = 2): Double {
        val effective = roomHours * activity(roomTempC) + coldHours * if (model >= 2) coldActivity(coldTempC) else activity(coldTempC)
        if (effective <= 0) return 0.0
        return (A / effective.pow(P)).coerceIn(0.02, 4.0)
    }

    private const val A = 4.92
    private const val P = 1.3
    private const val REFERENCE_C = 24.0
    const val DOUBLING_C = 6.5

    fun activity(tempC: Double): Double = 2.0.pow((tempC - REFERENCE_C) / DOUBLING_C)

    /**
     * In the fridge yeast nearly stops, so a cold dough needs almost the yeast of its hours outside.
     * Set so that 4 h at 21 °C plus 72 h at 4 °C give 1 % fresh = 0.4 % active dry, the reference for 2–4 days.
     */
    fun coldActivity(tempC: Double): Double = (COLD_AT_4 * 2.0.pow((tempC - 4) / COLD_DOUBLING_C)).coerceAtMost(activity(tempC))

    private const val COLD_AT_4 = 0.0070
    private const val COLD_DOUBLING_C = 2.0

    /** A gluten-free base needs more dough for the same size. */
    const val GLUTEN_FREE_WEIGHT = 1.17

    /** Grams of dough for one piece, from the size mode. */
    fun pieceWeight(p: DoughParams): Double {
        val perCm2 = p.thickness * if (p.glutenFree) GLUTEN_FREE_WEIGHT else 1.0
        return when (p.sizeMode) {
            SizeMode.BALLS -> p.ballWeight
            SizeMode.ROUND -> PI * (p.diameterCm / 2).pow(2) * perCm2
            SizeMode.RECTANGLE -> p.widthCm * p.lengthCm * perCm2
            SizeMode.TOTAL -> p.totalWeight
        }
    }

    fun pieces(p: DoughParams): Int = if (p.sizeMode == SizeMode.TOTAL) 1 else max(1, p.count)

    fun yeastPercent(p: DoughParams): Double = when {
        p.yeastType == YeastType.NONE || p.yeastType == YeastType.SOURDOUGH -> 0.0
        p.autoYeast -> freshYeastPercent(p.roomHours, p.roomTempC, p.coldHours, p.coldTempC, p.yeastModel) * p.yeastType.perFresh * p.yeastFactor
        else -> p.yeastPercent
    }

    /**
     * Temperature of the water for the dough to come out of the mixer at the desired temperature:
     * water = DDT × n − (flour + room + friction [+ preferment]), n = 3, or 4 with a preferment.
     */
    fun waterTemp(p: DoughParams): Double {
        val hasPreferment = p.preferment != PrefermentType.NONE
        val n = if (hasPreferment) 4 else 3
        val known = p.flourTempC + p.roomTempC + p.frictionC + if (hasPreferment) p.roomTempC else 0.0
        return p.desiredDoughTempC * n - known
    }

    fun calculate(p: DoughParams): DoughResult {
        val pieces = pieces(p)
        val piece = pieceWeight(p)
        val total = piece * pieces
        val yeast = yeastPercent(p)
        val sumPercent = 100 + p.hydration + p.salt + p.fat + p.sugar + p.malt + yeast
        val flour = total * (1 + p.wastePercent / 100) / (sumPercent / 100)
        fun of(percent: Double) = flour * percent / 100

        val flourParts = normalizedFlours(p.flours).map { it to of(it.percent) }
        val water = of(p.hydration)
        val totals = buildList {
            flourParts.forEach { (part, g) -> add(Line(LineKind.FLOUR, g, part.name, part.percent)) }
            add(Line(LineKind.LIQUID, water, percent = p.hydration))
            if (p.salt > 0) add(Line(LineKind.SALT, of(p.salt), percent = p.salt))
            if (p.fat > 0) add(Line(LineKind.FAT, of(p.fat), percent = p.fat))
            if (p.sugar > 0) add(Line(LineKind.SUGAR, of(p.sugar), percent = p.sugar))
            if (p.malt > 0) add(Line(LineKind.MALT, of(p.malt), percent = p.malt))
            if (yeast > 0) add(Line(LineKind.YEAST, of(yeast), percent = yeast))
        }

        val prefType = if (p.yeastType == YeastType.SOURDOUGH) PrefermentType.LEVAIN else p.preferment
        val pref = if (prefType == PrefermentType.NONE) null else {
            val pfFlour = of(p.prefermentFlour.coerceIn(1.0, 100.0))
            val pfWater = (pfFlour * p.prefermentHydration / 100).coerceAtMost(water)
            // Poolish/biga carry a little yeast of their own, sized for their resting time at room temperature
            val pfYeast = if (prefType == PrefermentType.LEVAIN || p.yeastType == YeastType.NONE) 0.0 else
                pfFlour * freshYeastPercent(p.prefermentHours, p.roomTempC, 0.0, 0.0) * p.yeastType.perFresh * p.yeastFactor / 100
            PrefermentResult(prefType, pfFlour, pfWater, pfYeast, pfFlour + pfWater + pfYeast)
        }

        val finalMix = if (pref == null) totals else buildList {
            val remainingShare = (flour - pref.flour) / flour
            flourParts.forEach { (part, g) -> add(Line(LineKind.FLOUR, g * remainingShare, part.name)) }
            add(Line(LineKind.LIQUID, water - pref.water))
            if (p.salt > 0) add(Line(LineKind.SALT, of(p.salt)))
            if (p.fat > 0) add(Line(LineKind.FAT, of(p.fat)))
            if (p.sugar > 0) add(Line(LineKind.SUGAR, of(p.sugar)))
            if (p.malt > 0) add(Line(LineKind.MALT, of(p.malt)))
            // The prefermented flour already brings active yeast: the rest is yeasted for its own share
            if (yeast > 0) add(Line(LineKind.YEAST, of(yeast) * remainingShare))
            add(Line(LineKind.PREFERMENT, pref.total))
        }.filter { it.grams > 0.0001 || it.kind == LineKind.PREFERMENT }

        return DoughResult(
            totalDough = total,
            pieceWeight = piece,
            pieces = pieces,
            flour = flour,
            totals = totals,
            preferment = pref,
            finalMix = finalMix,
            yeastPercent = yeast,
            waterTempC = if (p.liquid == LiquidType.EGG) null else waterTemp(p),
            eggs = if (p.liquid == LiquidType.EGG) water / 50.0 else null,
            totalPercent = sumPercent,
        )
    }

    /** Flour parts scaled so they add up to 100 %; a single empty part means "flour". */
    fun normalizedFlours(parts: List<FlourPart>): List<FlourPart> {
        val valid = parts.filter { it.percent > 0 }
        val sum = valid.sumOf { it.percent }
        if (valid.isEmpty() || sum <= 0) return listOf(FlourPart("", 100.0))
        return valid.map { it.copy(percent = it.percent * 100 / sum) }
    }

    fun rounded(g: Double) = Amounts.roundGrams(g)
}

/** A step of the dough's timeline, counted back from when it goes in the oven. */
data class Stage(val kind: StageKind, val atMillis: Long)

enum class StageKind { PREFERMENT, MIX, BALL, FRIDGE, OUT_OF_FRIDGE, BAKE }

object Schedule {
    private const val HOUR = 3_600_000L

    /**
     * Hours at room temperature before and after the middle of the process: before and after the
     * fridge, or before and after dividing when there is no cold rest.
     */
    fun roomSplit(p: DoughParams): Pair<Double, Double> {
        val first = if (p.coldHours > 0) minOf(p.roomHours / 2, 2.0) else p.roomHours * 2 / 3
        return first to p.roomHours - first
    }

    fun plan(p: DoughParams, bakeAtMillis: Long): List<Stage> {
        val room = (p.roomHours * HOUR).toLong()
        val cold = (p.coldHours * HOUR).toLong()
        val mix = bakeAtMillis - room - cold
        return buildList {
            val hasPref = p.preferment != PrefermentType.NONE || p.yeastType == YeastType.SOURDOUGH
            if (hasPref) add(Stage(StageKind.PREFERMENT, mix - (p.prefermentHours * HOUR).toLong()))
            add(Stage(StageKind.MIX, mix))
            if (cold > 0) {
                // A short bulk at room temperature, then balls go to the fridge; the rest is tempering
                val bulk = (roomSplit(p).first * HOUR).toLong()
                add(Stage(StageKind.FRIDGE, mix + bulk))
                add(Stage(StageKind.OUT_OF_FRIDGE, bakeAtMillis - (room - bulk)))
            } else if (room > 0) {
                add(Stage(StageKind.BALL, mix + (roomSplit(p).first * HOUR).toLong()))
            }
            add(Stage(StageKind.BAKE, bakeAtMillis))
        }
    }
}
