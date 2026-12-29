package dev.martinvergara.recetas.intake

import android.net.Uri
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.core.ai.HaikuException
import dev.martinvergara.recetas.core.ai.HaikuProblem
import dev.martinvergara.recetas.core.ai.HaikuTask
import dev.martinvergara.recetas.core.files.RecipeFiles
import dev.martinvergara.recetas.core.importer.PageText
import dev.martinvergara.recetas.core.importer.RecipeImporter
import dev.martinvergara.recetas.data.InboxEntity
import dev.martinvergara.recetas.data.ReadRecipe
import dev.martinvergara.recetas.net.Web
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** What stopped a reading. Stored by name. */
enum class IntakeProblem { NO_RECIPE, BLOCKED, FAILED, NO_TEXT, PHOTO_FAILED, READER_COMING, AI_KEY, AI_CREDIT, AI_BUSY, AI_OFFLINE, AI_REFUSED, AI_CUT, AI_CAP, AI_OTHER }

fun HaikuProblem.asIntake() = when (this) {
    HaikuProblem.BAD_KEY -> IntakeProblem.AI_KEY
    HaikuProblem.NO_CREDIT -> IntakeProblem.AI_CREDIT
    HaikuProblem.BUSY -> IntakeProblem.AI_BUSY
    HaikuProblem.OFFLINE -> IntakeProblem.AI_OFFLINE
    HaikuProblem.REFUSED -> IntakeProblem.AI_REFUSED
    HaikuProblem.CUT -> IntakeProblem.AI_CUT
    HaikuProblem.OVER_CAP -> IntakeProblem.AI_CAP
    HaikuProblem.OTHER -> IntakeProblem.AI_OTHER
}

/**
 * Everything that comes in to become a recipe is saved first and read after, so nothing is lost if
 * the app closes or there is no signal. It waits in "To review" until somebody looks at it.
 */
object Intake {
    private val busy = MutableStateFlow(emptySet<Long>())
    val reading: StateFlow<Set<Long>> = busy

    /** A few at a time: a list of links must not flood the phone nor the sites. */
    private val turns = Semaphore(3)

    private class Problem(val kind: IntakeProblem) : Exception()

    /** Text that is a link and little else, like what a browser shares. */
    fun linkIn(text: String): String? = Web.firstUrl(text)?.takeIf { text.length <= it.length + 80 }

    suspend fun addText(text: String, withAssistant: Boolean = false): Long = add(InboxEntity(text = text.trim()), withAssistant)

    suspend fun addPages(pages: List<String>, withAssistant: Boolean = false): Long = add(InboxEntity(pages = pages.joinToString("\n")), withAssistant)

    private suspend fun add(item: InboxEntity, withAssistant: Boolean = false): Long {
        val id = Graph.db.inbox().upsert(item)
        read(id, withAssistant)
        return id
    }

    /** Images become the pages of one recipe; recipe files, an entry for each recipe. Returns what was added. */
    suspend fun addFiles(uris: List<Uri>): List<Long> {
        val (images, others) = uris.partition { Files.isImage(it) }
        val added = mutableListOf<Long>()
        val pages = images.mapNotNull { Graph.pages.fromUri(it) }
        if (pages.isNotEmpty()) added += addPages(pages)
        val cup = Graph.settings.settings.first().cup.system
        others.forEach { uri ->
            val found = runCatching { RecipeFiles.read(Files.name(uri), Files.bytes(uri), cup) }.getOrDefault(emptyList())
            found.forEach { f ->
                val photos = f.photos.take(6).mapNotNull { Graph.photos.fromBytes(it) }
                added += Graph.db.inbox().upsert(InboxEntity(title = f.result.recipe.title, draft = ReadRecipe(f.result, photos).encode()))
            }
        }
        return added
    }

