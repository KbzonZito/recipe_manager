package dev.martinvergara.recetas.core.importer

import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.model.RecipeData
import dev.martinvergara.recetas.core.model.StepData
import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.core.parse.IngredientLine
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.parse.ParsedIngredient
import dev.martinvergara.recetas.core.units.Convert
import dev.martinvergara.recetas.core.units.VolumeSystem
import dev.martinvergara.recetas.core.units.normalize
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** What an import found, plus which lines were converted or could not be. */
data class ImportResult(
    val recipe: RecipeData,
    val method: Method,
    val convertedLines: List<String>,
    val approximateLines: List<String>,
) {
    enum class Method { JSON_LD, MICRODATA, TEXT }
}

/**
 * Reads recipes from web pages (schema.org/Recipe as JSON-LD or microdata) and from pasted text,
 * converting every amount to metric.
 */
object RecipeImporter {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Cup and spoon sizes the page most likely uses, from its domain. */
    fun volumeSystemFor(url: String, default: VolumeSystem): VolumeSystem {
        val host = runCatching { java.net.URI(url).host.orEmpty().lowercase() }.getOrDefault("")
        return when {
            host.endsWith(".au") -> VolumeSystem.AUSTRALIA
            host.endsWith(".uk") || host.endsWith(".ca") || host.endsWith(".nz") || host.endsWith(".za") -> VolumeSystem.METRIC
            host.endsWith(".com") || host.endsWith(".us") -> VolumeSystem.US
            else -> default
        }
    }

    fun fromHtml(html: String, url: String, default: VolumeSystem = VolumeSystem.US): ImportResult? {
        val doc = Jsoup.parse(html, url)
        val system = volumeSystemFor(url, default)
        val siteName = doc.select("meta[property=og:site_name]").attr("content").ifBlank {
            runCatching { java.net.URI(url).host.removePrefix("www.") }.getOrDefault("")
        }
        val (raw, method) = jsonLdRecipe(doc)?.let { fromJsonLd(it, doc) to ImportResult.Method.JSON_LD }
            ?: microdata(doc)?.let { it to ImportResult.Method.MICRODATA }
            ?: (Raw(title = doc.selectFirst("h1")?.text().orEmpty().ifBlank { doc.title() }, images = listOf(doc.select("meta[property=og:image]").attr("abs:content")).filter { it.startsWith("http") }) to ImportResult.Method.TEXT)
        // Many blogs leave the steps, or almost everything, out of their data; the page still has them under a heading
        val ingredients = if (raw.ingredients.size > 2) raw.ingredients else under(doc, ingredientHeading, listOnly = true).takeIf { it.size > raw.ingredients.size } ?: raw.ingredients
        val steps = raw.steps.ifEmpty { under(doc, stepHeading, listOnly = false).map { StepData(it) } }
        if (method == ImportResult.Method.TEXT && (ingredients.size < 2 || steps.isEmpty())) return null
        return build(raw.copy(ingredients = ingredients, steps = steps), url, siteName, system, method)
    }

    private val ingredientHeading = Regex("""^(ingredientes?|ingredients?)\b""", RegexOption.IGNORE_CASE)
    private val stepHeading = Regex("""^(preparaci[oó]n|elaboraci[oó]n|instrucciones|procedimiento|c[oó]mo (hacer|preparar|se hace)|instructions|directions|method|preparation|how to make)\b|\bpaso a paso\b""", RegexOption.IGNORE_CASE)

    /** The list, or the paragraphs when there is none, between a heading and the next one. */
    private fun under(doc: Document, heading: Regex, listOnly: Boolean): List<String> {
        val blocks = doc.select("h1,h2,h3,h4,li,p").filter { it.tagName() != "p" || it.parents().none { p -> p.tagName() == "li" } }
        blocks.forEachIndexed { i, h ->
            if (!h.tagName().startsWith("h") || !heading.containsMatchIn(h.text().trim())) return@forEachIndexed
            val inside = blocks.drop(i + 1).takeWhile { !it.tagName().startsWith("h") }.filter { it.text().isNotBlank() }
            val list = inside.filter { it.tagName() == "li" }.map { it.text().trim() }
            if (list.size >= 2) return list
            if (!listOnly) {
                // Loose paragraphs: short ones are captions and buttons
                val text = inside.map { it.text().trim().replace(Regex("""^\d+[.)]\s*"""), "") }.filter { it.length > 25 }
                if (text.size >= 2) return text
            }
        }
        return emptyList()
    }

