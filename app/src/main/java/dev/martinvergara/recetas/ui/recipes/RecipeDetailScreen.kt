package dev.martinvergara.recetas.ui.recipes

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.CopyAll
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import coil3.compose.AsyncImage
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.core.dough.DoughCalculator
import dev.martinvergara.recetas.core.dough.SizeMode
import dev.martinvergara.recetas.core.drawing.PlateDrawing
import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.parse.Oven
import dev.martinvergara.recetas.core.scale.Pan
import dev.martinvergara.recetas.core.scale.Scaler
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.data.FullRecipe
import dev.martinvergara.recetas.data.PlanEntity
import dev.martinvergara.recetas.data.RecipeRepository
import dev.martinvergara.recetas.data.ShoppingActions
import dev.martinvergara.recetas.data.StepEntity
import dev.martinvergara.recetas.data.toData
import dev.martinvergara.recetas.settings.Hand
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.timers.Timers
import dev.martinvergara.recetas.ui.CookRoute
import dev.martinvergara.recetas.ui.Drafts
import dev.martinvergara.recetas.ui.EditRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.RecipeRoute
import dev.martinvergara.recetas.ui.Tab
import dev.martinvergara.recetas.ui.TimersRoute
import dev.martinvergara.recetas.ui.TogetherRoute
import dev.martinvergara.recetas.ui.components.AnimatedNumber
import dev.martinvergara.recetas.ui.components.CheckCircle
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.FitText
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.RecipePlate
import dev.martinvergara.recetas.ui.components.TimerPill
import dev.martinvergara.recetas.ui.components.amountText
import dev.martinvergara.recetas.ui.components.decimalSeparator
import dev.martinvergara.recetas.ui.components.grams
import dev.martinvergara.recetas.ui.components.isSpanish
import dev.martinvergara.recetas.ui.components.minutesText
import dev.martinvergara.recetas.ui.components.number
import dev.martinvergara.recetas.ui.components.rememberHaptic
import dev.martinvergara.recetas.ui.components.rememberWithNotifications
import dev.martinvergara.recetas.ui.components.spoonHintText
import dev.martinvergara.recetas.ui.components.styleName
import dev.martinvergara.recetas.ui.components.travels
import dev.martinvergara.recetas.ui.dough.DoughSession
import dev.martinvergara.recetas.ui.dough.decodeParams
import dev.martinvergara.recetas.ui.intake.SheetAction
import dev.martinvergara.recetas.ui.plan.CollectionsSheet
import dev.martinvergara.recetas.ui.plan.DaySheet
import dev.martinvergara.recetas.ui.plan.DiaryEntrySheet
import dev.martinvergara.recetas.ui.plan.addedText
import dev.martinvergara.recetas.ui.plan.diaryDate
import dev.martinvergara.recetas.ui.theme.LocalEnamel
import dev.martinvergara.recetas.ui.theme.TABULAR
import kotlin.math.ceil
import kotlinx.coroutines.launch
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put

private enum class RecipeSheet { Haiku, Collections, Day }

