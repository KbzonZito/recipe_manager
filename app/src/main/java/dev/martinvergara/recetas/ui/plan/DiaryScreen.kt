package dev.martinvergara.recetas.ui.plan

import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.drawing.PlateDrawing
import dev.martinvergara.recetas.data.DiaryEntity
import dev.martinvergara.recetas.data.DoughBakeEntity
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.Tab
import dev.martinvergara.recetas.ui.components.EmptyState
import dev.martinvergara.recetas.ui.components.RecipePlate
import dev.martinvergara.recetas.ui.components.locale
import dev.martinvergara.recetas.ui.dough.DoughSession
import dev.martinvergara.recetas.ui.dough.decodeParams
import dev.martinvergara.recetas.ui.recipes.drawingOf
import dev.martinvergara.recetas.ui.tools.ToolScaffold
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private class Entry(val at: Long, val cooked: DiaryEntity?, val bake: DoughBakeEntity?)

/** Everything that was cooked and every dough that was baked, newest first. [edit] opens an entry to write on. */
@Composable
fun DiaryScreen(edit: Long, navigator: Navigator) {
    val cooked by remember { Graph.db.diary().observe() }.collectAsStateWithLifecycle(null)
    val bakes by remember { Graph.db.dough().observeBakes() }.collectAsStateWithLifecycle(emptyList())
    val cards by remember { Graph.recipes.cards }.collectAsStateWithLifecycle(emptyList())
    val byId = remember(cards) { cards.associateBy { it.recipe.id } }
    var editing by rememberSaveable { mutableStateOf(edit) }
    val list = remember(cooked, bakes) { (cooked.orEmpty().map { Entry(it.cookedAt, it, null) } + bakes.map { Entry(it.bakedAt, null, it) }).sortedByDescending { it.at } }

    ToolScaffold(stringResource(R.string.tool_diary), navigator::back) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 8.dp, bottom = 48.dp)) {
            if (cooked != null && list.isEmpty()) item { EmptyState(Icons.Rounded.AutoStories, stringResource(R.string.diary_empty), stringResource(R.string.diary_empty_body)) }
            var last = ""
            list.forEach { e ->
                item(key = e.cooked?.let { "c${it.id}" } ?: "b${e.bake!!.id}") {
                    val c = e.cooked
                    val b = e.bake
                    val month = monthOf(e.at)
                    val first = list.first { monthOf(it.at) == month } === e
                    Column(Modifier.animateItem()) {
                        if (first) Text(month, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() })
                        if (c != null) {
                            val card = c.recipeId?.let { byId[it] }
                            DiaryRow(c.photo ?: card?.photo, card?.let { drawingOf(it) } ?: remember(c.title) { PlateDrawing.of(c.title, emptyList()) }, c.title, e.at, c.notes, c.rating) { editing = c.id }
                        } else if (b != null) {
                            val p = remember(b.params) { decodeParams(b.params) }
                            DiaryRow(null, PlateDrawing.PIZZA, b.name, e.at, b.notes, b.rating) {
                                if (p != null) DoughSession.load(p, b.formulaId, b.name)
                                navigator.home(Tab.Dough)
                            }
                        }
                    }
                }
            }
        }
    }
    cooked?.firstOrNull { it.id == editing }?.let { DiaryEntrySheet(it, navigator) { editing = 0 } }
}

@Composable
private fun monthOf(at: Long): String = remember(at) { Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()) }
    .format(DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale(), "MMMMy"), locale())).replaceFirstChar { it.uppercase() }

@Composable
private fun DiaryRow(photo: String?, drawing: PlateDrawing, title: String, at: Long, notes: String, rating: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).clickable(onClick = onClick).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        RecipePlate(photo, drawing, Modifier.size(68.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(diaryDate(at), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (rating > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, stringResource(R.string.rating), Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$rating", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (notes.isNotBlank()) Text(notes, style = MaterialTheme.typography.bodyLarge, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun diaryDate(at: Long): String = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale(), "EEEdMMM"), locale()))

/** How it came out that day: a note, stars and a photo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryEntrySheet(entry: DiaryEntity, navigator: Navigator, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val dao = Graph.db.diary()
    var notes by rememberSaveable(entry.id) { mutableStateOf(entry.notes) }
    var rating by rememberSaveable(entry.id) { mutableIntStateOf(entry.rating) }
    var photo by rememberSaveable(entry.id) { mutableStateOf(entry.photo) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { scope.launch { Graph.photos.fromUri(it)?.let { photo = it } } } }
    // Leaving it is keeping it: nobody loses a note for closing the sheet
    fun close() {
        val changed = entry.copy(notes = notes.trim(), rating = rating, photo = photo)
        if (changed != entry) Graph.scope.launch {
            dao.upsert(changed)
            if (entry.photo != null && entry.photo != photo) Graph.photos.delete(entry.photo)
        }
        onDismiss()
    }
    ModalBottomSheet(onDismissRequest = ::close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                photo?.let { RecipePlate(it, PlateDrawing.PIZZA, Modifier.size(96.dp)) }
                Column {
                    Text(entry.title, style = MaterialTheme.typography.headlineSmall)
                    Text(diaryDate(entry.cookedAt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.how_was_it)) }, placeholder = { Text(stringResource(R.string.how_was_it_hint)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Row {
                (1..5).forEach { star ->
                    IconButton(onClick = { rating = if (rating == star) 0 else star }) { Icon(if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder, stringResource(R.string.stars_of_five, star), tint = MaterialTheme.colorScheme.primary) }
                }
                Spacer(Modifier.weight(1f))
                if (photo != null) IconButton(onClick = { photo = null }) { Icon(Icons.Rounded.HideImage, stringResource(R.string.remove_photo)) }
                IconButton(onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Icon(Icons.Rounded.AddAPhoto, stringResource(R.string.add_photo)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onDismiss(); Graph.scope.launch { dao.remove(entry); entry.photo?.let { Graph.photos.delete(it) } } }) { Icon(Icons.Rounded.Delete, stringResource(R.string.delete)) }
                if (entry.recipeId != null) TextButton(onClick = { close(); navigator.showRecipe(entry.recipeId) }) { Text(stringResource(R.string.open_recipe)) }
                Button(onClick = ::close, modifier = Modifier.weight(1f).height(56.dp)) { Text(stringResource(R.string.save), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}
