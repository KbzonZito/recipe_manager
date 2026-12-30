package dev.martinvergara.recetas.core

import dev.martinvergara.recetas.core.files.RecipeFiles
import dev.martinvergara.recetas.core.importer.PageText
import dev.martinvergara.recetas.core.importer.RecipeImporter
import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.model.RecipeData
import dev.martinvergara.recetas.core.model.StepData
import dev.martinvergara.recetas.core.plan.AtHome
import dev.martinvergara.recetas.core.plan.Candidate
import dev.martinvergara.recetas.core.plan.Dish
import dev.martinvergara.recetas.core.plan.Language
import dev.martinvergara.recetas.core.plan.Today
import dev.martinvergara.recetas.core.plan.Together
import dev.martinvergara.recetas.core.plan.Why
import dev.martinvergara.recetas.core.units.MetricUnit
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PlanTest {
    // --- Photos and dictation ---

    @Test fun pageLinesAreJoined() {
        val text = PageText.fromPages(listOf("12/28/26, l1:44 PM\nKuchen de manzana\nIngredientes\n• 200 g de harina\n• 100 g de mantequilla fría\nen cubos\n3 manzanas\n47", "Preparación\n1. Mezcla la harina con la mante-\nquilla hasta formar migas.\n2. Hornea 40 minutos a 180 °C\nhasta que esté dorado.\nhttps://ejemplo.cl/kuchen 1/1"))
        val r = RecipeImporter.fromText(text).recipe
        assertEquals("Kuchen de manzana", r.title)
        assertEquals(3, r.ingredients.size)
        assertTrue(r.ingredients[1].let { "${it.name} ${it.note}" }.contains("cubos"))
        assertEquals(listOf("Mezcla la harina con la mantequilla hasta formar migas.", "Hornea 40 minutos a 180 °C hasta que esté dorado."), r.steps.map { it.text })
    }

    @Test fun speechBecomesLines() {
        assertEquals(listOf("200 gramos de harina"), PageText.fromSpeech("doscientos gramos de harina"))
        assertEquals(listOf("1/2 taza de azúcar", "3 huevos"), PageText.fromSpeech("media taza de azúcar siguiente tres huevos"))
        assertEquals(listOf("Ingredientes"), PageText.fromSpeech("ingredientes"))
        assertEquals(listOf("A fuego lento, revolver"), PageText.fromSpeech("a fuego lento, revolver"))
        assertEquals(listOf("2 cups of flour"), PageText.fromSpeech("two cups of flour"))
    }

    // --- Files ---

    private val cake = RecipeData(
        "Queque: \"el\" de limón", "De la casa", 8.0, prepMinutes = 20, cookMinutes = 45, sourceUrl = "https://example.com/q",
        ingredients = listOf(IngredientData(200.0, MetricUnit.G, "harina"), IngredientData(3.0, MetricUnit.PIECE, "huevos"), IngredientData(50.0, MetricUnit.G, "azúcar flor", section = "Glaseado")),
        steps = listOf(StepData("Batir todo."), StepData("Hornear 45 minutos."), StepData("Bañar.", "Glaseado")), tags = listOf("dulce"), notes = "Mejor al otro día",
    )

    @Test fun ownFileComesBackTheSame() {
        val photo = byteArrayOf(1, 2, 3)
        val back = RecipeFiles.read("x.receta", RecipeFiles.write(cake, listOf(photo))).single()
        assertEquals(cake, back.result.recipe)
        assertArrayEquals(photo, back.photos.single())
    }

    @Test fun markdownComesBackTheSame() {
        val md = RecipeFiles.toMarkdown(cake, true) { "${it.amount!!.toInt()} ${if (it.unit == MetricUnit.G) "g " else ""}${it.name}" }
        val r = RecipeFiles.read("queque.md", md.toByteArray()).single().result.recipe
        assertEquals("Queque: 'el' de limón", r.title)
        assertEquals(cake.ingredients.map { listOf(it.amount, it.unit, it.name, it.section) }, r.ingredients.map { listOf(it.amount, it.unit, it.name, it.section) })
        assertEquals(cake.steps, r.steps)
        assertEquals(listOf(8.0, 20, 45, "https://example.com/q", "Mejor al otro día"), listOf(r.servings, r.prepMinutes, r.cookMinutes, r.sourceUrl, r.notes))
        assertTrue("dulce" in r.tags)
    }

    @Test fun cooklang() {
        val r = RecipeFiles.read("Crepes.cook", ">> servings: 4\n\nMix @flour{250%g} and @milk{500%ml} in a #bowl{}.\n\nRest ~{30%minutes}. Add @salt.".toByteArray()).single().result.recipe
        assertEquals("Crepes", r.title)
        assertEquals(4.0, r.servings!!, 0.0)
        assertEquals(listOf("flour", "milk", "salt"), r.ingredients.map { it.name })
        assertEquals(250.0, r.ingredients[0].amount!!, 0.0)
        assertEquals("Mix flour and milk in a bowl.", r.steps[0].text)
        assertEquals("Rest 30 minutes. Add salt.", r.steps[1].text)
    }

    @Test fun paprikaArchive() {
        val gz = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write("""{"name":"Pan","ingredients":"500 g flour\n2 tsp salt","directions":"Mix.\nBake 40 minutes.","servings":"6","prep_time":"15 min","photo_data":"AQID","categories":["Bread"]}""".toByteArray()) } }.toByteArray()
        val zip = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { it.putNextEntry(ZipEntry("Pan.paprikarecipe")); it.write(gz) } }.toByteArray()
        val f = RecipeFiles.read("x.paprikarecipes", zip).single()
        assertEquals("Pan", f.result.recipe.title)
        assertEquals(2, f.result.recipe.ingredients.size)
        assertEquals(15, f.result.recipe.prepMinutes)
        assertArrayEquals(byteArrayOf(1, 2, 3), f.photos.single())
    }

    @Test fun mealieJson() {
        val r = RecipeFiles.read("soup.json", """{"name":"Soup","recipeYield":"2 bowls","prepTime":"10 minutes","performTime":"PT1H","recipeIngredient":[{"quantity":2,"unit":{"name":"cup"},"food":{"name":"water"},"note":""},{"display":"1 onion"}],"recipeInstructions":[{"text":"Boil."}],"tags":[{"name":"Winter"}]}""".toByteArray()).single().result.recipe
        assertEquals(listOf("water", "onion"), r.ingredients.map { it.name })
        assertEquals(480.0, r.ingredients[0].amount!!, 0.1)
        assertEquals(listOf(10, 60), listOf(r.prepMinutes, r.cookMinutes))
        assertEquals(listOf("Winter"), r.tags)
    }

    @Test fun otherFilesAreNotRecipes() {
        assertTrue(RecipeFiles.read("a.bin", byteArrayOf(9, 8, 7, 6)).isEmpty())
        assertTrue(RecipeFiles.read("a.json", """{"hello":1}""".toByteArray()).isEmpty())
        assertEquals("a b.md", RecipeFiles.fileName("a/b", "md"))
    }

    // --- Today ---

    @Test fun threeReasons() {
        val all = listOf(
            Candidate(1, 0, lastCookedDay = 99), Candidate(2, 0, lastCookedDay = 10, rating = 5), Candidate(3, 0, activeMinutes = 15, lastCookedDay = 90),
            Candidate(4, 0, missing = 1, ingredients = 5, lastCookedDay = 90), Candidate(5, 0),
        )
        val s = Today.suggest(all, 100)
        assertEquals(listOf(Why.HAVE_IT, Why.LONG_AGO, Why.QUICK), s.map { it.why })
        assertEquals(listOf(4L, 2L, 3L), s.map { it.id })
        assertEquals(s, Today.suggest(all.reversed(), 100))
        assertEquals(1, Today.suggest(listOf(all[0]), 100).size)
        assertTrue(Today.suggest(emptyList(), 100).isEmpty())
    }

    // --- All ready at once ---

    @Test fun everythingEndsTogether() {
        val roast = Dish(1, "Asado", listOf(StepData("Adobar la carne."), StepData("Hornear 60 minutos."), StepData("Cortar.")), prepMinutes = 15)
        val salad = Dish(2, "Ensalada", listOf(StepData("Lavar las hojas."), StepData("Aliñar y servir.")), prepMinutes = 10)
        val tasks = Together.plan(listOf(roast, salad))
        assertEquals(5, tasks.size)
        // One pair of hands: hands-on parts never overlap, and nothing goes past the meal
        tasks.zipWithNext().forEach { (a, b) -> assertTrue("$a $b", a.startMinute + a.hands <= b.startMinute) }
        assertTrue(tasks.all { it.startMinute + it.hands + it.waits <= 0 })
        // Steps keep their order and wait for the oven
        listOf(1L, 2L).forEach { d ->
            val own = tasks.filter { it.dish == d }
            assertEquals(own.map { it.step }.sorted(), own.map { it.step })
            own.zipWithNext().forEach { (a, b) -> assertTrue(a.startMinute + a.hands + a.waits <= b.startMinute) }
        }
        // The salad is made while the meat is in the oven, so the whole thing takes little more than the roast
        assertTrue(tasks.first().startMinute > -95)
        assertEquals(60, tasks.first { it.dish == 1L && it.step == 1 }.waits)
    }

    @Test
    fun atHomeMatchesWholeWords() {
        assertTrue(AtHome.covers("aceite", "aceite de oliva"))
        assertTrue(AtHome.covers("tomate", "tomates maduros"))
        assertTrue(AtHome.covers("egg", "eggs"))
        assertFalse(AtHome.covers("sal", "salsa de soya"))
        assertFalse(AtHome.covers("", "harina"))
        // To cook, one leads to the other; to buy, it does not
        assertFalse(AtHome.same("leche", "leche condensada"))
        assertTrue(AtHome.same("Harina", "harina"))
    }

    @Test
    fun tellsTheLanguageOfAStep() {
        assertEquals(true, Language.isSpanish("Mezclar la harina con el agua y dejar reposar"))
        assertEquals(false, Language.isSpanish("Mix the flour with the water and let it rest"))
        assertEquals(null, Language.isSpanish("200 g"))
    }

    @Test
    fun kneadingIsNotWaiting() {
        assertEquals(20, Together.waiting("Amasar 10 minutos y dejar reposar 20 min."))
        assertEquals(30, Together.waiting("Hornear a 200 °C por 25 a 30 minutos hasta dorar."))
        assertEquals(0, Together.waiting("Sofreír la cebolla 15 min, agregar la carne."))
    }
}
