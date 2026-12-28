package dev.martinvergara.recetas.ui.recipes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.core.units.normalize
import dev.martinvergara.recetas.data.RecipeCard
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.Density
import dev.martinvergara.recetas.settings.Hand
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.settings.RecipeLayout
import dev.martinvergara.recetas.ui.EditRoute
import dev.martinvergara.recetas.ui.ImportRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.RecipeRoute
import dev.martinvergara.recetas.ui.components.EmptyState
import dev.martinvergara.recetas.ui.components.clearRows
import dev.martinvergara.recetas.ui.components.minutesText
import dev.martinvergara.recetas.ui.components.rememberHaptic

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
    var showSort by remember { mutableStateOf(false) }
    var showWhat by remember { mutableStateOf(false) }

    LaunchedEffect(query, cards) { matches = Graph.recipes.search(query) }

    val all = cards.orEmpty()
    val allTags = remember(all) { all.flatMap { it.tags }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
    val haveKeys = have.map { normalize(it) }
    val shown = remember(all, matches, quick.toList(), tags.toList(), sort, haveKeys) {
        all.asSequence()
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

    Box(Modifier.fillMaxSize()) {
        val compact = settings.density == Density.Compact
        LazyVerticalGrid(
            columns = if (settings.layout == RecipeLayout.Grid) GridCells.Adaptive(if (compact) 140.dp else 168.dp) else GridCells.Adaptive(360.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.statusBarsPadding().padding(top = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.tab_recipes), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            onUpdateSettings { it.copy(layout = if (it.layout == RecipeLayout.Grid) RecipeLayout.List else RecipeLayout.Grid) }
                        }) { Icon(if (settings.layout == RecipeLayout.Grid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView, stringResource(R.string.layout)) }
                        Box {
                            IconButton(onClick = { showSort = true }) { Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(R.string.sort)) }
                            DropdownMenu(showSort, { showSort = false }) {
                                Sort.entries.forEach { s ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(sortLabel(s))) },
                                        leadingIcon = { RadioButton(selected = s == sort, onClick = null) },
                                        onClick = { sort = s; showSort = false },
                                    )
                                }
                            }
                        }
                    }
                    if (all.isNotEmpty()) {
                        Text(
                            pluralStringResource(R.plurals.recipe_count, shown.size, shown.size),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = have.isNotEmpty(), onClick = { showWhat = true },
                                    label = { Text(if (have.isEmpty()) stringResource(R.string.what_to_cook) else stringResource(R.string.with_n_ingredients, have.size)) },
                                    leadingIcon = { Icon(Icons.Rounded.Kitchen, null, Modifier.size(18.dp)) },
                                )
                            }
                            items(Quick.entries) { q ->
                                FilterChip(
                                    selected = q in quick,
                                    onClick = { haptic(); if (q in quick) quick.remove(q) else quick.add(q) },
                                    label = { Text(stringResource(quickLabel(q))) },
                                )
                            }
                            items(allTags) { t ->
                                FilterChip(selected = t in tags, onClick = { haptic(); if (t in tags) tags.remove(t) else tags.add(t) }, label = { Text("#$t") })
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }

            if (cards != null && all.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(Icons.AutoMirrored.Rounded.MenuBook, stringResource(R.string.empty_recipes_title), stringResource(R.string.empty_recipes_body)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { navigator.open(EditRoute()) }) { Text(stringResource(R.string.new_recipe)) }
                            FilledTonalButton(onClick = { navigator.open(ImportRoute()) }) { Text(stringResource(R.string.import_link)) }
                        }
                    }
                }
            } else if (cards != null && shown.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(Icons.Rounded.Search, stringResource(R.string.no_results), stringResource(R.string.no_results_body))
                }
            }

            items(shown, key = { it.recipe.id }) { card ->
                val missing = if (haveKeys.isNotEmpty()) missing(card, haveKeys) else null
                if (settings.layout == RecipeLayout.Grid) {
                    GridCard(card, missing, compact, Modifier.animateItem()) { navigator.open(RecipeRoute(card.recipe.id)) }
                } else {
                    ListCard(card, missing, compact, Modifier.animateItem()) { navigator.open(RecipeRoute(card.recipe.id)) }
                }
            }
        }

        // Search and add, at the bottom where the thumb is
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val fab: @Composable () -> Unit = {
                FloatingActionButton(onClick = { haptic(); showAdd = true }) { Icon(Icons.Rounded.Add, stringResource(R.string.add_recipe)) }
            }
            if (settings.hand == Hand.Left) fab()
            Surface(shape = CircleShape, tonalElevation = 6.dp, shadowElevation = 4.dp, modifier = Modifier.weight(1f)) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_recipes)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (settings.hand == Hand.Right) fab()
        }
    }

    if (showAdd) {
        ModalBottomSheet(onDismissRequest = { showAdd = false }) {
            Column(Modifier.padding(bottom = 24.dp)) {
                ListItem(
                    colors = clearRows(),
                    headlineContent = { Text(stringResource(R.string.new_recipe)) },
                    supportingContent = { Text(stringResource(R.string.new_recipe_hint)) },
                    leadingContent = { Icon(Icons.Rounded.Edit, null) },
                    modifier = Modifier.clickable { showAdd = false; navigator.open(EditRoute()) },
                )
                ListItem(
                    colors = clearRows(),
                    headlineContent = { Text(stringResource(R.string.import_link)) },
                    supportingContent = { Text(stringResource(R.string.import_link_hint)) },
                    leadingContent = { Icon(Icons.Rounded.Link, null) },
                    modifier = Modifier.clickable { showAdd = false; navigator.open(ImportRoute()) },
                )
                ListItem(
                    colors = clearRows(),
                    headlineContent = { Text(stringResource(R.string.import_text)) },
                    supportingContent = { Text(stringResource(R.string.import_text_hint)) },
                    leadingContent = { Icon(Icons.Rounded.ContentPaste, null) },
                    modifier = Modifier.clickable { showAdd = false; navigator.open(ImportRoute(pasteMode = true)) },
                )
            }
        }
    }

    if (showWhat) {
        WhatToCookSheet(have, all, onDismiss = { showWhat = false })
    }
}

