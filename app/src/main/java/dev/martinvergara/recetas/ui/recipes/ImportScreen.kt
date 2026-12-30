package dev.martinvergara.recetas.ui.recipes

import android.app.Activity
import android.content.ClipboardManager
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.core.importer.PageText
import dev.martinvergara.recetas.intake.Intake
import dev.martinvergara.recetas.net.Web
import dev.martinvergara.recetas.ui.InboxRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.locale
import dev.martinvergara.recetas.ui.intake.ReadButtons
import kotlinx.coroutines.launch

/** One field for a link, several, or the text of a recipe, typed, pasted or said. */
@Composable
fun ImportScreen(initial: String, textMode: Boolean, dictate: Boolean, navigator: Navigator) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val language = locale().toLanguageTag()
    val assistant by Assistant.ready.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf(initial) }
    var adding by remember { mutableStateOf(false) }
    var asked by rememberSaveable { mutableStateOf(!dictate) }
    val noVoice = stringResource(R.string.no_voice)
    val hint = stringResource(R.string.dictate_prompt)

    // Offer the clipboard's link when opened empty
    LaunchedEffect(Unit) {
        if (text.isEmpty() && !textMode) {
            val clip = context.getSystemService(ClipboardManager::class.java).primaryClip
            Web.firstUrl(clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString().orEmpty())?.let { text = it }
        }
    }

    val ears = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val said = if (result.resultCode == Activity.RESULT_OK) result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() else null
        if (said != null) text = (listOf(text.trimEnd()).filter { it.isNotEmpty() } + PageText.fromSpeech(said)).joinToString("\n")
    }
    fun listen() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, hint)
        runCatching { ears.launch(intent) }.onFailure { scope.launch { snacks.show(noVoice) } }
    }
    LaunchedEffect(Unit) { if (!asked) { asked = true; listen() } }

    val lines = text.lines().filter { it.isNotBlank() }
    val links = if (lines.isNotEmpty() && lines.all { Web.firstUrl(it) != null && Intake.linkIn(it) != null }) Web.urls(text) else emptyList()

    fun read(withAssistant: Boolean) {
        adding = true
        scope.launch {
            val ids = if (links.isNotEmpty()) links.map { Intake.addText(it, withAssistant) } else listOf(Intake.addText(text, withAssistant))
            navigator.replace(InboxRoute(ids.singleOrNull() ?: 0))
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
            OutlinedTextField(
                text, { text = it }, label = { Text(stringResource(if (textMode) R.string.recipe_text else R.string.recipe_links)) },
                placeholder = { Text(if (textMode) stringResource(R.string.recipe_text_placeholder) else "https://…") },
                modifier = Modifier.fillMaxWidth().heightIn(min = if (textMode) 280.dp else 120.dp),
            )
            Text(
                stringResource(if (links.size > 1) R.string.import_many_explain else if (textMode) R.string.import_text_explain else R.string.import_link_explain),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        EnamelPanel {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val ok = text.isNotBlank() && !adding
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (textMode) FilledTonalIconButton(onClick = ::listen, modifier = Modifier.size(56.dp)) { Icon(Icons.Rounded.Mic, stringResource(R.string.add_dictate)) }
                    if (links.isEmpty() && textMode) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { ReadButtons(ok, assistant, stringResource(R.string.sends_text)) { read(it) } }
                    } else {
                        // A page with recipe data needs nobody's help; the assistant is offered when there is none
                        Button(onClick = { read(false) }, enabled = ok, modifier = Modifier.weight(1f).height(56.dp)) {
                            Text(if (links.size > 1) stringResource(R.string.import_n, links.size) else stringResource(R.string.import_action), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}
