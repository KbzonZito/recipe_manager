package dev.martinvergara.recetas.core.files

import dev.martinvergara.recetas.core.importer.ImportResult
import dev.martinvergara.recetas.core.importer.RecipeImporter
import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.model.RecipeData
import dev.martinvergara.recetas.core.model.StepData
import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.core.units.Amounts
import dev.martinvergara.recetas.core.units.VolumeSystem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** A recipe read from a file, with the photos that came inside. */
class FileRecipe(val result: ImportResult, val photos: List<ByteArray> = emptyList())

/** Recipes from and to files of other apps: `.receta`, Markdown, Cooklang, Paprika and Mealie. */
object RecipeFiles {
    const val EXTENSION = "receta"
    const val MIME = "application/vnd.recetario.recipe"

    /** Nothing in a recipe is this big; a file that says so is broken or hostile. */
    private const val MAX_ENTRY = 40 * 1024 * 1024
    private const val MAX_TOTAL = 200 * 1024 * 1024
    private const val MAX_ENTRIES = 5000

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true; coerceInputValues = true }

    /** Every recipe in the file; empty when it is not something this app reads. */
    fun read(name: String, bytes: ByteArray, system: VolumeSystem = VolumeSystem.US): List<FileRecipe> {
        val ext = name.substringAfterLast('.', "").lowercase()
        val zip = bytes.size > 3 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        val gzip = bytes.size > 3 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()
        val base = name.substringBeforeLast('.')
        return when {
            zip -> readZip(bytes, system)
            gzip -> listOfNotNull(paprika(gunzip(bytes), system))
            ext == "cook" -> listOf(FileRecipe(cooklang(String(bytes), base, system)))
            ext == "json" || String(bytes, 0, minOf(bytes.size, 40)).trimStart().firstOrNull() in listOf('{', '[') -> fromJson(String(bytes), system)
            ext == "md" || ext == "markdown" || ext == "txt" -> listOf(FileRecipe(markdown(String(bytes), base, system)))
            else -> emptyList()
        }.filter { it.result.recipe.ingredients.isNotEmpty() || it.result.recipe.steps.isNotEmpty() }
    }

    private fun InputStream.readLimited(max: Int = MAX_ENTRY): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = read(buffer)
            if (n < 0) return out.toByteArray()
            out.write(buffer, 0, n)
            require(out.size() <= max) { "File too big" }
        }
    }

    private fun gunzip(bytes: ByteArray) = String(GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readLimited() })

    private fun readZip(bytes: ByteArray, system: VolumeSystem): List<FileRecipe> {
        val files = LinkedHashMap<String, ByteArray>()
        var total = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (e.isDirectory) continue
                val data = zip.readLimited()
                total += data.size
                require(total <= MAX_TOTAL && files.size < MAX_ENTRIES) { "File too big" }
                files[e.name] = data
            }
        }
        files["recipe.json"]?.let { own ->
            val recipe = runCatching { json.decodeFromString<RecipeData>(String(own)) }.getOrNull() ?: return emptyList()
            val photos = files.filterKeys { it.startsWith("photos/") }.toSortedMap().values.toList()
            return listOf(FileRecipe(ImportResult(recipe, ImportResult.Method.TEXT, emptyList(), emptyList()), photos))
        }
        return files.flatMap { (name, data) ->
            when {
                name.endsWith(".paprikarecipe") -> listOfNotNull(runCatching { paprika(gunzip(data), system) }.getOrNull())
                name.endsWith(".json") || name.endsWith(".cook") || name.endsWith(".md") ->
                    runCatching { read(name.substringAfterLast('/'), data, system) }.getOrDefault(emptyList())
                else -> emptyList()
            }
        }
    }

    // ---- .receta: a zip with recipe.json and the photos ----

    fun write(recipe: RecipeData, photos: List<ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("recipe.json"))
            zip.write(json.encodeToString(recipe).toByteArray())
            zip.closeEntry()
            photos.forEachIndexed { i, p ->
                zip.putNextEntry(ZipEntry("photos/%02d.webp".format(i)))
                zip.write(p)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    /** A title as a file name every system accepts. */
    fun fileName(title: String, ext: String): String =
        title.replace(Regex("""[\\/:*?"<>|#^\[\]\p{Cntrl}]"""), " ").replace(Regex("\\s+"), " ").trim(' ', '.').take(80).ifEmpty { "receta" } + ".$ext"

    // ---- JSON: Mealie, or schema.org as is ----

    private fun str(e: JsonElement?): String = when (e) {
        null, is JsonNull -> ""
        is JsonPrimitive -> e.contentOrNull.orEmpty().trim()
        is JsonObject -> str(e["name"] ?: e["text"])
        is JsonArray -> e.joinToString(", ") { str(it) }
    }

    private fun list(e: JsonElement?): List<JsonElement> = (e as? JsonArray).orEmpty()

    private fun fromJson(text: String, system: VolumeSystem): List<FileRecipe> {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull() ?: return emptyList()
        val items = if (root is JsonArray) root else (root as? JsonObject)?.get("items") as? JsonArray ?: JsonArray(listOf(root))
        return items.filterIsInstance<JsonObject>().mapNotNull { o ->
            when {
                "recipeIngredient" in o || "recipeInstructions" in o -> FileRecipe(mealie(o, system))
                "ingredients" in o && "directions" in o -> paprika(o, system)
                else -> null
            }
        }
    }

    private fun mealie(o: JsonObject, system: VolumeSystem): ImportResult {
        val ingredients = list(o["recipeIngredient"]).flatMap { i ->
            if (i !is JsonObject) return@flatMap listOf(str(i))
            val title = str(i["title"])
            val quantity = str(i["quantity"]).toDoubleOrNull()?.takeIf { it > 0 }?.let { Amounts.number(it, 3) }.orEmpty()
            val line = str(i["originalText"]).ifBlank { str(i["display"]) }.ifBlank {
                listOf(quantity, str(i["unit"]), str(i["food"])).filter { it.isNotBlank() }.joinToString(" ") + str(i["note"]).let { n -> if (n.isBlank()) "" else ", $n" }
            }.trim(' ', ',')
            listOfNotNull(title.takeIf { it.isNotBlank() }?.let { "$it:" }, line.takeIf { it.isNotBlank() })
        }
        val steps = list(o["recipeInstructions"]).mapNotNull { s ->
            val t = if (s is JsonObject) str(s["text"]) else str(s)
            if (t.isBlank()) null else StepData(t, if (s is JsonObject) str(s["title"]) else "")
        }
        fun minutes(key: String): Int? = str(o[key]).takeIf { it.isNotBlank() }?.let { minutesOf(it) }
        val prep = minutes("prepTime")
        val cook = minutes("performTime") ?: minutes("cookTime")
        return RecipeImporter.fromParts(
            str(o["name"]), ingredients, steps, system, str(o["description"]), str(o["recipeYield"]).ifBlank { str(o["recipeServings"]).takeIf { it != "0" && it != "0.0" }.orEmpty() },
            prep, cook ?: if (prep == null) minutes("totalTime") else null, null, list(o["tags"]).map { str(it) }.filter { it.isNotBlank() },
            sourceUrl = str(o["orgURL"]).ifBlank { str(o["url"]) }.takeIf { it.startsWith("http") }.orEmpty(),
        )
    }

    /** "PT1H", "1 hour 20 minutes" or "45". */
    private fun minutesOf(text: String): Int? = Durations.iso8601(text)?.let { (it / 60).toInt() }
        ?: Durations.find(text).takeIf { it.isNotEmpty() }?.sumOf { it.seconds }?.let { (it / 60).toInt() }
        ?: text.trim().toIntOrNull()

    // ---- Paprika: gzipped JSON, text blocks with a line per ingredient ----

    private fun paprika(text: String, system: VolumeSystem): FileRecipe? = (runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject)?.let { paprika(it, system) }

    private fun paprika(o: JsonObject, system: VolumeSystem): FileRecipe {
        val steps = str(o["directions"]).lines().map { it.trim() }.filter { it.isNotEmpty() }.map { StepData(it.replace(Regex("^\\d+[.)]\\s*"), "")) }
        val result = RecipeImporter.fromParts(
            str(o["name"]), str(o["ingredients"]).lines().map { it.trim() }.filter { it.isNotEmpty() }, steps, system, str(o["description"]), str(o["servings"]),
            minutesOf(str(o["prep_time"])), minutesOf(str(o["cook_time"])), null, list(o["categories"]).map { str(it) }.filter { it.isNotBlank() },
            str(o["notes"]), str(o["source_url"]).takeIf { it.startsWith("http") }.orEmpty(), str(o["source"]),
        )
        val photo = str(o["photo_data"]).takeIf { it.isNotBlank() }?.let { runCatching { Base64.getMimeDecoder().decode(it) }.getOrNull() }
        return FileRecipe(result, listOfNotNull(photo))
    }

    // ---- Markdown (Obsidian): front matter, "# title", "## Ingredients", "## Steps" ----

    private val ingredientsHead = Regex("""^(ingredientes?|ingredients?)\b.*""", RegexOption.IGNORE_CASE)
    private val stepsHead = Regex("""^(preparaci[oó]n|procedimiento|instrucciones|elaboraci[oó]n|pasos|m[eé]todo|instructions|directions|method|steps|preparation)\b.*""", RegexOption.IGNORE_CASE)
    private val notesHead = Regex("""^(notas?|notes?)\b.*""", RegexOption.IGNORE_CASE)

    fun markdown(text: String, fallbackTitle: String, system: VolumeSystem = VolumeSystem.US): ImportResult {
        val all = text.removePrefix("\uFEFF").lines()
        val front = HashMap<String, String>()
        var body = all
        if (all.firstOrNull()?.trim() == "---") {
            val end = all.drop(1).indexOfFirst { it.trim() == "---" }
            if (end >= 0) {
                var key = ""
                all.subList(1, end + 1).forEach { l ->
                    val m = Regex("""^([\w -]+):\s*(.*)$""").find(l)
                    if (m != null) { key = m.groupValues[1].trim().lowercase(); front[key] = m.groupValues[2].trim().trim('"', '\'') }
                    else if (l.trim().startsWith("- ") && key.isNotEmpty()) front[key] = listOf(front[key].orEmpty(), l.trim().drop(2).trim('"', '\'')).filter { it.isNotBlank() }.joinToString(",")
                }
                body = all.drop(end + 2)
            }
        }
        var title = front["title"].orEmpty()
        val ingredients = mutableListOf<String>()
        val steps = mutableListOf<StepData>()
        val intro = mutableListOf<String>()
        val notes = mutableListOf<String>()
        var mode = 0
        var section = ""
        body.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("![") }.forEach { raw ->
            val head = Regex("""^(#{1,6})\s+(.*)$""").find(raw)
            if (head != null) {
                val h = head.groupValues[2].trim().trimEnd(':')
                section = ""
                when {
                    ingredientsHead.matches(h) -> mode = 1
                    stepsHead.matches(h) -> mode = 2
                    notesHead.matches(h) -> mode = 3
                    title.isEmpty() && head.groupValues[1].length == 1 -> title = h
                    mode == 1 -> ingredients += "$h:"
                    mode == 2 -> section = h
                }
                return@forEach
            }
            val line = plain(raw.replace(Regex("""^([-*+]\s+(\[[ xX]]\s*)?|\d+[.)]\s+|>\s*)"""), ""))
            when (mode) {
                1 -> ingredients += line
                2 -> steps += StepData(line, section)
                3 -> notes += line
                else -> intro += line
            }
        }
        if (mode == 0) return RecipeImporter.fromText((listOf(title.ifEmpty { fallbackTitle }) + intro).joinToString("\n"), system)
        fun front(vararg keys: String) = keys.firstNotNullOfOrNull { front[it]?.takeIf { v -> v.isNotBlank() } }.orEmpty()
        return RecipeImporter.fromParts(
            title.ifEmpty { fallbackTitle }, ingredients, steps, system, intro.joinToString("\n"), front("servings", "porciones", "yield", "serves"),
            minutesOf(front("prep", "prep_time", "preptime", "prep time")), minutesOf(front("cook", "cook_time", "cooktime", "cook time")), minutesOf(front("rest", "rest_time")),
            front("tags").trim('[', ']').split(',').map { it.trim().trim('#', '"', '\'') }.filter { it.isNotEmpty() },
            notes.joinToString("\n"), front("source", "url", "fuente").takeIf { it.startsWith("http") }.orEmpty(),
        )
    }

    /** Emphasis and links off: "**200 g** [[harina]]" → "200 g harina". */
    private fun plain(s: String) = s.replace(Regex("""\[\[(?:[^]|]*\|)?([^]]*)]]"""), "$1").replace(Regex("""\[([^]]*)]\([^)]*\)"""), "$1").replace(Regex("""\*\*|__|`"""), "").trim()

    /** A recipe as a note; [read] gives the same recipe back. */
    fun toMarkdown(r: RecipeData, spanish: Boolean, line: (IngredientData) -> String): String = buildString {
        fun quote(s: String) = "\"" + s.replace("\"", "'").replace("\n", " ") + "\""
        append("---\n")
        append("title: ").append(quote(r.title)).append('\n')
        r.servings?.let { append("servings: ").append(Amounts.number(it, 2)).append('\n') }
        r.prepMinutes?.let { append("prep: ").append(it).append('\n') }
        r.cookMinutes?.let { append("cook: ").append(it).append('\n') }
        r.restMinutes?.let { append("rest: ").append(it).append('\n') }
        if (r.sourceUrl.isNotBlank()) append("source: ").append(quote(r.sourceUrl)).append('\n')
        append("tags: [").append((listOf(if (spanish) "receta" else "recipe") + r.tags.map { it.replace(' ', '-') }).distinct().joinToString(", ")).append("]\n---\n\n")
        append("# ").append(r.title).append("\n\n")
        if (r.description.isNotBlank()) append(r.description).append("\n\n")
        append(if (spanish) "## Ingredientes\n\n" else "## Ingredients\n\n")
        var section = ""
        r.ingredients.forEach { i ->
            if (i.section != section) { section = i.section; if (section.isNotEmpty()) append("\n### ").append(section).append("\n\n") }
            append("- ").append(line(i)).append('\n')
        }
        append(if (spanish) "\n## Preparación\n\n" else "\n## Steps\n\n")
        section = ""
        r.steps.forEachIndexed { n, s ->
            if (s.section != section) { section = s.section; if (section.isNotEmpty()) append("\n### ").append(section).append("\n\n") }
            append(n + 1).append(". ").append(s.text.replace("\n", " ")).append('\n')
        }
        if (r.notes.isNotBlank()) append(if (spanish) "\n## Notas\n\n" else "\n## Notes\n\n").append(r.notes).append('\n')
    }

    // ---- Cooklang: "Add @flour{200%g} and bake ~{20%minutes}" ----

    fun cooklang(text: String, fallbackTitle: String, system: VolumeSystem = VolumeSystem.US): ImportResult {
        val meta = HashMap<String, String>()
        var lines = text.lines()
        if (lines.firstOrNull()?.trim() == "---") {
            val end = lines.drop(1).indexOfFirst { it.trim() == "---" }
            if (end >= 0) {
                lines.subList(1, end + 1).forEach { l -> l.split(':', limit = 2).takeIf { it.size == 2 }?.let { meta[it[0].trim().lowercase()] = it[1].trim().trim('"') } }
                lines = lines.drop(end + 2)
            }
        }
        val ingredients = mutableListOf<String>()
        val steps = mutableListOf<StepData>()
        var section = ""
        val thing = Regex("""([@#~])(?:([^@#~{}\n]*?)\{([^}]*)}|([\p{L}\p{N}_-]+))(\([^)]*\))?""")
        val paragraph = StringBuilder()
        fun flush() {
            val p = paragraph.toString().trim()
            paragraph.clear()
            if (p.isEmpty()) return
            val shown = thing.replace(p) { m ->
                val name = m.groupValues[2].ifEmpty { m.groupValues[4] }.trim()
                val (q, u) = m.groupValues[3].split('%', limit = 2).let { it[0].trim() to it.getOrElse(1) { "" }.trim() }
                when (m.groupValues[1]) {
                    "@" -> { ingredients += listOf(q, u, name).filter { it.isNotEmpty() }.joinToString(" ") + m.groupValues[5].let { n -> if (n.isEmpty()) "" else ", " + n.trim('(', ')') }; name }
                    "~" -> listOf(q, u).filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { name }
                    else -> name
                }
            }
            steps += StepData(shown, section)
        }
        lines.map { it.replace(Regex("""\[-.*?-]"""), "").substringBefore("-- ").trimEnd() }.forEach { l ->
            when {
                l.startsWith(">>") -> l.drop(2).split(':', limit = 2).takeIf { it.size == 2 }?.let { meta[it[0].trim().lowercase()] = it[1].trim() }
                l.startsWith("=") -> { flush(); section = l.trim('=', ' ') }
                l.isBlank() || l.startsWith("--") -> flush()
                else -> paragraph.append(l).append(' ')
            }
        }
        flush()
        fun m(vararg k: String) = k.firstNotNullOfOrNull { meta[it] }.orEmpty()
        return RecipeImporter.fromParts(
            m("title").ifEmpty { fallbackTitle }, ingredients, steps, system, m("description", "introduction"), m("servings", "serves", "yield"),
            minutesOf(m("prep time", "time.prep")), minutesOf(m("cook time", "time.cook", "time", "time required")), null,
            m("tags").trim('[', ']').split(',').map { it.trim() }.filter { it.isNotEmpty() }, sourceUrl = m("source", "source.url").takeIf { it.startsWith("http") }.orEmpty(),
        )
    }
}