/** Ingredients of a recipe not covered by what the user has (staples and "to taste" don't count). */
private fun missing(card: RecipeCard, have: List<String>): List<String> =
    card.ingredientNames.zip(card.ingredientKeys).filter { (name, key) ->
        !Shopping.isStaple(name) && have.none { h -> normalize(name).contains(h) || key == IngredientParser.key(h) }
    }.map { it.first }.distinct()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhatToCookSheet(have: MutableList<String>, cards: List<RecipeCard>, onDismiss: () -> Unit) {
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
private fun GridCard(card: RecipeCard, missing: List<String>?, compact: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box {
            RecipeImage(card, Modifier.fillMaxWidth().aspectRatio(if (compact) 1.2f else 1f))
            if (card.recipe.favorite) {
                Icon(
                    Icons.Rounded.Favorite, null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape).padding(6.dp).size(16.dp),
                )
            }
        }
        Column(Modifier.padding(12.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(card.recipe.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            CardMeta(card, missing)
        }
    }
}

@Composable
private fun ListCard(card: RecipeCard, missing: List<String>?, compact: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RecipeImage(card, Modifier.size(if (compact) 56.dp else 76.dp).clip(RoundedCornerShape(16.dp)))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(card.recipe.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                CardMeta(card, missing)
            }
            if (card.recipe.favorite) Icon(Icons.Rounded.Favorite, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun CardMeta(card: RecipeCard, missing: List<String>?) {
    if (missing != null) {
        Text(
            if (missing.isEmpty()) stringResource(R.string.you_have_everything) else pluralStringResource(R.plurals.missing_n, missing.size, missing.size, missing.take(3).joinToString(", ")),
            style = MaterialTheme.typography.labelMedium,
            color = if (missing.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        card.recipe.totalMinutes?.let {
            Icon(Icons.Rounded.Schedule, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            Text(minutesText(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
        }
        if (card.recipe.rating > 0) {
            Icon(Icons.Rounded.Star, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.width(2.dp))
            Text("${card.recipe.rating}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The recipe's cover, or its initial on a tinted tile. */
@Composable
fun RecipeImage(card: RecipeCard, modifier: Modifier) {
    if (card.photo != null) {
        AsyncImage(model = Graph.photos.file(card.photo), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Text(
                card.recipe.title.take(1).uppercase(),
                style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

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
