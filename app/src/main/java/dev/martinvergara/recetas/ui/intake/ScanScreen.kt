package dev.martinvergara.recetas.ui.intake

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.intake.Files
import dev.martinvergara.recetas.intake.Intake
import dev.martinvergara.recetas.intake.Pdf
import dev.martinvergara.recetas.ui.InboxRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.FitText
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.theme.LocalEnamel
import dev.martinvergara.recetas.ui.tools.ToolScaffold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** The pages of one recipe, from the camera, the gallery or a PDF, before they are read. */
@Composable
fun ScanScreen(camera: Boolean, pdf: String?, navigator: Navigator) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val assistant by Assistant.ready.collectAsStateWithLifecycle()
    val pages = rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableStateList() })) { mutableStateListOf<String>() }
    val chosen = rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableStateList() })) { mutableStateListOf<Int>() }
    var working by remember { mutableStateOf(false) }
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    var asked by rememberSaveable { mutableStateOf(!camera) }
    val badPdf = stringResource(R.string.pdf_unreadable)
    val noCamera = stringResource(R.string.no_camera)

    val taker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = target
        if (ok && uri != null) scope.launch { Graph.pages.fromUri(uri.toUri())?.let { pages += it } }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(Intake.MAX_PAGES)) { uris ->
        scope.launch { working = true; pages += uris.mapNotNull { Graph.pages.fromUri(it) }; working = false }
    }
    fun shoot() {
        val file = File(File(context.cacheDir, "shared").apply { mkdirs() }, "page-${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        target = uri.toString()
        runCatching { taker.launch(uri) }.onFailure { scope.launch { snacks.show(noCamera) } }
    }
    LaunchedEffect(Unit) { if (!asked) { asked = true; shoot() } }

    var document by remember { mutableStateOf<Pdf?>(null) }
    LaunchedEffect(pdf) {
        if (pdf == null) return@LaunchedEffect
        val opened = withContext(Dispatchers.IO) { runCatching { Pdf.open(Files.toCache(pdf.toUri())) }.getOrNull() }
        if (opened == null) { snacks.show(badPdf); navigator.back() }
        else { document = opened; if (opened.pages == 1 && chosen.isEmpty()) chosen += 0 }
    }
    DisposableEffect(document) {
        val open = document
        onDispose { open?.close() }
    }

    val count = if (pdf != null) chosen.size else pages.size
    fun read(withAssistant: Boolean) {
        working = true
        scope.launch {
            val files = document?.let { d -> withContext(Dispatchers.IO) { chosen.sorted().map { i -> Graph.pages.save(d.render(i, 1800)) } } } ?: pages.toList()
            navigator.replace(InboxRoute(Intake.addPages(files, withAssistant)))
        }
    }

    ToolScaffold(stringResource(if (pdf != null) R.string.choose_pages else R.string.photo_pages), navigator::back) {
        val d = document
        if (pdf != null && d != null) {
            LazyVerticalGrid(GridCells.Adaptive(140.dp), Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = PanelOverlap + 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(List(d.pages) { it }) { _, i ->
                    val on = i in chosen
                    val thumb by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, i) { value = withContext(Dispatchers.IO) { runCatching { d.render(i, 360).asImageBitmap() }.getOrNull() } }
                    Box(
                        Modifier.aspectRatio(0.72f).clip(MaterialTheme.shapes.large).background(Color.White)
                            .border(if (on) 4.dp else 1.dp, if (on) LocalEnamel.current.rim else MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                            .semantics { selected = on }
                            .clickable { if (on) chosen.remove(i) else if (chosen.size < Intake.MAX_PAGES) chosen.add(i) },
                    ) {
                        thumb?.let { androidx.compose.foundation.Image(it, stringResource(R.string.page_n, i + 1), Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit) }
                        PageNumber(i + 1, on, Modifier.align(Alignment.BottomStart))
                    }
                }
            }
        } else if (pages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                if (pdf != null || working) CircularProgressIndicator()
                else Text(stringResource(R.string.photo_pages_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        } else {
            LazyVerticalGrid(GridCells.Adaptive(140.dp), Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = PanelOverlap + 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(pages, key = { _, p -> p }) { i, p ->
                    Box(Modifier.animateItem().aspectRatio(0.72f).clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainer)) {
                        AsyncImage(Graph.pages.file(p), stringResource(R.string.page_n, i + 1), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        PageNumber(i + 1, true, Modifier.align(Alignment.BottomStart))
                        IconButton(onClick = { pages.remove(p) }, modifier = Modifier.align(Alignment.TopEnd)) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.remove), Modifier.background(MaterialTheme.colorScheme.surface, CircleShape).padding(4.dp))
                        }
                    }
                }
            }
        }
        EnamelPanel {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pdf == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = ::shoot, enabled = pages.size < Intake.MAX_PAGES, modifier = Modifier.weight(1f).height(56.dp)) {
                            Icon(Icons.Rounded.PhotoCamera, null, Modifier.padding(end = 8.dp)); FitText(stringResource(R.string.take_photo))
                        }
                        FilledTonalButton(onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f).height(56.dp)) {
                            Icon(Icons.Rounded.PhotoLibrary, null, Modifier.padding(end = 8.dp)); FitText(stringResource(R.string.add_photo))
                        }
                    }
                }
                ReadButtons(count > 0 && !working, assistant, stringResource(R.string.sends_pages)) { read(it) }
            }
        }
    }
}

@Composable
private fun PageNumber(n: Int, on: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier.padding(8.dp).size(28.dp).background(if (on) scheme.primary else scheme.surfaceContainerHighest, CircleShape), contentAlignment = Alignment.Center) {
        Text("$n", style = MaterialTheme.typography.labelLarge, color = if (on) scheme.onPrimary else scheme.onSurface)
    }
}

/** Read on the phone, or with the assistant when there is one; under it, what would leave the phone. */
@Composable
fun ReadButtons(enabled: Boolean, assistant: Boolean, sends: String, onRead: (withAssistant: Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onRead(false) }, enabled = enabled, modifier = Modifier.weight(1f).height(56.dp)) { FitText(stringResource(if (assistant) R.string.read_on_phone else R.string.read_recipe)) }
        if (assistant) {
            Button(onClick = { onRead(true) }, enabled = enabled, modifier = Modifier.weight(1f).height(56.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, Modifier.padding(end = 8.dp).size(20.dp)); FitText(stringResource(R.string.read_with_haiku))
            }
        }
    }
    if (assistant) Text(sends, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