/** A recipe. [embedded] next to the list on wide screens, where there is nothing to go back to. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailScreen(id: Long, navigator: Navigator, embedded: Boolean = false) {
    val full by remember(id) { Graph.recipes.observe(id) }.collectAsStateWithLifecycle(null)
    val recipe = full
    // Until the recipe is read, what the list already knew: the plate needs somewhere to land
    val peek = remember(id) { navigator.peek?.takeIf { it.recipe.id == id } }
    if (recipe == null) {
        Column(Modifier.fillMaxSize()) {
            if (peek != null) PlateHeader(peek.photo, drawingOf(peek), peek.recipe.title, id, side = false)
        }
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
    var showSteps by rememberSaveable(id) { mutableStateOf(false) }
    val crossed = rememberSaveable(id, saver = listSaver({ it.toList() }, { it.toMutableStateList() })) { mutableStateListOf<Int>() }
    var menu by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var scaleSheet by remember { mutableStateOf(false) }
    var haveFor by remember { mutableStateOf<IngredientData?>(null) }
    val originals = remember(recipe.ingredients) { recipe.ingredients.map { it.toData() } }
    val ingredients = remember(originals, factor) { originals.map { Scaler.scale(it, factor) } }
    val drawing = remember(r.title, originals) { PlateDrawing.of(r.title, originals.map { it.name }) }
    val assistant by Assistant.ready.collectAsStateWithLifecycle()
    val versions by remember(id, r.parentId) { Graph.recipes.versions(r) }.collectAsStateWithLifecycle(emptyList())
    val diary by remember(id) { Graph.db.diary().observeFor(id) }.collectAsStateWithLifecycle(emptyList())
    var sheet by remember { mutableStateOf<RecipeSheet?>(null) }
    var entry by rememberSaveable(id) { mutableStateOf<Long?>(null) }
    val addNote = stringResource(R.string.add_a_note)
    val plannedMsg = stringResource(R.string.added_to_week)
    val versionTitle = stringResource(R.string.version_title, r.title)
    val deletedMsg = stringResource(R.string.recipe_deleted)
    val undo = stringResource(R.string.undo)
    val cookedMsg = stringResource(R.string.marked_cooked)

    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val wide = maxWidth > 700.dp
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = PanelOverlap + 24.dp)) {
                PlateHeader(
                    recipe.photos.firstOrNull()?.fileName, drawing, r.title, id, side = wide,
                    onPhoto = if (recipe.photos.isEmpty()) null else ({ photos = true }),
                ) { MetaLine(recipe) }
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (r.untested) Text(stringResource(R.string.untested), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 14.dp, vertical = 8.dp))
                    if (r.description.isNotBlank()) Text(r.description, style = MaterialTheme.typography.bodyLarge)
                    AnimatedVisibility(factor != 1.0) {
                        Text(
                            stringResource(R.string.scaled_reset, number(factor, 2)), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer).clickable { haptic(); factor = 1.0 }.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                    val shopping: @Composable () -> Unit = {
                        IngredientsList(ingredients, originals, factor, crossed, title = wide) { haveFor = it }
                        r.doughFormulaId?.let { LinkedDough(it, factor, navigator) }
                    }
                    if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) { shopping() }
                            Column(Modifier.weight(1.2f)) { StepsList(recipe.steps, title = true) }
                        }
                    } else {
                        TwoWay(stringResource(R.string.ingredients), stringResource(R.string.steps), showSteps) { haptic(); showSteps = it }
                        AnimatedContent(
                            showSteps,
                            transitionSpec = {
                                val dir = if (targetState) 1 else -1
                                (slideInHorizontally(tween(240)) { it / 8 * dir } + fadeIn(tween(240))) togetherWith (slideOutHorizontally(tween(180)) { -it / 8 * dir } + fadeOut(tween(120)))
                            },
                            label = "part",
                        ) { steps ->
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) { if (steps) StepsList(recipe.steps, title = false) else shopping() }
                        }
                    }
                    val written = diary.filter { it.notes.isNotBlank() || it.photo != null }.take(3)
                    if (written.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.tool_diary), style = MaterialTheme.typography.titleMedium)
                            written.forEach { d ->
                                Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { entry = d.id }.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    d.photo?.let { RecipePlate(it, drawing, Modifier.size(52.dp)) }
                                    Column(Modifier.weight(1f)) {
                                        Text(diaryDate(d.cookedAt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (d.notes.isNotBlank()) Text(d.notes, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                        }
                    }
                    if (versions.isNotEmpty()) {
                        Column {
                            Text(stringResource(R.string.versions), style = MaterialTheme.typography.titleMedium)
                            FlowChips(versions) { v -> SuggestionChip(onClick = { if (embedded) navigator.selected = v.id else navigator.replace(RecipeRoute(v.id)) }, label = { Text(v.title) }) }
                        }
                    }
                    if (r.notes.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.notes), style = MaterialTheme.typography.titleMedium)
                            Text(r.notes, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    if (recipe.tags.isNotEmpty()) Text(recipe.tags.joinToString("  ") { "#$it" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Rating(r.rating) { haptic(); scope.launch { Graph.recipes.setRating(id, it) } }
                    if (r.sourceUrl.isNotBlank()) {
                        TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, r.sourceUrl.toUri())) } }, contentPadding = PaddingValues(0.dp)) {
                            Text(r.sourceName.ifBlank { stringResource(R.string.source) }, maxLines = 1)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        EnamelPanel {
            Column(Modifier.fillMaxWidth().then(if (embedded) Modifier else Modifier.navigationBarsPadding()).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)) {
                if (!embedded) TimerPill { navigator.open(TimersRoute) }
                val left = LocalAppSettings.current.hand == Hand.Left
                val actions: @Composable () -> Unit = {
                    if (!embedded) IconButton(onClick = navigator::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                    IconButton(onClick = { haptic(); scope.launch { Graph.recipes.setFavorite(id, !r.favorite) } }) {
                        Icon(if (r.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, stringResource(R.string.favorite), tint = if (r.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        haptic()
                        scope.launch {
                            snacks.show(addedText(context, ShoppingActions.add(ingredients, r.title)))
                        }
                    }) { Icon(Icons.Rounded.AddShoppingCart, stringResource(R.string.add_to_shopping)) }
                    IconButton(onClick = { navigator.open(EditRoute(id)) }) { Icon(Icons.Rounded.Edit, stringResource(R.string.edit)) }
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more_options)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val servings: @Composable () -> Unit = { Servings(r.servings, factor) { haptic(); factor = it } }
                    if (!left) servings()
                    Button(onClick = { navigator.open(CookRoute(id, factor)) }, modifier = Modifier.weight(1f).height(56.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
                        CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.titleMedium) { FitText(stringResource(R.string.start_cooking)) }
                    }
                    if (left) servings()
                    if (embedded) actions()
                }
                if (!embedded) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { actions() }
            }
        }
    }

    if (menu) {
        ModalBottomSheet(onDismissRequest = { menu = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            fun go(action: () -> Unit) { menu = false; action() }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(bottom = 24.dp)) {
                SheetAction(Icons.Rounded.Delete, stringResource(R.string.delete)) { go { confirmDelete = true } }
                SheetAction(Icons.Rounded.UploadFile, stringResource(R.string.share_file), stringResource(R.string.share_file_body)) { go { scope.launch { shareFile(context, recipe) } } }
                SheetAction(Icons.Rounded.Share, stringResource(R.string.share_text)) {
                    go {
                        val text = shareText(recipe, ingredients, spanish, decimal)
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, r.title).putExtra(Intent.EXTRA_TEXT, text), null))
                    }
                }
                SheetAction(Icons.Rounded.Straighten, stringResource(R.string.scale_by_pan)) { go { scaleSheet = true } }
                SheetAction(Icons.Rounded.RoomService, stringResource(R.string.tool_together), stringResource(R.string.tool_together_body)) { go { navigator.open(TogetherRoute(id)) } }
                SheetAction(Icons.Rounded.CopyAll, stringResource(R.string.make_version), stringResource(R.string.make_version_body)) {
                    go { scope.launch { Graph.recipes.versionOf(id, versionTitle, spanish, decimal)?.let { navigator.open(EditRoute(draftKey = Drafts.put(it, null))) } } }
                }
                if (assistant) SheetAction(Icons.Rounded.AutoAwesome, stringResource(R.string.ask_haiku), stringResource(R.string.ask_haiku_body)) { go { sheet = RecipeSheet.Haiku } }
                SheetAction(Icons.Rounded.CollectionsBookmark, stringResource(R.string.collections)) { go { sheet = RecipeSheet.Collections } }
                SheetAction(Icons.Rounded.CalendarMonth, stringResource(R.string.plan_day)) { go { sheet = RecipeSheet.Day } }
                SheetAction(Icons.Rounded.CheckCircle, stringResource(R.string.mark_cooked)) { go { Graph.scope.launch { cooked(id, snacks, cookedMsg, addNote, navigator) } } }
            }
        }
    }
    when (sheet) {
        RecipeSheet.Haiku -> AskHaikuSheet(recipe, navigator) { sheet = null }
        RecipeSheet.Collections -> CollectionsSheet(id) { sheet = null }
        RecipeSheet.Day -> DaySheet({ sheet = null }) { day -> sheet = null; scope.launch { Graph.db.plan().addToPlan(listOf(PlanEntity(day = day, recipeId = id))); snacks.show(plannedMsg) } }
        null -> {}
    }
    diary.firstOrNull { it.id == entry }?.let { DiaryEntrySheet(it, navigator) { entry = null } }

    if (photos) PhotoViewer(recipe.photos.map { it.fileName }) { photos = false }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_recipe_title)) },
            text = { Text(stringResource(R.string.delete_recipe_body, r.title)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    if (embedded) navigator.selected = null else navigator.back()
                    Graph.scope.launch {
                        val bringBack = Graph.recipes.delete(id)
                        snacks.show(deletedMsg, undo) { Graph.scope.launch { bringBack() } }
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

/** The plate and the title: stacked, or next to each other when there is room ([side]). */
@Composable
private fun PlateHeader(photo: String?, drawing: PlateDrawing, title: String, id: Long, side: Boolean, onPhoto: (() -> Unit)? = null, meta: @Composable () -> Unit = {}) {
    val see = stringResource(R.string.see_photos)
    val plate: @Composable () -> Unit = {
        RecipePlate(
            photo, drawing,
            Modifier.size(170.dp).travels(id, LocalNavAnimatedContentScope.current)
                .then(if (onPhoto != null) Modifier.clip(CircleShape).clickable(onClickLabel = see, role = Role.Image, onClick = onPhoto).semantics { contentDescription = see } else Modifier),
        )
    }
    val words: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            meta()
        }
    }
    val around = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp)
    if (side) {
        Row(around, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) { plate(); words(Modifier.weight(1f)) }
    } else {
        Column(around, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) { plate(); words(Modifier.fillMaxWidth()) }
    }
}

