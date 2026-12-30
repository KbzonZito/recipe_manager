package dev.martinvergara.recetas.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import dev.martinvergara.recetas.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.theme.LocalEnamel
import kotlin.math.roundToInt

/** App-wide snackbars (undo after delete…). */
class Snacks(val host: SnackbarHostState) {
    suspend fun show(message: String, action: String? = null, onAction: () -> Unit = {}) {
        host.currentSnackbarData?.dismiss()
        val result = host.showSnackbar(message, action, withDismissAction = action == null, duration = if (action != null) SnackbarDuration.Long else SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) onAction()
    }
}

val LocalSnacks = compositionLocalOf<Snacks> { error("no snacks") }

/** A short tick when the setting is on. */
@Composable
fun rememberHaptic(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val enabled = LocalAppSettings.current.haptics
    return remember(enabled) { { if (enabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
}

/** Runs [block] after making sure notifications may be shown (asks on Android 13+). */
@Composable
fun rememberWithNotifications(block: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { block() }
    return {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else block()
    }
}

@Composable
fun SectionCard(title: String, modifier: Modifier = Modifier, icon: ImageVector? = null, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(8.dp))
                }
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            content()
        }
    }
}

/**
 * A labelled slider: dragging moves by [step], the − and + at its sides by [fine], and tapping the
 * number types it.
 */
@Composable
fun ValueSlider(
    label: String,
    value: Double,
    range: ClosedFloatingPointRange<Double>,
    step: Double,
    valueText: String,
    onChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    fine: Double = 0.1,
) {
    var typing by remember { mutableStateOf(false) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.type_value)) { typing = true }.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                AnimatedNumber(valueText, style = MaterialTheme.typography.titleMedium)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NudgeButton(Icons.Rounded.Remove, "${stringResource(R.string.less)}: $label") { onChange(nudge(value, -fine, range)) }
            EnamelSlider(value, range, step, onChange, Modifier.weight(1f))
            NudgeButton(Icons.Rounded.Add, "${stringResource(R.string.more_amount)}: $label") { onChange(nudge(value, fine, range)) }
        }
    }
    if (typing) TypeValueDialog(label, value, range, { typing = false }) { typing = false; onChange(it) }
}

/** [value] moved by [by], without the dust of adding decimals. */
fun nudge(value: Double, by: Double, range: ClosedFloatingPointRange<Double>): Double =
    (Math.round((value + by) * 1000) / 1000.0).coerceIn(range)

/** A round button that keeps going, faster and faster, while it is held. */
@Composable
fun NudgeButton(icon: ImageVector, label: String, size: Dp = 48.dp, onStep: () -> Unit) {
    val haptic = rememberHaptic()
    val step by rememberUpdatedState(onStep)
    val source = remember { MutableInteractionSource() }
    var repeated by remember { mutableStateOf(false) }
    LaunchedEffect(source) {
        source.interactions.collectLatest { press ->
            if (press !is PressInteraction.Press) return@collectLatest
            repeated = false
            delay(400)
            repeated = true
            var pause = 110L
            while (true) {
                haptic(); step()
                delay(pause)
                pause = (pause * 9 / 10).coerceAtLeast(25)
            }
        }
    }
    Box(
        Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(source, ripple(), role = Role.Button, onClickLabel = label) { if (repeated) repeated = false else { haptic(); step() } },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = MaterialTheme.colorScheme.primary) }
}

