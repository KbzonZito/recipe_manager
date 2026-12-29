package dev.martinvergara.recetas.ui.dough

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.core.dough.DoughCalculator
import dev.martinvergara.recetas.core.dough.DoughParams
import dev.martinvergara.recetas.core.dough.DoughResult
import dev.martinvergara.recetas.core.dough.DoughSpoons
import dev.martinvergara.recetas.core.dough.DoughSteps
import dev.martinvergara.recetas.core.dough.DoughStyle
import dev.martinvergara.recetas.core.dough.Line
import dev.martinvergara.recetas.core.dough.LineKind
import dev.martinvergara.recetas.core.dough.SizeMode
import dev.martinvergara.recetas.core.dough.YeastType
import dev.martinvergara.recetas.core.dough.backToBase
import dev.martinvergara.recetas.core.dough.daysCold
import dev.martinvergara.recetas.core.dough.needsAdvanced
import dev.martinvergara.recetas.core.dough.withGlutenFree
import dev.martinvergara.recetas.core.dough.withYeast
import dev.martinvergara.recetas.core.units.Amounts
import dev.martinvergara.recetas.core.units.SourceUnit
import dev.martinvergara.recetas.data.RecipeDraft
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.Density
import dev.martinvergara.recetas.settings.Hand
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.DoughCookRoute
import dev.martinvergara.recetas.ui.Drafts
import dev.martinvergara.recetas.ui.EditRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.AnimatedNumber
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.EnamelSlider
import dev.martinvergara.recetas.ui.components.FitText
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.NudgeButton
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.PillChoice
import dev.martinvergara.recetas.ui.components.TypeValueDialog
import dev.martinvergara.recetas.ui.components.clearRows
import dev.martinvergara.recetas.ui.components.fatName
import dev.martinvergara.recetas.ui.components.grams
import dev.martinvergara.recetas.ui.components.locale
import dev.martinvergara.recetas.ui.components.nudge
import dev.martinvergara.recetas.ui.components.number
import dev.martinvergara.recetas.ui.components.styleName
import dev.martinvergara.recetas.ui.components.yeastName
import dev.martinvergara.recetas.ui.theme.LocalEnamel
import dev.martinvergara.recetas.ui.theme.TABULAR
import kotlin.math.pow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.put

/** The dough tab: what to weigh above, three controls below. The full calculator is one setting away. */
@Composable
fun DoughScreen(navigator: Navigator, onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit) {
    DoughSession.ensureLoaded()
    val p = DoughSession.params
    val result = remember(p) { DoughCalculator.calculate(p) }
    val overlays = remember { DoughOverlays() }
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val simpleMsg = stringResource(R.string.style_pizza)
    val undo = stringResource(R.string.undo)

    if (LocalAppSettings.current.advancedDough || p.needsAdvanced) {
        AdvancedDough(p, result, overlays) {
            onUpdateSettings { it.copy(advancedDough = false) }
            if (p.needsAdvanced) {
                // The simple screen can't show this dough: start from pizza, but let it come back
                val (id, name) = DoughSession.formulaId to DoughSession.formulaName
                DoughSession.newStyle(DoughStyle.PIZZA)
                scope.launch { snacks.show(simpleMsg, undo) { DoughSession.load(p, id, name) } }
            }
        }
    } else {
        SimpleDough(p, result, overlays, navigator)
        SimpleSheets(p, result, overlays, navigator, onUpdateSettings)
    }
    DoughOverlaysHost(p, overlays)
}

