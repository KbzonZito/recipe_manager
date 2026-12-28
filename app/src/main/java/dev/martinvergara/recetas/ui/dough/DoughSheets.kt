package dev.martinvergara.recetas.ui.dough

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.dough.DoughCalculator
import dev.martinvergara.recetas.core.dough.DoughParams
import dev.martinvergara.recetas.core.dough.DoughResult
import dev.martinvergara.recetas.core.dough.DoughStyle
import dev.martinvergara.recetas.core.dough.FatType
import dev.martinvergara.recetas.core.dough.FlourPart
import dev.martinvergara.recetas.core.dough.Line
import dev.martinvergara.recetas.core.dough.LineKind
import dev.martinvergara.recetas.core.dough.LiquidType
import dev.martinvergara.recetas.core.dough.PrefermentType
import dev.martinvergara.recetas.core.dough.Schedule
import dev.martinvergara.recetas.core.dough.SizeMode
import dev.martinvergara.recetas.core.dough.StageKind
import dev.martinvergara.recetas.core.dough.YeastType
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.data.DoughBakeEntity
import dev.martinvergara.recetas.data.DoughFormulaEntity
import dev.martinvergara.recetas.timers.Timers
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.AnimatedNumber
import dev.martinvergara.recetas.ui.components.EmptyState
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PillChoice
import dev.martinvergara.recetas.ui.components.SectionCard
import dev.martinvergara.recetas.ui.components.ValueSlider
import dev.martinvergara.recetas.ui.components.clearRows
import dev.martinvergara.recetas.ui.components.decimalSeparator
import dev.martinvergara.recetas.ui.components.fatName
import dev.martinvergara.recetas.ui.components.grams
import dev.martinvergara.recetas.ui.components.liquidName
import dev.martinvergara.recetas.ui.components.number
import dev.martinvergara.recetas.ui.components.rememberHaptic
import dev.martinvergara.recetas.ui.components.rememberWithNotifications
import dev.martinvergara.recetas.ui.components.styleName
import dev.martinvergara.recetas.ui.components.yeastName
import dev.martinvergara.recetas.ui.recipes.FlowChips
import java.util.Calendar
import kotlinx.coroutines.launch

enum class DoughOverlay { Type, Adjust, More, When, Save, LogBake, Formulas, Bakes }

/** Which sheet or dialog of the dough screen is open. */
class DoughOverlays { var open by mutableStateOf<DoughOverlay?>(null) }

/** The name of a line of the formula; cold-rested pizza asks for strong flour and cold water. */
@Composable
internal fun lineName(line: Line, p: DoughParams): String = when (line.kind) {
    LineKind.FLOUR -> when {
        p.glutenFree -> stringResource(R.string.gluten_free_flour)
        line.label.isNotBlank() -> stringResource(R.string.flour_named, line.label)
        p.style.coldRested -> stringResource(R.string.bread_flour)
        else -> stringResource(R.string.flour)
    }
    LineKind.LIQUID -> if (p.style.coldRested && p.liquid == LiquidType.WATER) stringResource(R.string.cold_water) else liquidName(p.liquid)
    LineKind.SALT -> stringResource(R.string.salt)
    LineKind.FAT -> fatName(p.fatType)
    LineKind.SUGAR -> stringResource(R.string.sugar)
    LineKind.MALT -> stringResource(R.string.malt)
    LineKind.YEAST -> yeastName(p.yeastType)
    LineKind.PREFERMENT -> prefermentName(if (p.yeastType == YeastType.SOURDOUGH) PrefermentType.LEVAIN else p.preferment)
}

/** Grams as they are weighed: "1803 g", never "1,8 kg". */
@Composable
internal fun weighed(g: Double): String = "${number(DoughCalculator.rounded(g))} g"

@Composable
internal fun rememberDoughShare(p: DoughParams, r: DoughResult): () -> Unit {
    val context = LocalContext.current
    val header = "${DoughSession.formulaName.ifBlank { styleName(p.style) }}: ${r.pieces} × ${weighed(r.pieceWeight)}"
    val lines = r.totals.map { "• ${weighed(it.grams)} ${lineName(it, p)} (${number(it.percent ?: 0.0, 2)} %)" }
    val text = (listOf(header, "") + lines).joinToString("\n")
    return { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)) }
}

