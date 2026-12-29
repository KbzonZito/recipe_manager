package dev.martinvergara.recetas.core

import dev.martinvergara.recetas.core.parse.IngredientLine
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.core.units.VolumeSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParserTest {
    private fun p(s: String, system: VolumeSystem = VolumeSystem.US) = IngredientParser.parse(s, system)

    @Test fun metricGrams() {
        val r = p("200 g harina 00")
        assertEquals(200.0, r.amount!!, 0.001)
        assertEquals(MetricUnit.G, r.unit)
        assertEquals("harina 00", r.name)
        assertFalse(r.converted)
        assertEquals("flour", r.catalogId)
    }

    @Test fun attachedUnit() {
        val r = p("500g de harina")
        assertEquals(500.0, r.amount!!, 0.001)
        assertEquals(MetricUnit.G, r.unit)
        assertEquals("harina", r.name)
    }

    @Test fun kilosAndLitres() {
        assertEquals(1500.0, p("1,5 kg de papas").amount!!, 0.001)
        val l = p("1 l leche")
        assertEquals(1000.0, l.amount!!, 0.001)
        assertEquals(MetricUnit.ML, l.unit)
    }

    @Test fun spoonsOfOilStayMillilitres() {
        val r = p("2 cdas de aceite de oliva")
        assertEquals(30.0, r.amount!!, 0.001)
        assertEquals(MetricUnit.ML, r.unit)
        assertEquals("aceite de oliva", r.name)
        assertTrue(r.converted)
    }

    @Test fun cupsOfFlourBecomeGrams() {
        val r = p("1 1/2 cups all-purpose flour")
        assertEquals(MetricUnit.G, r.unit)
        // 360 ml × 0.507 g/ml
        assertEquals(182.5, r.amount!!, 1.0)
        assertEquals("all-purpose flour", r.name)
    }

    @Test fun metricInParenthesesWins() {
        val r = p("1 cup (120 g) flour, sifted")
        assertEquals(120.0, r.amount!!, 0.001)
        assertEquals(MetricUnit.G, r.unit)
        assertEquals("flour", r.name)
        assertEquals("sifted", r.note)
    }

    @Test fun unicodeFractionsAndTeaspoons() {
        val r = p("½ cucharadita de sal")
        assertEquals(MetricUnit.G, r.unit)
        assertEquals(2.5 * 1.22, r.amount!!, 0.01)
        assertEquals(1.5, IngredientParser.parseNumber("1½")!!, 0.001)
        assertEquals(0.75, IngredientParser.parseNumber("3/4")!!, 0.001)
    }

    @Test fun pieces() {
        val r = p("3 huevos")
        assertEquals(3.0, r.amount!!, 0.001)
        assertEquals(MetricUnit.PIECE, r.unit)
        assertEquals("huevos", r.name)
        assertEquals("egg", r.catalogId)
    }

    @Test fun ranges() {
        val r = p("2-3 dientes de ajo, picados")
        assertEquals(2.0, r.amount!!, 0.001)
        assertEquals(3.0, r.amountMax!!, 0.001)
        assertEquals("dientes de ajo", r.name)
        assertEquals("picados", r.note)
        val en = p("2 to 3 tbsp olive oil")
        assertEquals(30.0, en.amount!!, 0.001)
        assertEquals(45.0, en.amountMax!!, 0.001)
    }

    @Test fun toTaste() {
        val r = p("Sal a gusto")
        assertEquals(MetricUnit.TO_TASTE, r.unit)
        assertNull(r.amount)
        assertEquals("Sal", r.name)
        assertEquals(MetricUnit.TO_TASTE, p("pimienta").unit)
    }

    @Test fun pinch() {
        val r = p("a pinch of salt")
        assertEquals(MetricUnit.PINCH, r.unit)
        assertEquals(1.0, r.amount!!, 0.001)
        assertEquals("salt", r.name)
        assertEquals(MetricUnit.PINCH, p("una pizca de nuez moscada").unit)
    }

    @Test fun ounces() {
        val r = p("8 oz mozzarella, shredded")
        assertEquals(226.8, r.amount!!, 0.1)
        assertEquals(MetricUnit.G, r.unit)
        assertTrue(r.converted)
    }

    @Test fun australianTablespoon() {
        assertEquals(20.0, p("1 tbsp olive oil", VolumeSystem.AUSTRALIA).amount!!, 0.001)
    }

    @Test fun wordsStartingWithUnitLetters() {
        assertEquals(MetricUnit.PIECE, p("2 tomates").unit)
        assertEquals("latas de tomate", p("2 latas de tomate").name)
        assertEquals(MetricUnit.PIECE, p("1 cebolla").unit)
    }

    @Test fun mediaTaza() {
        val r = p("media taza de leche")
        assertEquals(120.0, r.amount!!, 0.001)
        assertEquals(MetricUnit.ML, r.unit)
    }

    @Test fun sections() {
        val lines = IngredientParser.parseText("Masa:\n500 g harina\n# Salsa\n400 g tomate triturado")
        assertEquals(IngredientLine.Section("Masa"), lines[0])
        assertEquals(IngredientLine.Section("Salsa"), lines[2])
        assertTrue(lines[3] is IngredientLine.Item)
    }

    @Test fun bullets() {
        assertEquals("azúcar", p("- 100 g azúcar").name)
        assertEquals(100.0, p("• 100 g azúcar").amount!!, 0.001)
    }

    /** Lines as real sites write them. */
    @Test fun linesFromRealSites() {
        fun p(line: String) = IngredientParser.parse(line)
        p("180 g / 6 oz fettuccine").let { assertEquals(180.0, it.amount!!, 0.0); assertEquals("fettuccine", it.name) }
        p("1 cup / 250 ml tomato passata ((Note 2))").let { assertEquals(250.0, it.amount!!, 0.0); assertEquals("tomato passata", it.name); assertEquals("Note 2", it.note) }
        p("150 - 180 g / 5 - 6 oz prawns (, peeled)").let { assertEquals(180.0, it.amountMax!!, 0.0); assertEquals("prawns", it.name); assertEquals("peeled", it.note) }
        p("2 anchovies (, whole (or 1/2 tsp paste))").let { assertEquals("anchovies", it.name); assertEquals("whole (or 1/2 tsp paste)", it.note) }
        p("2 x 400g cans chopped tomatoes").let { assertEquals(2.0, it.amount!!, 0.0); assertEquals("400g cans chopped tomatoes", it.name) }
        p("8count Mandarina").let { assertEquals(8.0, it.amount!!, 0.0); assertEquals("Mandarina", it.name) }
        p("8 cucharadas soperas de aceite de oliva").let { assertEquals(120.0, it.amount!!, 0.0); assertEquals("aceite de oliva", it.name) }
        p("1 cucharada postre de perejil fresco").let { assertEquals(10.0, it.amount!!, 0.0); assertEquals("perejil fresco", it.name) }
        p("1 tsp+ chilli flakes").let { assertEquals("chilli flakes", it.name) }
        p("2 cucharadas de café").let { assertEquals("café", it.name) }
    }
}
