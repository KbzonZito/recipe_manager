package dev.martinvergara.recetas.core.dough

import dev.martinvergara.recetas.core.units.Convert
import dev.martinvergara.recetas.core.units.SourceUnit
import kotlin.math.abs
import kotlin.math.roundToLong

enum class DoughStepKind { PREFERMENT, DISSOLVE, MIX, MIX_ALL, KNEAD, REST, DIVIDE, COLD, TEMPER, FINAL_REST }

/** One step of making a dough: what goes in ([lines]) and how long it takes. The UI writes the text. */
data class DoughStep(val kind: DoughStepKind, val lines: List<Line> = emptyList(), val hours: Double = 0.0)

object DoughSteps {
    fun of(p: DoughParams, r: DoughResult): List<DoughStep> {
        val mix = r.finalMix
        fun pick(vararg kinds: LineKind) = mix.filter { it.kind in kinds }
        val leavened = mix.any { it.kind == LineKind.YEAST || it.kind == LineKind.PREFERMENT }
        val (first, second) = Schedule.roomSplit(p)
        return buildList {
            r.preferment?.let { pf ->
                add(
                    DoughStep(
                        DoughStepKind.PREFERMENT,
                        listOf(Line(LineKind.FLOUR, pf.flour), Line(LineKind.LIQUID, pf.water), Line(LineKind.YEAST, pf.yeast)).filter { it.grams > 0 },
                        p.prefermentHours,
                    ),
                )
            }
            if (leavened) {
                add(DoughStep(DoughStepKind.DISSOLVE, pick(LineKind.LIQUID, LineKind.YEAST, LineKind.PREFERMENT)))
                add(DoughStep(DoughStepKind.MIX, pick(LineKind.FLOUR, LineKind.FAT)))
                add(DoughStep(DoughStepKind.KNEAD, pick(LineKind.SUGAR, LineKind.SALT, LineKind.MALT)))
            } else {
                add(DoughStep(DoughStepKind.MIX_ALL, mix))
                add(DoughStep(DoughStepKind.KNEAD))
            }
            if (!leavened) {
                if (p.roomHours > 0) add(DoughStep(DoughStepKind.REST, hours = p.roomHours))
                add(DoughStep(DoughStepKind.DIVIDE))
            } else {
                if (first > 0) add(DoughStep(DoughStepKind.REST, hours = first))
                add(DoughStep(DoughStepKind.DIVIDE))
                if (p.coldHours > 0) {
                    add(DoughStep(DoughStepKind.COLD, hours = p.coldHours))
                    if (second > 0) add(DoughStep(DoughStepKind.TEMPER, hours = second))
                } else if (second > 0) add(DoughStep(DoughStepKind.FINAL_REST, hours = second))
            }
        }
    }
}

/** Spoons for the few ingredients that are hard to weigh; the grams always rule. */
object DoughSpoons {
    /** Grams in a level 5 ml teaspoon; null when spoons make no sense for it (flour, water, fresh yeast…). */
    private fun gramsPerTeaspoon(kind: LineKind, p: DoughParams): Double? = when (kind) {
        LineKind.SALT -> 6.0
        LineKind.SUGAR -> 4.2
        LineKind.FAT -> if (p.fatType == FatType.OLIVE_OIL || p.fatType == FatType.OIL) 4.5 else null
        LineKind.YEAST -> if (p.yeastType == YeastType.ACTIVE_DRY || p.yeastType == YeastType.INSTANT) 3.1 else null
        else -> null
    }

    /** Rounded to quarters; null when that would be more than 15 % off. */
    fun hint(line: Line, p: DoughParams): Convert.SpoonHint? {
        val teaspoons = line.grams / (gramsPerTeaspoon(line.kind, p) ?: return null)
        val big = teaspoons >= 2.9
        val exact = if (big) teaspoons / 3 else teaspoons
        val rounded = (exact * 4).roundToLong() / 4.0
        if (rounded <= 0 || abs(rounded - exact) > exact * 0.15) return null
        return Convert.SpoonHint(rounded, if (big) SourceUnit.TABLESPOON else SourceUnit.TEASPOON)
    }
}