@Composable
private fun SimpleDough(p: DoughParams, r: DoughResult, overlays: DoughOverlays, navigator: Navigator) {
    val rowHeight = if (LocalAppSettings.current.density == Density.Compact) 38.dp else 44.dp
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).widthIn(max = 560.dp).statusBarsPadding()) {
            // The drawing takes what the list leaves free, so everything fits without scrolling
            val fixed = 64.dp + rowHeight * r.totals.size + 14.dp + 48.dp + PanelOverlap
            val drawing = (maxHeight - fixed).coerceIn(72.dp, 150.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
                Row(
                    Modifier.padding(top = 8.dp).heightIn(min = 56.dp).clip(CircleShape).clickable { overlays.open = DoughOverlay.Type }.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(DoughSession.formulaName.ifBlank { styleName(p.style) }, style = MaterialTheme.typography.headlineLarge, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                    Icon(Icons.Rounded.ExpandMore, stringResource(R.string.which_dough), Modifier.padding(start = 4.dp).size(30.dp))
                }
                Row(Modifier.fillMaxWidth().height(drawing), verticalAlignment = Alignment.CenterVertically) {
                    DoughDrawing(p, r, Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.width(132.dp).padding(start = 12.dp)) {
                        AnimatedNumber(weighed(r.pieceWeight), style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = TABULAR), fontWeight = null)
                        Text(stringResource(eachLabel(p)), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                AmountsPlate(p, r, rowHeight)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(restSummary(p), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = { overlays.open = DoughOverlay.When }) { Text(stringResource(R.string.ready_when)) }
                }
                Spacer(Modifier.height(PanelOverlap))
            }
        }
        EnamelPanel {
            Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 560.dp).padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 2.dp)) {
                AnimatedContent(
                    p.style to p.sizeMode, contentAlignment = Alignment.BottomCenter, label = "controls",
                    transitionSpec = { fadeIn() togetherWith fadeOut() using SizeTransform(clip = false) },
                ) { (style, mode) -> Column { Controls(style, mode, DoughSession.params) } }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val buttons: List<@Composable RowScope.() -> Unit> = listOf(
                        {
                            OutlinedIconButton(onClick = { overlays.open = DoughOverlay.More }, border = BorderStroke(3.dp, LocalEnamel.current.rim), modifier = Modifier.size(50.dp)) {
                                Icon(Icons.Rounded.MoreVert, stringResource(R.string.more_actions))
                            }
                        },
                        {
                            OutlinedButton(onClick = { overlays.open = DoughOverlay.Adjust }, border = BorderStroke(3.dp, LocalEnamel.current.rim), contentPadding = PaddingValues(horizontal = 16.dp), modifier = Modifier.height(50.dp)) {
                                Text(stringResource(R.string.adjust), maxLines = 1)
                            }
                        },
                        {
                            Button(onClick = { navigator.open(DoughCookRoute) }, contentPadding = PaddingValues(horizontal = 12.dp), modifier = Modifier.weight(1f).height(50.dp)) {
                                FitText(stringResource(R.string.make_dough))
                            }
                        },
                    )
                    // The main button goes on the side of the thumb
                    (if (LocalAppSettings.current.hand == Hand.Left) buttons.reversed() else buttons).forEach { it() }
                }
            }
        }
    }
}

