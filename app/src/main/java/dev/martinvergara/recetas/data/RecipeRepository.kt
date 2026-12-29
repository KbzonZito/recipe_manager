package dev.martinvergara.recetas.data

import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.importer.ImportResult
import dev.martinvergara.recetas.core.model.RecipeData
import dev.martinvergara.recetas.core.model.StepData
import dev.martinvergara.recetas.core.parse.IngredientLine
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.units.Amounts
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.core.units.VolumeSystem
import dev.martinvergara.recetas.core.units.normalize
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.combine

/** What a list shows of a recipe. */
data class RecipeCard(
    val recipe: RecipeEntity,
    val photo: String?,
    val tags: List<String>,
    /** Normalized ingredient names, for "what can I cook". */
    val ingredientKeys: List<String>,
    val ingredientNames: List<String>,
)

/** A recipe that was read but not reviewed yet. */
@Serializable
data class ReadRecipe(
    val recipe: RecipeData,
    val photos: List<String> = emptyList(),
    val converted: Int = 0,
    val approximate: List<String> = emptyList(),
    /** Lines that could not be read well. */
    val doubts: List<String> = emptyList(),
) {
    constructor(r: ImportResult, photos: List<String> = emptyList(), doubts: List<String> = emptyList()) :
        this(r.recipe, photos, r.convertedLines.size, r.approximateLines, doubts)

    fun encode(): String = json.encodeToString(this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun decode(s: String): ReadRecipe? = if (s.isBlank()) null else runCatching { json.decodeFromString<ReadRecipe>(s) }.getOrNull()
    }
}