/** Time, oven and how many times it was made; the oven in the color of heat. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetaLine(recipe: FullRecipe) {
    val r = recipe.recipe
    val oven = remember(recipe.steps) { Oven.find(recipe.steps.map { it.text }) }
    val style = MaterialTheme.typography.bodyMedium
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val parts = listOfNotNull(r.prepMinutes?.let { R.string.prep to it }, r.cookMinutes?.let { R.string.cook to it }, r.restMinutes?.let { R.string.rest to it })
    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        r.totalMinutes?.let { Text(minutesText(it), style = style, color = soft) }
        if (oven != null) {
            val temp = "$oven\u00A0°C"
            val text = stringResource(R.string.oven_at, temp)
            val heat = LocalEnamel.current.heat
            Text(
                buildAnnotatedString {
                    append(text)
                    addStyle(SpanStyle(color = heat, fontWeight = FontWeight.Bold), text.indexOf(temp), text.indexOf(temp) + temp.length)
                },
                style = style, color = soft,
            )
        }
        if (r.cookCount > 0) Text(pluralStringResource(R.plurals.cooked_times, r.cookCount, r.cookCount), style = style, color = soft)
        if (r.yieldText.isNotBlank()) Text(r.yieldText, style = style, color = soft)
    }
    if (parts.size > 1) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            parts.forEach { (label, minutes) -> Text("${stringResource(label)} ${minutesText(minutes)}", style = style, color = soft) }
        }
    }
}

/** Two halves of one enamel pill. */
@Composable
private fun TwoWay(first: String, second: String, onSecond: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(scheme.surfaceContainer).border(3.dp, LocalEnamel.current.rim, CircleShape).padding(3.dp).selectableGroup()) {
        listOf(first to false, second to true).forEach { (label, value) ->
            val on = value == onSecond
            val fill by animateColorAsState(if (on) scheme.primary else scheme.primary.copy(alpha = 0f), label = "half")
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape).background(fill).selectable(on, role = Role.Tab) { onChange(value) }.padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) { FitTextIn(label, if (on) scheme.onPrimary else scheme.onSurface, on) }
        }
    }
}