    /** What a page says without menus, ads nor comments, and its picture: for pages without recipe data. */
    fun pageText(html: String, url: String): Pair<String, String?> {
        val doc = Jsoup.parse(html, url)
        val image = doc.select("meta[property=og:image]").attr("abs:content").ifBlank { null }
        doc.select("script,style,nav,footer,header,aside,form,iframe,svg,[class*=comment],[id*=comment]").remove()
        val lines = doc.body().wholeText().lines().map { it.trim() }.filter { it.isNotEmpty() }
        return (listOf(doc.title()) + lines).joinToString("\n") to image
    }

    // ---- JSON-LD ----

    private fun jsonLdRecipe(doc: Document): JsonObject? {
        for (script in doc.select("script[type=application/ld+json]")) {
            val element = runCatching { json.parseToJsonElement(script.data().trim()) }.getOrNull() ?: continue
            findRecipe(element)?.let { return it }
        }
        return null
    }

    private fun findRecipe(element: JsonElement): JsonObject? = when (element) {
        is JsonArray -> element.firstNotNullOfOrNull { findRecipe(it) }
        is JsonObject -> when {
            isRecipe(element) -> element
            else -> element["@graph"]?.let { findRecipe(it) }
                ?: element["mainEntity"]?.let { findRecipe(it) }
        }
        else -> null
    }

    private fun isRecipe(o: JsonObject): Boolean = when (val type = o["@type"]) {
        is JsonPrimitive -> type.contentOrNull.equals("Recipe", ignoreCase = true)
        is JsonArray -> type.any { (it as? JsonPrimitive)?.contentOrNull.equals("Recipe", ignoreCase = true) }
        else -> false
    }

    private data class Raw(
        val title: String,
        val description: String = "",
        val yield: String = "",
        val prep: Long? = null,
        val cook: Long? = null,
        val total: Long? = null,
        val images: List<String> = emptyList(),
        val ingredients: List<String> = emptyList(),
        val steps: List<StepData> = emptyList(),
        val tags: List<String> = emptyList(),
    )

    private fun fromJsonLd(o: JsonObject, doc: Document): Raw = Raw(
        title = text(o["name"]).ifBlank { doc.title() },
        description = text(o["description"]),
        yield = yieldText(o["recipeYield"]),
        prep = Durations.iso8601(text(o["prepTime"])),
        cook = Durations.iso8601(text(o["cookTime"])),
        total = Durations.iso8601(text(o["totalTime"])),
        images = images(o["image"]),
        ingredients = strings(o["recipeIngredient"] ?: o["ingredients"]),
        steps = instructions(o["recipeInstructions"]),
        tags = (keywords(o["keywords"]) + strings(o["recipeCategory"]) + strings(o["recipeCuisine"]))
            .map { it.trim() }.filter { it.isNotEmpty() && it.length <= 30 }.distinctBy { normalize(it) }.take(8),
    )

    private fun text(e: JsonElement?): String = when (e) {
        null, is JsonNull -> ""
        is JsonPrimitive -> clean(e.contentOrNull.orEmpty())
        is JsonArray -> e.firstOrNull()?.let { text(it) }.orEmpty()
        is JsonObject -> text(e["text"] ?: e["name"] ?: e["@value"])
    }

    private fun strings(e: JsonElement?): List<String> = when (e) {
        null, is JsonNull -> emptyList()
        is JsonPrimitive -> listOf(clean(e.contentOrNull.orEmpty())).filter { it.isNotBlank() }
        is JsonArray -> e.flatMap { strings(it) }
        is JsonObject -> listOf(text(e)).filter { it.isNotBlank() }
    }

    private fun keywords(e: JsonElement?): List<String> = strings(e).flatMap { it.split(',') }