/** What to weigh, on a white plate with its rim. */
@Composable
private fun AmountsPlate(p: DoughParams, r: DoughResult, rowHeight: androidx.compose.ui.unit.Dp) {
    val shape = MaterialTheme.shapes.large
    val hints = LocalAppSettings.current.spoonHints
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, shape).border(3.dp, LocalEnamel.current.rim, shape).padding(horizontal = 17.dp, vertical = 7.dp)) {
        r.totals.forEachIndexed { i, line ->
            if (i > 0) HorizontalDivider()
            Row(Modifier.fillMaxWidth().heightIn(min = rowHeight).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                Text(lineName(line, p), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                val hint = if (hints) DoughSpoons.hint(line, p) else null
                if (hint != null) {
                    val unit = stringResource(if (hint.unit == SourceUnit.TABLESPOON) R.string.tbsp_short else R.string.tsp_short)
                    Text("≈ ${Amounts.fraction(hint.count)} $unit", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(Modifier.widthIn(min = 84.dp), contentAlignment = Alignment.CenterEnd) {
                    AnimatedNumber(weighed(line.grams), style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TABULAR), fontWeight = null)
                }
            }
        }
    }
}

/** The dough seen from the side: wider with the size, taller with the thickness. */
@Composable
private fun DoughDrawing(p: DoughParams, r: DoughResult, modifier: Modifier) {
    val colors = LocalEnamel.current
    val round = p.sizeMode == SizeMode.ROUND
    val flat = round || p.sizeMode == SizeMode.RECTANGLE
    val across = if (round) p.diameterCm else p.lengthCm
    val width by animateFloatAsState(
        if (flat) (0.45 + 0.55 * ((across - 20) / 40).coerceIn(0.0, 1.0)).toFloat() else (0.3 * (r.pieceWeight / 250).pow(1.0 / 3)).coerceIn(0.2, 0.75).toFloat(),
        spring(dampingRatio = 0.7f), label = "width",
    )
    val levels = p.style.thicknesses
    val height by animateFloatAsState(
        when { levels == null -> 14f; p.thickness <= levels[0] -> 6f; p.thickness < levels[2] -> 13f; else -> 25f }, spring(dampingRatio = 0.6f), label = "height",
    )
    Canvas(modifier.padding(horizontal = 4.dp).clearAndSetSemantics {}) {
        val rx = size.width * width / 2
        val c = Offset(size.width / 2, size.height / 2)
        if (flat) {
            val ry = (rx * 0.3f).coerceAtMost(size.height * 0.36f)
            val h = height.dp.toPx().coerceAtMost(size.height - 2 * ry)
            val top = c.y - ry - h / 2
            val inset = 9.dp.toPx()
            if (round) {
                drawOval(colors.doughShade, Offset(c.x - rx, top + h), Size(rx * 2, ry * 2))
                drawRect(colors.doughShade, Offset(c.x - rx, top + ry), Size(rx * 2, h))
                drawOval(colors.dough, Offset(c.x - rx, top), Size(rx * 2, ry * 2))
                drawOval(colors.doughShade.copy(alpha = 0.4f), Offset(c.x - rx + inset, top + inset / 2), Size((rx - inset) * 2, ry * 2 - inset))
            } else {
                val corner = CornerRadius(14.dp.toPx())
                drawRoundRect(colors.doughShade, Offset(c.x - rx, top), Size(rx * 2, ry * 2 + h), corner)
                drawRoundRect(colors.dough, Offset(c.x - rx, top), Size(rx * 2, ry * 2), corner)
                drawRoundRect(colors.doughShade.copy(alpha = 0.4f), Offset(c.x - rx + inset, top + inset / 2), Size((rx - inset) * 2, ry * 2 - inset), CornerRadius(9.dp.toPx()))
            }
        } else {
            // A ball resting on the table
            val ry = (rx * 0.72f).coerceAtMost(size.height * 0.45f)
            drawOval(colors.doughShade, Offset(c.x - rx, c.y - ry), Size(rx * 2, ry * 2))
            drawOval(colors.dough, Offset(c.x - rx, c.y - ry), Size(rx * 2, ry * 1.78f))
        }
    }
}

@Composable
private fun Controls(style: DoughStyle, mode: SizeMode, p: DoughParams) {
    fun set(q: DoughParams) = DoughSession.update(q)
    when (mode) {
        SizeMode.ROUND -> SliderRow(stringResource(R.string.size), p.diameterCm, 20.0..50.0, 1.0, "${number(p.diameterCm)} cm") { set(p.copy(diameterCm = it)) }
        SizeMode.RECTANGLE -> {
            SliderRow(stringResource(R.string.length_cm), p.lengthCm, 15.0..60.0, 1.0, "${number(p.lengthCm)} cm") { set(p.copy(lengthCm = it)) }
            SliderRow(stringResource(R.string.width_cm), p.widthCm, 15.0..60.0, 1.0, "${number(p.widthCm)} cm") { set(p.copy(widthCm = it)) }
        }
        SizeMode.BALLS -> SliderRow(stringResource(R.string.weight), p.ballWeight, if (style == DoughStyle.EMPANADAS) 20.0..200.0 else 50.0..600.0, 5.0, weighed(p.ballWeight)) { set(p.copy(ballWeight = it)) }
        SizeMode.TOTAL -> SliderRow(stringResource(R.string.weight), p.totalWeight, 200.0..3000.0, 50.0, weighed(p.totalWeight)) { set(p.copy(totalWeight = it)) }
    }
    if (mode != SizeMode.TOTAL) {
        StepperRow(stringResource(howMany(style, mode)), p.count.toDouble(), 1.0..99.0, 1.0, "${p.count}") { set(p.copy(count = it.toInt())) }
    }
    val levels = style.thicknesses
    if (levels != null && (mode == SizeMode.ROUND || mode == SizeMode.RECTANGLE)) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            levels.zip(listOf(R.string.thin, R.string.regular, R.string.thick)).forEach { (value, label) ->
                PillChoice(stringResource(label), p.thickness == value, Modifier.weight(1f)) { set(p.copy(thickness = value)) }
            }
        }
    }
}

/** A width that grows with the text size chosen in the system. */
@Composable
private fun scaled(size: Int) = with(LocalDensity.current) { 16.sp.toDp() * (size / 16f) }

@Composable
private fun SliderRow(label: String, value: Double, range: ClosedFloatingPointRange<Double>, step: Double, text: String, onChange: (Double) -> Unit) {
    var typing by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(scaled(66)))
        EnamelSlider(value, range, step, onChange, Modifier.weight(1f).semantics { contentDescription = label; stateDescription = text })
        Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.type_value)) { typing = true }, contentAlignment = Alignment.CenterEnd) {
            Text(text, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TABULAR), textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(scaled(82)))
        }
    }
    if (typing) TypeValueDialog(label, value, range, { typing = false }) { typing = false; onChange(it) }
}

