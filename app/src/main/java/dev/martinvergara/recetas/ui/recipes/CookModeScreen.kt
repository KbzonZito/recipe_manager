package dev.martinvergara.recetas.ui.recipes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.model.IngredientData
import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.core.scale.Scaler
import dev.martinvergara.recetas.core.units.normalize
import dev.martinvergara.recetas.data.toData
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.timers.Timers
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.amountText
import dev.martinvergara.recetas.ui.components.rememberHaptic
import dev.martinvergara.recetas.ui.components.rememberWithNotifications
import kotlinx.coroutines.launch

private val NUMBER_GAP = Regex("(\\d) (?=\\p{L})")

/** An ingredient ready to show: "250 g" and "flour". */
data class CookIngredient(val amount: String, val name: String)

/** A step of cook mode; [seconds] are the timers it offers. */
data class CookStep(val text: String, val section: String = "", val uses: List<CookIngredient> = emptyList(), val seconds: List<Long> = emptyList())

@Composable
fun CookModeScreen(id: Long, factor: Double, navigator: Navigator) {
    val full by remember(id) { Graph.recipes.observe(id) }.collectAsStateWithLifecycle(null)
    val recipe = full ?: return
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val cookedMsg = stringResource(R.string.marked_cooked)
    val ingredients = remember(recipe.ingredients, factor) { recipe.ingredients.map { Scaler.scale(it.toData(), factor) } }
    val shown = ingredients.map { it to CookIngredient(amountText(it.amount, it.unit, it.amountMax), it.name) }
    val steps = recipe.steps.map { step ->
        val used = remember(step.text, ingredients) { ingredientsIn(step.text, ingredients) }
        CookStep(step.text, step.section, shown.filter { it.first in used }.map { it.second }, remember(step.text) { Durations.find(step.text).map { it.maxSeconds ?: it.seconds } })
    }
    CookPager(recipe.recipe.title, steps, shown.map { it.second }, navigator::back) {
        Text(stringResource(R.string.enjoy), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        Button(onClick = {
            scope.launch { Graph.recipes.markCooked(id); snacks.show(cookedMsg) }
            navigator.back()
        }) { Text(stringResource(R.string.mark_cooked)) }
    }
}

/** One step at a time, big text, screen on, timers a tap away; the buttons stay under the thumb. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookPager(title: String, steps: List<CookStep>, ingredients: List<CookIngredient>, onClose: () -> Unit, finish: @Composable ColumnScope.() -> Unit) {
    val settings = LocalAppSettings.current
    val view = LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val haptic = rememberHaptic()
    val startedMsg = stringResource(R.string.timer_started)
    DisposableEffect(settings.keepScreenOnCooking) {
        view.keepScreenOn = settings.keepScreenOnCooking
        onDispose { view.keepScreenOn = false }
    }
    val pager = rememberPagerState { steps.size + 1 }
    var showIngredients by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val start = rememberWithNotifications {
        pending?.let { (label, ms) -> scope.launch { Timers.start(context, label, ms); snacks.show(startedMsg) } }
    }
    val progress by animateFloatAsState(if (steps.isEmpty()) 1f else (pager.currentPage + 1f) / (steps.size + 1), label = "progress")

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, modifier = Modifier.weight(1f))
            IconButton(onClick = { showIngredients = true }) { Icon(Icons.AutoMirrored.Rounded.List, stringResource(R.string.ingredients)) }
        }
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            if (page < steps.size) {
                val step = steps[page]
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                    Icon(Icons.Rounded.CheckCircle, null, Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(16.dp))
                    finish()
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledTonalButton(
                onClick = { haptic(); scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                enabled = pager.currentPage > 0,
                modifier = Modifier.weight(1f).height(64.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.previous))
            }
            Button(
                onClick = { haptic(); scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                enabled = pager.currentPage < steps.size,
                modifier = Modifier.weight(1f).height(64.dp),
            ) {
                Text(stringResource(R.string.next))
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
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
