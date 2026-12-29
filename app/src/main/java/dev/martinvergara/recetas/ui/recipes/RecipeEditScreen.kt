package dev.martinvergara.recetas.ui.recipes

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.parse.IngredientLine
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.data.RecipeDraft
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.Drafts
import dev.martinvergara.recetas.ui.ImportInfo
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.amountText
import dev.martinvergara.recetas.ui.components.decimalSeparator
import dev.martinvergara.recetas.ui.components.isSpanish
import dev.martinvergara.recetas.ui.theme.LocalEnamel
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditScreen(id: Long, draftKey: String?, navigator: Navigator) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = LocalAppSettings.current
    val spanish = isSpanish()
    val decimal = decimalSeparator()
    var original by remember { mutableStateOf<RecipeDraft?>(null) }
    var draft by remember { mutableStateOf<RecipeDraft?>(null) }
    var info by remember { mutableStateOf<ImportInfo?>(null) }
    var confirmExit by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(id, draftKey) {
        if (draft != null) return@LaunchedEffect
        val loaded = when {
            draftKey != null -> Drafts.get(draftKey)?.let { info = it.second; it.first }
            id != 0L -> Graph.recipes.get(id)?.let { Graph.recipes.toDraft(it, spanish, decimal) }
            else -> null
        } ?: RecipeDraft()
        original = if (draftKey != null) RecipeDraft() else loaded
        draft = loaded
    }
    val d = draft ?: return
    val dirty = d != original

    fun save() {
        if (saving) return
        saving = true
        scope.launch {
            val newId = Graph.recipes.save(d, settings.cup.system, spanish)
            info?.inboxId?.takeIf { it != 0L }?.let { Graph.db.inbox().delete(it) }
            if (id == 0L) navigator.recipeAdded(newId) else navigator.back()
        }
    }

    BackHandler(enabled = dirty) { confirmExit = true }

    val source = info?.takeIf { it.pages.isNotEmpty() || it.text.isNotBlank() }
    val beside = source != null && navigator.wide
    var showSource by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxSize().imePadding()) {
        if (beside) Original(source, Modifier.weight(0.8f).fillMaxHeight().statusBarsPadding().padding(start = 16.dp, top = 16.dp, bottom = 16.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
        // The original stays in sight over the fields, so it can be compared line by line
        AnimatedVisibility(source != null && !beside && showSource) {
            if (source != null) Original(source, Modifier.fillMaxWidth().statusBarsPadding().height(280.dp).padding(start = 16.dp, end = 16.dp, top = 8.dp))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.padding(top = 8.dp).then(if (showSource && !beside) Modifier else Modifier.statusBarsPadding()), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (dirty) confirmExit = true else navigator.back() }) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
                Text(
                    stringResource(if (id == 0L) R.string.new_recipe else R.string.edit_recipe),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            info?.takeIf { it.converted > 0 || it.approximate.isNotEmpty() || it.doubts.isNotEmpty() || it.note.isNotBlank() || source != null }?.let { ImportBanner(it) }
            PhotosRow(d.photos) { draft = d.copy(photos = it) }
            OutlinedTextField(
                d.title, { draft = d.copy(title = it) }, label = { Text(stringResource(R.string.title)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                textStyle = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                d.description, { draft = d.copy(description = it) }, label = { Text(stringResource(R.string.description)) },
                modifier = Modifier.fillMaxWidth(), minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.servings), d.servings, Modifier.weight(1f)) { draft = d.copy(servings = it) }
                OutlinedTextField(
                    d.yieldText, { draft = d.copy(yieldText = it) }, label = { Text(stringResource(R.string.yield_label)) },
                    placeholder = { Text(stringResource(R.string.yield_placeholder)) }, singleLine = true, modifier = Modifier.weight(2f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.prep_min), d.prepMinutes, Modifier.weight(1f), integer = true) { draft = d.copy(prepMinutes = it) }
                NumberField(stringResource(R.string.cook_min), d.cookMinutes, Modifier.weight(1f), integer = true) { draft = d.copy(cookMinutes = it) }
                NumberField(stringResource(R.string.rest_min), d.restMinutes, Modifier.weight(1f), integer = true) { draft = d.copy(restMinutes = it) }
            }

            Text(stringResource(R.string.ingredients), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            OutlinedTextField(
                d.ingredientsText, { draft = d.copy(ingredientsText = it) },
                placeholder = { Text(stringResource(R.string.ingredients_placeholder)) },
                supportingText = { Text(stringResource(R.string.ingredients_help)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
            )
            IngredientPreview(d.ingredientsText)

            Text(stringResource(R.string.steps), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            OutlinedTextField(
                d.stepsText, { draft = d.copy(stepsText = it) },
                placeholder = { Text(stringResource(R.string.steps_placeholder)) },
                supportingText = { Text(stringResource(R.string.steps_help)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            TagsEditor(d.tags) { draft = d.copy(tags = it) }
            DoughLinkPicker(d.doughFormulaId) { draft = d.copy(doughFormulaId = it) }

            OutlinedTextField(
                d.notes, { draft = d.copy(notes = it) }, label = { Text(stringResource(R.string.notes)) },
                modifier = Modifier.fillMaxWidth(), minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(d.sourceName, { draft = d.copy(sourceName = it) }, label = { Text(stringResource(R.string.source_name)) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(d.sourceUrl, { draft = d.copy(sourceUrl = it) }, label = { Text(stringResource(R.string.source_url)) }, singleLine = true, modifier = Modifier.weight(1.4f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
            }
            Spacer(Modifier.size(16.dp + PanelOverlap))
        }
        // Save at the bottom, under the thumb
        EnamelPanel {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { if (dirty) confirmExit = true else navigator.back() }) { Text(stringResource(R.string.cancel)) }
                Spacer(Modifier.weight(1f))
                if (source != null && !beside) {
                    TextButton(onClick = { showSource = !showSource }) { Text(stringResource(if (showSource) R.string.hide_original else R.string.see_original)) }
                    Spacer(Modifier.width(8.dp))
                }
                Button(onClick = ::save, enabled = !saving && (d.title.isNotBlank() || d.ingredientsText.isNotBlank())) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }

    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_body)) },
            confirmButton = { TextButton(onClick = { confirmExit = false; save() }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { confirmExit = false; navigator.back() }) { Text(stringResource(R.string.discard)) } },
        )
    }
}

@Composable
private fun ImportBanner(info: ImportInfo) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.import_review), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            if (info.note.isNotBlank()) Text(info.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            if (info.doubts.isNotEmpty()) {
                Text(stringResource(R.string.doubtful_lines, info.doubts.joinToString("; ")), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            if (info.converted > 0) {
                Text(pluralStringResource(R.plurals.converted_n, info.converted, info.converted), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            if (info.approximate.isNotEmpty()) {
                Text(stringResource(R.string.approximate_lines, info.approximate.joinToString("; ")), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}

/** What the recipe was read from: the pages, which can be brought closer, or the text. */
@Composable
private fun Original(info: ImportInfo, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
        if (info.pages.isEmpty()) {
            SelectionContainer { Text(info.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) }
        } else {
            val pager = rememberPagerState { info.pages.size }
            var zoom by remember { mutableFloatStateOf(1f) }
            var pan by remember { mutableStateOf(Offset.Zero) }
            LaunchedEffect(pager.currentPage) { zoom = 1f; pan = Offset.Zero }
            HorizontalPager(pager, userScrollEnabled = zoom == 1f) { page ->
                AsyncImage(
                    Graph.pages.file(info.pages[page]), stringResource(R.string.page_n, page + 1), contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                        .transformable(rememberTransformableState { change, move, _ ->
                            zoom = (zoom * change).coerceIn(1f, 5f)
                            pan = if (zoom == 1f) Offset.Zero else pan + move
                        }, canPan = { zoom > 1f })
                        .pointerInput(Unit) { detectTapGestures(onDoubleTap = { zoom = if (zoom > 1f) 1f else 2.5f; pan = Offset.Zero }) }
                        .graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY = pan.y },
                )
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier, integer: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, { v -> onChange(v.filter { it.isDigit() || (!integer && (it == '.' || it == ',')) }) },
        label = { Text(label, maxLines = 1) }, singleLine = true, modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = if (integer) KeyboardType.Number else KeyboardType.Decimal, imeAction = ImeAction.Next),
    )
}

/** How the app understood each ingredient line, live. */
@Composable
private fun IngredientPreview(text: String) {
    val settings = LocalAppSettings.current
    val lines = remember(text, settings.cup) { IngredientParser.parseText(text, settings.cup.system) }
    AnimatedVisibility(lines.isNotEmpty()) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.preview), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                lines.forEach { line ->
                    when (line) {
                        is IngredientLine.Section -> Text(line.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        is IngredientLine.Item -> Row(verticalAlignment = Alignment.CenterVertically) {
                            val i = line.ingredient
                            Text(amountText(i.amount, i.unit, i.amountMax), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(96.dp))
                            Text(i.name + if (i.note.isNotBlank()) " (${i.note})" else "", modifier = Modifier.weight(1f))
                            if (i.converted) Icon(Icons.Rounded.SwapHoriz, stringResource(R.string.converted), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                            if (i.approximate) Icon(Icons.Rounded.Warning, stringResource(R.string.approximate), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotosRow(photos: List<String>, onChange: (List<String>) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { uris ->
        scope.launch {
            val added = uris.mapNotNull { Graph.photos.fromUri(it) }
            onChange(photos + added)
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) scope.launch { Graph.photos.fromUri(uri)?.let { onChange(photos + it) } }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(photos, key = { _, p -> p }) { index, p ->
            Box(Modifier.animateItem()) {
                AsyncImage(
                    Graph.photos.file(p), stringResource(R.string.photo_n, index + 1), contentScale = ContentScale.Crop,
                    modifier = Modifier.size(104.dp)
                        // The first one is the cover: it goes on the plate
                        .then(if (index == 0) Modifier.background(MaterialTheme.colorScheme.surfaceContainer, CircleShape).border(3.dp, LocalEnamel.current.rim, CircleShape).padding(7.dp).clip(CircleShape) else Modifier.clip(RoundedCornerShape(20.dp)))
                        .clickable(enabled = index > 0, onClickLabel = stringResource(R.string.make_cover)) { onChange(listOf(p) + (photos - p)) },
                )
                if (index == 0) Icon(Icons.Rounded.Star, stringResource(R.string.cover), Modifier.align(Alignment.BottomStart).padding(6.dp).background(MaterialTheme.colorScheme.primary, CircleShape).padding(3.dp).size(14.dp), tint = MaterialTheme.colorScheme.onPrimary)
                IconButton(
                    onClick = { onChange(photos - p) },
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(28.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape),
                ) { Icon(Icons.Rounded.Close, stringResource(R.string.remove), Modifier.size(16.dp)) }
            }
        }
        item {
            AddTile(Icons.Rounded.AddPhotoAlternate, stringResource(R.string.add_photo)) {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
        item {
            AddTile(Icons.Rounded.PhotoCamera, stringResource(R.string.take_photo)) {
                val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                val file = File(dir, "camera-${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                cameraUri = uri
                camera.launch(uri)
            }
        }
    }
}

@Composable
private fun AddTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(104.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun TagsEditor(tags: List<String>, onChange: (List<String>) -> Unit) {
    var text by remember { mutableStateOf("") }
    fun commit() {
        val new = text.split(',', '#').map { it.trim() }.filter { it.isNotEmpty() && tags.none { t -> t.equals(it, true) } }
        if (new.isNotEmpty()) onChange(tags + new)
        text = ""
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            text, { if (it.endsWith(",")) { text = it; commit() } else text = it },
            label = { Text(stringResource(R.string.tags)) }, placeholder = { Text(stringResource(R.string.tags_placeholder)) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit() }),
        )
        if (tags.isNotEmpty()) FlowChips(tags) { t ->
            InputChip(selected = false, onClick = { onChange(tags - t) }, label = { Text("#$t") }, trailingIcon = { Icon(Icons.Rounded.Close, null, Modifier.size(16.dp)) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DoughLinkPicker(selected: Long?, onSelect: (Long?) -> Unit) {
    val formulas by remember { Graph.db.dough().observeFormulas() }.collectAsStateWithLifecycle(emptyList())
    if (formulas.isEmpty() && selected == null) return
    var expanded by remember { mutableStateOf(false) }
    val current = formulas.firstOrNull { it.id == selected }
    ExposedDropdownMenuBox(expanded, { expanded = it }) {
        OutlinedTextField(
            value = current?.name ?: stringResource(R.string.no_dough),
            onValueChange = {}, readOnly = true,
            label = { Text(stringResource(R.string.linked_dough)) },
            leadingIcon = { Icon(Icons.Rounded.LocalPizza, null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded, { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.no_dough)) }, onClick = { onSelect(null); expanded = false })
            formulas.forEach { f -> DropdownMenuItem(text = { Text(f.name) }, onClick = { onSelect(f.id); expanded = false }) }
        }
    }
}
