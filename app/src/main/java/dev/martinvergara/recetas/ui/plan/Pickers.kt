package dev.martinvergara.recetas.ui.plan

import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.ui.semantics.selected
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.units.normalize
import dev.martinvergara.recetas.data.CollectionEntity
import dev.martinvergara.recetas.data.CollectionRecipe
import dev.martinvergara.recetas.data.RecipeCard
import dev.martinvergara.recetas.ui.components.CheckCircle
import dev.martinvergara.recetas.ui.components.PillChoice
import dev.martinvergara.recetas.ui.components.PillField
import dev.martinvergara.recetas.ui.components.RecipePlate
import dev.martinvergara.recetas.ui.components.locale
import dev.martinvergara.recetas.ui.recipes.drawingOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/** Choose recipes from the list, looking them up by name. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipePicker(title: String, chosen: Set<Long>, onDismiss: () -> Unit, onPick: (RecipeCard) -> Unit) {
    val cards by remember { Graph.recipes.cards }.collectAsStateWithLifecycle(emptyList())
    var query by remember { mutableStateOf("") }
    val shown = remember(cards, query) { cards.filter { normalize(it.recipe.title).contains(normalize(query)) }.sortedBy { normalize(it.recipe.title) } }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(0.85f).imePadding()) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 20.dp))
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                items(shown, key = { it.recipe.id }) { card ->
                    val on = card.recipe.id in chosen
                    Row(
                        Modifier.animateItem().fillMaxWidth().clip(CircleShape).clickable { onPick(card) }.padding(vertical = 6.dp).semantics { selected = on },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        RecipePlate(card.photo, drawingOf(card), Modifier.size(56.dp))
                        Text(card.recipe.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (on) Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                    }
                }
            }
            Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                PillField(query, { query = it }, stringResource(R.string.search_recipes), Modifier.fillMaxWidth(), Icons.Rounded.Search) {}
            }
        }
    }
}

/** The collections a recipe is in, and a line to start another. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionsSheet(recipeId: Long, onDismiss: () -> Unit) {
    val dao = Graph.db.plan()
    val all by remember { dao.observeCollections() }.collectAsStateWithLifecycle(emptyList())
    val members by remember { dao.observeMembers() }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<CollectionEntity?>(null) }
    fun add() {
        val n = name.trim()
        if (n.isEmpty()) return
        name = ""
        scope.launch {
            dao.addCollection(CollectionEntity(name = n))
            dao.collections().firstOrNull { it.name == n }?.let { dao.addMembers(listOf(CollectionRecipe(it.id, recipeId))) }
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.imePadding().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.collections), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 4.dp))
            if (all.isEmpty()) Text(stringResource(R.string.collections_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp))
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(all, key = { it.id }) { c ->
                    val on = members.any { it.collectionId == c.id && it.recipeId == recipeId }
                    val count = members.count { it.collectionId == c.id }
                    Row(
                        Modifier.fillMaxWidth().clip(CircleShape).toggleable(on, role = Role.Checkbox) { scope.launch { if (on) dao.removeMember(c.id, recipeId) else dao.addMembers(listOf(CollectionRecipe(c.id, recipeId))) } }.heightIn(min = 56.dp).padding(start = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CheckCircle(on)
                        Spacer(Modifier.width(14.dp))
                        Text(c.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("$count", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { editing = c }) { Icon(Icons.Rounded.Edit, stringResource(R.string.edit), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PillField(name, { name = it }, stringResource(R.string.new_collection), Modifier.weight(1f), Icons.Rounded.Add) {}
                Button(onClick = ::add, enabled = name.isNotBlank(), modifier = Modifier.height(52.dp)) { Text(stringResource(R.string.add)) }
            }
        }
    }
    editing?.let { c ->
        var text by remember(c.id) { mutableStateOf(c.name) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.edit_collection)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(text, { text = it }, singleLine = true)
                    TextButton(onClick = { editing = null; scope.launch { dao.deleteCollection(c.id) } }) { Text(stringResource(R.string.delete_collection)) }
                }
            },
            confirmButton = { TextButton(onClick = { editing = null; scope.launch { dao.renameCollection(c.id, text.trim()) } }, enabled = text.isNotBlank()) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** The next seven days, to put a recipe in one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaySheet(onDismiss: () -> Unit, onDay: (Long) -> Unit) {
    val today = LocalDate.now().toEpochDay()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.which_day), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 4.dp))
            // The nearest day ends up closest to the thumb
            (6 downTo 0).forEach { i -> PillChoice(dayName(today + i), false, Modifier.fillMaxWidth()) { onDay(today + i) } }
        }
    }
}

@Composable
fun dayName(day: Long): String {
    val left = day - LocalDate.now().toEpochDay()
    if (left == 0L) return stringResource(R.string.today)
    if (left == 1L) return stringResource(R.string.tomorrow)
    return LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEEE d", locale())).replaceFirstChar { it.uppercase() }
}