/** − and + move by [by] and keep going while held; tapping the number types it. */
@Composable
private fun StepperRow(label: String, value: Double, range: ClosedFloatingPointRange<Double>, by: Double, text: String, onChange: (Double) -> Unit) {
    var typing by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        NudgeButton(Icons.Rounded.Remove, "${stringResource(R.string.less)}: $label") { onChange(nudge(value, -by, range)) }
        Box(Modifier.widthIn(min = 80.dp).heightIn(min = 48.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.type_value)) { typing = true }, contentAlignment = Alignment.Center) {
            AnimatedNumber(text, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TABULAR), fontWeight = null)
        }
        NudgeButton(Icons.Rounded.Add, "${stringResource(R.string.more_amount)}: $label") { onChange(nudge(value, by, range)) }
    }
    if (typing) TypeValueDialog(label, value, range, { typing = false }) { typing = false; onChange(if (by >= 1) Math.round(it).toDouble() else it) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleSheets(p: DoughParams, r: DoughResult, overlays: DoughOverlays, navigator: Navigator, onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit) {
    val close = { overlays.open = null }
    when (overlays.open) {
        DoughOverlay.Type -> ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            SheetTitle(stringResource(R.string.which_dough))
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                DoughStyle.entries.filter { !it.advancedOnly }.forEach { style ->
                    val current = style == p.style && DoughSession.formulaId == null
                    ListItem(
                        colors = clearRows(),
                        headlineContent = { Text(styleName(style)) },
                        trailingContent = { if (current) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.clickable { if (!current) DoughSession.newStyle(style); close() },
                    )
                }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                ActionItem(Icons.Rounded.Folder, stringResource(R.string.my_formulas), null) { overlays.open = DoughOverlay.Formulas }
            }
        }
        DoughOverlay.Adjust -> ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) { AdjustSheet(p, close) }
        DoughOverlay.When -> ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            SheetTitle(stringResource(R.string.ready_when))
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) { DoughSchedule(p) }
        }
        DoughOverlay.More -> ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            val share = rememberDoughShare(p, r)
            val toRecipe = rememberSaveAsRecipe(p, r, navigator)
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                ListItem(
                    colors = clearRows(),
                    headlineContent = { Text(stringResource(R.string.advanced_dough)) },
                    supportingContent = { Text(stringResource(R.string.advanced_dough_body)) },
                    leadingContent = { Icon(Icons.Rounded.Tune, null) },
                    trailingContent = { Switch(false, null) },
                    modifier = Modifier.clickable { close(); onUpdateSettings { it.copy(advancedDough = true) } },
                )
                ActionItem(Icons.Rounded.Folder, stringResource(R.string.my_formulas), null) { overlays.open = DoughOverlay.Formulas }
                ActionItem(Icons.Rounded.History, stringResource(R.string.bake_log), null) { overlays.open = DoughOverlay.Bakes }
                if (Assistant.ready.collectAsStateWithLifecycle().value) ActionItem(Icons.Rounded.AutoAwesome, stringResource(R.string.dough_help), stringResource(R.string.dough_help_body)) { overlays.open = DoughOverlay.Help }
                ActionItem(Icons.Rounded.TaskAlt, stringResource(R.string.log_bake), stringResource(R.string.log_bake_short)) { overlays.open = DoughOverlay.LogBake }
                ActionItem(Icons.Rounded.Share, stringResource(R.string.share), null) { close(); share() }
                ActionItem(Icons.Rounded.NoteAdd, stringResource(R.string.save_as_recipe), stringResource(R.string.save_as_recipe_body)) { close(); toRecipe() }
                ActionItem(Icons.Rounded.Save, stringResource(R.string.save_formula), stringResource(R.string.save_formula_body)) { overlays.open = DoughOverlay.Save }
            }
        }
        else -> {}
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
}

@Composable
private fun ActionItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String?, onClick: () -> Unit) {
    ListItem(
        colors = clearRows(),
        headlineContent = { Text(title) }, supportingContent = body?.let { { Text(it) } },
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }, modifier = Modifier.clickable(onClick = onClick),
    )
}

