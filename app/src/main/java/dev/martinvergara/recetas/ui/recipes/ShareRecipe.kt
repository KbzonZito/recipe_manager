package dev.martinvergara.recetas.ui.recipes

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.layout.size
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.core.files.RecipeFiles
import dev.martinvergara.recetas.data.FullRecipe
import dev.martinvergara.recetas.data.RecipeRepository
import dev.martinvergara.recetas.data.toData
import dev.martinvergara.recetas.settings.write
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.add

/** Sends a recipe whole, photos included, to somebody who has the app. */
suspend fun shareFile(context: Context, full: FullRecipe) {
    val file = withContext(Dispatchers.IO) {
        val bytes = RecipeFiles.write(full.toData(), full.photos.map { Graph.photos.file(it.fileName) }.filter { it.exists() }.map { it.readBytes() })
        File(File(context.cacheDir, "shared").apply { mkdirs() }, RecipeFiles.fileName(full.recipe.title, RecipeFiles.EXTENSION)).apply { writeBytes(bytes) }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).setType(RecipeFiles.MIME).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = android.content.ClipData.newRawUri(null, uri)
    context.startActivity(Intent.createChooser(send, null))
}

/** Every recipe as a Markdown note in a "Recetario" folder, for Obsidian. Notes with the same name are replaced. */
suspend fun exportNotes(context: Context, folder: Uri, spanish: Boolean, decimal: Char): Int = withContext(Dispatchers.IO) {
    val root = DocumentFile.fromTreeUri(context, folder) ?: error("No folder")
    fun child(parent: DocumentFile, name: String) = parent.findFile(name)?.takeIf { it.isDirectory } ?: parent.createDirectory(name) ?: error("No folder")
    val dir = child(root, "Recetario")
    val there = dir.listFiles().associateBy { it.name }
    val pictures by lazy { child(dir, "photos") }
    val picturesThere by lazy { pictures.listFiles().mapNotNull { it.name }.toSet() }
    fun write(uri: Uri, bytes: ByteArray) = context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) }
    val used = HashSet<String>()
    val cards = Graph.recipes.cards.first()
    cards.forEach { card ->
        val full = Graph.recipes.get(card.recipe.id) ?: return@forEach
        var name = RecipeFiles.fileName(full.recipe.title, "md")
        var n = 2
        while (!used.add(name.lowercase())) name = RecipeFiles.fileName("${full.recipe.title.take(70)} ${n++}", "md")
        var text = RecipeFiles.toMarkdown(full.toData(), spanish) { RecipeRepository.ingredientLine(it, spanish, decimal) }
        full.photos.firstOrNull()?.fileName?.let { photo ->
            text = text.replaceFirst("---\n", "---\nphoto: \"[[$photo]]\"\n")
            if (photo !in picturesThere) pictures.createFile("image/webp", photo)?.let { write(it.uri, Graph.photos.file(photo).readBytes()) }
        }
        // A type that adds no extension of its own
        val target = there[name]?.uri ?: DocumentsContract.createDocument(context.contentResolver, dir.uri, "application/octet-stream", name) ?: error("No file")
        write(target, text.toByteArray())
    }
    cards.size
}
