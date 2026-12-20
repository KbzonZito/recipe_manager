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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TaskAlt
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
import dev.martinvergara.recetas.ui.components.SectionCard
import dev.martinvergara.recetas.ui.components.ValueSlider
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
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoughScreen(navigator: Navigator) {
    DoughSession.ensureLoaded()
    val p = DoughSession.params
    val result = remember(p) { DoughCalculator.calculate(p) }
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val context = LocalContext.current
    var showFormulas by remember { mutableStateOf(false) }
    var showBakes by remember { mutableStateOf(false) }
    var saveDialog by remember { mutableStateOf(false) }
    var bakeDialog by remember { mutableStateOf(false) }
    val savedMsg = stringResource(R.string.formula_saved)
    val loggedMsg = stringResource(R.string.bake_logged)
    fun set(transform: (DoughParams) -> DoughParams) = DoughSession.update(transform(p))
    val shareText = doughShareText(p, result)

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.tab_dough), style = MaterialTheme.typography.headlineLarge)
                    Text(
                        DoughSession.formulaName.ifBlank { styleName(p.style) },
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showFormulas = true }) { Icon(Icons.Rounded.Folder, stringResource(R.string.my_formulas)) }
                IconButton(onClick = { showBakes = true }) { Icon(Icons.Rounded.History, stringResource(R.string.bake_log)) }
                IconButton(onClick = { DoughSession.newStyle(p.style) }) { Icon(Icons.Rounded.RestartAlt, stringResource(R.string.reset_style)) }
            }
            StyleChips(p.style) { DoughSession.newStyle(it) }
            QuantityCard(p, result, ::set)
            ResultCard(p, result)
            FormulaCard(p, ::set)
            if (p.yeastType != YeastType.NONE) YeastCard(p, result, ::set)
            if (p.yeastType != YeastType.NONE) PrefermentCard(p, ::set)
            if (p.liquid != LiquidType.EGG) WaterTempCard(p, result, ::set)
            ScheduleCard(p)
            Spacer(Modifier.height(8.dp))
        }
        Surface(tonalElevation = 3.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText), null))
                }) { Icon(Icons.Rounded.Share, stringResource(R.string.share)) }
                OutlinedButton(onClick = { bakeDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.TaskAlt, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.log_bake), maxLines = 1)
                }
                Button(onClick = { saveDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Save, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.save_formula), maxLines = 1)
                }
            }
        }
    }

    if (saveDialog) {
        val defaultName = DoughSession.formulaName.ifBlank { styleName(p.style) }
        NameDialog(stringResource(R.string.save_formula), defaultName, showUpdate = DoughSession.formulaId != null, onDismiss = { saveDialog = false }) { name, asNew ->
            saveDialog = false
            scope.launch {
                val existing = if (asNew) null else DoughSession.formulaId
                val now = System.currentTimeMillis()
                val id = Graph.db.dough().upsertFormula(
                    DoughFormulaEntity(id = existing ?: 0, name = name, params = encodeParams(p), createdAt = now, updatedAt = now),
                ).let { if (existing != null) existing else it }
                DoughSession.load(p, id, name)
                snacks.show(savedMsg)
            }
        }
    }
    if (bakeDialog) {
        val bakeName = DoughSession.formulaName.ifBlank { styleName(p.style) }
        BakeDialog(onDismiss = { bakeDialog = false }) { notes, rating ->
            bakeDialog = false
            scope.launch {
                Graph.db.dough().insertBake(
                    DoughBakeEntity(
                        formulaId = DoughSession.formulaId,
                        name = bakeName,
                        params = encodeParams(p), notes = notes, rating = rating,
                    ),
                )
                snacks.show(loggedMsg)
            }
        }
    }
    if (showFormulas) FormulasSheet { showFormulas = false }
    if (showBakes) BakesSheet { showBakes = false }
}

@Composable
private fun StyleChips(selected: DoughStyle, onSelect: (DoughStyle) -> Unit) {
    val haptic = rememberHaptic()
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(DoughStyle.entries) { style ->
            FilterChip(selected = style == selected, onClick = { haptic(); onSelect(style) }, label = { Text(styleName(style)) })
        }
    }
}

