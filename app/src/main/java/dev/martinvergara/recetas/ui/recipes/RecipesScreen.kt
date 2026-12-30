package dev.martinvergara.recetas.ui.recipes

import dev.martinvergara.recetas.plan.missing
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.core.drawing.PlateDrawing
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.core.units.normalize
import dev.martinvergara.recetas.data.RecipeCard
import dev.martinvergara.recetas.plan.suggestions
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.Density
import dev.martinvergara.recetas.settings.Hand
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.settings.RecipeLayout
import dev.martinvergara.recetas.ui.EditRoute
import dev.martinvergara.recetas.ui.ImportRoute
import dev.martinvergara.recetas.ui.InboxRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.ScanRoute
import dev.martinvergara.recetas.ui.TimersRoute
import dev.martinvergara.recetas.ui.components.EmptyState
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.LocalPlateTravel
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.PillChoice
import dev.martinvergara.recetas.ui.components.PillField
import dev.martinvergara.recetas.ui.components.Plate
import dev.martinvergara.recetas.ui.components.RecipePlate
import dev.martinvergara.recetas.ui.components.TimerPill
import dev.martinvergara.recetas.ui.components.minutesText
import dev.martinvergara.recetas.ui.components.rememberHaptic
import dev.martinvergara.recetas.ui.components.travels
import dev.martinvergara.recetas.ui.openFiles
import dev.martinvergara.recetas.ui.plan.TodayPlates
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class Sort { Recent, Alphabetical, MostCooked, Rating }