/** Dialogs and sheets both modes share. */
@Composable
internal fun DoughOverlaysHost(p: DoughParams, overlays: DoughOverlays) {
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val savedMsg = stringResource(R.string.formula_saved)
    val loggedMsg = stringResource(R.string.bake_logged)
    val name = DoughSession.formulaName.ifBlank { styleName(p.style) }
    val close = { overlays.open = null }
    when (overlays.open) {
        DoughOverlay.Save -> NameDialog(stringResource(R.string.save_formula), name, showUpdate = DoughSession.formulaId != null, onDismiss = close) { newName, asNew ->
            close()
            scope.launch {
                val existing = if (asNew) null else DoughSession.formulaId
                val now = System.currentTimeMillis()
                val id = Graph.db.dough().upsertFormula(DoughFormulaEntity(id = existing ?: 0, name = newName, params = encodeParams(p), createdAt = now, updatedAt = now))
                DoughSession.load(p, existing ?: id, newName)
                snacks.show(savedMsg)
            }
        }
        DoughOverlay.LogBake -> BakeDialog(onDismiss = close) { notes, rating ->
            close()
            scope.launch { logBake(p, name, notes, rating); snacks.show(loggedMsg) }
        }
        DoughOverlay.Formulas -> FormulasSheet(close)
        DoughOverlay.Bakes -> BakesSheet(close)
        else -> {}
    }
}

internal suspend fun logBake(p: DoughParams, name: String, notes: String, rating: Int) {
    Graph.db.dough().insertBake(DoughBakeEntity(formulaId = DoughSession.formulaId, name = name, params = encodeParams(p), notes = notes, rating = rating))
}

