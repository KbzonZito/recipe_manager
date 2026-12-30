package dev.martinvergara.recetas.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.data.CollectionEntity
import dev.martinvergara.recetas.data.CollectionRecipe
import dev.martinvergara.recetas.data.DiaryEntity
import dev.martinvergara.recetas.data.DoughBakeEntity
import dev.martinvergara.recetas.data.PantryEntity
import dev.martinvergara.recetas.data.PlanEntity
import dev.martinvergara.recetas.data.DoughFormulaEntity
import dev.martinvergara.recetas.data.FullRecipe
import dev.martinvergara.recetas.data.IngredientEntity
import dev.martinvergara.recetas.data.PhotoEntity
import dev.martinvergara.recetas.data.RecipeEntity
import dev.martinvergara.recetas.data.ShoppingItemEntity
import dev.martinvergara.recetas.data.StepEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backups: a .zip with manifest.json (format version), recipes.json, doughs.json, shopping.json and
 * the photos under images/. The format is versioned from day one; newer apps keep reading old files.
 */
object Backup {
    const val FORMAT = 1
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    @Serializable
    data class Manifest(val format: Int, val app: String, val createdAt: Long, val recipes: Int)

    @Serializable
    data class BRecipe(
        val title: String, val description: String = "", val servings: Double? = null, val yieldText: String = "",
        val prepMinutes: Int? = null, val cookMinutes: Int? = null, val restMinutes: Int? = null,
        val sourceUrl: String = "", val sourceName: String = "", val notes: String = "", val rating: Int = 0,
        val favorite: Boolean = false, val cookCount: Int = 0, val lastCookedAt: Long? = null,
        val createdAt: Long = 0, val updatedAt: Long = 0, val doughFormula: String? = null,
        val ingredients: List<BIngredient> = emptyList(), val steps: List<BStep> = emptyList(),
        val photos: List<String> = emptyList(), val tags: List<String> = emptyList(),
        /** Creation time of the recipe this is a version of. */
        val parent: Long? = null, val untested: Boolean = false,
    )

    @Serializable
    data class BIngredient(
        val amount: Double?, val unit: String, val name: String, val note: String = "", val amountMax: Double? = null,
        val section: String = "", val original: String = "", val converted: Boolean = false,
    )

    @Serializable
    data class BStep(val text: String, val section: String = "")

    @Serializable
    data class BFormula(val name: String, val params: String, val createdAt: Long, val updatedAt: Long)

    @Serializable
    data class BBake(val formula: String?, val name: String, val params: String, val notes: String, val rating: Int, val bakedAt: Long)

    @Serializable
    data class BDoughs(val formulas: List<BFormula>, val bakes: List<BBake>)

    @Serializable
    data class BShopping(val name: String, val amount: Double?, val unit: String, val aisle: String, val checked: Boolean, val recipes: String)

    /** Recipes are named by their creation time, which is also how repeated ones are recognized. */
    @Serializable
    data class BDiary(val recipe: Long?, val title: String, val notes: String, val rating: Int, val photo: String?, val cookedAt: Long)

    @Serializable
    data class BCollection(val name: String, val recipes: List<Long>)

    @Serializable
    data class BPlanned(val day: Long, val recipe: Long, val factor: Double = 1.0)

    /** Since 0.4; older apps skip the file. */
    @Serializable
    data class BKitchen(val diary: List<BDiary> = emptyList(), val collections: List<BCollection> = emptyList(), val week: List<BPlanned> = emptyList(), val pantry: List<String> = emptyList())

    data class Summary(val recipes: Int, val formulas: Int, val skipped: Int)

    fun fileName(now: Long = System.currentTimeMillis()): String =
        "recetario-${SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(now))}.zip"

    suspend fun export(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")!!.use { write(it) }
    }