private enum class Quick { Favorites, Quick30, WithPhoto, NeverCooked }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesScreen(navigator: Navigator, onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit) {
    val settings = LocalAppSettings.current
    val haptic = rememberHaptic()
    val cards by remember { Graph.recipes.cards }.collectAsStateWithLifecycle(null)
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(Sort.Recent) }
    val quick = remember { mutableStateListOf<Quick>() }
    val tags = remember { mutableStateListOf<String>() }
    val have = remember { mutableStateListOf<String>() }
    var matches by remember { mutableStateOf<Set<Long>?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var showView by remember { mutableStateOf(false) }
    var showWhat by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    val waiting by remember { Graph.db.inbox().count() }.collectAsStateWithLifecycle(0)
    val assistant by Assistant.ready.collectAsStateWithLifecycle()
    val pantryItems by remember { Graph.db.plan().observePantry() }.collectAsStateWithLifecycle(emptyList())
    val pantry = remember(pantryItems) { pantryItems.map { it.name } }
    val collections by remember { Graph.db.plan().observeCollections() }.collectAsStateWithLifecycle(emptyList())
    val members by remember { Graph.db.plan().observeMembers() }.collectAsStateWithLifecycle(emptyList())
    var collection by rememberSaveable { mutableStateOf<Long?>(null) }
    val inCollection = remember(members, collection) { collection?.let { c -> members.filter { it.collectionId == c }.map { it.recipeId }.toSet() } }
    LaunchedEffect(collections) { if (collections.isNotEmpty() && collections.none { it.id == collection }) collection = null }
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val notRecipe = stringResource(R.string.file_not_recipe)
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch { openFiles(uris, navigator) { snacks.show(notRecipe) } }
    }

    val compact = settings.density == Density.Compact

    LaunchedEffect(query, cards) { matches = Graph.recipes.search(query) }

    val all = cards.orEmpty()
    val allTags = remember(all) { all.flatMap { it.tags }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
    // What was said, plus what is always there
    val haveKeys = if (have.isEmpty()) emptyList() else have + pantry
    val today = remember(all, pantry) { if (all.size < 4) emptyList() else suggestions(all, pantry) }
    val shown = remember(all, matches, quick.toList(), tags.toList(), sort, haveKeys, inCollection) {
        all.asSequence()
            .filter { inCollection == null || it.recipe.id in inCollection }
            .filter { matches == null || it.recipe.id in matches!! }
            .filter { c -> tags.all { it in c.tags } }
            .filter { c ->
                quick.all { q ->
                    when (q) {
                        Quick.Favorites -> c.recipe.favorite
                        Quick.Quick30 -> (c.recipe.activeMinutes ?: Int.MAX_VALUE) <= 30
                        Quick.WithPhoto -> c.photo != null
                        Quick.NeverCooked -> c.recipe.cookCount == 0
                    }
                }
            }
            .toList()
            .let { list ->
                if (haveKeys.isNotEmpty()) list.sortedBy { missing(it, haveKeys).size }
                else when (sort) {
                    Sort.Recent -> list.sortedByDescending { it.recipe.updatedAt }
                    Sort.Alphabetical -> list.sortedBy { normalize(it.recipe.title) }
                    Sort.MostCooked -> list.sortedByDescending { it.recipe.cookCount }
                    Sort.Rating -> list.sortedByDescending { it.recipe.rating }
                }
            }
    }

    // Bring the recipe that was just saved into view, so its plate is seen landing
    val grid = rememberLazyGridState()
    val landed = navigator.landed
    LaunchedEffect(landed, shown) {
        val index = shown.indexOfFirst { it.recipe.id == landed }
        // Not right at the top edge: the clock is there
        if (index == 0 && today.isEmpty()) grid.scrollToItem(0) else if (index >= 0) grid.scrollToItem(index + if (today.isEmpty()) 1 else 2, -400)
    }

    val list: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = if (settings.layout == RecipeLayout.Grid) GridCells.Adaptive(if (compact) 104.dp else 148.dp) else GridCells.Adaptive(320.dp),
                state = grid,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = PanelOverlap + 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(if (settings.layout == RecipeLayout.Grid) 16.dp else 0.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.statusBarsPadding().padding(top = 24.dp, bottom = 8.dp)) {
                        Text(stringResource(R.string.tab_recipes), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.alignByBaseline().weight(1f))
                        if (all.isNotEmpty()) {
                            Text(
                                if (shown.size == all.size) pluralStringResource(R.plurals.saved_n, all.size, all.size) else stringResource(R.string.n_of_total, shown.size, all.size),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline(),
                            )
                        }
                    }
                }

                if (today.isNotEmpty() && query.isBlank() && have.isEmpty() && quick.isEmpty() && tags.isEmpty() && collection == null) {
                    item(span = { GridItemSpan(maxLineSpan) }) { TodayPlates(all, today) { navigator.openRecipe(it) } }
                }
                if (cards != null && all.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { NoRecipes() }
                } else if (cards != null && shown.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(Icons.Rounded.Search, stringResource(R.string.no_results), stringResource(R.string.no_results_body))
                    }
                }

                items(shown, key = { it.recipe.id }) { card ->
                    val missing = if (haveKeys.isNotEmpty()) missing(card, haveKeys) else null
                    val id = card.recipe.id
                    val isOpen = navigator.wide && id == (navigator.selected ?: shown.first().recipe.id)
                    val settle = Modifier.settles(id == landed) { if (navigator.landed == id) navigator.landed = null }
                    if (settings.layout == RecipeLayout.Grid) {
                        GridPlate(card, missing, compact, isOpen, Modifier.animateItem(), settle, id == landed) { navigator.openRecipe(card) }
                    } else {
                        PlateRow(card, missing, compact, isOpen, Modifier.animateItem(), settle, id == landed) { navigator.openRecipe(card) }
                    }
                }
            }

            // Search and add, at the bottom where the thumb is
            EnamelPanel {
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
                    TimerPill { navigator.open(TimersRoute) }
                    AnimatedVisibility(have.isNotEmpty() || quick.isNotEmpty() || tags.isNotEmpty() || collection != null || waiting > 0) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (waiting > 0) item { AssistChip(onClick = { navigator.open(InboxRoute()) }, label = { Text(pluralStringResource(R.plurals.to_review_n, waiting, waiting)) }, leadingIcon = { Icon(Icons.Rounded.Inbox, null, Modifier.size(18.dp)) }) }
                            collections.firstOrNull { it.id == collection }?.let { c -> item { ActiveChip(c.name) { collection = null } } }
                            if (have.isNotEmpty()) item { ActiveChip(stringResource(R.string.with_n_ingredients, have.size)) { have.clear() } }
                            items(quick.toList()) { q -> ActiveChip(stringResource(quickLabel(q))) { quick.remove(q) } }
                            items(tags.toList()) { t -> ActiveChip("#$t") { tags.remove(t) } }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val add: @Composable () -> Unit = {
                            FilledIconButton(onClick = { haptic(); showAdd = true }, modifier = Modifier.size(52.dp), shape = CircleShape) {
                                Icon(Icons.Rounded.Add, stringResource(R.string.add_recipe), Modifier.size(28.dp))
                            }
                        }
                        if (settings.hand == Hand.Left) add()
                        PillField(query, { query = it }, stringResource(R.string.search_recipes), Modifier.weight(1f), Icons.Rounded.Search) {
                            if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) }
                            else IconButton(onClick = { showView = true }) { Icon(Icons.Rounded.Tune, stringResource(R.string.view_options)) }
                        }
                        if (settings.hand == Hand.Right) add()
                    }
                }
            }
        }
    }

    if (navigator.wide && all.isNotEmpty()) {
        // Both show at once, so no plate travels
        CompositionLocalProvider(LocalPlateTravel provides null) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                list(Modifier.width(400.dp))
                val open = navigator.selected?.takeIf { id -> all.any { it.recipe.id == id } } ?: shown.firstOrNull()?.recipe?.id
                AnimatedContent(open, Modifier.weight(1f), transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "recipe") { id ->
                    if (id != null) RecipeDetailScreen(id, navigator, embedded = true) else Box(Modifier.fillMaxSize())
                }
            }
        }
    } else {
        list(Modifier)
    }

    if (showAdd) {
        ModalBottomSheet(onDismissRequest = { showAdd = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.add_recipe), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                fun go(route: NavKey) {
                    showAdd = false
                    navigator.open(route)
                }
                if (waiting > 0) {
                    FilledTonalButton(onClick = { go(InboxRoute()) }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text(pluralStringResource(R.plurals.to_review_n, waiting, waiting), style = MaterialTheme.typography.titleMedium) }
                }
                if (assistant) AddPill(Icons.Rounded.AutoAwesome, stringResource(R.string.add_create), stringResource(R.string.add_create_hint)) { showAdd = false; showCreate = true }
                AddPill(Icons.Rounded.Edit, stringResource(R.string.add_write), stringResource(R.string.add_write_hint)) { go(EditRoute()) }
                AddPill(Icons.Rounded.Mic, stringResource(R.string.add_dictate), stringResource(R.string.add_dictate_hint)) { go(ImportRoute(pasteMode = true, dictate = true)) }
                AddPill(Icons.Rounded.ContentPaste, stringResource(R.string.add_text), stringResource(R.string.import_text_hint)) { go(ImportRoute(pasteMode = true)) }
                AddPill(Icons.Rounded.FileOpen, stringResource(R.string.add_file), stringResource(R.string.add_file_hint)) { showAdd = false; files.launch(arrayOf("*/*")) }
                AddPill(Icons.Rounded.Link, stringResource(R.string.add_link), stringResource(R.string.add_link_hint)) { go(ImportRoute()) }
                AddPill(Icons.Rounded.PhotoCamera, stringResource(R.string.add_photos), stringResource(R.string.add_photos_hint)) { go(ScanRoute(camera = true)) }
            }
        }
    }

    if (showView) {
        ModalBottomSheet(onDismissRequest = { showView = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val label: @Composable (Int) -> Unit = { Text(stringResource(it), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
                Text(stringResource(R.string.view_options), style = MaterialTheme.typography.headlineMedium)
                label(R.string.show_only)
                FlowChips(Quick.entries + allTags) { f ->
                    val on = if (f is Quick) f in quick else f in tags
                    FilterChip(
                        selected = on,
                        onClick = {
                            haptic()
                            if (f is Quick) { if (on) quick.remove(f) else quick.add(f) } else { if (on) tags.remove(f) else tags.add(f as String) }
                        },
                        label = { Text(if (f is Quick) stringResource(quickLabel(f)) else "#$f") },
                    )
                }
                if (collections.isNotEmpty()) {
                    label(R.string.collections)
                    FlowChips(collections) { c -> FilterChip(selected = c.id == collection, onClick = { haptic(); collection = if (c.id == collection) null else c.id }, label = { Text(c.name) }) }
                }
                label(R.string.sort)
                Sort.entries.chunked(2).forEach { pair ->
                    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { s -> PillChoice(stringResource(sortLabel(s)), s == sort, Modifier.weight(1f)) { sort = s } }
                    }
                }
                label(R.string.layout)
                Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChoice(stringResource(R.string.layout_list), settings.layout == RecipeLayout.List, Modifier.weight(1f)) { onUpdateSettings { it.copy(layout = RecipeLayout.List) } }
                    PillChoice(stringResource(R.string.layout_grid), settings.layout == RecipeLayout.Grid, Modifier.weight(1f)) { onUpdateSettings { it.copy(layout = RecipeLayout.Grid) } }
                }
                Button(onClick = { showView = false; showWhat = true }, modifier = Modifier.padding(top = 16.dp).fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Rounded.Kitchen, null)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.what_to_cook), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    if (showWhat) {
        WhatToCookSheet(have, all, onCreate = if (assistant) ({ showWhat = false; showCreate = true }) else null, onDismiss = { showWhat = false })
    }
    if (showCreate) CreateSheet((have + pantry).distinct(), navigator) { showCreate = false }
}

/** An empty plate: the add button under it says the rest. */
@Composable
private fun NoRecipes() {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp, start = 24.dp, end = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Plate(Modifier.size(170.dp)) {
            Box(Modifier.fillMaxSize(0.82f).border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.empty_recipes_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(stringResource(R.string.empty_recipes_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ActiveChip(text: String, onRemove: () -> Unit) {
    InputChip(selected = true, onClick = onRemove, label = { Text(text) }, trailingIcon = { Icon(Icons.Rounded.Close, stringResource(R.string.remove), Modifier.size(16.dp)) })
}

@Composable
private fun AddPill(icon: ImageVector, title: String, hint: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(scheme.primary).clickable(role = Role.Button, onClick = onClick).heightIn(min = 64.dp).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = scheme.onPrimary)
        Spacer(Modifier.width(16.dp))
        Text(title, color = scheme.onPrimary, style = MaterialTheme.typography.titleLarge)
        Text(hint, color = scheme.onPrimary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(start = 16.dp))
    }
}

/** The plate of a new recipe is put down on the table: it comes from above, with a short tick when it lands. */
@Composable
private fun Modifier.settles(landing: Boolean, onLanded: () -> Unit): Modifier {
    val scale = remember { Animatable(1f) }
    var waiting by remember(landing) { mutableStateOf(landing) }
    val haptic = rememberHaptic()
    val page = LocalNavAnimatedContentScope.current.transition
    LaunchedEffect(landing) {
        if (!landing) return@LaunchedEffect
        var ticked = false
        scale.snapTo(1.6f)
        // Once the list is still, or nobody would see it
        snapshotFlow { page.isRunning }.first { !it }
        waiting = false
        scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f)) { if (!ticked && value <= 1f) { ticked = true; haptic() } }
        onLanded()
    }
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value; alpha = if (waiting) 0f else 1f }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhatToCookSheet(have: MutableList<String>, cards: List<RecipeCard>, onCreate: (() -> Unit)?, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val suggestions = remember(cards) {
        cards.flatMap { it.ingredientNames }.filter { !Shopping.isStaple(it) }.groupingBy { normalize(it) }.eachCount()
            .entries.sortedByDescending { it.value }.take(24).map { it.key }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.what_to_cook), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.what_to_cook_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.what_to_cook_placeholder)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    text.split(',').map { it.trim() }.filter { it.isNotEmpty() && it !in have }.forEach { have.add(it) }
                    text = ""
                }),
            )
            if (have.isNotEmpty()) {
                FlowChips(have.toList()) { item -> InputChip(selected = true, onClick = { have.remove(item) }, label = { Text(item) }, trailingIcon = { Icon(Icons.Rounded.Close, null, Modifier.size(16.dp)) }) }
            }
            val rest = suggestions.filter { s -> have.none { normalize(it) == s } }
            if (rest.isNotEmpty()) {
                Text(stringResource(R.string.suggestions), style = MaterialTheme.typography.labelLarge)
                FlowChips(rest) { s -> AssistChip(onClick = { have.add(s) }, label = { Text(s) }) }
            }
            Row {
                TextButton(onClick = { have.clear() }) { Text(stringResource(R.string.clear)) }
                Spacer(Modifier.weight(1f))
                if (onCreate != null) TextButton(onClick = onCreate) { Text(stringResource(R.string.create_action)) }
                FilledTonalButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun <T> FlowChips(items: List<T>, chip: @Composable (T) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items.forEach { chip(it) } }
}

