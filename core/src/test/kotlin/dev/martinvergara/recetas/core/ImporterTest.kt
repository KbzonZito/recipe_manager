package dev.martinvergara.recetas.core

import dev.martinvergara.recetas.core.importer.ImportResult
import dev.martinvergara.recetas.core.importer.PageBytes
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
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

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

    @Test fun oldPagesKeepTheirAccents() {
        val page = "<html><head><meta charset=\"iso-8859-1\"></head>Piña, azúcar y limón</html>"
        assertEquals(page, PageBytes.decode(page.toByteArray(Charsets.ISO_8859_1)))
        assertEquals("ñandú", PageBytes.decode("ñandú".toByteArray(Charsets.ISO_8859_1)))
        assertEquals(page, PageBytes.decode(page.toByteArray(Charsets.UTF_8)))
    }

    /** Pages of real sites, downloaded by scripts/dev/check-sites.sh; they are not ours to keep in the repo. */
    @Test fun realSites() {
        val folder = System.getenv("RECIPE_PAGES")?.let(::File)
        assumeTrue(folder != null)
        val report = folder!!.listFiles { f -> f.extension == "html" }!!.sorted().map { f ->
            val url = File(folder, f.nameWithoutExtension + ".url").readText().trim()
            val r = RecipeImporter.fromHtml(PageBytes.decode(f.readBytes()), url)
            if (r == null) "SIN DATOS\t$url" else with(r.recipe) {
                "${if (title.isNotBlank() && ingredients.size >= 3 && steps.isNotEmpty()) "OK" else "INCOMPLETA"}\t$url\t$title | ${ingredients.size} ingr, ${steps.size} pasos, ${imageUrls.size} fotos\n" +
                    ingredients.joinToString("\n") { "      ${it.original}  ->  ${it.amount ?: ""} ${it.unit} ${it.name}${if (it.note.isNotBlank()) " (${it.note})" else ""}" }
            }
        }
        File(folder, "report.txt").writeText(report.joinToString("\n"))
    }

    /** Blogs whose data has no steps, or no data at all, but write them under a heading. */
    @Test fun stepsFromTheHeadings() {
        val page = """<html><head>%s</head><body><h1>Berenjena rebozada</h1><h2>Ingredientes</h2><p>Para 4</p><ul><li>1 berenjena</li><li>3 huevos</li><li>Pan rallado</li></ul>
            <h2>Cómo hacer berenjena rebozada</h2><p>Ver video</p><p>1. Corta la berenjena en rodajas finas.</p><p>2. Pásalas por huevo y pan rallado, y fríelas.</p><h2>Más recetas</h2><ul><li>Otra</li><li>Otra más</li></ul></body></html>"""
        val data = """<script type="application/ld+json">{"@type":"Recipe","name":"Berenjena","recipeIngredient":["1 berenjena","3 huevos","Pan rallado"]}</script>"""
        for (head in listOf(data, "")) {
            val r = RecipeImporter.fromHtml(page.format(head), "https://ejemplo.cl/x")!!.recipe
            assertEquals(listOf("berenjena", "huevos", "Pan rallado"), r.ingredients.map { it.name })
            assertEquals(listOf("Corta la berenjena en rodajas finas.", "Pásalas por huevo y pan rallado, y fríelas."), r.steps.map { it.text })
        }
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
