package dev.martinvergara.recetas.core

import dev.martinvergara.recetas.core.dough.DoughCalculator
import dev.martinvergara.recetas.core.dough.DoughParams
import dev.martinvergara.recetas.core.dough.DoughStyle
import dev.martinvergara.recetas.core.dough.FlourPart
import dev.martinvergara.recetas.core.dough.LineKind
import dev.martinvergara.recetas.core.dough.PrefermentType
import dev.martinvergara.recetas.core.dough.Schedule
import dev.martinvergara.recetas.core.dough.SizeMode
import dev.martinvergara.recetas.core.dough.StageKind
import dev.martinvergara.recetas.core.dough.YeastType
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
}