@Composable
private fun GridPlate(card: RecipeCard, missing: List<String>?, compact: Boolean, selected: Boolean, modifier: Modifier, plate: Modifier, landing: Boolean, onClick: () -> Unit) {
    Column(
        modifier.fillMaxWidth().then(if (landing) Modifier else Modifier.clip(MaterialTheme.shapes.extraLarge)).semantics { if (selected) this.selected = true }.clickable(onClick = onClick).padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RecipePlate(card.photo, drawingOf(card), Modifier.fillMaxWidth().aspectRatio(1f).then(plate).travels(card.recipe.id, LocalNavAnimatedContentScope.current))
        Spacer(Modifier.height(8.dp))
        Text(card.recipe.title, style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, color = if (selected) MaterialTheme.colorScheme.primary else Color.Unspecified)
        CardMeta(card, missing, short = true)
    }
}

@Composable
private fun PlateRow(card: RecipeCard, missing: List<String>?, compact: Boolean, selected: Boolean, modifier: Modifier, plate: Modifier, landing: Boolean, onClick: () -> Unit) {
    val fill by animateColorAsState(if (selected) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0f), label = "row")
    Row(
        modifier.fillMaxWidth().then(if (landing) Modifier else Modifier.clip(CircleShape)).background(fill, CircleShape).semantics { if (selected) this.selected = true }.clickable(onClick = onClick).padding(vertical = if (compact) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RecipePlate(card.photo, drawingOf(card), Modifier.size(if (compact) 52.dp else 68.dp).then(plate).travels(card.recipe.id, LocalNavAnimatedContentScope.current))
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Text(card.recipe.title, style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            CardMeta(card, missing)
        }
        if (card.recipe.favorite) Icon(Icons.Rounded.Favorite, stringResource(R.string.favorite), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 16.dp).size(18.dp))
    }
}