/** Types an exact number; what is out of range goes to the nearest limit. */
@Composable
fun TypeValueDialog(label: String, value: Double, range: ClosedFloatingPointRange<Double>, onDismiss: () -> Unit, onValue: (Double) -> Unit) {
    val shown = number(value, 3)
    var text by remember { mutableStateOf(TextFieldValue(shown, TextRange(0, shown.length))) }
    val focus = remember { FocusRequester() }
    val typed = text.text.trim().replace(',', '.').toDoubleOrNull()
    fun done() { typed?.let { onValue(it.coerceIn(range)) } }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(label) },
        text = {
            OutlinedTextField(
                text, { text = it }, singleLine = true, isError = typed == null, modifier = Modifier.fillMaxWidth().focusRequester(focus),
                supportingText = { Text("${number(range.start, 2)} – ${number(range.endInclusive, 2)}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { done() }),
            )
        },
        confirmButton = { TextButton(onClick = ::done, enabled = typed != null) { Text(stringResource(R.string.done)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Thin track and a round thumb, like a knob. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnamelSlider(value: Double, range: ClosedFloatingPointRange<Double>, step: Double, onChange: (Double) -> Unit, modifier: Modifier = Modifier) {
    val haptic = rememberHaptic()
    val floats = range.start.toFloat()..range.endInclusive.toFloat()
    val state = remember(floats) { SliderState(value.toFloat().coerceIn(floats), 0, floats) }
    state.value = value.toFloat().coerceIn(floats)
    Slider(
        state = state,
        onValueChange = {
            val snapped = (Math.round((it / step).roundToInt() * step * 1000) / 1000.0).coerceIn(range)
            // What was typed or nudged between two notches stays until the thumb really moves
            if (kotlin.math.abs(snapped - value) >= step / 2) {
                haptic()
                onChange(snapped)
            }
        },
        thumb = { Box(Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) },
        track = {
            SliderDefaults.Track(
                it, Modifier.height(6.dp), thumbTrackGapSize = 0.dp, drawStopIndicator = null,
                colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant),
            )
        },
        modifier = modifier,
    )
}

/** One of a few choices, as a pill that fills when chosen. Put them in a Row with selectableGroup(). */
@Composable
fun PillChoice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val haptic = rememberHaptic()
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (selected) scheme.primary else scheme.surfaceContainerHighest, label = "pill")
    val ink by animateColorAsState(if (selected) scheme.onPrimary else scheme.onSurface, label = "pill text")
    Box(
        modifier.heightIn(min = 48.dp).clip(CircleShape).background(fill).selectable(selected, role = Role.RadioButton) { haptic(); onClick() }.padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(color = ink, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)) { FitText(label) }
    }
}

/** One line that shrinks a little instead of being cut when the system text is large. */
@Composable
fun FitText(text: String, modifier: Modifier = Modifier) {
    val size = LocalTextStyle.current.fontSize
    Text(text, modifier, maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(minFontSize = size * 0.6f, maxFontSize = size, stepSize = 0.5.sp))
}

/** List rows that let the panel or sheet under them show. */
@Composable
fun clearRows() = ListItemDefaults.colors(containerColor = Color.Transparent)

/** How far a [EnamelPanel] climbs over the content above it, so its round corners never show a gap. */
val PanelOverlap = 26.dp

/** The white piece at the bottom, with its rim on the top edge. Holds the controls under the thumb. */
@Composable
fun EnamelPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val overlap = PanelOverlap.roundToPx()
            layout(placeable.width, (placeable.height - overlap).coerceAtLeast(0)) { placeable.place(0, -overlap) }
        }.enamelTop(),
        content = content,
    )
}

/** Tile background with round top corners and the rim along the top edge. */
@Composable
fun Modifier.enamelTop(): Modifier {
    val rim = LocalEnamel.current.rim
    val shape = RoundedCornerShape(topStart = PanelOverlap, topEnd = PanelOverlap)
    return background(MaterialTheme.colorScheme.surfaceContainer, shape).drawBehind {
        val w = 3.dp.toPx()
        val r = PanelOverlap.toPx() - w / 2
        val path = Path().apply {
            arcTo(Rect(w / 2, w / 2, w / 2 + 2 * r, w / 2 + 2 * r), 195f, 75f, true)
            arcTo(Rect(size.width - w / 2 - 2 * r, w / 2, size.width - w / 2, w / 2 + 2 * r), 270f, 75f, false)
        }
        drawPath(path, rim, style = Stroke(w, cap = StrokeCap.Round))
    }
}

/** Numbers roll up or down when they change instead of jumping. */
@Composable
fun AnimatedNumber(text: String, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge, fontWeight: FontWeight? = FontWeight.SemiBold) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            val up = (targetState.filter { it.isDigit() }.toLongOrNull() ?: 0) >= (initialState.filter { it.isDigit() }.toLongOrNull() ?: 0)
            (slideInVertically(tween(180)) { if (up) it / 2 else -it / 2 } + fadeIn(tween(180))) togetherWith
                (slideOutVertically(tween(180)) { if (up) -it / 2 else it / 2 } + fadeOut(tween(120)))
        },
        label = "number",
        modifier = modifier,
    ) { Text(it, style = style, fontWeight = fontWeight) }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier, actions: @Composable () -> Unit = {}) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(96.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) }
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        actions()
    }
}

/** Padding at the bottom of scrolling content so the last item clears bottom bars and buttons. */
val BottomClearance = PaddingValues(bottom = 120.dp)

/** A field shaped like a pill, with the rim around it. */
@Composable
fun PillField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: ImeAction = ImeAction.Search,
    onAction: () -> Unit = {},
    trailing: @Composable () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    BasicTextField(
        value, onChange, modifier.heightIn(min = 52.dp),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = action),
        keyboardActions = KeyboardActions { onAction(); if (action == ImeAction.Search) keyboard?.hide() },
        decorationBox = { field ->
            Row(Modifier.border(3.dp, LocalEnamel.current.rim, CircleShape).padding(start = 18.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, null, tint = scheme.onSurfaceVariant)
                    Spacer(Modifier.size(12.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(hint, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
                trailing()
            }
        },
    )
}
