package dev.martinvergara.recetas.ui.shopping

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.core.units.Aisle
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.data.ShoppingActions
import dev.martinvergara.recetas.data.ShoppingItemEntity
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.Hand
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.CheckCircle
import dev.martinvergara.recetas.ui.components.EmptyState
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.PillField
import dev.martinvergara.recetas.ui.components.aisleName
import dev.martinvergara.recetas.ui.components.amountText
import dev.martinvergara.recetas.ui.components.rememberHaptic
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ShoppingScreen(navigator: Navigator, onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit) {
    val settings = LocalAppSettings.current
    val items by remember { Graph.db.shopping().observe() }.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val snacks = LocalSnacks.current
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val removedMsg = stringResource(R.string.item_removed)
    val undo = stringResource(R.string.undo)
    val all = items.orEmpty()
    val staples = all.filter { Shopping.isStaple(it.name) }
    val visible = if (settings.hideStaples) all - staples.toSet() else all
    val groups = visible.groupBy { runCatching { Aisle.valueOf(it.aisle) }.getOrDefault(Aisle.OTHER) }.toSortedMap()
    val shareText = shareText(visible)

    fun add() {
        val text = input.trim()
        if (text.isEmpty()) return
        input = ""
        scope.launch {
            val lines = text.split('\n', ';').map { it.trim() }.filter { it.isNotEmpty() }
            val parsed = lines.map { IngredientParser.parse(it, settings.cup.system) }
            ShoppingActions.add(parsed.map { IngredientData(it.amount.takeIf { _ -> it.unit != MetricUnit.TO_TASTE }, it.unit, it.name.ifBlank { it.original }) }, null)
        }
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = PanelOverlap + 16.dp)) {
            item {
                Row(Modifier.statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)) {
                    Text(stringResource(R.string.tab_shopping), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.alignByBaseline().weight(1f))
                    if (visible.isNotEmpty()) {
                        Text(
                            stringResource(R.string.n_of_total, visible.count { it.checked }, visible.size),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline(),
                        )
                    }
                }
            }
            if (items != null && visible.isEmpty()) {
                item { EmptyState(Icons.Rounded.ShoppingCart, stringResource(R.string.empty_shopping_title), stringResource(R.string.empty_shopping_body)) }
            }
            groups.forEach { (aisle, list) ->
                stickyHeader(key = "h-$aisle") {
                    Text(
                        aisleName(aisle),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                items(list.sortedBy { it.checked }, key = { it.id }) { item ->
                    ItemRow(item, Modifier.animateItem(), onCheck = {
                        haptic()
                        scope.launch { Graph.db.shopping().setChecked(item.id, !item.checked) }
                    }, onDelete = {
                        scope.launch {
                            Graph.db.shopping().delete(item.id)
                            snacks.show(removedMsg, undo) { scope.launch { Graph.db.shopping().upsert(listOf(item)) } }
                        }
                    })
                }
            }
            if (staples.isNotEmpty()) {
                item(key = "staples") {
                    FilterChip(
                        selected = settings.hideStaples,
                        onClick = { onUpdateSettings { it.copy(hideStaples = !it.hideStaples) } },
                        label = { Text(stringResource(R.string.hide_staples_n, staples.size)) },
                        modifier = Modifier.animateItem().padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
        // Add things, and what to do with the list, under the thumb
        EnamelPanel {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val addButton: @Composable () -> Unit = {
                    FilledIconButton(onClick = ::add, enabled = input.isNotBlank(), modifier = Modifier.size(52.dp), shape = CircleShape) { Icon(Icons.Rounded.Add, stringResource(R.string.add), Modifier.size(28.dp)) }
                }
                if (settings.hand == Hand.Left) addButton()
                PillField(input, { input = it }, stringResource(R.string.add_item_placeholder), Modifier.weight(1f), action = ImeAction.Done, onAction = ::add) {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more)) }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.clear_all)) }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, enabled = all.isNotEmpty(),
                                onClick = { menu = false; confirmClear = true },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.clear_checked)) }, leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null) }, enabled = all.any { it.checked },
                                onClick = { menu = false; scope.launch { Graph.db.shopping().clearChecked() } },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share)) }, leadingIcon = { Icon(Icons.Rounded.Share, null) }, enabled = visible.isNotEmpty(),
                                onClick = {
                                    menu = false
                                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText), null))
                                },
                            )
                        }
                    }
                }
                if (settings.hand == Hand.Right) addButton()
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_all_title)) },
            confirmButton = { TextButton(onClick = { confirmClear = false; scope.launch { Graph.db.shopping().clearAll() } }) { Text(stringResource(R.string.clear_all)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemRow(item: ShoppingItemEntity, modifier: Modifier, onCheck: () -> Unit, onDelete: () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { if (it == SwipeToDismissBoxValue.EndToStart) onDelete() },
        backgroundContent = {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 24.dp), contentAlignment = Alignment.CenterEnd) {
                Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        },
    ) {
        Surface(checked = item.checked, onCheckedChange = { onCheck() }, color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CheckCircle(item.checked)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.name, style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                        color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    if (item.recipes.isNotBlank()) {
                        Text(item.recipes.replace("\n", ", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
                val unit = runCatching { MetricUnit.valueOf(item.unit) }.getOrDefault(MetricUnit.TO_TASTE)
                if (unit != MetricUnit.TO_TASTE && item.amount != null) {
                    Text(
                        amountText(item.amount, unit), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold,
                        color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun shareText(items: List<ShoppingItemEntity>): String {
    val lines = items.filter { !it.checked }.map { item ->
        val unit = runCatching { MetricUnit.valueOf(item.unit) }.getOrDefault(MetricUnit.TO_TASTE)
        val amount = if (unit != MetricUnit.TO_TASTE && item.amount != null) " — ${amountText(item.amount, unit)}" else ""
        "☐ ${item.name}$amount"
    }
    return lines.joinToString("\n")
}