@Composable
private fun FitTextIn(text: String, color: Color, bold: Boolean) {
    CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)) { FitText(text) }
}

@Composable
private fun Rating(rating: Int, onRate: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.rating), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        (1..5).forEach { star ->
            IconButton(onClick = { onRate(if (rating == star) 0 else star) }, modifier = Modifier.size(48.dp)) {
                Icon(if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder, stringResource(R.string.stars_of_five, star), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** How many it is for, or how many times the recipe when it does not say. */
@Composable
private fun Servings(servings: Double?, factor: Double, onFactor: (Double) -> Unit) {
    val known = servings != null && servings > 0
    val step = if (known) 1.0 / servings else 0.5
    val text = if (known) number(servings * factor) else "×" + number(factor, 2)
    val label = if (known) pluralStringResource(R.plurals.servings_n, ceil(servings * factor).toInt(), text) else stringResource(R.string.scale_factor, number(factor, 2))
    Row(Modifier.height(56.dp).border(3.dp, LocalEnamel.current.rim, CircleShape).padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onFactor((factor - step).coerceAtLeast(step)) }) { Icon(Icons.Rounded.Remove, stringResource(R.string.less), tint = MaterialTheme.colorScheme.primary) }
        Box(Modifier.widthIn(min = 32.dp).clearAndSetSemantics { contentDescription = label }, contentAlignment = Alignment.Center) {
            AnimatedNumber(text, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TABULAR), fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = { onFactor(factor + step) }) { Icon(Icons.Rounded.Add, stringResource(R.string.more_amount), tint = MaterialTheme.colorScheme.primary) }
    }
}

/** The photos, whole. */
@Composable
private fun PhotoViewer(files: List<String>, onClose: () -> Unit) {
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        val pager = rememberPagerState { files.size }
        Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClickLabel = stringResource(R.string.close), onClick = onClose)) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                AsyncImage(Graph.photos.file(files[page]), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            }
            if (files.size > 1) {
                Row(Modifier.align(Alignment.BottomCenter).padding(32.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(files.size) { i -> Box(Modifier.size(10.dp).background(Color.White.copy(alpha = if (i == pager.currentPage) 1f else 0.45f), CircleShape)) }
                }
            }
        }
    }
}