/** When to bake, and from there when to start; with reminders. */
@Composable
internal fun DoughSchedule(p: DoughParams) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    var bakeAt by rememberSaveable { mutableLongStateOf(defaultBakeTime(p)) }
    val stages = remember(p, bakeAt) { Schedule.plan(p, bakeAt) }
    val stageLabels = StageKind.entries.associateWith { stageName(it, p) }
    val createdMsg = stringResource(R.string.reminders_created)
    val is24 = DateFormat.is24HourFormat(context)
    val remind = rememberWithNotifications {
        scope.launch {
            val n = stages.count { Timers.remind(context, stageLabels.getValue(it.kind), it.atMillis) != null }
            snacks.show(String.format(createdMsg, n))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.ready_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
            onClick = {
                val cal = Calendar.getInstance().apply { timeInMillis = bakeAt }
                DatePickerDialog(context, { _, y, m, d ->
                    TimePickerDialog(context, { _, h, min ->
                        bakeAt = Calendar.getInstance().apply { set(y, m, d, h, min, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                    }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), is24).show()
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
            },
            shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.bake_at), modifier = Modifier.weight(1f))
                Text(formatWhen(context, bakeAt), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (p.style.coldRested) {
            Text(stringResource(R.string.days_in_fridge), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (2..4).forEach { d ->
                    PillChoice(pluralStringResource(R.plurals.days_n, d, d), p.coldHours == d * 24.0, Modifier.weight(1f)) {
                        val longer = p.copy(coldHours = d * 24.0)
                        DoughSession.update(longer)
                        // More days in the fridge than there are left: bake later instead of starting in the past
                        if (Schedule.plan(longer, bakeAt).any { it.atMillis < System.currentTimeMillis() }) bakeAt = defaultBakeTime(longer)
                    }
                }
            }
        }
        stages.forEach { stage ->
            val past = stage.atMillis < System.currentTimeMillis()
            Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatWhen(context, stage.atMillis), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    color = if (past) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.width(12.dp))
                Text(stageLabels.getValue(stage.kind), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
        if (stages.any { it.atMillis < System.currentTimeMillis() }) {
            Text(if (p.style.coldRested) stringResource(R.string.dough_past, formatWhen(context, defaultBakeTime(p.copy(coldHours = 48.0), days = 0))) else stringResource(R.string.schedule_past), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        FilledTonalButton(onClick = remind, enabled = stages.any { it.atMillis > System.currentTimeMillis() }) {
            Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.create_reminders))
        }
    }
}

/** 20:00 in [days] days, or later if the dough needs longer. */
private fun defaultBakeTime(p: DoughParams, days: Int = 1): Long {
    val cal = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, days); set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val needed = ((p.roomHours + p.coldHours + if (p.preferment != PrefermentType.NONE) p.prefermentHours else 0.0) * 3_600_000).toLong()
    while (cal.timeInMillis - needed < System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1)
    return cal.timeInMillis
}

private fun formatWhen(context: android.content.Context, millis: Long): String {
    val pattern = DateFormat.getBestDateTimePattern(context.resources.configuration.locales[0], if (DateFormat.is24HourFormat(context)) "EEEdMMMHHmm" else "EEEdMMMhmma")
    return DateFormat.format(pattern, millis).toString()
}

@Composable
private fun stageName(kind: StageKind, p: DoughParams): String = when (kind) {
    StageKind.PREFERMENT -> stringResource(R.string.stage_preferment, prefermentName(if (p.yeastType == YeastType.SOURDOUGH) PrefermentType.LEVAIN else p.preferment))
    StageKind.MIX -> stringResource(R.string.stage_mix)
    StageKind.BALL -> stringResource(R.string.stage_ball)
    StageKind.FRIDGE -> stringResource(R.string.stage_fridge)
    StageKind.OUT_OF_FRIDGE -> stringResource(R.string.stage_out)
    StageKind.BAKE -> stringResource(R.string.stage_bake)
}

@Composable
internal fun NameDialog(title: String, initial: String, showUpdate: Boolean, onDismiss: () -> Unit, onSave: (String, Boolean) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.name)) }, singleLine = true) },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), false) }, enabled = name.isNotBlank()) { Text(stringResource(if (showUpdate) R.string.update else R.string.save)) }
        },
        dismissButton = {
            Row {
                if (showUpdate) TextButton(onClick = { onSave(name.trim(), true) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save_as_new)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

@Composable
internal fun BakeDialog(onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    var notes by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.log_bake)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.log_bake_body), style = MaterialTheme.typography.bodyMedium)
                Row {
                    (1..5).forEach { s ->
                        Icon(
                            if (s <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder, null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(36.dp).clickable { rating = s }.padding(4.dp),
                        )
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.notes)) }, placeholder = { Text(stringResource(R.string.bake_notes_placeholder)) }, minLines = 3)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(notes.trim(), rating) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FormulasSheet(onDismiss: () -> Unit) {
    val formulas by remember { Graph.db.dough().observeFormulas() }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(stringResource(R.string.my_formulas), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 16.dp))
        if (formulas.isEmpty()) {
            EmptyState(Icons.Rounded.Folder, stringResource(R.string.no_formulas), stringResource(R.string.no_formulas_body))
        }
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
            items(formulas, key = { it.id }) { f ->
                val params = remember(f.params) { decodeParams(f.params) }
                val result = remember(params) { params?.let { DoughCalculator.calculate(it) } }
                ListItem(
                    colors = clearRows(),
                    headlineContent = { Text(f.name) },
                    supportingContent = {
                        if (params != null && result != null) Text("${styleName(params.style)} · ${grams(result.totalDough)} · ${number(params.hydration)} %")
                    },
                    trailingContent = {
                        IconButton(onClick = { scope.launch { Graph.db.dough().deleteFormula(f.id) } }) { Icon(Icons.Rounded.Delete, stringResource(R.string.delete)) }
                    },
                    modifier = Modifier.animateItem().clickable {
                        params?.let { DoughSession.load(it, f.id, f.name) }
                        onDismiss()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BakesSheet(onDismiss: () -> Unit) {
    val bakes by remember { Graph.db.dough().observeBakes() }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(stringResource(R.string.bake_log), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 16.dp))
        if (bakes.isEmpty()) EmptyState(Icons.Rounded.History, stringResource(R.string.no_bakes), stringResource(R.string.no_bakes_body))
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
            items(bakes, key = { it.id }) { b ->
                val params = remember(b.params) { decodeParams(b.params) }
                ListItem(
                    colors = clearRows(),
                    overlineContent = { Text(DateFormat.getMediumDateFormat(context).format(b.bakedAt)) },
                    headlineContent = { Text(b.name + if (b.rating > 0) "  " + "★".repeat(b.rating) else "") },
                    supportingContent = {
                        Column {
                            if (params != null) Text(stringResource(R.string.bake_summary, number(params.hydration), number(params.roomHours), number(params.coldHours)))
                            if (b.notes.isNotBlank()) Text(b.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    },
                    trailingContent = { IconButton(onClick = { scope.launch { Graph.db.dough().deleteBake(b.id) } }) { Icon(Icons.Rounded.Delete, stringResource(R.string.delete)) } },
                    modifier = Modifier.animateItem().clickable {
                        params?.let { DoughSession.load(it, b.formulaId, b.name) }
                        onDismiss()
                    },
                )
            }
        }
    }
}