/** A recipe being edited: ingredients and steps as text, one per line. */
data class RecipeDraft(
    val id: Long = 0,
    val title: String = "",
    val description: String = "",
    val servings: String = "",
    val yieldText: String = "",
    val prepMinutes: String = "",
    val cookMinutes: String = "",
    val restMinutes: String = "",
    val sourceUrl: String = "",
    val sourceName: String = "",
    val notes: String = "",
    val ingredientsText: String = "",
    val stepsText: String = "",
    val photos: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val doughFormulaId: Long? = null,
    val parentId: Long? = null,
    val untested: Boolean = false,
    val rating: Int = 0,
    val favorite: Boolean = false,
    val cookCount: Int = 0,
    val lastCookedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

/** A recipe with everything, for the detail screen, backups and undo. */
data class FullRecipe(
    val recipe: RecipeEntity,
    val ingredients: List<IngredientEntity>,
    val steps: List<StepEntity>,
    val photos: List<PhotoEntity>,
    val tags: List<String>,
)

class RecipeRepository(private val db: AppDatabase, private val photos: PhotoStore) {
    private val dao = db.recipes()

    val cards: Flow<List<RecipeCard>> = combine(
        dao.observeAll(), dao.observeAllPhotos(), dao.observeAllTags(), dao.observeAllIngredients(),
    ) { recipes, allPhotos, allTags, allIngredients ->
        val photoBy = allPhotos.groupBy { it.recipeId }
        val tagsBy = allTags.groupBy({ it.recipeId }, { it.tag })
        val ingredientsBy = allIngredients.groupBy { it.recipeId }
        recipes.map { r ->
            val ings = ingredientsBy[r.id].orEmpty()
            RecipeCard(
                recipe = r,
                photo = photoBy[r.id]?.firstOrNull()?.fileName,
                tags = tagsBy[r.id].orEmpty().sorted(),
                ingredientKeys = ings.map { IngredientParser.key(it.name) },
                ingredientNames = ings.map { it.name },
            )
        }
    }

    fun observe(id: Long): Flow<FullRecipe?> = combine(
        dao.observe(id), dao.observeIngredients(id), dao.observeSteps(id), dao.observePhotos(id), dao.observeTags(id),
    ) { r, ings, steps, ph, tags -> r?.let { FullRecipe(it, ings, steps, ph, tags) } }

    suspend fun get(id: Long): FullRecipe? {
        val r = dao.get(id) ?: return null
        return FullRecipe(r, dao.ingredients(id), dao.steps(id), dao.photos(id), dao.tags(id))
    }

    /** Ids matching a text search, accent-insensitive, every word as a prefix. Null = no query. */
    suspend fun search(query: String): Set<Long>? {
        val words = normalize(query).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return null
        val fts = words.joinToString(" ") { "${it.replace("\"", "")}*" }
        return runCatching { dao.search(fts).toSet() }.getOrDefault(emptySet())
    }

    suspend fun save(draft: RecipeDraft, system: VolumeSystem, spanish: Boolean): Long {
        val lines = IngredientParser.parseText(draft.ingredientsText, system)
        var section = ""
        val ingredients = lines.mapNotNull { line ->
            when (line) {
                is IngredientLine.Section -> { section = line.title; null }
                is IngredientLine.Item -> line.ingredient.let {
                    IngredientEntity(
                        recipeId = 0, position = 0, section = section, amount = it.amount, amountMax = it.amountMax,
                        unit = it.unit.name, name = it.name, note = it.note, original = it.original, converted = it.converted,
                    )
                }
            }
        }
        val steps = stepsFromText(draft.stepsText).map { StepEntity(recipeId = 0, position = 0, section = it.section, text = it.text) }
        val recipe = RecipeEntity(
            id = draft.id,
            title = draft.title.trim().ifEmpty { if (spanish) "Receta sin nombre" else "Untitled recipe" },
            description = draft.description.trim(),
            servings = draft.servings.replace(',', '.').toDoubleOrNull(),
            yieldText = draft.yieldText.trim(),
            prepMinutes = draft.prepMinutes.toIntOrNull(),
            cookMinutes = draft.cookMinutes.toIntOrNull(),
            restMinutes = draft.restMinutes.toIntOrNull(),
            sourceUrl = draft.sourceUrl.trim(),
            sourceName = draft.sourceName.trim(),
            notes = draft.notes.trim(),
            rating = draft.rating,
            favorite = draft.favorite,
            cookCount = draft.cookCount,
            lastCookedAt = draft.lastCookedAt,
            doughFormulaId = draft.doughFormulaId,
            parentId = draft.parentId,
            untested = draft.untested,
            createdAt = draft.createdAt,
            updatedAt = System.currentTimeMillis(),
        )
        val tags = draft.tags.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        val previous = if (draft.id != 0L) dao.photos(draft.id).map { it.fileName } else emptyList()
        val id = dao.save(
            recipe, ingredients, steps,
            draft.photos.map { PhotoEntity(recipeId = 0, position = 0, fileName = it) }, tags,
            searchBody(recipe, ingredients.map { it.name }, steps.map { it.text }, tags),
        )
        (previous - draft.photos.toSet()).forEach { photos.delete(it) }
        return id
    }

    /** Restores a recipe exactly as it was (undo delete, backup restore). */
    suspend fun restore(full: FullRecipe, keepId: Boolean = true): Long = dao.save(
        if (keepId) full.recipe else full.recipe.copy(id = 0),
        full.ingredients, full.steps, full.photos, full.tags,
        searchBody(full.recipe, full.ingredients.map { it.name }, full.steps.map { it.text }, full.tags),
    )

    /**
     * Deletes the rows; photo files are kept until [purgeOrphanPhotos]. The result brings everything
     * back: the recipe, its versions, its collections and its days in the week.
     */
    suspend fun delete(id: Long): suspend () -> Unit {
        val full = get(id)
        val versions = dao.versionIds(id)
        val members = db.plan().members().filter { it.recipeId == id }
        val days = db.plan().plan().filter { it.recipeId == id }
        dao.deleteWithIndex(id)
        return {
            if (full != null) {
                restore(full)
                dao.setParent(versions, id)
                val alive = db.plan().collections().map { it.id }.toSet()
                db.plan().addMembers(members.filter { it.collectionId in alive })
                db.plan().addToPlan(days)
            }
        }
    }

    /** A copy to change freely, tied to the original. */
    suspend fun versionOf(id: Long, title: String, spanish: Boolean, decimal: Char): RecipeDraft? = get(id)?.let { full ->
        toDraft(full, spanish, decimal).copy(
            id = 0, title = title, parentId = full.recipe.parentId ?: id, rating = 0, favorite = false, cookCount = 0, lastCookedAt = null,
            photos = full.photos.mapNotNull { photos.copy(it.fileName) }, createdAt = System.currentTimeMillis(),
        )
    }

    fun versions(recipe: RecipeEntity): Flow<List<RecipeName>> = dao.observeVersions(recipe.id, recipe.parentId ?: recipe.id)

    suspend fun purgeOrphanPhotos() {
        // Drafts waiting for review have photos too
        val waiting = db.inbox().all().flatMap { ReadRecipe.decode(it.draft)?.photos.orEmpty() }
        val used = (dao.allPhotoFiles() + db.diary().photos() + waiting).toSet()
        // Something shared may be saving its photo right now
        val old = System.currentTimeMillis() - 60 * 60 * 1000
        photos.allFiles().filter { it !in used && photos.file(it).lastModified() < old }.forEach { photos.delete(it) }
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)
    suspend fun setRating(id: Long, rating: Int) = dao.setRating(id, rating)

    /** Counts it and writes it in the diary; returns the entry, to add a note or a photo. */
    suspend fun markCooked(id: Long, at: Long = System.currentTimeMillis()): DiaryEntity? {
        val r = dao.get(id) ?: return null
        dao.markCooked(id, at)
        val entry = DiaryEntity(recipeId = id, title = r.title, cookedAt = at)
        return entry.copy(id = db.diary().upsert(entry))
    }

    fun toDraft(full: FullRecipe, spanish: Boolean, decimal: Char): RecipeDraft {
        val r = full.recipe
        return RecipeDraft(
            id = r.id, title = r.title, description = r.description,
            servings = r.servings?.let { Amounts.number(it, 2, decimal) }.orEmpty(), yieldText = r.yieldText,
            prepMinutes = r.prepMinutes?.toString().orEmpty(), cookMinutes = r.cookMinutes?.toString().orEmpty(),
            restMinutes = r.restMinutes?.toString().orEmpty(), sourceUrl = r.sourceUrl, sourceName = r.sourceName,
            notes = r.notes, ingredientsText = ingredientsText(full.ingredients.map { it.toData() }, spanish, decimal),
            stepsText = stepsText(full.steps.map { StepData(it.text, it.section) }), photos = full.photos.map { it.fileName },
            tags = full.tags, doughFormulaId = r.doughFormulaId, parentId = r.parentId, untested = r.untested, rating = r.rating, favorite = r.favorite,
            cookCount = r.cookCount, lastCookedAt = r.lastCookedAt, createdAt = r.createdAt,
        )
    }

    fun draftFrom(data: RecipeData, photoFiles: List<String>, spanish: Boolean, decimal: Char) = RecipeDraft(
        title = data.title, description = data.description,
        servings = data.servings?.let { Amounts.number(it, 2, decimal) }.orEmpty(), yieldText = data.yieldText,
        prepMinutes = data.prepMinutes?.toString().orEmpty(), cookMinutes = data.cookMinutes?.toString().orEmpty(),
        restMinutes = data.restMinutes?.toString().orEmpty(), sourceUrl = data.sourceUrl, sourceName = data.sourceName,
        notes = data.notes, ingredientsText = ingredientsText(data.ingredients, spanish, decimal),
        stepsText = stepsText(data.steps), photos = photoFiles, tags = data.tags,
    )

    companion object {
        fun searchBody(recipe: RecipeEntity, ingredients: List<String>, steps: List<String>, tags: List<String>): String =
            listOf(recipe.description, ingredients.joinToString(" "), tags.joinToString(" "), recipe.notes, recipe.sourceName, steps.joinToString(" "))
                .joinToString("\n")

        /** Steps: one per line; "# Title" or a short "Title:" line starts a section. */
        fun stepsFromText(text: String): List<StepData> {
            var section = ""
            return text.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { line ->
                val title = IngredientParser.sectionTitle(line)
                if (title != null) { section = title; null }
                else StepData(line.replace(Regex("^\\d+[.)]\\s+"), ""), section)
            }
        }

        fun stepsText(steps: List<StepData>): String = buildString {
            var section = ""
            steps.forEach {
                if (it.section != section) {
                    if (isNotEmpty()) append('\n')
                    if (it.section.isNotEmpty()) append("# ").append(it.section).append('\n')
                    section = it.section
                }
                append(it.text).append('\n')
            }
        }.trimEnd()

        fun ingredientsText(items: List<IngredientData>, spanish: Boolean, decimal: Char): String = buildString {
            var section = ""
            items.forEach {
                if (it.section != section) {
                    if (it.section.isNotEmpty()) append(it.section).append(":\n")
                    section = it.section
                }
                append(ingredientLine(it, spanish, decimal)).append('\n')
            }
        }.trimEnd()

        /** A metric line the parser reads back the same: "200 g harina", "2–3 dientes de ajo", "sal a gusto". */
        fun ingredientLine(i: IngredientData, spanish: Boolean, decimal: Char): String {
            val note = if (i.note.isNotBlank()) ", ${i.note}" else ""
            fun num(v: Double): String = when (i.unit) {
                MetricUnit.G -> Amounts.number(Amounts.roundGrams(v), 1, decimal)
                MetricUnit.ML -> Amounts.number(Amounts.roundMl(v), 1, decimal)
                else -> Amounts.number(v, 2, decimal)
            }
            val amount = i.amount?.let { a -> num(a) + (i.amountMax?.let { "-" + num(it) } ?: "") }
            return when (i.unit) {
                MetricUnit.G -> "$amount g ${i.name}$note"
                MetricUnit.ML -> "$amount ml ${i.name}$note"
                MetricUnit.PIECE -> "$amount ${i.name}$note"
                MetricUnit.PINCH -> if (spanish) "$amount pizca de ${i.name}$note" else "$amount pinch of ${i.name}$note"
                MetricUnit.TO_TASTE -> if (spanish) "${i.name} a gusto$note" else "${i.name} to taste$note"
            }.trim()
        }
    }
}

fun IngredientEntity.toData() = IngredientData(
    amount = amount,
    unit = runCatching { MetricUnit.valueOf(unit) }.getOrDefault(MetricUnit.TO_TASTE),
    name = name, note = note, amountMax = amountMax, section = section, original = original, converted = converted,
)

/** The recipe as plain data, for files. */
fun FullRecipe.toData() = RecipeData(
    title = recipe.title, description = recipe.description, servings = recipe.servings, yieldText = recipe.yieldText,
    prepMinutes = recipe.prepMinutes, cookMinutes = recipe.cookMinutes, restMinutes = recipe.restMinutes,
    sourceUrl = recipe.sourceUrl, sourceName = recipe.sourceName, ingredients = ingredients.map { it.toData() },
    steps = steps.map { StepData(it.text, it.section) }, tags = tags, notes = recipe.notes,
)
