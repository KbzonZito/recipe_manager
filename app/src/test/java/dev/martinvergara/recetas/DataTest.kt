package dev.martinvergara.recetas

import android.content.Context
import android.net.Uri
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import dev.martinvergara.recetas.backup.Backup
import dev.martinvergara.recetas.core.units.VolumeSystem
import dev.martinvergara.recetas.data.AppDatabase
import dev.martinvergara.recetas.data.CollectionEntity
import dev.martinvergara.recetas.data.CollectionRecipe
import dev.martinvergara.recetas.data.PantryEntity
import dev.martinvergara.recetas.data.PlanEntity
import dev.martinvergara.recetas.data.RecipeDraft
import dev.martinvergara.recetas.data.ReadRecipe
import dev.martinvergara.recetas.data.ShoppingActions
import dev.martinvergara.recetas.intake.Intake
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DataTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    /** Recipes of 0.1–0.3 come through whole, and what was cooked opens the diary. */
    @Test fun from1To2() {
        helper.createDatabase("m.db", 1).use { db ->
            db.execSQL("INSERT INTO recipes (id,title,description,yieldText,sourceUrl,sourceName,notes,rating,favorite,cookCount,lastCookedAt,createdAt,updatedAt) VALUES (7,'Pan','','','','','ojo',4,1,3,1000,1,2)")
            db.execSQL("INSERT INTO recipes (id,title,description,yieldText,sourceUrl,sourceName,notes,rating,favorite,cookCount,lastCookedAt,createdAt,updatedAt) VALUES (8,'Sopa','','','','','',0,0,0,NULL,1,2)")
            db.execSQL("INSERT INTO ingredients (recipeId,position,section,amount,unit,name,note,original,converted) VALUES (7,0,'',500,'G','harina','','',0)")
        }
        helper.runMigrationsAndValidate("m.db", 2, true, AppDatabase.MIGRATION_1_2).use { db ->
            db.query("SELECT title, notes, rating, cookCount, untested, parentId FROM recipes WHERE id = 7").use { c ->
                c.moveToFirst()
                assertEquals(listOf("Pan", "ojo", "4", "3", "0", null), (0..5).map { c.getString(it) })
            }
            db.query("SELECT recipeId, title, cookedAt FROM diary").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals(listOf("7", "Pan", "1000"), (0..2).map { c.getString(it) })
            }
            db.query("SELECT COUNT(*) FROM ingredients").use { it.moveToFirst(); assertEquals(1, it.getInt(0)) }
        }
    }

    private suspend fun fill(): Long {
        val repo = Graph.recipes
        val pan = repo.save(RecipeDraft(title = "Pan", ingredientsText = "500 g harina", stepsText = "Hornear", createdAt = 11), VolumeSystem.US, true)
        val version = repo.versionOf(pan, "Pan integral", true, ',')!!.copy(createdAt = 12, untested = true)
        repo.save(version, VolumeSystem.US, true)
        repo.markCooked(pan, 5000)
        val plan = Graph.db.plan()
        val c = plan.addCollection(CollectionEntity(name = "Domingo"))
        plan.addMembers(listOf(CollectionRecipe(c, pan)))
        plan.addToPlan(listOf(PlanEntity(day = 20, recipeId = pan, factor = 2.0)))
        plan.addToPantry(listOf(PantryEntity("arroz")))
        return pan
    }

    private suspend fun check() {
        val recipes = Graph.db.recipes().all().associateBy { it.title }
        val pan = recipes.getValue("Pan")
        assertEquals(1, pan.cookCount)
        assertNull(pan.parentId)
        assertEquals(pan.id, recipes.getValue("Pan integral").parentId)
        assertTrue(recipes.getValue("Pan integral").untested)
        assertEquals(listOf(pan.id), Graph.db.diary().all().map { it.recipeId })
        assertEquals(listOf(pan.id), Graph.db.plan().members().map { it.recipeId })
        assertEquals(listOf(Triple(20L, pan.id, 2.0)), Graph.db.plan().plan().map { Triple(it.day, it.recipeId, it.factor) })
        assertEquals(listOf("arroz"), Graph.db.plan().pantry().map { it.name })
    }

    /** One test for both, because the app's objects live as long as the process. */
    @Test fun undoAndBackupBringEverythingBack() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Graph.init(context)
        val pan = fill()
        check()

        val bringBack = Graph.recipes.delete(pan)
        assertEquals(listOf("Pan integral"), Graph.db.recipes().all().map { it.title })
        assertTrue(Graph.db.plan().plan().isEmpty())
        assertEquals("the diary stays", 1, Graph.db.diary().all().size)
        bringBack()
        check()

        val file = Uri.fromFile(File(context.cacheDir, "b.zip"))
        Backup.export(context, file)
        // Restoring over the same recipes adds nothing
        assertEquals(0, Backup.import(context, file).recipes)
        check()
        withContext(Dispatchers.IO) { Graph.db.clearAllTables() }
        assertEquals(2, Backup.import(context, file).recipes)
        check()
        readsWhatComesIn()
    }

    /** Text waits in "To review" already read; what is always at home is not bought. */
    private suspend fun readsWhatComesIn() {
        val id = Intake.addText("Arroz con leche\n\nIngredientes\n200 g arroz\n1 taza de leche\n\nPreparación\nHervir 20 minutos")
        withTimeout(20_000) { Graph.db.inbox().observe(id).first { it != null && it.draft.isNotEmpty() } }
        val read = ReadRecipe.decode(Graph.db.inbox().get(id)!!.draft)!!
        assertEquals("Arroz con leche", read.recipe.title)
        assertEquals(listOf("arroz", "leche"), read.recipe.ingredients.map { it.name })
        assertEquals(1, read.converted)
        assertEquals(1, ShoppingActions.add(read.recipe.ingredients, "Arroz con leche"))
        assertEquals(listOf("leche"), Graph.db.shopping().all().map { it.name })

        // A diary entry taken out is one time less
        Graph.db.diary().remove(Graph.db.diary().all().single())
        val pan = Graph.db.recipes().all().first { it.title == "Pan" }
        assertEquals(0, pan.cookCount)
        assertNull(pan.lastCookedAt)
    }
}
