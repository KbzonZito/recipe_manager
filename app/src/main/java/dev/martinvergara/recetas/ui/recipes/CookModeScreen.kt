package dev.martinvergara.recetas.ui.recipes

import androidx.compose.material3.LocalContentColor
import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.core.plan.Language
import dev.martinvergara.recetas.core.scale.Scaler
import dev.martinvergara.recetas.core.units.normalize
import dev.martinvergara.recetas.data.toData
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.timers.Timers
import dev.martinvergara.recetas.ui.DiaryRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.TimersRoute
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.FitText
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.Plate
import dev.martinvergara.recetas.ui.components.Snacks
import dev.martinvergara.recetas.ui.components.TimerPill
import dev.martinvergara.recetas.ui.components.amountText
import dev.martinvergara.recetas.ui.components.isSpanish
import dev.martinvergara.recetas.ui.components.locale
import dev.martinvergara.recetas.ui.components.rememberHaptic
import dev.martinvergara.recetas.ui.components.rememberWithNotifications
import dev.martinvergara.recetas.ui.theme.LocalEnamel
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val NUMBER_GAP = Regex("(\\d) (?=\\p{L})")

/** An ingredient ready to show: "250 g" and "flour". */
data class CookIngredient(val amount: String, val name: String)

/** A step of cook mode; [seconds] are the timers it offers. */
data class CookStep(val text: String, val section: String = "", val uses: List<CookIngredient> = emptyList(), val seconds: List<Long> = emptyList())