    /** Writes a dated backup in the chosen folder and keeps the last 8. */
    suspend fun exportToFolder(context: Context, treeUri: String): Boolean = withContext(Dispatchers.IO) {
        val folder = DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) ?: return@withContext false
        if (!folder.canWrite()) return@withContext false
        val name = fileName()
        folder.findFile(name)?.delete()
        val file = folder.createFile("application/zip", name) ?: return@withContext false
        context.contentResolver.openOutputStream(file.uri, "wt")!!.use { write(it) }
        folder.listFiles().filter { it.name?.startsWith("recetario-") == true && it.name?.endsWith(".zip") == true }
            .sortedByDescending { it.name }.drop(8).forEach { it.delete() }
        true
    }

    private suspend fun write(out: OutputStream): Int {
        val db = Graph.db
        val repo = Graph.recipes
        val formulas = db.dough().formulas()
        val formulaName = formulas.associate { it.id to it.name }
        val recipes = db.recipes().all().mapNotNull { repo.get(it.id) }
        val created = recipes.associate { it.recipe.id to it.recipe.createdAt }
        val diary = db.diary().all()
        val members = db.plan().members()
        val kitchen = BKitchen(
            diary.map { BDiary(it.recipeId?.let(created::get), it.title, it.notes, it.rating, it.photo, it.cookedAt) },
            db.plan().collections().map { c -> BCollection(c.name, members.filter { it.collectionId == c.id }.mapNotNull { created[it.recipeId] }) },
            db.plan().plan().mapNotNull { p -> created[p.recipeId]?.let { BPlanned(p.day, it, p.factor) } },
            db.plan().pantry().map { it.name },
        )
        val bRecipes = recipes.map { f ->
            val r = f.recipe
            BRecipe(
                r.title, r.description, r.servings, r.yieldText, r.prepMinutes, r.cookMinutes, r.restMinutes, r.sourceUrl,
                r.sourceName, r.notes, r.rating, r.favorite, r.cookCount, r.lastCookedAt, r.createdAt, r.updatedAt,
                r.doughFormulaId?.let { formulaName[it] },
                f.ingredients.map { BIngredient(it.amount, it.unit, it.name, it.note, it.amountMax, it.section, it.original, it.converted) },
                f.steps.map { BStep(it.text, it.section) }, f.photos.map { it.fileName }, f.tags, r.parentId?.let { created[it] }, r.untested,
            )
        }
        val doughs = BDoughs(
            formulas.map { BFormula(it.name, it.params, it.createdAt, it.updatedAt) },
            db.dough().bakes().map { b -> BBake(b.formulaId?.let { formulaName[it] }, b.name, b.params, b.notes, b.rating, b.bakedAt) },
        )
        val shopping = db.shopping().all().map { BShopping(it.name, it.amount, it.unit, it.aisle, it.checked, it.recipes) }
        ZipOutputStream(out).use { zip ->
            fun put(name: String, bytes: ByteArray) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
            put("manifest.json", json.encodeToString(Manifest(FORMAT, "recetario", System.currentTimeMillis(), bRecipes.size)).toByteArray())
            put("recipes.json", json.encodeToString(bRecipes).toByteArray())
            put("doughs.json", json.encodeToString(doughs).toByteArray())
            put("shopping.json", json.encodeToString(shopping).toByteArray())
            put("kitchen.json", json.encodeToString(kitchen).toByteArray())
            (recipes.flatMap { f -> f.photos.map { it.fileName } } + diary.mapNotNull { it.photo }).distinct().forEach { name ->
                val file = Graph.photos.file(name)
                if (file.exists()) put("images/$name", file.readBytes())
            }
        }
        return bRecipes.size
    }

    class UnsupportedBackup : Exception()

    /** Adds the backup's content to what is here. Recipes already present (same title and creation time) are skipped. */
    suspend fun import(context: Context, uri: Uri): Summary = withContext(Dispatchers.IO) {
        val files = HashMap<String, ByteArray>()
        context.contentResolver.openInputStream(uri)!!.use { input ->
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (!entry.isDirectory) files[entry.name] = zip.readBytes()
                }
            }
        }
        val manifest = files["manifest.json"]?.let { json.decodeFromString<Manifest>(String(it)) } ?: throw UnsupportedBackup()
        if (manifest.format > FORMAT) throw UnsupportedBackup()
        val db = Graph.db

        val doughs = files["doughs.json"]?.let { json.decodeFromString<BDoughs>(String(it)) } ?: BDoughs(emptyList(), emptyList())
        val existingFormulas = db.dough().formulas().associateBy { it.name }
        val formulaIds = HashMap<String, Long>()
        var newFormulas = 0
        doughs.formulas.forEach { f ->
            val existing = existingFormulas[f.name]
            formulaIds[f.name] = existing?.id ?: db.dough().upsertFormula(DoughFormulaEntity(0, f.name, f.params, f.createdAt, f.updatedAt)).also { newFormulas++ }
        }
        val existingBakes = db.dough().bakes().map { it.bakedAt to it.name }.toSet()
        doughs.bakes.filter { (it.bakedAt to it.name) !in existingBakes }.forEach { b ->
            db.dough().insertBake(DoughBakeEntity(0, b.formula?.let { formulaIds[it] }, b.name, b.params, b.notes, b.rating, b.bakedAt))
        }

        val recipes = files["recipes.json"]?.let { json.decodeFromString<List<BRecipe>>(String(it)) }.orEmpty()
        val present = db.recipes().all().map { it.title to it.createdAt }.toSet()
        var added = 0
        var skipped = 0
        recipes.forEach { b ->
            if ((b.title to b.createdAt) in present) { skipped++; return@forEach }
            val photos = b.photos.mapNotNull { name -> files["images/$name"]?.let { Graph.photos.importRaw(name, it) } }
            Graph.recipes.restore(
                FullRecipe(
                    RecipeEntity(
                        0, b.title, b.description, b.servings, b.yieldText, b.prepMinutes, b.cookMinutes, b.restMinutes,
                        b.sourceUrl, b.sourceName, b.notes, b.rating, b.favorite, b.cookCount, b.lastCookedAt,
                        b.doughFormula?.let { formulaIds[it] }, null, b.untested, b.createdAt, b.updatedAt,
                    ),
                    b.ingredients.map { IngredientEntity(0, 0, 0, it.section, it.amount, it.amountMax, it.unit, it.name, it.note, it.original, it.converted) },
                    b.steps.map { StepEntity(0, 0, 0, it.section, it.text) },
                    photos.map { PhotoEntity(0, 0, 0, it) },
                    b.tags,
                ),
                keepId = false,
            )
            added++
        }

        val ids = db.recipes().all().associate { it.createdAt to it.id }
        recipes.forEach { b ->
            val parent = b.parent?.let { ids[it] } ?: return@forEach
            if ((b.title to b.createdAt) !in present) ids[b.createdAt]?.let { db.recipes().setParent(listOf(it), parent) }
        }
        val kitchen = files["kitchen.json"]?.let { json.decodeFromString<BKitchen>(String(it)) }
        if (kitchen != null) {
            val known = db.diary().all().map { it.cookedAt to it.title }.toSet()
            kitchen.diary.filter { (it.cookedAt to it.title) !in known }.forEach { d ->
                val photo = d.photo?.let { name -> files["images/$name"]?.let { Graph.photos.importRaw(name, it) } }
                db.diary().upsert(DiaryEntity(0, d.recipe?.let { ids[it] }, d.title, d.notes, d.rating, photo, d.cookedAt))
            }
            kitchen.collections.forEach { c ->
                db.plan().addCollection(CollectionEntity(name = c.name))
                val id = db.plan().collections().first { it.name == c.name }.id
                db.plan().addMembers(c.recipes.mapNotNull { r -> ids[r]?.let { CollectionRecipe(id, it) } })
            }
            val planned = db.plan().plan().map { it.day to it.recipeId }.toSet()
            db.plan().addToPlan(kitchen.week.mapNotNull { w -> ids[w.recipe]?.let { PlanEntity(0, w.day, it, w.factor) } }.filter { (it.day to it.recipeId) !in planned })
            db.plan().addToPantry(kitchen.pantry.map { PantryEntity(it) })
        } else {
            // A backup from before the diary: the last time each recipe was cooked is its first page
            recipes.forEach { b ->
                val at = b.lastCookedAt ?: return@forEach
                if ((b.title to b.createdAt) !in present) db.diary().upsert(DiaryEntity(recipeId = ids[b.createdAt], title = b.title, cookedAt = at))
            }
        }

        val shopping = files["shopping.json"]?.let { json.decodeFromString<List<BShopping>>(String(it)) }.orEmpty()
        if (shopping.isNotEmpty() && db.shopping().all().isEmpty()) {
            db.shopping().upsert(shopping.map { ShoppingItemEntity(0, it.name, it.amount, it.unit, it.aisle, it.checked, it.recipes) })
        }
        Summary(added, newFormulas, skipped)
    }

    // ---- Weekly automatic backup ----

    private const val WORK = "auto-backup"

    fun schedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK)
            return
        }
        wm.enqueueUniquePeriodicWork(
            WORK, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS).build(),
        )
    }

    class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val folder = Graph.settings.settings.first().backupFolder ?: return Result.success()
            return if (exportToFolder(applicationContext, folder)) {
                Graph.settings.update { it.copy(lastBackupAt = System.currentTimeMillis()) }
                Result.success()
            } else Result.retry()
        }
    }
}
