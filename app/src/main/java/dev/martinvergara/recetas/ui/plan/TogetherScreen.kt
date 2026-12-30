package dev.martinvergara.recetas.ui.plan

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.model.StepData
import dev.martinvergara.recetas.core.plan.Dish
import dev.martinvergara.recetas.core.plan.Task
import dev.martinvergara.recetas.core.plan.Together
import dev.martinvergara.recetas.timers.Timers
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.EmptyState
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.FitText
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.minutesText
import dev.martinvergara.recetas.ui.components.rememberWithNotifications
import dev.martinvergara.recetas.ui.recipes.FlowChips
import dev.martinvergara.recetas.ui.recipes.stepLabel
import dev.martinvergara.recetas.ui.theme.TABULAR
import dev.martinvergara.recetas.ui.tools.ToolScaffold
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import kotlinx.coroutines.launch
import kotlinx.serialization.json.add

/** Several recipes ready at the same time: what to do and at what time, for one cook. */
@Composable
fun TogetherScreen(first: Long, navigator: Navigator) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val chosen = rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableStateList() })) { mutableStateListOf<Long>().apply { if (first != 0L) add(first) } }
    var eatAt by rememberSaveable { mutableStateOf(0L) }
    var picking by remember { mutableStateOf(false) }
    var tasks by remember { mutableStateOf<List<Task>>(emptyList()) }
    val names by remember { Graph.recipes.cards }.collectAsStateWithLifecycle(emptyList())
    LaunchedEffect(chosen.toList()) {
        val dishes = chosen.mapNotNull { id -> Graph.recipes.get(id)?.let { f -> Dish(id, f.recipe.title, f.steps.map { StepData(it.text, it.section) }, f.recipe.prepMinutes) } }
        tasks = Together.plan(dishes)
        // As soon as possible, on a round quarter of an hour, until another time is chosen
        val soonest = System.currentTimeMillis() - (tasks.firstOrNull()?.startMinute ?: 0) * 60_000L
        if (tasks.isNotEmpty() && eatAt < soonest) eatAt = (soonest / 900_000 + 1) * 900_000
    }
    val clock = remember(context) { android.text.format.DateFormat.getTimeFormat(context) }
    val remindedMsg = stringResource(R.string.reminders_set)
    val remind = rememberWithNotifications {
        scope.launch {
            // Steps that follow one another need no alarm each: only when the hands were free before
            tasks.forEachIndexed { i, t ->
                val before = tasks.getOrNull(i - 1)
                if (before == null || before.startMinute + before.hands < t.startMinute) Timers.remind(context, "${t.title}: ${stepLabel(t.text, t.step)}", eatAt + t.startMinute * 60_000L)
            }
            snacks.show(remindedMsg)
        }
    }

    ToolScaffold(stringResource(R.string.tool_together), navigator::back) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = PanelOverlap + 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (chosen.isEmpty()) item { EmptyState(Icons.Rounded.RoomService, stringResource(R.string.together_empty), stringResource(R.string.together_body)) }
            else item {
                FlowChips(chosen.toList()) { id ->
                    InputChip(selected = true, onClick = { chosen.remove(id) }, label = { Text(names.firstOrNull { it.recipe.id == id }?.recipe?.title.orEmpty()) }, trailingIcon = { Icon(Icons.Rounded.Close, stringResource(R.string.remove), Modifier.size(18.dp)) })
                }
            }
            items(tasks, key = { "${it.dish}-${it.step}" }) { t ->
                Row(Modifier.animateItem().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(clock.format(Date(eatAt + t.startMinute * 60_000L)), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR), color = MaterialTheme.colorScheme.primary, modifier = Modifier.widthIn(min = 80.dp))
                    Column(Modifier.weight(1f)) {
                        if (chosen.size > 1) Text(t.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(t.text, style = MaterialTheme.typography.bodyLarge)
                        if (t.waits > 0) Text(stringResource(R.string.waits_alone, minutesText(t.waits)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (tasks.isNotEmpty()) {
                item {
                    Column {
                        Text(stringResource(R.string.eat_at_line, clock.format(Date(eatAt))), style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.together_estimate), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        EnamelPanel {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { picking = true }, modifier = Modifier.weight(1f).height(56.dp)) { FitText(stringResource(R.string.add_recipes)) }
                    if (tasks.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = {
                                val now = LocalDateTime.ofInstant(Instant.ofEpochMilli(eatAt), ZoneId.systemDefault())
                                TimePickerDialog(context, { _, h, m ->
                                    var at = LocalDate.now().atTime(h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                    if (at < System.currentTimeMillis()) at += 86_400_000L
                                    eatAt = at
                                }, now.hour, now.minute, android.text.format.DateFormat.is24HourFormat(context)).show()
                            },
                            modifier = Modifier.weight(1f).height(56.dp),
                        ) { FitText(stringResource(R.string.eat_at, clock.format(Date(eatAt)))) }
                    }
                }
                if (tasks.isNotEmpty() && eatAt + tasks.first().startMinute * 60_000L < System.currentTimeMillis() - 60_000) Text(stringResource(R.string.too_late), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                Button(onClick = remind, enabled = tasks.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(56.dp)) { Text(stringResource(R.string.remind_me), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
    if (picking) RecipePicker(stringResource(R.string.add_recipes), chosen.toSet(), { picking = false }) { c -> if (c.recipe.id in chosen) chosen.remove(c.recipe.id) else chosen.add(c.recipe.id) }
}