    private fun yieldText(e: JsonElement?): String {
        val all = strings(e)
        // Often ["4", "4 servings"]: the longest says the most
        return all.maxByOrNull { it.length }.orEmpty()
    }

    private fun images(e: JsonElement?): List<String> = when (e) {
        null, is JsonNull -> emptyList()
        is JsonPrimitive -> listOfNotNull(e.contentOrNull)
        is JsonArray -> e.flatMap { images(it) }
        is JsonObject -> listOfNotNull((e["url"] as? JsonPrimitive)?.contentOrNull ?: (e["contentUrl"] as? JsonPrimitive)?.contentOrNull)
    }.filter { it.startsWith("http") }.distinct()

    private fun instructions(e: JsonElement?, section: String = ""): List<StepData> = when (e) {
        null, is JsonNull -> emptyList()
        is JsonPrimitive -> splitSteps(clean(e.contentOrNull.orEmpty())).map { StepData(it, section) }
        is JsonArray -> e.flatMap { instructions(it, section) }
        is JsonObject -> {
            val type = text(e["@type"])
            if (type.equals("HowToSection", ignoreCase = true)) {
                instructions(e["itemListElement"], text(e["name"]))
            } else {
                val t = text(e["text"]).ifBlank { text(e["name"]) }
                if (t.isBlank()) instructions(e["itemListElement"], section) else listOf(StepData(t, section))
            }
        }
    }

    private fun splitSteps(text: String): List<String> =
        text.split(Regex("\\n+|(?<=\\.)\\s+(?=\\d+[.)]\\s)")).map { it.trim().replace(Regex("^\\d+[.)]\\s*"), "") }.filter { it.isNotBlank() }

    private fun clean(s: String): String = if (s.contains('<') || s.contains('&')) Jsoup.parse(s).text().trim() else s.trim()

    // ---- Microdata ----

    private fun microdata(doc: Document): Raw? {
        val scope = doc.selectFirst("[itemtype~=(?i)schema.org/Recipe]") ?: return null
        val ingredients = scope.select("[itemprop=recipeIngredient], [itemprop=ingredients]").map { it.text().trim() }
        if (ingredients.isEmpty()) return null
        val steps = scope.select("[itemprop=recipeInstructions]").flatMap { el ->
            val items = el.select("li")
            if (items.isNotEmpty()) items.map { it.text() } else splitSteps(el.text())
        }.filter { it.isNotBlank() }.map { StepData(it) }
        fun prop(name: String) = scope.selectFirst("[itemprop=$name]")?.let { it.attr("content").ifBlank { it.text() } }.orEmpty()
        return Raw(
            title = prop("name").ifBlank { doc.title() },
            description = prop("description"),
            yield = prop("recipeYield"),
            prep = Durations.iso8601(prop("prepTime")),
            cook = Durations.iso8601(prop("cookTime")),
            total = Durations.iso8601(prop("totalTime")),
            images = listOfNotNull(scope.selectFirst("[itemprop=image]")?.let { it.absUrl("src").ifBlank { it.attr("content") } }).filter { it.startsWith("http") },
            ingredients = ingredients,
            steps = steps,
        )
    }

    // ---- Pasted text ----