    fun read(id: Long, withAssistant: Boolean = false) {
        if (id in busy.value) return
        busy.update { it + id }
        Graph.scope.launch {
            try {
                turns.withPermit {
                    val item = Graph.db.inbox().get(id) ?: return@withPermit
                    val done = try {
                        if (withAssistant) assisted(item) else plain(item)
                    } catch (e: Problem) {
                        item.copy(problem = e.kind.name)
                    } catch (e: HaikuException) {
                        item.copy(problem = e.problem.asIntake().name)
                    } catch (e: Web.HttpError) {
                        item.copy(problem = (if (e.code in setOf(401, 402, 403, 429, 451)) IntakeProblem.BLOCKED else IntakeProblem.FAILED).name)
                    } catch (e: Ocr.NotReady) {
                        item.copy(problem = IntakeProblem.READER_COMING.name)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        item.copy(problem = (if (item.pages.isNotBlank()) IntakeProblem.PHOTO_FAILED else IntakeProblem.FAILED).name)
                    }
                    // It may have been thrown away meanwhile
                    if (Graph.db.inbox().get(id) != null) Graph.db.inbox().upsert(done)
                }
            } finally {
                busy.update { it - id }
            }
        }
    }

    private fun InboxEntity.ready(r: ReadRecipe) = copy(title = r.recipe.title, draft = r.encode(), problem = "")

    private suspend fun plain(item: InboxEntity): InboxEntity {
        val cup = Graph.settings.settings.first().cup.system
        val link = linkIn(item.text)
        return when {
            item.pages.isNotBlank() -> {
                val text = PageText.fromPages(item.pageFiles.map { Ocr.read(Graph.pages.file(it)) })
                if (text.isBlank()) throw Problem(IntakeProblem.NO_TEXT)
                item.copy(text = text).ready(ReadRecipe(RecipeImporter.fromText(text, cup)))
            }
            link != null -> item.ready(fromLink(link))
            else -> {
                val r = ReadRecipe(RecipeImporter.fromText(item.text, cup))
                item.ready(r.copy(recipe = r.recipe.copy(sourceUrl = Web.firstUrl(item.text).orEmpty())))
            }
        }
    }

    /** Reads the recipe data of a page and its cover. */
    private suspend fun fromLink(url: String): ReadRecipe {
        val result = RecipeImporter.fromHtml(Web.text(url), url, Graph.settings.settings.first().cup.system) ?: throw Problem(IntakeProblem.NO_RECIPE)
        return ReadRecipe(result, listOfNotNull(cover(result.recipe.imageUrls.firstOrNull())))
    }

    private suspend fun cover(url: String?): String? = url?.let { runCatching { Graph.photos.fromBytes(Web.bytes(it)) }.getOrNull() }

    private suspend fun assisted(item: InboxEntity): InboxEntity {
        val link = linkIn(item.text)
        var image: String? = null
        val task = when {
            item.pages.isNotBlank() -> HaikuTask.Read("", item.pageFiles.take(MAX_PAGES).map { Files.jpeg(Graph.pages.file(it)) })
            link != null -> {
                val (text, cover) = RecipeImporter.pageText(Web.text(link), link)
                image = cover
                HaikuTask.Read(text)
            }
            else -> HaikuTask.Read(item.text)
        }
        val answer = Assistant.recipe(task).value
        if (!answer.found || (answer.ingredients.isEmpty() && answer.steps.isEmpty())) throw Problem(IntakeProblem.NO_RECIPE)
        val source = link ?: Web.firstUrl(item.text).orEmpty()
        val cup = Graph.settings.settings.first().cup.system
        val result = answer.toImport(if (link != null) RecipeImporter.volumeSystemFor(link, cup) else cup, source)
        return item.ready(ReadRecipe(result, listOfNotNull(cover(image)), answer.doubts))
    }

    suspend fun purge() {
        val used = Graph.db.inbox().all().flatMap { it.pageFiles }.toSet()
        val old = System.currentTimeMillis() - 60 * 60 * 1000
        Graph.pages.allFiles().filter { it !in used && Graph.pages.file(it).lastModified() < old }.forEach { Graph.pages.delete(it) }
    }

    const val MAX_PAGES = 10
}