@Composable
private fun CardMeta(card: RecipeCard, missing: List<String>?, short: Boolean = false) {
    val r = card.recipe
    val style = MaterialTheme.typography.bodyMedium
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    if (missing != null) {
        Text(
            if (missing.isEmpty()) stringResource(R.string.you_have_everything) else pluralStringResource(R.plurals.missing_n, missing.size, missing.size, missing.take(3).joinToString(", ")),
            style = style, color = if (missing.isEmpty()) MaterialTheme.colorScheme.primary else soft, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        return
    }
    val made = r.lastCookedAt?.let { daysSince(it) }?.takeIf { !short && it in 0..30 }
    val text = when {
        made == 0 -> stringResource(R.string.made_today)
        made == 1 -> stringResource(R.string.made_yesterday)
        made != null -> pluralStringResource(R.plurals.made_days_ago, made, made)
        else -> r.totalMinutes?.let { minutesText(it) }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (text != null) Text(text, style = style, color = soft, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (r.rating > 0) {
            if (text != null) Spacer(Modifier.width(10.dp))
            Icon(Icons.Rounded.Star, stringResource(R.string.rating), Modifier.size(14.dp), tint = soft)
            Spacer(Modifier.width(2.dp))
            Text("${r.rating}", style = style, color = soft)
        }
    }
}

private fun daysSince(at: Long): Int {
    val zone = ZoneId.systemDefault()
    return ChronoUnit.DAYS.between(Instant.ofEpochMilli(at).atZone(zone).toLocalDate(), LocalDate.now(zone)).toInt()
}

@Composable
fun drawingOf(card: RecipeCard): PlateDrawing = remember(card.recipe.title, card.ingredientNames) { PlateDrawing.of(card.recipe.title, card.ingredientNames) }

private fun sortLabel(s: Sort) = when (s) {
    Sort.Recent -> R.string.sort_recent
    Sort.Alphabetical -> R.string.sort_alpha
    Sort.MostCooked -> R.string.sort_cooked
    Sort.Rating -> R.string.sort_rating
}

private fun quickLabel(q: Quick) = when (q) {
    Quick.Favorites -> R.string.filter_favorites
    Quick.Quick30 -> R.string.filter_quick
    Quick.WithPhoto -> R.string.filter_photo
    Quick.NeverCooked -> R.string.filter_never
}