    /**
     * A recipe from free text: a title line, then an "Ingredients" block and a "Steps" block. When
     * there are no headings, lines that start with an amount are ingredients and the rest are steps.
     */
    fun fromText(text: String, system: VolumeSystem = VolumeSystem.US): ImportResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val ingredientHeader = Regex("""^(ingredientes?|ingredients?)\s*:?$""", RegexOption.IGNORE_CASE)
        val stepsHeader = Regex("""^(preparaci[oó]n|procedimiento|instrucciones|elaboraci[oó]n|pasos|m[eé]todo|instructions|directions|method|steps|preparation)\s*:?$""", RegexOption.IGNORE_CASE)
        var title = ""
        val ingredients = mutableListOf<String>()
        val steps = mutableListOf<String>()
        var mode = 0 // 0 before, 1 ingredients, 2 steps
        for (line in lines) {
            when {
                ingredientHeader.matches(line) -> mode = 1
                stepsHeader.matches(line) -> mode = 2
                mode == 0 && title.isEmpty() && !startsWithAmount(line) -> title = line
                mode == 1 -> ingredients += line
                mode == 2 -> steps += line.replace(Regex("^\\d+[.)]\\s*"), "")
                startsWithAmount(line) -> ingredients += line
                else -> steps += line.replace(Regex("^\\d+[.)]\\s*"), "")
            }
        }
        val raw = Raw(title = title, ingredients = ingredients, steps = steps.map { StepData(it) })
        return build(raw, "", "", system, ImportResult.Method.TEXT)
    }

    /** A recipe already split in its parts (a file, or what an assistant transcribed): only the amounts are left to read. */
    fun fromParts(
        title: String,
        ingredients: List<String>,
        steps: List<StepData>,
        system: VolumeSystem = VolumeSystem.US,
        description: String = "",
        yieldText: String = "",
        prepMinutes: Int? = null,
        cookMinutes: Int? = null,
        restMinutes: Int? = null,
        tags: List<String> = emptyList(),
        notes: String = "",
        sourceUrl: String = "",
        sourceName: String = "",
        images: List<String> = emptyList(),
    ): ImportResult {
        val total = listOfNotNull(prepMinutes, cookMinutes, restMinutes).takeIf { it.isNotEmpty() }?.sum()?.times(60L)
        val raw = Raw(title, description, yieldText, prepMinutes?.times(60L), cookMinutes?.times(60L), total, images, ingredients, steps, tags)
        val built = build(raw, sourceUrl, sourceName, system, ImportResult.Method.TEXT)
        return built.copy(recipe = built.recipe.copy(notes = notes, restMinutes = restMinutes, cookMinutes = cookMinutes, prepMinutes = prepMinutes))
    }

    private fun startsWithAmount(line: String) =
        Regex("""^[-•*]?\s*(\d|[½⅓⅔¼¾])""").containsMatchIn(line) && !Regex("""^\d+[.)]\s""").containsMatchIn(line)

    // ---- Common ----

    private fun build(raw: Raw, url: String, siteName: String, system: VolumeSystem, method: ImportResult.Method): ImportResult {
        val converted = mutableListOf<String>()
        val approximate = mutableListOf<String>()
        var section = ""
        val ingredients = raw.ingredients.mapNotNull { line ->
            IngredientParser.sectionTitle(line)?.let { section = it; return@mapNotNull null }
            val p: ParsedIngredient = IngredientParser.parse(line, system)
            if (p.converted) converted += line
            if (p.approximate) approximate += line
            IngredientData(p.amount, p.unit, p.name, p.note, p.amountMax, section, p.original, p.converted)
        }
        val servings = Regex("""(\d+(?:[.,]\d+)?)""").find(raw.yield)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
        val prepMin = raw.prep?.let { (it / 60).toInt() }
        val cookMin = raw.cook?.let { (it / 60).toInt() }
        val restMin = raw.total?.let { total ->
            val rest = total - (raw.prep ?: 0) - (raw.cook ?: 0)
            if (rest >= 300) (rest / 60).toInt() else null
        }
        return ImportResult(
            RecipeData(
                title = raw.title.ifBlank { siteName },
                description = raw.description.take(600),
                servings = servings,
                yieldText = raw.yield.takeIf { servings == null || it.trim() != servings.toString() && !it.trim().matches(Regex("\\d+")) }.orEmpty(),
                prepMinutes = prepMin,
                cookMinutes = cookMin ?: if (prepMin == null) raw.total?.let { (it / 60).toInt() } else null,
                restMinutes = restMin,
                sourceUrl = url,
                sourceName = siteName,
                imageUrls = raw.images.take(3),
                ingredients = ingredients,
                steps = raw.steps.map { it.copy(text = Convert.fahrenheitInText(it.text)) },
                tags = raw.tags,
            ),
            method,
            converted,
            approximate,
        )
    }

    /** Ingredient text for the editor, one per line with section titles. */
    fun ingredientsToText(items: List<IngredientLine>): String = items.joinToString("\n") {
        when (it) {
            is IngredientLine.Section -> "${it.title}:"
            is IngredientLine.Item -> it.ingredient.original
        }
    }
}
