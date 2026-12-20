package dev.martinvergara.recetas.ui.recipes

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.dough.DoughCalculator
import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.scale.Pan
import dev.martinvergara.recetas.core.scale.Scaler
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.data.FullRecipe
import dev.martinvergara.recetas.data.ShoppingActions
import dev.martinvergara.recetas.data.StepEntity
import dev.martinvergara.recetas.data.toData
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.timers.Timers
import dev.martinvergara.recetas.ui.CookRoute
import dev.martinvergara.recetas.ui.EditRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.Tab
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.amountText
import dev.martinvergara.recetas.ui.components.decimalSeparator
import dev.martinvergara.recetas.ui.components.isSpanish
import dev.martinvergara.recetas.ui.components.minutesText
import dev.martinvergara.recetas.ui.components.number
import dev.martinvergara.recetas.ui.components.rememberHaptic
import dev.martinvergara.recetas.ui.components.rememberWithNotifications
import dev.martinvergara.recetas.ui.components.spoonHintText
import dev.martinvergara.recetas.ui.components.styleName
import dev.martinvergara.recetas.ui.dough.DoughSession
import dev.martinvergara.recetas.ui.dough.decodeParams
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun RecipeDetailScreen(id: Long, navigator: Navigator) {
    val full by remember(id) { Graph.recipes.observe(id) }.collectAsStateWithLifecycle(null)
    val recipe = full ?: run {
        Box(Modifier.fillMaxSize())
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val haptic = rememberHaptic()
    val spanish = isSpanish()
    val decimal = decimalSeparator()
    val r = recipe.recipe
    var factor by rememberSaveable(id) { mutableDoubleStateOf(1.0) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var scaleSheet by remember { mutableStateOf(false) }
    var haveFor by remember { mutableStateOf<IngredientData?>(null) }
    val ingredients = remember(recipe.ingredients, factor) { recipe.ingredients.map { Scaler.scale(it.toData(), factor) } }
    val addedMsg = stringResource(R.string.added_to_shopping)
    val deletedMsg = stringResource(R.string.recipe_deleted)
    val undo = stringResource(R.string.undo)
    val cookedMsg = stringResource(R.string.marked_cooked)

    Scaffold(
        bottomBar = {
            BottomAppBar(
                actions = {
                    IconButton(onClick = { haptic(); scope.launch { Graph.recipes.setFavorite(id, !r.favorite) } }) {
                        Icon(if (r.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, stringResource(R.string.favorite), tint = if (r.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        scope.launch {
                            ShoppingActions.add(ingredients, r.title)
                            snacks.show(addedMsg)
                        }
                    }) { Icon(Icons.Rounded.AddShoppingCart, stringResource(R.string.add_to_shopping)) }
                    IconButton(onClick = {
                        val text = shareText(recipe, ingredients, spanish, decimal)
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, r.title).putExtra(Intent.EXTRA_TEXT, text), null))
                    }) { Icon(Icons.Rounded.Share, stringResource(R.string.share)) }
                    IconButton(onClick = { navigator.open(EditRoute(id)) }) { Icon(Icons.Rounded.Edit, stringResource(R.string.edit)) }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more)) }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.mark_cooked)) },
                                leadingIcon = { Icon(Icons.Rounded.CheckCircle, null) },
                                onClick = { menu = false; scope.launch { Graph.recipes.markCooked(id); snacks.show(cookedMsg) } },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete)) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                onClick = { menu = false; confirmDelete = true },
                            )
                        }
                    }
                },
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = { navigator.open(CookRoute(id, factor)) },
                        icon = { Icon(Icons.Rounded.PlayArrow, null) },
                        text = { Text(stringResource(R.string.start_cooking)) },
                    )
                },
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            val wide = maxWidth > 720.dp
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Header(recipe, navigator)
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    MetaRow(recipe)
                    if (r.description.isNotBlank()) Text(r.description, style = MaterialTheme.typography.bodyLarge)
                    if (recipe.tags.isNotEmpty()) FlowChips(recipe.tags) { SuggestionChip(onClick = {}, label = { Text("#$it") }) }
                    ServingsRow(r.servings, r.yieldText, factor, onFactor = { haptic(); factor = it }, onMore = { scaleSheet = true })
                    if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Column(Modifier.weight(1f)) { IngredientsList(ingredients, recipe.ingredients.map { it.toData() }, factor) { haveFor = it } }
                            Column(Modifier.weight(1.3f)) { StepsList(recipe.steps) }
                        }
                    } else {
                        IngredientsList(ingredients, recipe.ingredients.map { it.toData() }, factor) { haveFor = it }
                        r.doughFormulaId?.let { LinkedDough(it, factor, navigator) }
                        StepsList(recipe.steps)
                    }
                    if (r.notes.isNotBlank()) {
                        Text(stringResource(R.string.notes), style = MaterialTheme.typography.titleLarge)
                        Text(r.notes, style = MaterialTheme.typography.bodyLarge)
                    }
                    if (r.cookCount > 0) {
                        Text(
                            pluralStringResource(R.plurals.cooked_times, r.cookCount, r.cookCount),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_recipe_title)) },
            text = { Text(stringResource(R.string.delete_recipe_body, r.title)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    val snapshot = recipe
                    navigator.back()
                    Graph.scope.launch {
                        Graph.recipes.delete(id)
                        snacks.show(deletedMsg, undo) { Graph.scope.launch { Graph.recipes.restore(snapshot) } }
                    }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (scaleSheet) {
        ScaleSheet(onDismiss = { scaleSheet = false }, onFactor = { factor = it; scaleSheet = false })
    }

    haveFor?.let { ing ->
        HaveDialog(ing, onDismiss = { haveFor = null }) { have ->
            factor = Scaler.byIngredient(ing, have)
            haveFor = null
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Header(recipe: FullRecipe, navigator: Navigator) {
    val r = recipe.recipe
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Box {
        if (recipe.photos.isNotEmpty()) {
            val pager = rememberPagerState { recipe.photos.size }
            HorizontalPager(pager, Modifier.fillMaxWidth().aspectRatio(4f / 3f)) { page ->
                AsyncImage(Graph.photos.file(recipe.photos[page].fileName), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            if (recipe.photos.size > 1) {
                Row(Modifier.align(Alignment.BottomCenter).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(recipe.photos.size) { i ->
                        Box(Modifier.size(if (i == pager.currentPage) 10.dp else 7.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = if (i == pager.currentPage) 1f else 0.6f), CircleShape))
                    }
                }
            }
        } else {
            Spacer(Modifier.statusBarsPadding().height(56.dp))
        }
        FilledTonalIconButton(
            onClick = navigator::back,
            modifier = Modifier.statusBarsPadding().padding(8.dp),
        ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
    }
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(r.title, style = MaterialTheme.typography.headlineMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            (1..5).forEach { star ->
                Icon(
                    if (star <= r.rating) Icons.Rounded.Star else Icons.Rounded.StarBorder, null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(28.dp).clickable { scope.launch { Graph.recipes.setRating(r.id, if (r.rating == star) 0 else star) } }.padding(2.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            if (r.sourceUrl.isNotBlank()) {
                TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, r.sourceUrl.toUri())) } }) {
                    Text(r.sourceName.ifBlank { stringResource(R.string.source) }, maxLines = 1)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.OpenInNew, null, Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MetaRow(recipe: FullRecipe) {
    val r = recipe.recipe
    val items = listOfNotNull(
        r.prepMinutes?.let { R.string.prep to it },
        r.cookMinutes?.let { R.string.cook to it },
        r.restMinutes?.let { R.string.rest to it },
    )
    if (items.isEmpty()) return
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            items.forEach { (label, minutes) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(minutesText(minutes), style = MaterialTheme.typography.titleMedium)
                }
            }
            if (items.size > 1) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.total), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(minutesText(items.sumOf { it.second }), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun ServingsRow(servings: Double?, yieldText: String, factor: Double, onFactor: (Double) -> Unit, onMore: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Restaurant, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (servings != null) {
                    Text(
                        pluralStringResource(R.plurals.servings_n, kotlin.math.ceil(servings * factor).toInt(), number(servings * factor)),
                        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                } else {
                    Text(stringResource(R.string.scale_factor, number(factor, 2)), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                if (yieldText.isNotBlank()) Text(yieldText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                AnimatedVisibility(factor != 1.0) {
                    Text(
                        stringResource(R.string.scaled_reset, number(factor, 2)), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onFactor(1.0) },
                    )
                }
            }
            val step = if (servings != null && servings > 0) 1.0 / servings else 0.5
            FilledIconButton(onClick = { onFactor((factor - step).coerceAtLeast(step)) }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface)) {
                Icon(Icons.Rounded.Remove, stringResource(R.string.less))
            }
            FilledIconButton(onClick = { onFactor(factor + step) }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface)) {
                Icon(Icons.Rounded.Add, stringResource(R.string.more_amount))
            }
            IconButton(onClick = onMore) { Icon(Icons.Rounded.Straighten, stringResource(R.string.scale_by_pan)) }
        }
    }
}

@Composable
private fun IngredientsList(items: List<IngredientData>, originals: List<IngredientData>, factor: Double, onHave: (IngredientData) -> Unit) {
    val settings = LocalAppSettings.current
    val crossed = remember { mutableStateListOf<Int>() }
    Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(R.string.ingredients), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.ingredients_hint), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        var section = ""
        items.forEachIndexed { i, ing ->
            if (ing.section != section) {
                section = ing.section
                if (section.isNotEmpty()) Text(section, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
            }
            val done = i in crossed
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).combinedClickable(onClick = { if (done) crossed.remove(i) else crossed.add(i) }, onLongClick = { onHave(originals[i]) }).padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    amountText(ing.amount, ing.unit, ing.amountMax),
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.widthIn(min = 76.dp).padding(end = 12.dp),
                    color = if (done) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        ing.name + if (ing.note.isNotBlank()) ", ${ing.note}" else "",
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        color = if (done) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                    )
                    val hint = if (settings.spoonHints && ing.unit == MetricUnit.ML && (ing.amount ?: 0.0) < 300) ing.amount?.let { spoonHintText(it, settings.cup.system) } else null
                    val orig = if (ing.converted && factor == 1.0 && ing.original.isNotBlank()) stringResource(R.string.original_was, ing.original) else null
                    listOfNotNull(hint, orig).takeIf { it.isNotEmpty() }?.let {
                        Text(it.joinToString(" · "), style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepsList(steps: List<StepEntity>) {
    val context = LocalContext.current
    val snacks = LocalSnacks.current
    val scope = rememberCoroutineScope()
    val startedMsg = stringResource(R.string.timer_started)
    var pending by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val start = rememberWithNotifications {
        pending?.let { (label, ms) -> scope.launch { Timers.start(context, label, ms); snacks.show(startedMsg) } }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.steps), style = MaterialTheme.typography.titleLarge)
        var section = ""
        steps.forEachIndexed { i, step ->
            if (step.section != section) {
                section = step.section
                if (section.isNotEmpty()) Text(section, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            Row {
                Box(Modifier.size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(step.text, style = MaterialTheme.typography.bodyLarge)
                    val durations = remember(step.text) { Durations.find(step.text) }
                    if (durations.isNotEmpty()) {
                        FlowChips(durations) { d ->
                            AssistChip(
                                onClick = { pending = stepLabel(step.text, i) to (d.maxSeconds ?: d.seconds) * 1000; start() },
                                label = { Text(Durations.format(d.maxSeconds ?: d.seconds)) },
                                leadingIcon = { Icon(Icons.Rounded.Timer, null, Modifier.size(AssistChipDefaults.IconSize)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A short label for a timer started from a step: its first words. */
fun stepLabel(text: String, index: Int): String {
    val words = text.split(' ').take(5).joinToString(" ").trimEnd(',', '.', ':')
    return "${index + 1}. $words"
}

@Composable
private fun LinkedDough(formulaId: Long, factor: Double, navigator: Navigator) {
    val formula by remember(formulaId) { Graph.db.dough().observeFormula(formulaId) }.collectAsStateWithLifecycle(null)
    val f = formula ?: return
    val params = remember(f.params) { decodeParams(f.params) } ?: return
    val result = remember(params) { DoughCalculator.calculate(params) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalPizza, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                Text(
                    "${styleName(params.style)} · ${dev.martinvergara.recetas.ui.components.grams(result.totalDough * factor)}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            FilledTonalButton(onClick = {
                val scaled = if (params.sizeMode == dev.martinvergara.recetas.core.dough.SizeMode.TOTAL) params.copy(totalWeight = params.totalWeight * factor)
                else params.copy(count = maxOf(1, Math.round(params.count * factor).toInt()))
                DoughSession.load(scaled, f.id, f.name)
                navigator.home(Tab.Dough)
            }) { Text(stringResource(R.string.open)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScaleSheet(onDismiss: () -> Unit, onFactor: (Double) -> Unit) {
    var fromRound by remember { mutableStateOf(true) }
    var toRound by remember { mutableStateOf(true) }
    var fromA by remember { mutableStateOf("22") }
    var fromB by remember { mutableStateOf("") }
    var toA by remember { mutableStateOf("26") }
    var toB by remember { mutableStateOf("") }
    fun pan(round: Boolean, a: String, b: String): Pan? {
        val x = a.replace(',', '.').toDoubleOrNull() ?: return null
        return if (round) Pan.Round(x) else Pan.Rectangle(x, b.replace(',', '.').toDoubleOrNull() ?: return null)
    }
    val from = pan(fromRound, fromA, fromB)
    val to = pan(toRound, toA, toB)
    val f = if (from != null && to != null) Scaler.byPan(from, to) else null
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.scale_by_pan), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.scale_by_pan_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PanInput(stringResource(R.string.pan_recipe), fromRound, { fromRound = it }, fromA, { fromA = it }, fromB, { fromB = it })
            PanInput(stringResource(R.string.pan_mine), toRound, { toRound = it }, toA, { toA = it }, toB, { toB = it })
            if (f != null) Text(stringResource(R.string.scale_factor, number(f, 2)), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.oven_times_warning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row {
                Spacer(Modifier.weight(1f))
                FilledTonalButton(onClick = { f?.let(onFactor) }, enabled = f != null) { Text(stringResource(R.string.apply)) }
            }
        }
    }
}

@Composable
fun PanInput(label: String, round: Boolean, onRound: (Boolean) -> Unit, a: String, onA: (String) -> Unit, b: String, onB: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.FilterChip(selected = round, onClick = { onRound(true) }, label = { Text(stringResource(R.string.pan_round)) })
            androidx.compose.material3.FilterChip(selected = !round, onClick = { onRound(false) }, label = { Text(stringResource(R.string.pan_rect)) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(a, onA, label = { Text(stringResource(if (round) R.string.diameter_cm else R.string.width_cm)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            if (!round) OutlinedTextField(b, onB, label = { Text(stringResource(R.string.length_cm)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun HaveDialog(ingredient: IngredientData, onDismiss: () -> Unit, onApply: (Double) -> Unit) {
    var text by remember { mutableStateOf("") }
    val unitLabel = when (ingredient.unit) {
        MetricUnit.G -> "g"
        MetricUnit.ML -> "ml"
        else -> ""
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.i_have_title, ingredient.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.i_have_body, amountText(ingredient.amount, ingredient.unit, ingredient.amountMax)))
                OutlinedTextField(
                    text, { text = it }, singleLine = true, suffix = { Text(unitLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            val value = IngredientParser.parseNumber(text)
            TextButton(onClick = { value?.let(onApply) }, enabled = value != null && value > 0 && ingredient.amount != null) { Text(stringResource(R.string.apply)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun shareText(recipe: FullRecipe, ingredients: List<IngredientData>, spanish: Boolean, decimal: Char): String = buildString {
    val r = recipe.recipe
    append(r.title).append("\n\n")
    if (r.description.isNotBlank()) append(r.description).append("\n\n")
    append(if (spanish) "Ingredientes" else "Ingredients").append('\n')
    var section = ""
    ingredients.forEach {
        if (it.section != section) { section = it.section; if (section.isNotEmpty()) append('\n').append(section).append(":\n") }
        append("• ").append(dev.martinvergara.recetas.data.RecipeRepository.ingredientLine(it, spanish, decimal)).append('\n')
    }
    append('\n').append(if (spanish) "Preparación" else "Steps").append('\n')
    recipe.steps.forEachIndexed { i, s -> append(i + 1).append(". ").append(s.text).append('\n') }
    if (r.sourceUrl.isNotBlank()) append('\n').append(r.sourceUrl)
}

