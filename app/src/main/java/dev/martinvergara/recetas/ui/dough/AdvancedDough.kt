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
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.settings.LocalAppSettings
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

/** The full calculator: every control of the dough, for those who want them. Off by default. */
@Composable
internal fun AdvancedDough(p: DoughParams, result: DoughResult, overlays: DoughOverlays, onSimple: () -> Unit) {
    fun set(transform: (DoughParams) -> DoughParams) = DoughSession.update(transform(p))
    val share = rememberDoughShare(p, result)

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
                IconButton(onClick = { overlays.open = DoughOverlay.Formulas }) { Icon(Icons.Rounded.Folder, stringResource(R.string.my_formulas)) }
                IconButton(onClick = { overlays.open = DoughOverlay.Bakes }) { Icon(Icons.Rounded.History, stringResource(R.string.bake_log)) }
                IconButton(onClick = { DoughSession.newStyle(p.style) }) { Icon(Icons.Rounded.RestartAlt, stringResource(R.string.reset_style)) }
            }
            StyleChips(p.style) { DoughSession.newStyle(it) }
            if (!LocalAppSettings.current.advancedDough) {
                Text(stringResource(R.string.advanced_dough_needed), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            QuantityCard(p, result, ::set)
            ResultCard(p, result)
            FormulaCard(p, ::set)
            if (p.yeastType != YeastType.NONE) YeastCard(p, result, ::set)
            if (p.yeastType != YeastType.NONE) PrefermentCard(p, ::set)
            if (p.liquid != LiquidType.EGG) WaterTempCard(p, result, ::set)
            SectionCard(stringResource(R.string.schedule), icon = Icons.Rounded.Schedule) { DoughSchedule(p) }
            if (LocalAppSettings.current.advancedDough) {
                TextButton(onClick = onSimple, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.simple_mode)) }
            }
            Spacer(Modifier.height(8.dp + PanelOverlap))
        }
        EnamelPanel {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = share) { Icon(Icons.Rounded.Share, stringResource(R.string.share)) }
                OutlinedButton(onClick = { overlays.open = DoughOverlay.LogBake }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.TaskAlt, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.log_bake), maxLines = 1)
                }
                Button(onClick = { overlays.open = DoughOverlay.Save }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Save, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.save_formula), maxLines = 1)
                }
            }
        }
    }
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
    val label = lineName(line, p)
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
