package dev.martinvergara.recetas.ui.intake

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.core.drawing.PlateDrawing
import dev.martinvergara.recetas.data.InboxEntity
import dev.martinvergara.recetas.data.ReadRecipe
import dev.martinvergara.recetas.data.RecipeDraft
import dev.martinvergara.recetas.intake.Intake
import dev.martinvergara.recetas.intake.IntakeProblem
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.settings.toEnum
import dev.martinvergara.recetas.ui.Drafts
import dev.martinvergara.recetas.ui.EditRoute
import dev.martinvergara.recetas.ui.ImportInfo
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.Tab
import dev.martinvergara.recetas.ui.components.EmptyState
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.Plate
import dev.martinvergara.recetas.ui.components.RecipePlate
import dev.martinvergara.recetas.ui.components.decimalSeparator
import dev.martinvergara.recetas.ui.components.isSpanish
import dev.martinvergara.recetas.ui.tools.ToolScaffold
import kotlinx.coroutines.launch

/** What was shared or photographed and still has to be looked at. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(open: Long, navigator: Navigator) {
    val items by remember { Graph.db.inbox().observe() }.collectAsStateWithLifecycle(null)
    val reading by Intake.reading.collectAsStateWithLifecycle()
    val assistant by Assistant.ready.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val context = LocalContext.current
    val spanish = isSpanish()
    val decimal = decimalSeparator()
    val cup = LocalAppSettings.current.cup.system
    val removed = stringResource(R.string.item_removed)
    val undo = stringResource(R.string.undo)
    var stuck by remember { mutableStateOf<InboxEntity?>(null) }

    fun edit(item: InboxEntity, replace: Boolean = false) {
        val r = ReadRecipe.decode(item.draft)
        val source = if (Intake.linkIn(item.text) == null) item.text else ""
        val draft = r?.let { Graph.recipes.draftFrom(it.recipe, it.photos, spanish, decimal) } ?: RecipeDraft(sourceUrl = Intake.linkIn(item.text).orEmpty())
        val key = Drafts.put(draft, ImportInfo(r?.converted ?: 0, r?.approximate.orEmpty(), r?.doubts.orEmpty(), pages = item.pageFiles, text = source, inboxId = item.id))
        if (replace) navigator.replace(EditRoute(draftKey = key)) else navigator.open(EditRoute(draftKey = key))
    }

    // What was just added opens by itself when it is read
    val waited = items?.firstOrNull { it.id == open }
    LaunchedEffect(waited?.draft, waited?.problem) {
        if (waited == null) return@LaunchedEffect
        if (waited.draft.isNotEmpty()) edit(waited, replace = true) else if (waited.problem.isNotEmpty()) stuck = waited
    }

    ToolScaffold(stringResource(R.string.to_review), navigator::back) {
        val list = items.orEmpty()
        val ready = list.filter { it.draft.isNotEmpty() }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 8.dp, bottom = PanelOverlap + 16.dp)) {
            if (items != null && list.isEmpty()) item { EmptyState(Icons.Rounded.Inbox, stringResource(R.string.inbox_empty), stringResource(R.string.inbox_empty_body)) }
            items(list, key = { it.id }) { item ->
                InboxRow(item, item.id in reading, Modifier.animateItem(), onDelete = {
                    scope.launch {
                        Graph.db.inbox().delete(item.id)
                        snacks.show(removed, undo) { Graph.scope.launch { Graph.db.inbox().upsert(item) } }
                    }
                }) { if (item.draft.isNotEmpty()) edit(item) else if (item.id !in reading) stuck = item }
            }
        }
        AnimatedVisibility(ready.size > 1) {
            EnamelPanel {
                Button(
                    onClick = {
                        Graph.scope.launch {
                            ready.forEach { item ->
                                val r = ReadRecipe.decode(item.draft) ?: return@forEach
                                Graph.recipes.save(Graph.recipes.draftFrom(r.recipe, r.photos, spanish, decimal), cup, spanish)
                                Graph.db.inbox().delete(item.id)
                            }
                        }
                        navigator.home(Tab.Recipes)
                    },
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp).height(56.dp),
                ) { Text(stringResource(R.string.save_all_n, ready.size), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }

    stuck?.let { item ->
        val link = Intake.linkIn(item.text)
        fun go(action: () -> Unit) { stuck = null; action() }
        ModalBottomSheet(onDismissRequest = { stuck = null }) {
            Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 24.dp)) {
                Text(problemText(item.problem), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp))
                if (assistant) SheetAction(Icons.Rounded.AutoAwesome, stringResource(R.string.read_with_haiku), stringResource(if (item.pages.isNotBlank()) R.string.sends_pages else R.string.sends_text)) { go { Intake.read(item.id, true) } }
                SheetAction(Icons.Rounded.Refresh, stringResource(R.string.try_again)) { go { Intake.read(item.id) } }
                if (link != null) SheetAction(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.open_page), stringResource(R.string.open_page_body)) { go { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri())) } } }
                SheetAction(Icons.Rounded.Edit, stringResource(R.string.add_write), stringResource(R.string.write_with_original).takeIf { link == null }) { go { edit(item) } }
            }
        }
    }
}

@Composable
private fun InboxRow(item: InboxEntity, reading: Boolean, modifier: Modifier, onDelete: () -> Unit, onClick: () -> Unit) {
    val read = remember(item.draft) { ReadRecipe.decode(item.draft) }
    val title = item.title.ifBlank { Intake.linkIn(item.text)?.toUri()?.host?.removePrefix("www.") ?: item.text.lineSequence().firstOrNull { it.isNotBlank() } ?: stringResource(R.string.photo_pages) }
    Row(modifier.fillMaxWidth().clip(CircleShape).clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val page = item.pageFiles.firstOrNull()
        when {
            reading -> Plate(Modifier.size(68.dp)) { CircularProgressIndicator(Modifier.size(32.dp)) }
            page != null -> Plate(Modifier.size(68.dp)) { AsyncImage(Graph.pages.file(page), null, Modifier.fillMaxSize().padding(7.dp).clip(CircleShape), contentScale = ContentScale.Crop) }
            else -> RecipePlate(read?.photos?.firstOrNull(), remember(title, read) { PlateDrawing.of(title, read?.recipe?.ingredients?.map { it.name }.orEmpty()) }, Modifier.size(68.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    reading -> stringResource(R.string.reading)
                    item.draft.isNotEmpty() -> stringResource(R.string.ready_to_review)
                    else -> problemText(item.problem)
                },
                style = MaterialTheme.typography.bodyMedium, color = if (!reading && item.draft.isEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** A row of a sheet: what it does and, under it, what that means. */
