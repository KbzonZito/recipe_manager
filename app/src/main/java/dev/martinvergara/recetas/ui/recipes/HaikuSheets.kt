package dev.martinvergara.recetas.ui.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.core.ai.HaikuAnswer
import dev.martinvergara.recetas.core.ai.HaikuException
import dev.martinvergara.recetas.core.ai.HaikuRecipe
import dev.martinvergara.recetas.core.ai.HaikuTask
import dev.martinvergara.recetas.core.files.RecipeFiles
import dev.martinvergara.recetas.core.plan.Language
import dev.martinvergara.recetas.data.FullRecipe
import dev.martinvergara.recetas.data.RecipeRepository
import dev.martinvergara.recetas.data.toData
import dev.martinvergara.recetas.intake.IntakeProblem
import dev.martinvergara.recetas.intake.asIntake
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.Drafts
import dev.martinvergara.recetas.ui.EditRoute
import dev.martinvergara.recetas.ui.ImportInfo
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.decimalSeparator
import dev.martinvergara.recetas.ui.components.isSpanish
import dev.martinvergara.recetas.ui.intake.SheetAction
import dev.martinvergara.recetas.ui.intake.problemText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.serialization.json.put

/** A request in progress and what it answered: nothing leaves the phone until its button is tapped. */
class HaikuCall<T>(private val scope: CoroutineScope) {
    var working by mutableStateOf(false)
        private set
    var problem by mutableStateOf<IntakeProblem?>(null)
        private set
    private var job: Job? = null

    fun ask(request: suspend () -> HaikuAnswer<T>, onAnswer: suspend (T) -> Unit) {
        working = true
        problem = null
        job = scope.launch {
            try {
                onAnswer(request().value)
            } catch (e: HaikuException) {
                problem = e.problem.asIntake()
            } finally {
                working = false
            }
        }
    }

    fun cancel() { job?.cancel() }
}

@Composable
fun <T> rememberHaikuCall(): HaikuCall<T> {
    val scope = rememberCoroutineScope()
    return remember { HaikuCall(scope) }
}

/** The state of a call: waiting, or what went wrong. */
@Composable
fun HaikuState(call: HaikuCall<*>) {
    if (call.working) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(12.dp)) {
            CircularProgressIndicator(Modifier.size(28.dp))
            Text(stringResource(R.string.haiku_working), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = call::cancel) { Text(stringResource(R.string.cancel)) }
        }
    }
    call.problem?.let { Text(problemText(it.name), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp)) }
}

/** What Haiku can do with a recipe. The answer opens in the editor, never saved by itself. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskHaikuSheet(full: FullRecipe, navigator: Navigator, onDismiss: () -> Unit) {
    val call = rememberHaikuCall<HaikuRecipe>()
    val spanish = isSpanish()
    val decimal = decimalSeparator()
    val cup = LocalAppSettings.current.cup.system
    var need by rememberSaveable { mutableStateOf("") }
    val text = remember(full) { RecipeFiles.toMarkdown(full.toData(), spanish) { RecipeRepository.ingredientLine(it, spanish, decimal) } }
    // To the other language of the two
    val toSpanish = remember(full) { !(Language.isSpanish((full.steps.map { it.text } + full.ingredients.map { it.name }).joinToString(" ")) ?: !spanish) }

    fun ask(task: HaikuTask, version: Boolean) = call.ask({ Assistant.recipe(task) }) { answer ->
        val result = answer.toImport(cup, full.recipe.sourceUrl, full.recipe.sourceName)
        val base = if (version) Graph.recipes.versionOf(full.recipe.id, result.recipe.title, spanish, decimal) else Graph.recipes.toDraft(full, spanish, decimal)
        val read = Graph.recipes.draftFrom(result.recipe, emptyList(), if (task is HaikuTask.Translate) task.toSpanish else spanish, decimal)
        val draft = (base ?: return@ask).copy(
            title = read.title.ifBlank { full.recipe.title }, description = read.description, ingredientsText = read.ingredientsText, stepsText = read.stepsText,
            servings = read.servings.ifBlank { base.servings }, yieldText = read.yieldText.ifBlank { base.yieldText }, untested = version && task is HaikuTask.Substitute,
        )
        onDismiss()
        navigator.open(EditRoute(draftKey = Drafts.put(draft, ImportInfo(doubts = answer.doubts, note = answer.explanation))))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.imePadding().padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.ask_haiku), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 4.dp))
            Text(stringResource(R.string.sends_recipe), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
            HaikuState(call)
            if (!call.working) {
                SheetAction(Icons.Rounded.Translate, stringResource(if (toSpanish) R.string.translate_es else R.string.translate_en), stringResource(R.string.translate_body)) { ask(HaikuTask.Translate(text, toSpanish), true) }
                SheetAction(Icons.Rounded.AutoFixHigh, stringResource(R.string.tidy), stringResource(R.string.tidy_body)) { ask(HaikuTask.Tidy(text), false) }
                OutlinedTextField(need, { need = it }, label = { Text(stringResource(R.string.substitute)) }, placeholder = { Text(stringResource(R.string.substitute_hint)) }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { ask(HaikuTask.Substitute(text, need.trim(), spanish), true) }, enabled = need.isNotBlank(), modifier = Modifier.fillMaxWidth().height(56.dp)) { Text(stringResource(R.string.adapt), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

/** A new recipe from what there is. It is marked as not tried until somebody cooks it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSheet(have: List<String>, navigator: Navigator, onDismiss: () -> Unit) {
    val call = rememberHaikuCall<HaikuRecipe>()
    val spanish = isSpanish()
    val decimal = decimalSeparator()
    val cup = LocalAppSettings.current.cup.system
    var things by rememberSaveable { mutableStateOf(have.joinToString(", ")) }
    var wish by rememberSaveable { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.imePadding().padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.create_title), style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(things, { things = it }, label = { Text(stringResource(R.string.create_have)) }, placeholder = { Text(stringResource(R.string.what_to_cook_placeholder)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(wish, { wish = it }, label = { Text(stringResource(R.string.create_wish)) }, placeholder = { Text(stringResource(R.string.create_wish_hint)) }, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.sends_have), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HaikuState(call)
            Button(
                onClick = {
                    call.ask({ Assistant.recipe(HaikuTask.Create(things.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }, wish.trim(), spanish)) }) { answer ->
                        val result = answer.toImport(cup)
                        val draft = Graph.recipes.draftFrom(result.recipe, emptyList(), spanish, decimal).copy(untested = true)
                        onDismiss()
                        navigator.open(EditRoute(draftKey = Drafts.put(draft, ImportInfo(note = answer.explanation))))
                    }
                },
                enabled = !call.working && things.isNotBlank(), modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(stringResource(R.string.create_action), style = MaterialTheme.typography.titleMedium) }
        }
    }
}