@Composable
private fun IngredientsList(items: List<IngredientData>, originals: List<IngredientData>, factor: Double, crossed: MutableList<Int>, title: Boolean, onHave: (IngredientData) -> Unit) {
    val settings = LocalAppSettings.current
    val haptic = rememberHaptic()
    Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (title) Text(stringResource(R.string.ingredients), style = MaterialTheme.typography.headlineSmall)
        var section = ""
        items.forEachIndexed { i, ing ->
            if (ing.section != section) {
                section = ing.section
                if (section.isNotEmpty()) Text(section, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp).semantics { heading() })
            }
            val done = i in crossed
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).semantics { toggleableState = if (done) ToggleableState.On else ToggleableState.Off }
                    .combinedClickable(role = Role.Checkbox, onClick = { haptic(); if (done) crossed.remove(i) else crossed.add(i) }, onLongClickLabel = stringResource(R.string.i_have_title, ing.name), onLongClick = { onHave(originals[i]) })
                    .heightIn(min = 48.dp).padding(vertical = 11.dp),
                verticalAlignment = Alignment.Top,
            ) {
                CheckCircle(done)
                Spacer(Modifier.width(12.dp))
                Text(
                    amountText(ing.amount, ing.unit, ing.amountMax),
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold,
                    modifier = Modifier.widthIn(min = 80.dp).padding(end = 12.dp),
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        ing.name + if (ing.note.isNotBlank()) ", ${ing.note}" else "",
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    val hint = if (settings.spoonHints && ing.unit == MetricUnit.ML && (ing.amount ?: 0.0) < 300) ing.amount?.let { spoonHintText(it, settings.cup.system) } else null
                    val orig = if (ing.converted && factor == 1.0 && ing.original.isNotBlank()) stringResource(R.string.original_was, ing.original) else null
                    listOfNotNull(hint, orig).takeIf { it.isNotEmpty() }?.let {
                        Text(it.joinToString("\n"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (items.isNotEmpty()) Text(stringResource(R.string.ingredients_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun StepsList(steps: List<StepEntity>, title: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val start = rememberWithNotifications {
        pending?.let { (label, ms) -> scope.launch { Timers.start(context, label, ms) } }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (title) Text(stringResource(R.string.steps), style = MaterialTheme.typography.headlineSmall)
        var section = ""
        steps.forEachIndexed { i, step ->
            if (step.section != section) {
                section = step.section
                if (section.isNotEmpty()) Text(section, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            }
            Row {
                Text("${i + 1}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.widthIn(min = 32.dp))
                Column(Modifier.weight(1f)) {
                    Text(step.text, style = MaterialTheme.typography.bodyLarge)
                    val durations = remember(step.text) { Durations.find(step.text) }
                    if (durations.isNotEmpty()) {
                        FlowChips(durations) { d ->
                            AssistChip(
                                colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalPizza, null, tint = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "${styleName(params.style)}, ${grams(result.totalDough * factor)}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface,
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

