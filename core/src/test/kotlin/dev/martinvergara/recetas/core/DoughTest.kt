package dev.martinvergara.recetas.core

import dev.martinvergara.recetas.core.dough.DoughCalculator
import dev.martinvergara.recetas.core.dough.DoughParams
import dev.martinvergara.recetas.core.dough.DoughSpoons
import dev.martinvergara.recetas.core.dough.DoughStepKind
import dev.martinvergara.recetas.core.dough.DoughSteps
import dev.martinvergara.recetas.core.dough.DoughStyle
import dev.martinvergara.recetas.core.dough.FlourPart
import dev.martinvergara.recetas.core.dough.LineKind
import dev.martinvergara.recetas.core.dough.PrefermentType
import dev.martinvergara.recetas.core.dough.Schedule
import dev.martinvergara.recetas.core.dough.SizeMode
import dev.martinvergara.recetas.core.dough.StageKind
import dev.martinvergara.recetas.core.dough.YeastType
import dev.martinvergara.recetas.core.dough.backToBase
import dev.martinvergara.recetas.core.dough.readyIn
import dev.martinvergara.recetas.core.dough.needsAdvanced
import dev.martinvergara.recetas.core.dough.withCurrentYeast
import dev.martinvergara.recetas.core.dough.withGlutenFree
import dev.martinvergara.recetas.core.dough.withYeast
import dev.martinvergara.recetas.core.units.SourceUnit
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class DoughTest {
    @Test fun neapolitanManualYeast() {
        val p = DoughStyle.NEAPOLITAN.defaults().copy(autoYeast = false, yeastPercent = 0.2)
        val r = DoughCalculator.calculate(p)
        assertEquals(1000.0, r.totalDough, 0.001)
        // 1000 / (1 + 0.62 + 0.028 + 0.002)
        assertEquals(606.06, r.flour, 0.01)
        val water = r.totals.first { it.kind == LineKind.LIQUID }.grams
        assertEquals(375.76, water, 0.01)
        assertEquals(1000.0, r.totals.sumOf { it.grams }, 0.001)
    }

    @Test fun wasteAddsDough() {
        val p = DoughStyle.NEAPOLITAN.defaults().copy(autoYeast = false, yeastPercent = 0.2, wastePercent = 2.0)
        assertEquals(1020.0, DoughCalculator.calculate(p).totals.sumOf { it.grams }, 0.001)
    }

    @Test fun roundPizzaByDiameter() {
        val p = DoughParams(sizeMode = SizeMode.ROUND, count = 2, diameterCm = 30.0, thickness = 0.33)
        assertEquals(PI * 225 * 0.33, DoughCalculator.pieceWeight(p), 0.001)
    }

    @Test fun yeastModelReferencePoints() {
        assertEquals(2.0, DoughCalculator.freshYeastPercent(2.0, 24.0, 0.0, 4.0), 0.01)
        val day = DoughCalculator.freshYeastPercent(24.0, 20.0, 0.0, 4.0)
        assertTrue("24 h at 20 °C should be ~0.1–0.2 % fresh, was $day", day in 0.1..0.2)
        // Longer and colder always needs less yeast
        assertTrue(DoughCalculator.freshYeastPercent(48.0, 20.0, 0.0, 4.0) < day)
        assertTrue(DoughCalculator.freshYeastPercent(3.0, 22.0, 48.0, 4.0) < DoughCalculator.freshYeastPercent(3.0, 22.0, 0.0, 4.0))
    }

    /** The hours model must land on the reference (0.4 % active dry) for any dough that rests 2–4 days cold. */
    @Test fun coldYeastMatchesTheReference() {
        listOf(48.0, 72.0, 96.0).forEach { cold ->
            val dry = DoughCalculator.freshYeastPercent(4.0, 21.0, cold, 4.0) * YeastType.ACTIVE_DRY.perFresh
            assertEquals("$cold h", 0.4, dry, 0.03)
        }
        // A warmer fridge ferments more, so it needs less
        assertTrue(DoughCalculator.freshYeastPercent(4.0, 21.0, 72.0, 8.0) < DoughCalculator.freshYeastPercent(4.0, 21.0, 72.0, 4.0))
    }

    /** Two 12" pizzas on doughguy.co: 270 g a ball, 320 g flour, 198 water, 1.3 yeast, 8 salt, 6 sugar, 11 oil. */
    @Test fun twoTwelveInchPizzas() {
        val p = pizza.copy(count = 2, diameterCm = 30.48)
        val table = mapOf(LineKind.FLOUR to 320.0, LineKind.LIQUID to 198.0, LineKind.SALT to 8.0, LineKind.SUGAR to 6.0, LineKind.FAT to 11.0)
        assertEquals(270.0, DoughCalculator.pieceWeight(p), 0.5)
        // Their table adds up to 1 % more than the balls it announces; ours does not
        table.forEach { (kind, g) -> assertEquals("$kind", g, grams(p, kind), maxOf(0.6, g * 0.011)) }
        assertEquals(1.3, grams(p, LineKind.YEAST), 0.05)
        assertEquals(1.3, grams(p.copy(autoYeast = true), LineKind.YEAST), 0.05)
        // The Neapolitan rests the same way, so it takes the same yeast
        assertEquals(0.4, DoughCalculator.yeastPercent(DoughStyle.NEAPOLITAN.defaults()), 0.0)
    }

    @Test fun oldDoughsGetTodaysYeast() {
        val old = DoughParams(style = DoughStyle.NEAPOLITAN, count = 2, ballWeight = 270.0, yeastType = YeastType.ACTIVE_DRY)
        assertEquals(0.6, grams(old, LineKind.YEAST), 0.1)
        assertEquals(1.3, grams(old.withCurrentYeast(), LineKind.YEAST), 0.05)
        assertEquals(2, old.withCurrentYeast().count)
        val typed = old.copy(autoYeast = false, yeastPercent = 0.7)
        assertEquals(0.7, DoughCalculator.yeastPercent(typed.withCurrentYeast()), 0.0)
    }

    @Test fun yeastTypes() {
        val fresh = DoughStyle.BREAD.defaults().copy(yeastType = YeastType.FRESH)
        val instant = fresh.copy(yeastType = YeastType.INSTANT)
        assertEquals(DoughCalculator.yeastPercent(fresh) / 3, DoughCalculator.yeastPercent(instant), 0.0001)
    }

    @Test fun flourBlend() {
        val p = DoughParams(sizeMode = SizeMode.TOTAL, totalWeight = 1000.0, hydration = 70.0, salt = 2.0, autoYeast = false,
            yeastPercent = 0.0, yeastType = YeastType.NONE, flours = listOf(FlourPart("00", 80.0), FlourPart("integral", 20.0)))
        val r = DoughCalculator.calculate(p)
        val flours = r.totals.filter { it.kind == LineKind.FLOUR }
        assertEquals(2, flours.size)
        assertEquals(r.flour * 0.8, flours[0].grams, 0.001)
    }

    @Test fun poolishSplitsFlourAndWater() {
        val p = DoughStyle.NEAPOLITAN.defaults().copy(preferment = PrefermentType.POOLISH, prefermentFlour = 30.0, prefermentHydration = 100.0)
        val r = DoughCalculator.calculate(p)
        val pref = assertNotNullPref(r.preferment)
        assertEquals(r.flour * 0.3, pref.flour, 0.001)
        assertEquals(pref.flour, pref.water, 0.001)
        val finalFlour = r.finalMix.filter { it.kind == LineKind.FLOUR }.sumOf { it.grams }
        assertEquals(r.flour - pref.flour, finalFlour, 0.001)
        assertTrue(r.finalMix.any { it.kind == LineKind.PREFERMENT })
    }

    private fun assertNotNullPref(p: dev.martinvergara.recetas.core.dough.PrefermentResult?) = p.also { assertNotNull(it) }!!

    @Test fun sourdoughHasNoYeast() {
        val r = DoughCalculator.calculate(DoughStyle.SOURDOUGH_BREAD.defaults())
        assertTrue(r.totals.none { it.kind == LineKind.YEAST })
        assertEquals(PrefermentType.LEVAIN, r.preferment?.type)
    }

    @Test fun waterTemperature() {
        val p = DoughParams(desiredDoughTempC = 24.0, flourTempC = 20.0, roomTempC = 22.0, frictionC = 4.0)
        assertEquals(26.0, DoughCalculator.waterTemp(p), 0.001)
        val pref = p.copy(preferment = PrefermentType.POOLISH)
        assertEquals(24.0 * 4 - (20 + 22 + 4 + 22), DoughCalculator.waterTemp(pref), 0.001)
    }

    @Test fun pastaCountsEggs() {
        val r = DoughCalculator.calculate(DoughStyle.FRESH_PASTA.defaults())
        assertNull(r.waterTempC)
        // 4 portions of ~100 g flour → ~4 eggs
        assertEquals(4.0, r.eggs!!, 0.2)
    }

    @Test fun scheduleBackwards() {
        val p = DoughStyle.NEW_YORK.defaults()
        val bake = 1_000_000_000_000L
        val stages = Schedule.plan(p, bake)
        assertEquals(StageKind.MIX, stages.first().kind)
        assertEquals(bake - (51 * 3_600_000L), stages.first().atMillis)
        assertEquals(StageKind.BAKE, stages.last().kind)
        assertTrue(stages.zipWithNext().all { (a, b) -> a.atMillis <= b.atMillis })
    }

    @Test fun everyStyleCalculates() {
        DoughStyle.entries.forEach { style ->
            val r = DoughCalculator.calculate(style.defaults())
            assertTrue("$style", r.totalDough > 0 && r.flour > 0)
            assertEquals("$style", r.totalDough, r.totals.sumOf { it.grams }, 0.01)
        }
    }

    // --- Simple pizza dough: the table in PLAN.md ---

    private val pizza = DoughStyle.PIZZA.defaults()
    private fun grams(p: DoughParams, kind: LineKind) = DoughCalculator.calculate(p).totals.first { it.kind == kind }.grams

    @Test fun pizzaTable() {
        assertEquals(262.0, DoughCalculator.pieceWeight(pizza), 0.5)
        assertEquals(615.0, grams(pizza, LineKind.FLOUR), 0.5)
        assertEquals(381.0, grams(pizza, LineKind.LIQUID), 0.5)
        assertEquals(20.0, grams(pizza, LineKind.FAT), 0.5)
        assertEquals(15.0, grams(pizza, LineKind.SALT), 0.5)
        assertEquals(12.0, grams(pizza, LineKind.SUGAR), 0.5)
        assertEquals(2.5, grams(pizza, LineKind.YEAST), 0.05)
    }

    @Test fun pizzaBallWeights() {
        val table = mapOf(0 to listOf(155, 223, 303, 396), 1 to listOf(182, 262, 356, 465), 2 to listOf(237, 341, 464, 606))
        table.forEach { (level, weights) ->
            listOf(25.0, 30.0, 35.0, 40.0).forEachIndexed { i, cm ->
                val p = pizza.copy(diameterCm = cm, thickness = DoughStyle.PIZZA.thicknesses!![level])
                assertEquals("$cm cm, $level", weights[i].toDouble(), DoughCalculator.pieceWeight(p), 0.5)
            }
        }
    }

    @Test fun glutenFree() {
        val gf = pizza.withGlutenFree(true)
        assertEquals(80.0, gf.hydration, 0.0)
        assertEquals(1.17, DoughCalculator.pieceWeight(gf) / DoughCalculator.pieceWeight(pizza), 0.0001)
        val r = DoughCalculator.calculate(gf)
        assertEquals(r.totalDough, r.totals.sumOf { it.grams }, 0.01)
        assertEquals(pizza, gf.withGlutenFree(false))
    }

    @Test fun yeastKeepsItsStrength() {
        assertEquals(1.0, pizza.withYeast(YeastType.FRESH).yeastPercent, 0.0001)
        assertEquals(0.3333, pizza.withYeast(YeastType.INSTANT).yeastPercent, 0.001)
        assertEquals(0.4, pizza.withYeast(YeastType.FRESH).withYeast(YeastType.INSTANT).withYeast(YeastType.ACTIVE_DRY).yeastPercent, 0.0001)
    }

    @Test fun baseKeepsSizeAndCount() {
        val changed = pizza.copy(diameterCm = 40.0, count = 7, thickness = 0.482, hydration = 70.0, fat = 0.0, coldHours = 48.0)
        val base = changed.backToBase()
        assertEquals(pizza.copy(diameterCm = 40.0, count = 7, thickness = 0.482, coldHours = 48.0), base)
    }

    @Test fun soonerTakesItsOwnYeast() {
        val today = pizza.readyIn(0)
        assertEquals(0.0, today.coldHours, 0.0)
        assertTrue("same day ${today.yeastPercent}", today.yeastPercent in 0.3..0.45)
        assertTrue("next day ${pizza.readyIn(1).yeastPercent}", pizza.readyIn(1).yeastPercent in 0.42..0.5)
        // 2 to 4 days are the reference, however you get there
        (2..4).forEach { assertEquals(0.4, today.readyIn(it).yeastPercent, 0.002) }
        assertEquals(pizza.roomHours, today.readyIn(3).roomHours, 0.0)
        // Half the yeast stays half the yeast, and base goes back to this day's
        assertEquals(today.yeastPercent / 2, pizza.copy(yeastPercent = 0.2).readyIn(0).yeastPercent, 0.002)
        assertEquals(today, today.copy(fat = 0.0, yeastPercent = 2.0).backToBase())
        assertTrue(DoughSteps.of(today, DoughCalculator.calculate(today)).none { it.kind == DoughStepKind.COLD })
    }

    @Test fun removedIngredientsLeaveTheList() {
        val r = DoughCalculator.calculate(pizza.copy(fat = 0.0, sugar = 0.0))
        assertTrue(r.totals.none { it.kind == LineKind.FAT || it.kind == LineKind.SUGAR })
        assertEquals(r.totalDough, r.totals.sumOf { it.grams }, 0.01)
    }

    @Test fun spoons() {
        fun hint(kind: LineKind, p: DoughParams = pizza) = DoughSpoons.hint(DoughCalculator.calculate(p).totals.first { it.kind == kind }, p)
        assertEquals(1.5, hint(LineKind.FAT)!!.count, 0.0)
        assertEquals(SourceUnit.TABLESPOON, hint(LineKind.FAT)!!.unit)
        assertEquals(0.75, hint(LineKind.YEAST)!!.count, 0.0)
        assertEquals(SourceUnit.TEASPOON, hint(LineKind.YEAST)!!.unit)
        assertNull(hint(LineKind.FLOUR))
        assertNull(hint(LineKind.YEAST, pizza.withYeast(YeastType.FRESH)))
        // A pinch is not "¼ tsp"
        assertNull(hint(LineKind.YEAST, pizza.copy(count = 1, diameterCm = 20.0)))
    }

    @Test fun pizzaSteps() {
        val steps = DoughSteps.of(pizza, DoughCalculator.calculate(pizza))
        assertEquals(
            listOf(DoughStepKind.DISSOLVE, DoughStepKind.MIX, DoughStepKind.KNEAD, DoughStepKind.REST, DoughStepKind.DIVIDE, DoughStepKind.COLD, DoughStepKind.TEMPER),
            steps.map { it.kind },
        )
    }

    /** Whatever the dough, the steps use every gram once and take as long as the schedule says. */
    @Test fun stepsMatchFormulaAndSchedule() {
        DoughStyle.entries.map { it.defaults() }.plus(DoughStyle.NEAPOLITAN.defaults().copy(preferment = PrefermentType.POOLISH)).forEach { p ->
            val r = DoughCalculator.calculate(p)
            val steps = DoughSteps.of(p, r)
            val used = steps.filter { it.kind != DoughStepKind.PREFERMENT }.flatMap { it.lines }.sumOf { it.grams }
            assertEquals("${p.style}", r.finalMix.sumOf { it.grams }, used, 0.001)
            assertEquals("${p.style}", p.roomHours + p.coldHours, steps.filter { it.kind != DoughStepKind.PREFERMENT }.sumOf { it.hours }, 0.001)
        }
    }

    @Test fun advancedDoughsAreRecognized() {
        assertTrue(DoughStyle.entries.filter { !it.advancedOnly }.none { it.defaults().needsAdvanced })
        assertTrue(DoughStyle.NEAPOLITAN.defaults().copy(preferment = PrefermentType.POOLISH).needsAdvanced)
        assertTrue(pizza.copy(wastePercent = 2.0).needsAdvanced)
        assertTrue(DoughStyle.SOURDOUGH_BREAD.defaults().needsAdvanced)
    }

    /** Formulas saved by 0.1 (written and calculated with its code) must still give the same grams. */
    @Test fun formulasSavedBy01() {
        val rows = javaClass.getResource("/dough-v0.1.tsv")!!.readText().trim().lines()
        assertEquals(12, rows.size)
        rows.forEach { row ->
            val (json, expected) = row.split('\t')
            val r = DoughCalculator.calculate(Json { ignoreUnknownKeys = true }.decodeFromString<DoughParams>(json))
            assertEquals(json, expected, (r.totals + r.finalMix).joinToString(";") { "%.4f".format(java.util.Locale.ROOT, it.grams) })
        }
    }
}
