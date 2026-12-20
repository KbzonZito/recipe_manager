package dev.martinvergara.recetas.core

import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.core.units.Amounts
import dev.martinvergara.recetas.core.units.Catalog
import dev.martinvergara.recetas.core.units.Convert
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.core.units.SourceUnit
import dev.martinvergara.recetas.core.units.Aisle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnitsTest {
    @Test fun temperatures() {
        assertEquals(180.0, Convert.fahrenheitToCelsius(356.0), 0.01)
        assertEquals(212.0, Convert.celsiusToFahrenheit(100.0), 0.01)
        assertEquals("4", Convert.gasMarkFor(180.0))
        assertNull(Convert.gasMarkFor(300.0))
    }

    @Test fun toMetric() {
        assertEquals(240.0 to MetricUnit.ML, Convert.toMetric(1.0, SourceUnit.CUP))
        val (g, u) = Convert.toMetric(1.0, SourceUnit.CUP, density = 0.837, preferMass = true)
        assertEquals(MetricUnit.G, u)
        assertEquals(200.9, g, 0.1)
        assertEquals(453.6, Convert.toMetric(1.0, SourceUnit.POUND).first, 0.1)
    }

    @Test fun spoonHint() {
        assertEquals(Convert.SpoonHint(1.0, SourceUnit.TABLESPOON), Convert.spoonHint(15.0))
        assertEquals(Convert.SpoonHint(0.5, SourceUnit.TEASPOON), Convert.spoonHint(2.5))
        assertEquals(Convert.SpoonHint(0.5, SourceUnit.CUP), Convert.spoonHint(120.0))
    }

    @Test fun formatting() {
        assertEquals("1,25" to "kg", Amounts.format(1250.0, MetricUnit.G, ','))
        assertEquals("2.5" to "g", Amounts.format(2.46, MetricUnit.G))
        assertEquals("37" to "g", Amounts.format(37.4, MetricUnit.G))
        assertEquals("1½" to "", Amounts.format(1.5, MetricUnit.PIECE))
        assertEquals("¾", Amounts.fraction(0.75))
    }

    @Test fun catalog() {
        assertEquals("olive_oil", Catalog.match("aceite de oliva extra virgen")?.id)
        assertEquals("oil", Catalog.match("aceite")?.id)
        assertEquals("flour", Catalog.match("Harina 0000")?.id)
        assertEquals(Aisle.MEAT, Catalog.aisleFor("pechuga de pollo"))
        assertEquals(Aisle.PRODUCE, Catalog.aisleFor("Cilantro fresco"))
    }

    @Test fun durations() {
        val found = Durations.find("Hornear 10-12 minutos y reposar 2 h. Precalentar a 250 °C.")
        assertEquals(2, found.size)
        assertEquals(600L, found[0].seconds)
        assertEquals(720L, found[0].maxSeconds)
        assertEquals(7200L, found[1].seconds)
        assertEquals(5400L, Durations.find("Let rise for 1 hour and 30 minutes")[0].seconds)
        assertEquals(1800L, Durations.find("Cocinar media hora")[0].seconds)
        assertEquals(0, Durations.find("Usar 2 huevos a temperatura ambiente").size)
        assertEquals(5400L, Durations.iso8601("PT1H30M"))
        assertEquals(93600L, Durations.iso8601("P1DT2H"))
        assertEquals("1 h 30 min", Durations.format(5400))
        assertEquals("1:02:05", Durations.clock(3725))
    }

    @Test
    fun fahrenheitInSteps() {
        assertEquals("Preheat the oven to 175 °C (350 °F).", Convert.fahrenheitInText("Preheat the oven to 350°F."))
        assertEquals("Bake at 220 °C (425 °F) for 20 min", Convert.fahrenheitInText("Bake at 425 degrees F for 20 min"))
        assertEquals("Hornear a 180 °C", Convert.fahrenheitInText("Hornear a 180 °C"))
        assertEquals("Add 2 eggs for the batter", Convert.fahrenheitInText("Add 2 eggs for the batter"))
    }
}