@Composable
fun CookModeScreen(id: Long, factor: Double, navigator: Navigator) {
    val full by remember(id) { Graph.recipes.observe(id) }.collectAsStateWithLifecycle(null)
    val recipe = full ?: return
    val snacks = LocalSnacks.current
    val addNote = stringResource(R.string.add_a_note)
    val cookedMsg = stringResource(R.string.marked_cooked)
    val ingredients = remember(recipe.ingredients, factor) { recipe.ingredients.map { Scaler.scale(it.toData(), factor) } }
    val shown = ingredients.map { it to CookIngredient(amountText(it.amount, it.unit, it.amountMax), it.name) }
    val steps = recipe.steps.map { step ->
        val used = remember(step.text, ingredients) { ingredientsIn(step.text, ingredients) }
        CookStep(step.text, step.section, shown.filter { it.first in used }.map { it.second }, remember(step.text) { Durations.find(step.text).map { it.maxSeconds ?: it.seconds } })
    }
    CookPager(recipe.recipe.title, steps, shown.map { it.second }, navigator::back, { navigator.open(TimersRoute) }) {
        Text(stringResource(R.string.enjoy), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        Button(onClick = {
            Graph.scope.launch { cooked(id, snacks, cookedMsg, addNote, navigator) }
            navigator.back()
        }) { Text(stringResource(R.string.mark_cooked)) }
    }
}

/** Counts it, writes it in the diary and offers to say how it came out. */
suspend fun cooked(id: Long, snacks: Snacks, message: String, action: String, navigator: Navigator) {
    val entry = Graph.recipes.markCooked(id) ?: return
    withContext(Dispatchers.Main) { snacks.show(message, action) { navigator.open(DiaryRoute(entry.id)) } }
}

/** One step at a time, big text, screen on, timers a tap away; the buttons stay under the thumb. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookPager(title: String, steps: List<CookStep>, ingredients: List<CookIngredient>, onClose: () -> Unit, onTimers: () -> Unit, finish: @Composable ColumnScope.() -> Unit) {
    val settings = LocalAppSettings.current
    val view = LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    DisposableEffect(settings.keepScreenOnCooking) {
        view.keepScreenOn = settings.keepScreenOnCooking
        onDispose { view.keepScreenOn = false }
    }
    val pager = rememberPagerState { steps.size + 1 }
    var showIngredients by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val start = rememberWithNotifications {
        pending?.let { (label, ms) -> scope.launch { Timers.start(context, label, ms) } }
    }
    Voice(settings.readAloud, steps.getOrNull(pager.settledPage)?.text)
    val progress by animateFloatAsState(if (steps.isEmpty()) 1f else (pager.currentPage + 1f) / (steps.size + 1), label = "progress")

    Column(Modifier.fillMaxSize()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.statusBarsPadding().padding(horizontal = 24.dp, vertical = 14.dp))
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            if (page < steps.size) {
                val step = steps[page]
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 24.dp + PanelOverlap), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.step_of, page + 1, steps.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    if (step.section.isNotBlank()) Text(step.section, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (step.uses.isNotEmpty()) {
                        FlowChips(step.uses) { ing -> SuggestionChip(onClick = {}, colors = SuggestionChipDefaults.suggestionChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), label = { Text("${ing.amount} ${ing.name}") }) }
                    }
                    // A number never ends a line away from its unit
                    Text(step.text.replace(NUMBER_GAP, "$1\u00A0"), style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 36.sp), fontWeight = FontWeight.Normal)
                    if (step.seconds.isNotEmpty()) {
                        FlowChips(step.seconds) { seconds ->
                            AssistChip(
                                colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                onClick = { pending = stepLabel(step.text, page) to seconds * 1000; start() },
                                label = { Text(Durations.format(seconds), style = MaterialTheme.typography.titleMedium) },
                                leadingIcon = { Icon(Icons.Rounded.Timer, null) },
                            )
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Plate(Modifier.size(170.dp)) { Icon(Icons.Rounded.Check, null, Modifier.size(84.dp), tint = LocalEnamel.current.rim) }
                    Spacer(Modifier.height(16.dp))
                    finish()
                }
            }
        }
        EnamelPanel {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)) {
                TimerPill(onClick = onTimers)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
                    IconButton(onClick = { showIngredients = true }) { Icon(Icons.AutoMirrored.Rounded.List, stringResource(R.string.ingredients)) }
                    IconButton(onClick = { haptic(); scope.launch { Graph.settings.update { it.copy(readAloud = !it.readAloud) } } }) {
                        Icon(if (settings.readAloud) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff, stringResource(if (settings.readAloud) R.string.stop_reading else R.string.read_aloud), tint = if (settings.readAloud) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                    }
                    FilledTonalIconButton(
                        onClick = { haptic(); scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                        enabled = pager.currentPage > 0, shape = CircleShape, modifier = Modifier.size(64.dp),
                    ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.previous)) }
                    Button(
                        onClick = { haptic(); scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                        enabled = pager.currentPage < steps.size,
                        modifier = Modifier.weight(1f).height(64.dp), contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        FitText(stringResource(R.string.next))
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                    }
                }
            }
        }
    }

    if (showIngredients) {
        ModalBottomSheet(onDismissRequest = { showIngredients = false }) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ingredients), style = MaterialTheme.typography.titleLarge)
                ingredients.forEach { ing ->
                    Row {
                        Text(ing.amount, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(96.dp))
                        Text(ing.name, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Ingredients whose name appears in a step ("add the flour" → flour). */
private fun ingredientsIn(text: String, ingredients: List<IngredientData>): List<IngredientData> {
    val t = " ${normalize(text)} "
    return ingredients.filter { ing ->
        val words = normalize(ing.name).split(' ').filter { it.length >= 4 }
        val main = words.firstOrNull() ?: return@filter false
        // Match the main word or its singular/plural form
        t.contains(" $main") || t.contains(" ${main.trimEnd('s')} ") || t.contains(" ${main.removeSuffix("es")} ")
    }.distinctBy { it.name }.take(6)
}

/** Says each step when it comes on screen, in the language it is written in. */
@Composable
private fun Voice(on: Boolean, text: String?) {
    val context = LocalContext.current
    val app = locale()
    var voice by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(on) {
        var engine: TextToSpeech? = null
        if (on) engine = TextToSpeech(context.applicationContext) { status -> if (status == TextToSpeech.SUCCESS) voice = engine }
        onDispose { voice = null; engine?.stop(); engine?.shutdown() }
    }
    LaunchedEffect(voice, text) {
        val v = voice ?: return@LaunchedEffect
        if (text == null) { v.stop(); return@LaunchedEffect }
        val spanish = Language.isSpanish(text) ?: (app.language == "es")
        val own = if (spanish == (app.language == "es")) app else Locale.forLanguageTag(if (spanish) "es" else "en")
        v.language = own
        v.speak(text, TextToSpeech.QUEUE_FLUSH, null, "step")
    }
}