@Composable
private fun QuantityCard(p: DoughParams, result: DoughResult, set: ((DoughParams) -> DoughParams) -> Unit) {
    SectionCard(stringResource(R.string.dough_quantity), icon = Icons.Rounded.Scale) {
        val modes = p.style.sizeModes
        if (modes.size > 1) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                modes.forEachIndexed { i, mode ->
                    SegmentedButton(selected = p.sizeMode == mode, onClick = { set { it.copy(sizeMode = mode) } }, shape = SegmentedButtonDefaults.itemShape(i, modes.size)) {
                        Text(stringResource(sizeModeLabel(mode, p.style)), maxLines = 1)
                    }
                }
            }
        }
        when (p.sizeMode) {
            SizeMode.BALLS -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Stepper(stringResource(countLabel(p.style)), p.count) { n -> set { it.copy(count = n) } }
                NumberInput(stringResource(R.string.weight_each), p.ballWeight, "g", Modifier.weight(1f)) { v -> set { it.copy(ballWeight = v) } }
            }
            SizeMode.ROUND -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Stepper(stringResource(R.string.pizzas), p.count) { n -> set { it.copy(count = n) } }
                NumberInput(stringResource(R.string.diameter_cm), p.diameterCm, "cm", Modifier.weight(1f)) { v -> set { it.copy(diameterCm = v) } }
            }
            SizeMode.RECTANGLE -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Stepper(stringResource(R.string.pans), p.count) { n -> set { it.copy(count = n) } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInput(stringResource(R.string.width_cm), p.widthCm, "cm", Modifier.weight(1f)) { v -> set { it.copy(widthCm = v) } }
                    NumberInput(stringResource(R.string.length_cm), p.lengthCm, "cm", Modifier.weight(1f)) { v -> set { it.copy(lengthCm = v) } }
                }
            }
            SizeMode.TOTAL -> NumberInput(stringResource(R.string.total_dough), p.totalWeight, "g", Modifier.fillMaxWidth()) { v -> set { it.copy(totalWeight = v) } }
        }
        if (p.sizeMode == SizeMode.ROUND || p.sizeMode == SizeMode.RECTANGLE) {
            ValueSlider(
                stringResource(R.string.thickness), p.thickness, 0.15..0.9, 0.01,
                "${number(p.thickness, 2)} g/cm²", { v -> set { it.copy(thickness = v) } },
            )
            Text(stringResource(R.string.thickness_hint, grams(result.pieceWeight)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ValueSlider(stringResource(R.string.waste), p.wastePercent, 0.0..10.0, 0.5, "${number(p.wastePercent)} %", { v -> set { it.copy(wastePercent = v) } })
    }
}

@Composable
private fun ResultCard(p: DoughParams, r: DoughResult) {
    var finalMix by rememberSaveable { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.total_dough), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    AnimatedNumber(grams(r.totalDough), style = MaterialTheme.typography.headlineMedium)
                }
                if (r.pieces > 1 || p.sizeMode != SizeMode.TOTAL) {
                    Text("${r.pieces} × ${grams(r.pieceWeight)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            if (r.preferment != null) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    SegmentedButton(!finalMix, { finalMix = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.formula_total)) }
                    SegmentedButton(finalMix, { finalMix = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.final_mix)) }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
            val lines = if (finalMix) r.finalMix else r.totals
            lines.forEach { line -> ResultLine(line, p) }
            if (finalMix && r.preferment != null) {
                Spacer(Modifier.height(4.dp))
                Text(prefermentName(r.preferment!!.type), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                val pf = r.preferment!!
                ResultRow(stringResource(R.string.flour), grams(pf.flour), null)
                ResultRow(liquidName(LiquidType.WATER), grams(pf.water), null)
                if (pf.yeast > 0) ResultRow(yeastName(p.yeastType), grams(pf.yeast), null)
            }
            r.eggs?.let {
                Text(stringResource(R.string.eggs_approx, number(it, 1)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Text(
                stringResource(R.string.flour_total_line, grams(r.flour), number(r.totalPercent)),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun ResultLine(line: Line, p: DoughParams) {
    val label = when (line.kind) {
        LineKind.FLOUR -> line.label.ifBlank { stringResource(R.string.flour) }.let { if (line.label.isNotBlank()) stringResource(R.string.flour_named, it) else it }
        LineKind.LIQUID -> liquidName(p.liquid)
        LineKind.SALT -> stringResource(R.string.salt)
        LineKind.FAT -> fatName(p.fatType)
        LineKind.SUGAR -> stringResource(R.string.sugar)
        LineKind.MALT -> stringResource(R.string.malt)
        LineKind.YEAST -> yeastName(p.yeastType)
        LineKind.PREFERMENT -> prefermentName(if (p.yeastType == YeastType.SOURDOUGH) PrefermentType.LEVAIN else p.preferment)
    }
    ResultRow(label, grams(line.grams), line.percent?.let { "${number(it, 2)} %" })
}

@Composable
private fun ResultRow(label: String, value: String, percent: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
        if (percent != null) Text(percent, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f), modifier = Modifier.padding(end = 12.dp))
        AnimatedNumber(value, style = MaterialTheme.typography.titleMedium, modifier = Modifier.widthIn(min = 72.dp))
    }
}

@Composable
private fun FormulaCard(p: DoughParams, set: ((DoughParams) -> DoughParams) -> Unit) {
    SectionCard(stringResource(R.string.formula), icon = Icons.Rounded.Tune) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidType.entries.forEach { l ->
                FilterChip(selected = p.liquid == l, onClick = { set { it.copy(liquid = l) } }, label = { Text(liquidName(l)) })
            }
        }
        ValueSlider(
            stringResource(if (p.liquid == LiquidType.EGG) R.string.egg_ratio else R.string.hydration), p.hydration, 35.0..100.0, 0.5,
            "${number(p.hydration)} %", { v -> set { it.copy(hydration = v) } },
        )
        ValueSlider(stringResource(R.string.salt), p.salt, 0.0..4.0, 0.1, "${number(p.salt)} %", { v -> set { it.copy(salt = v) } })
        ValueSlider(stringResource(R.string.fat), p.fat, 0.0..30.0, 0.5, "${number(p.fat)} %", { v -> set { it.copy(fat = v) } })
        if (p.fat > 0) {
            FlowChips(FatType.entries) { f -> FilterChip(selected = p.fatType == f, onClick = { set { it.copy(fatType = f) } }, label = { Text(fatName(f)) }) }
        }
        ValueSlider(stringResource(R.string.sugar), p.sugar, 0.0..10.0, 0.5, "${number(p.sugar)} %", { v -> set { it.copy(sugar = v) } })
        ValueSlider(stringResource(R.string.malt), p.malt, 0.0..2.0, 0.1, "${number(p.malt)} %", { v -> set { it.copy(malt = v) } })
        FlourBlend(p, set)
    }
}

@Composable
private fun FlourBlend(p: DoughParams, set: ((DoughParams) -> DoughParams) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Grain, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.flour_blend), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = { set { it.copy(flours = it.flours + FlourPart("", 0.0)) } }) {
                Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                Text(stringResource(R.string.add_flour))
            }
        }
        p.flours.forEachIndexed { i, part ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    part.name, { name -> set { it.copy(flours = it.flours.toMutableList().also { l -> l[i] = part.copy(name = name) }) } },
                    placeholder = { Text(stringResource(R.string.flour_name_placeholder)) }, singleLine = true, modifier = Modifier.weight(1.6f),
                )
                NumberInput("", part.percent, "%", Modifier.weight(1f)) { v -> set { it.copy(flours = it.flours.toMutableList().also { l -> l[i] = part.copy(percent = v) }) } }
                if (p.flours.size > 1) IconButton(onClick = { set { it.copy(flours = it.flours.filterIndexed { j, _ -> j != i }) } }) {
                    Icon(Icons.Rounded.Delete, stringResource(R.string.remove))
                }
            }
        }
        val sum = p.flours.sumOf { it.percent }
        if (p.flours.size > 1 && kotlin.math.abs(sum - 100) > 0.01) {
            Text(stringResource(R.string.flour_sum_note, number(sum)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun YeastCard(p: DoughParams, r: DoughResult, set: ((DoughParams) -> DoughParams) -> Unit) {
    SectionCard(stringResource(R.string.yeast_fermentation), icon = Icons.Rounded.Science) {
        FlowChips(YeastType.entries) { y -> FilterChip(selected = p.yeastType == y, onClick = { set { it.copy(yeastType = y) } }, label = { Text(yeastName(y)) }) }
        if (p.yeastType == YeastType.SOURDOUGH) {
            Text(stringResource(R.string.sourdough_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.auto_yeast), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.auto_yeast_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(p.autoYeast, { on -> set { it.copy(autoYeast = on, yeastPercent = if (!on) DoughCalculator.yeastPercent(it) else it.yeastPercent) } })
            }
            if (!p.autoYeast) {
                NumberInput(stringResource(R.string.yeast_percent), p.yeastPercent, "%", Modifier.fillMaxWidth(), decimals = 3) { v -> set { it.copy(yeastPercent = v) } }
            } else {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(yeastName(p.yeastType), modifier = Modifier.weight(1f))
                        AnimatedNumber("${number(r.yeastPercent, 3)} %", style = MaterialTheme.typography.titleMedium)
                    }
                }
                ValueSlider(stringResource(R.string.yeast_factor), p.yeastFactor, 0.5..2.0, 0.05, "× ${number(p.yeastFactor, 2)}", { v -> set { it.copy(yeastFactor = v) } })
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, null, Modifier.size(16.dp).padding(top = 2.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.yeast_estimate_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        ValueSlider(stringResource(R.string.room_hours), p.roomHours, 0.0..48.0, 0.5, stringResource(R.string.hours_value, number(p.roomHours)), { v -> set { it.copy(roomHours = v) } })
        ValueSlider(stringResource(R.string.room_temp), p.roomTempC, 15.0..32.0, 0.5, "${number(p.roomTempC)} °C", { v -> set { it.copy(roomTempC = v) } })
        ValueSlider(stringResource(R.string.cold_hours), p.coldHours, 0.0..96.0, 1.0, stringResource(R.string.hours_value, number(p.coldHours)), { v -> set { it.copy(coldHours = v) } })
        if (p.coldHours > 0) {
            ValueSlider(stringResource(R.string.cold_temp), p.coldTempC, 1.0..10.0, 0.5, "${number(p.coldTempC)} °C", { v -> set { it.copy(coldTempC = v) } })
        }
    }
}

@Composable
private fun PrefermentCard(p: DoughParams, set: ((DoughParams) -> DoughParams) -> Unit) {
    val sourdough = p.yeastType == YeastType.SOURDOUGH
    SectionCard(stringResource(R.string.preferment), icon = Icons.Rounded.Schedule) {
        if (!sourdough) {
            FlowChips(listOf(PrefermentType.NONE, PrefermentType.POOLISH, PrefermentType.BIGA)) { t ->
                FilterChip(
                    selected = p.preferment == t,
                    onClick = {
                        set {
                            when (t) {
                                PrefermentType.POOLISH -> it.copy(preferment = t, prefermentHydration = 100.0, prefermentHours = 14.0)
                                PrefermentType.BIGA -> it.copy(preferment = t, prefermentHydration = 50.0, prefermentHours = 18.0)
                                else -> it.copy(preferment = t)
                            }
                        }
                    },
                    label = { Text(prefermentName(t)) },
                )
            }
        } else {
            Text(prefermentName(PrefermentType.LEVAIN), style = MaterialTheme.typography.bodyLarge)
        }
        if (sourdough || p.preferment != PrefermentType.NONE) {
            ValueSlider(stringResource(R.string.preferment_flour), p.prefermentFlour, 5.0..100.0, 1.0, "${number(p.prefermentFlour)} %", { v -> set { it.copy(prefermentFlour = v) } })
            ValueSlider(stringResource(R.string.preferment_hydration), p.prefermentHydration, 40.0..125.0, 5.0, "${number(p.prefermentHydration)} %", { v -> set { it.copy(prefermentHydration = v) } })
            ValueSlider(stringResource(R.string.preferment_hours), p.prefermentHours, 2.0..48.0, 1.0, stringResource(R.string.hours_value, number(p.prefermentHours)), { v -> set { it.copy(prefermentHours = v) } })
        } else {
            Text(stringResource(R.string.preferment_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WaterTempCard(p: DoughParams, r: DoughResult, set: ((DoughParams) -> DoughParams) -> Unit) {
    SectionCard(stringResource(R.string.water_temp), icon = Icons.Rounded.Thermostat) {
        r.waterTempC?.let { t ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.water_at), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                AnimatedNumber("${number(t)} °C", style = MaterialTheme.typography.headlineSmall)
            }
            if (t < 2) Text(stringResource(R.string.water_too_cold), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            if (t > 40) Text(stringResource(R.string.water_too_hot), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        ValueSlider(stringResource(R.string.desired_dough_temp), p.desiredDoughTempC, 18.0..30.0, 0.5, "${number(p.desiredDoughTempC)} °C", { v -> set { it.copy(desiredDoughTempC = v) } })
        ValueSlider(stringResource(R.string.flour_temp), p.flourTempC, 5.0..35.0, 0.5, "${number(p.flourTempC)} °C", { v -> set { it.copy(flourTempC = v) } })
        Text(stringResource(R.string.mixing_method), style = MaterialTheme.typography.labelLarge)
        FlowChips(listOf(R.string.by_hand to 4.0, R.string.stand_mixer to 9.0, R.string.spiral_mixer to 14.0)) { (label, value) ->
            FilterChip(selected = p.frictionC == value, onClick = { set { it.copy(frictionC = value) } }, label = { Text(stringResource(label)) })
        }
        ValueSlider(stringResource(R.string.friction), p.frictionC, 0.0..20.0, 0.5, "${number(p.frictionC)} °C", { v -> set { it.copy(frictionC = v) } })
    }
}

@Composable
private fun ScheduleCard(p: DoughParams) {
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
            val n = stages.filter { it.kind != StageKind.BAKE || true }.count { Timers.remind(context, stageLabels.getValue(it.kind), it.atMillis) != null }
            snacks.show(String.format(createdMsg, n))
        }
    }
    SectionCard(stringResource(R.string.schedule), icon = Icons.Rounded.Schedule) {
        Text(stringResource(R.string.schedule_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
            onClick = {
                val cal = Calendar.getInstance().apply { timeInMillis = bakeAt }
                DatePickerDialog(context, { _, y, m, d ->
                    TimePickerDialog(context, { _, h, min ->
                        bakeAt = Calendar.getInstance().apply { set(y, m, d, h, min, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                    }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), is24).show()
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
            },
            shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.bake_at), modifier = Modifier.weight(1f))
                Text(formatWhen(context, bakeAt), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
            Text(stringResource(R.string.schedule_past), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        FilledTonalButton(onClick = remind, enabled = stages.any { it.atMillis > System.currentTimeMillis() }) {
            Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.create_reminders))
        }
    }
}

private fun defaultBakeTime(p: DoughParams): Long {
    // Tomorrow 20:00, or later if the dough needs longer
    val cal = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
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
fun prefermentName(t: PrefermentType): String = stringResource(
    when (t) {
        PrefermentType.NONE -> R.string.preferment_none
        PrefermentType.POOLISH -> R.string.poolish
        PrefermentType.BIGA -> R.string.biga
        PrefermentType.LEVAIN -> R.string.levain
    },
)

private fun sizeModeLabel(mode: SizeMode, style: DoughStyle) = when (mode) {
    SizeMode.BALLS -> when (style) {
        DoughStyle.FRESH_PASTA -> R.string.mode_portions
        DoughStyle.EMPANADAS -> R.string.mode_discs
        DoughStyle.BREAD, DoughStyle.SOURDOUGH_BREAD -> R.string.mode_loaves
        else -> R.string.mode_balls
    }
    SizeMode.ROUND -> R.string.mode_round
    SizeMode.RECTANGLE -> R.string.mode_pan
    SizeMode.TOTAL -> R.string.mode_total
}

private fun countLabel(style: DoughStyle) = when (style) {
    DoughStyle.FRESH_PASTA -> R.string.portions
    DoughStyle.EMPANADAS -> R.string.discs
    DoughStyle.BREAD, DoughStyle.SOURDOUGH_BREAD -> R.string.loaves
    else -> R.string.balls
}

@Composable
private fun Stepper(label: String, value: Int, onChange: (Int) -> Unit) {
    val haptic = rememberHaptic()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = { haptic(); onChange((value - 1).coerceAtLeast(1)) }) { Icon(Icons.Rounded.Remove, stringResource(R.string.less)) }
            AnimatedNumber("$value", style = MaterialTheme.typography.titleLarge, modifier = Modifier.widthIn(min = 32.dp).padding(horizontal = 4.dp))
            FilledTonalIconButton(onClick = { haptic(); onChange((value + 1).coerceAtMost(99)) }) { Icon(Icons.Rounded.Add, stringResource(R.string.more_amount)) }
        }
    }
}

/** A number field that keeps what the user types (commas, half-typed numbers) and reports valid values. */
@Composable
fun NumberInput(label: String, value: Double, suffix: String, modifier: Modifier = Modifier, decimals: Int = 2, onChange: (Double) -> Unit) {
    val sep = decimalSeparator()
    fun format(v: Double) = dev.martinvergara.recetas.core.units.Amounts.number(v, decimals, sep)
    var text by remember { mutableStateOf(format(value)) }
    LaunchedEffect(value) {
        if (IngredientParser.parseNumber(text) != value) text = format(value)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { t ->
            text = t.filter { it.isDigit() || it == '.' || it == ',' }
            IngredientParser.parseNumber(text)?.let(onChange)
        },
        label = if (label.isNotEmpty()) ({ Text(label, maxLines = 1) }) else null,
        suffix = { Text(suffix) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun NameDialog(title: String, initial: String, showUpdate: Boolean, onDismiss: () -> Unit, onSave: (String, Boolean) -> Unit) {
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
private fun BakeDialog(onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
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
private fun FormulasSheet(onDismiss: () -> Unit) {
    val formulas by remember { Graph.db.dough().observeFormulas() }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(stringResource(R.string.my_formulas), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
        if (formulas.isEmpty()) {
            EmptyState(Icons.Rounded.Folder, stringResource(R.string.no_formulas), stringResource(R.string.no_formulas_body))
        }
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
            items(formulas, key = { it.id }) { f ->
                val params = remember(f.params) { decodeParams(f.params) }
                val result = remember(params) { params?.let { DoughCalculator.calculate(it) } }
                ListItem(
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
private fun BakesSheet(onDismiss: () -> Unit) {
    val bakes by remember { Graph.db.dough().observeBakes() }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(stringResource(R.string.bake_log), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
        if (bakes.isEmpty()) EmptyState(Icons.Rounded.History, stringResource(R.string.no_bakes), stringResource(R.string.no_bakes_body))
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
            items(bakes, key = { it.id }) { b ->
                val params = remember(b.params) { decodeParams(b.params) }
                ListItem(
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

@Composable
private fun doughShareText(p: DoughParams, r: DoughResult): String {
    val lines = r.totals.map { line ->
        val label = when (line.kind) {
            LineKind.FLOUR -> if (line.label.isNotBlank()) stringResource(R.string.flour_named, line.label) else stringResource(R.string.flour)
            LineKind.LIQUID -> liquidName(p.liquid)
            LineKind.SALT -> stringResource(R.string.salt)
            LineKind.FAT -> fatName(p.fatType)
            LineKind.SUGAR -> stringResource(R.string.sugar)
            LineKind.MALT -> stringResource(R.string.malt)
            LineKind.YEAST -> yeastName(p.yeastType)
            LineKind.PREFERMENT -> ""
        }
        "• ${grams(line.grams)} $label (${number(line.percent ?: 0.0, 2)} %)"
    }
    val header = "${DoughSession.formulaName.ifBlank { styleName(p.style) }} — ${r.pieces} × ${grams(r.pieceWeight)}"
    return (listOf(header, "") + lines).joinToString("\n")
}