/** The proportions, for those who want to touch them. Changes show at once in the list behind. */
@Composable
private fun AdjustSheet(p: DoughParams, close: () -> Unit) {
    fun set(q: DoughParams) = DoughSession.update(q)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.adjust), style = MaterialTheme.typography.headlineSmall)
        if (p.style.sizeModes.size > 1) {
            Text(stringResource(R.string.measure_by), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                p.style.sizeModes.forEach { mode ->
                    val label = when (mode) {
                        SizeMode.ROUND -> R.string.mode_round
                        SizeMode.RECTANGLE -> R.string.mode_pan
                        SizeMode.BALLS -> R.string.weight
                        SizeMode.TOTAL -> R.string.mode_total
                    }
                    PillChoice(stringResource(label), p.sizeMode == mode, Modifier.weight(1f)) {
                        // Switching to weight starts from what the pizza weighs now
                        set(if (mode == SizeMode.BALLS && p.sizeMode != SizeMode.TOTAL) p.copy(sizeMode = mode, ballWeight = Math.round(DoughCalculator.pieceWeight(p) / 5) * 5.0) else p.copy(sizeMode = mode))
                    }
                }
            }
        }
        if (p.yeastType != YeastType.NONE) {
            Text(stringResource(R.string.yeast_percent), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(YeastType.ACTIVE_DRY, YeastType.INSTANT, YeastType.FRESH).forEach { y -> PillChoice(yeastName(y), p.yeastType == y) { set(p.withYeast(y)) } }
            }
        }
        if (p.style.coldRested) {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(p.glutenFree, role = Role.Switch) { set(p.withGlutenFree(it)) }, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.gluten_free), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(p.glutenFree, null)
            }
        }
        @Composable
        fun percent(label: String, value: Double, max: Double, min: Double = 0.0, change: (Double) -> DoughParams) =
            StepperRow(label, value, min..max, 0.1, "${number(value, 2)} %") { set(change(it)) }
        percent(lineName(dev.martinvergara.recetas.core.dough.Line(dev.martinvergara.recetas.core.dough.LineKind.LIQUID, 0.0), p), p.hydration, 100.0, 35.0) { p.copy(hydration = it) }
        percent(dev.martinvergara.recetas.ui.components.fatName(p.fatType), p.fat, 40.0) { p.copy(fat = it) }
        percent(stringResource(R.string.sugar), p.sugar, 20.0) { p.copy(sugar = it) }
        percent(stringResource(R.string.salt), p.salt, 5.0) { p.copy(salt = it) }
        if (p.yeastType.perFresh > 0) percent(yeastName(p.yeastType), DoughCalculator.yeastPercent(p), 5.0) { p.copy(yeastPercent = it, autoYeast = false) }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { set(p.backToBase()) }, border = BorderStroke(3.dp, LocalEnamel.current.rim), modifier = Modifier.height(50.dp)) { Text(stringResource(R.string.restore)) }
            Button(onClick = close, modifier = Modifier.weight(1f).height(50.dp)) { Text(stringResource(R.string.done)) }
        }
    }
}

/** Opens the recipe editor with this dough's ingredients and steps written down. */
@Composable
private fun rememberSaveAsRecipe(p: DoughParams, r: DoughResult, navigator: Navigator): () -> Unit {
    val draft = RecipeDraft(
        title = DoughSession.formulaName.ifBlank { styleName(p.style) },
        ingredientsText = r.totals.map { "${weighed(it.grams)} ${lineName(it, p).lowercase(locale())}" }.joinToString("\n"),
        stepsText = DoughSteps.of(p, r).map { doughStepText(it, p, r) }.joinToString("\n\n"),
        doughFormulaId = DoughSession.formulaId,
    )
    return { navigator.open(EditRoute(draftKey = Drafts.put(draft, null))) }
}

@Composable
private fun restSummary(p: DoughParams): String = when {
    p.style.coldRested && p.daysCold >= 2 -> stringResource(R.string.cold_2_4)
    p.style.coldRested && p.coldHours == 0.0 -> stringResource(R.string.same_day_rest, restText(p.roomHours))
    p.coldHours > 0 -> stringResource(R.string.rest_room_cold, restText(p.roomHours), restText(p.coldHours))
    else -> stringResource(R.string.rest_room, restText(p.roomHours))
}

private fun eachLabel(p: DoughParams): Int = when {
    p.sizeMode == SizeMode.TOTAL -> R.string.in_total
    p.sizeMode == SizeMode.RECTANGLE -> R.string.each_pan
    p.style == DoughStyle.FRESH_PASTA -> R.string.each_portion
    p.style == DoughStyle.EMPANADAS -> R.string.each_disc
    p.style == DoughStyle.BREAD -> R.string.each_loaf
    else -> R.string.each_ball
}

private fun howMany(style: DoughStyle, mode: SizeMode): Int = when {
    mode == SizeMode.RECTANGLE -> R.string.how_many_pans
    style == DoughStyle.FRESH_PASTA -> R.string.how_many_portions
    style == DoughStyle.EMPANADAS -> R.string.how_many_discs
    style == DoughStyle.BREAD -> R.string.how_many_loaves
    style == DoughStyle.FOCACCIA -> R.string.how_many_balls
    else -> R.string.how_many_pizzas
}