@Composable
fun SheetAction(icon: ImageVector, title: String, body: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(role = Role.Button, onClick = onClick).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun problemText(name: String): String = stringResource(
    when (name.toEnum(IntakeProblem.FAILED)) {
        IntakeProblem.NO_RECIPE -> R.string.import_no_recipe
        IntakeProblem.BLOCKED -> R.string.import_blocked
        IntakeProblem.FAILED -> if (name.isEmpty()) R.string.not_read_yet else R.string.import_failed
        IntakeProblem.NO_TEXT -> R.string.no_text_found
        IntakeProblem.PHOTO_FAILED -> R.string.photo_failed
        IntakeProblem.READER_COMING -> R.string.reader_coming
        IntakeProblem.AI_KEY -> R.string.ai_bad_key
        IntakeProblem.AI_CREDIT -> R.string.ai_no_credit
        IntakeProblem.AI_BUSY -> R.string.ai_busy
        IntakeProblem.AI_OFFLINE -> R.string.ai_offline
        IntakeProblem.AI_REFUSED -> R.string.ai_refused
        IntakeProblem.AI_CUT -> R.string.ai_cut
        IntakeProblem.AI_CAP -> R.string.ai_cap_reached
        IntakeProblem.AI_OTHER -> R.string.ai_other
    },
)
