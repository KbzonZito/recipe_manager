package dev.martinvergara.recetas.ui.recipes

import android.content.ClipboardManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.importer.ImportResult
import dev.martinvergara.recetas.core.importer.RecipeImporter
import dev.martinvergara.recetas.net.Web
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.Drafts
import dev.martinvergara.recetas.ui.EditRoute
import dev.martinvergara.recetas.ui.ImportInfo
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.decimalSeparator
import dev.martinvergara.recetas.ui.components.isSpanish
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(initial: String, pasteMode: Boolean, navigator: Navigator) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = LocalAppSettings.current
    val spanish = isSpanish()
    val decimal = decimalSeparator()
    val sharedUrl = remember(initial) { Web.firstUrl(initial) }
    // Shared text that is not just a link is a recipe to read
    var textMode by rememberSaveable { mutableStateOf(pasteMode || (initial.isNotBlank() && (sharedUrl == null || initial.length > sharedUrl.length + 80))) }
    var url by rememberSaveable { mutableStateOf(sharedUrl ?: "") }
    var text by rememberSaveable { mutableStateOf(if (textMode) initial else "") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }

    // Offer the clipboard's link when opened empty
    LaunchedEffect(Unit) {
        if (url.isEmpty() && !textMode) {
            val clip = context.getSystemService(ClipboardManager::class.java).primaryClip
            val clipText = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString().orEmpty()
            Web.firstUrl(clipText)?.let { url = it }
        }
    }

    fun openEditor(result: ImportResult, photos: List<String>) {
        val draft = Graph.recipes.draftFrom(result.recipe, photos, spanish, decimal)
        val key = Drafts.put(draft, ImportInfo(result.convertedLines.size, result.approximateLines))
        navigator.replace(EditRoute(draftKey = key))
    }

    fun importUrl() {
        val target = url.trim().let { if (it.startsWith("http")) it else "https://$it" }
        loading = true
        error = null
        scope.launch {
            try {
                val html = Web.text(target)
                val result = withContext(Dispatchers.Default) { RecipeImporter.fromHtml(html, target, settings.cup.system) }
                if (result == null) {
                    error = R.string.import_no_recipe
                } else {
                    val photo = result.recipe.imageUrls.firstOrNull()?.let { img ->
                        runCatching { Graph.photos.fromBytes(Web.bytes(img)) }.getOrNull()
                    }
                    openEditor(result, listOfNotNull(photo))
                }
            } catch (e: Web.HttpError) {
                error = if (e.code == 403 || e.code == 429) R.string.import_blocked else R.string.import_failed
            } catch (e: Exception) {
                error = R.string.import_failed
            } finally {
                loading = false
            }
        }
    }

    fun importText() {
        scope.launch {
            val result = withContext(Dispatchers.Default) { RecipeImporter.fromText(text, settings.cup.system) }
            openEditor(result, emptyList())
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).statusBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = PanelOverlap + 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = navigator::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                Text(stringResource(R.string.import_recipe), style = MaterialTheme.typography.titleLarge)
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(selected = !textMode, onClick = { textMode = false; error = null }, shape = SegmentedButtonDefaults.itemShape(0, 2), icon = { Icon(Icons.Rounded.Link, null, Modifier.size(18.dp)) }) {
                    Text(stringResource(R.string.from_link))
                }
                SegmentedButton(selected = textMode, onClick = { textMode = true; error = null }, shape = SegmentedButtonDefaults.itemShape(1, 2), icon = { Icon(Icons.Rounded.ContentPaste, null, Modifier.size(18.dp)) }) {
                    Text(stringResource(R.string.from_text))
                }
            }
            AnimatedContent(textMode, label = "mode") { paste ->
                if (!paste) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            url, { url = it; error = null }, label = { Text(stringResource(R.string.recipe_url)) },
                            placeholder = { Text("https://…") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        )
                        Text(stringResource(R.string.import_link_explain), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            text, { text = it }, label = { Text(stringResource(R.string.recipe_text)) },
                            placeholder = { Text(stringResource(R.string.recipe_text_placeholder)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 280.dp),
                        )
                        Text(stringResource(R.string.import_text_explain), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            AnimatedVisibility(error != null) {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.errorContainer) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(error?.let { stringResource(it) }.orEmpty(), color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                        }
                        TextButton(onClick = { textMode = true; error = null }) { Text(stringResource(R.string.paste_text_instead)) }
                    }
                }
            }
        }
        EnamelPanel {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.importing))
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { if (textMode) importText() else importUrl() },
                    enabled = !loading && (if (textMode) text.isNotBlank() else url.isNotBlank()),
                ) { Text(stringResource(if (textMode) R.string.analyze else R.string.import_action)) }
            }
        }
    }
}
