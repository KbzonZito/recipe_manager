package dev.martinvergara.recetas.core

import dev.martinvergara.recetas.core.importer.ImportResult
import dev.martinvergara.recetas.core.importer.RecipeImporter
import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.scale.Pan
import dev.martinvergara.recetas.core.scale.Scaler
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.core.units.VolumeSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImporterTest {
    private val jsonLd = """
        <html><head><title>Ignored</title>
        <meta property="og:site_name" content="Cocina Test">
        <script type="application/ld+json">
        {"@context":"https://schema.org","@graph":[{"@type":"WebPage","name":"x"},
         {"@type":["Recipe"],"name":"Pizza Margherita &amp; albahaca","description":"Clásica",
          "image":[{"@type":"ImageObject","url":"https://example.com/p.jpg"}],
          "recipeYield":["4","4 pizzas"],"prepTime":"PT30M","cookTime":"PT10M","totalTime":"PT24H40M",
          "keywords":"pizza, italiana","recipeCategory":"Plato principal",
          "recipeIngredient":["Masa:","500 g harina 00","1 cup water","2 tsp salt","Salsa:","400 g tomate triturado"],
          "recipeInstructions":[{"@type":"HowToSection","name":"Masa","itemListElement":[
             {"@type":"HowToStep","text":"Mezclar y amasar 10 minutos."},{"@type":"HowToStep","text":"Reposar 24 horas."}]},
             {"@type":"HowToStep","text":"Hornear 8 min."}]}]}
        </script></head><body></body></html>
    """.trimIndent()

    @Test fun jsonLdGraphWithSections() {
        val r = RecipeImporter.fromHtml(jsonLd, "https://www.example.com/pizza")!!
        assertEquals(ImportResult.Method.JSON_LD, r.method)
        val recipe = r.recipe
        assertEquals("Pizza Margherita & albahaca", recipe.title)
        assertEquals("Cocina Test", recipe.sourceName)
        assertEquals(4.0, recipe.servings!!, 0.001)
        assertEquals(30, recipe.prepMinutes)
        assertEquals(10, recipe.cookMinutes)
        assertEquals(24 * 60, recipe.restMinutes)
        assertEquals(listOf("https://example.com/p.jpg"), recipe.imageUrls)
        assertEquals(4, recipe.ingredients.size)
        assertEquals("Masa", recipe.ingredients[0].section)
        assertEquals("Salsa", recipe.ingredients[3].section)
        val water = recipe.ingredients[1]
        assertEquals(240.0, water.amount!!, 0.001)
        assertEquals(MetricUnit.ML, water.unit)
        assertEquals(2, r.convertedLines.size)
        assertEquals(3, recipe.steps.size)
        assertEquals("Masa", recipe.steps[0].section)
        assertTrue(recipe.tags.contains("pizza"))
    }

    @Test fun microdata() {
        val html = """<div itemscope itemtype="https://schema.org/Recipe"><h1 itemprop="name">Pan</h1>
            <ul><li itemprop="recipeIngredient">500 g harina</li><li itemprop="recipeIngredient">10 g sal</li></ul>
            <div itemprop="recipeInstructions"><ol><li>Mezclar.</li><li>Hornear 40 min.</li></ol></div></div>"""
        val r = RecipeImporter.fromHtml(html, "https://pan.cl/x")!!
        assertEquals(ImportResult.Method.MICRODATA, r.method)
        assertEquals("Pan", r.recipe.title)
        assertEquals(2, r.recipe.ingredients.size)
        assertEquals(2, r.recipe.steps.size)
    }

    @Test fun noRecipe() {
        assertNull(RecipeImporter.fromHtml("<html><body>hola</body></html>", "https://a.com"))
    }

    @Test fun pastedText() {
        val text = "Panqueques\n\nIngredientes\n1 taza de harina\n2 huevos\n1 taza de leche\n\nPreparación\n1. Mezclar todo.\n2. Cocinar 1 minuto por lado."
        val r = RecipeImporter.fromText(text, VolumeSystem.METRIC)
        assertEquals("Panqueques", r.recipe.title)
        assertEquals(3, r.recipe.ingredients.size)
        assertEquals(250.0 * 0.507, r.recipe.ingredients[0].amount!!, 0.5)
        assertEquals("Mezclar todo.", r.recipe.steps[0].text)
    }

    @Test fun volumeSystemByDomain() {
        assertEquals(VolumeSystem.AUSTRALIA, RecipeImporter.volumeSystemFor("https://www.taste.com.au/x", VolumeSystem.METRIC))
        assertEquals(VolumeSystem.METRIC, RecipeImporter.volumeSystemFor("https://cocina.cl/x", VolumeSystem.METRIC))
    }

    @Test fun scaling() {
        val eggs = IngredientData(2.0, MetricUnit.PIECE, "huevos")
        assertEquals(3.0, Scaler.scale(eggs, 1.5).amount!!, 0.001)
        assertEquals(1.5, Scaler.scale(eggs, 0.75).amount!!, 0.001)
        val flour = IngredientData(500.0, MetricUnit.G, "harina")
        assertEquals(333.0, Scaler.scale(flour, 2.0 / 3).amount!!, 0.001)
        assertEquals(2.0, Scaler.byServings(2.0, 4.0), 0.001)
        assertEquals(1.5625, Scaler.byPan(Pan.Round(20.0), Pan.Round(25.0)), 0.0001)
        assertEquals(1.5, Scaler.byIngredient(eggs, 3.0), 0.001)
    }

    @Test fun shoppingMerge() {
        val a = listOf(Shopping.entry("Harina", 500.0, MetricUnit.G, "Pizza"))
        val b = listOf(Shopping.entry("harina 0000", 250.0, MetricUnit.G, "Pan"), Shopping.entry("Huevos", 2.0, MetricUnit.PIECE))
        val merged = Shopping.merge(a, b)
        assertEquals(2, merged.size)
        assertEquals(750.0, merged[0].amount!!, 0.001)
        assertEquals(listOf("Pizza", "Pan"), merged[0].recipes)
        assertTrue(Shopping.isStaple("sal fina"))
    }
}
