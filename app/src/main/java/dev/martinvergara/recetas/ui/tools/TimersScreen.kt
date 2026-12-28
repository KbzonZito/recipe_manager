package dev.martinvergara.recetas.ui.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.data.TimerEntity
import dev.martinvergara.recetas.timers.Timers
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.EmptyState
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.rememberHaptic
import dev.martinvergara.recetas.ui.components.rememberWithNotifications
import dev.martinvergara.recetas.ui.recipes.FlowChips
import dev.martinvergara.recetas.ui.theme.LocalEnamel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TimersScreen(navigator: Navigator) {
    val timers by remember { Graph.db.timers().observe() }.collectAsStateWithLifecycle(null)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(250)
        }
    }
    var label by rememberSaveable { mutableStateOf("") }
    var hours by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableStateOf("") }
    var seconds by rememberSaveable { mutableStateOf("") }
    var pendingMs by remember { mutableLongStateOf(0L) }
    val startPending = rememberWithNotifications {
        val ms = pendingMs
        if (ms > 0) scope.launch { Timers.start(context, label.trim(), ms); label = "" }
    }
    fun start(ms: Long) {
        haptic()
        pendingMs = ms
        startPending()
    }

    ToolScaffold(stringResource(R.string.tool_timers), navigator::back) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val list = timers.orEmpty()
            if (timers != null && list.isEmpty()) {
                item { EmptyState(Icons.Rounded.Timer, stringResource(R.string.no_timers), stringResource(R.string.no_timers_body)) }
            }
            items(list, key = { it.id }) { t -> TimerCard(t, now, Modifier.animateItem()) }
        }
        EnamelPanel {
            Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowChips(listOf(1, 3, 5, 8, 10, 15, 20, 30, 45, 60)) { m ->
                    AssistChip(onClick = { start(m * 60_000L) }, label = { Text(stringResource(R.string.minutes_short, m)) })
                }
                OutlinedTextField(label, { label = it }, label = { Text(stringResource(R.string.timer_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TimeField("h", hours, Modifier.weight(1f)) { hours = it }
                    TimeField("min", minutes, Modifier.weight(1f)) { minutes = it }
                    TimeField("s", seconds, Modifier.weight(1f)) { seconds = it }
                    val ms = ((hours.toLongOrNull() ?: 0) * 3600 + (minutes.toLongOrNull() ?: 0) * 60 + (seconds.toLongOrNull() ?: 0)) * 1000
                    Button(onClick = { start(ms); hours = ""; minutes = ""; seconds = "" }, enabled = ms > 0) { Text(stringResource(R.string.start)) }
                }
            }
        }
    }
}

@Composable
private fun TimeField(suffix: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, { v -> onChange(v.filter { it.isDigit() }.take(3)) }, suffix = { Text(suffix) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = modifier,
    )
}

@Composable
private fun TimerCard(t: TimerEntity, now: Long, modifier: Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val left = when {
        t.ringing -> 0L
        t.endsAt != null -> (t.endsAt - now).coerceAtLeast(0)
        else -> t.remainingMs ?: 0
    }
    val fraction = if (t.durationMs > 0) left.toFloat() / t.durationMs else 0f
    val progress by animateFloatAsState(fraction, label = "timer")
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = if (t.ringing) LocalEnamel.current.heat else MaterialTheme.colorScheme.surfaceContainer, contentColor = if (t.ringing) LocalEnamel.current.onHeat else MaterialTheme.colorScheme.onSurface),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                if (t.reminder) {
                    Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                } else {
                    CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(56.dp), strokeWidth = 5.dp, color = if (t.ringing) LocalEnamel.current.onHeat else LocalEnamel.current.heat, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(t.label.ifBlank { stringResource(if (t.reminder) R.string.reminder else R.string.timer) }, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Text(
                    when {
                        t.ringing -> stringResource(R.string.timer_done)
                        t.reminder && t.endsAt != null -> android.text.format.DateFormat.getTimeFormat(context).format(t.endsAt)
                        else -> Durations.clock((left + 999) / 1000)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                                    )
            }
            if (!t.reminder) {
                when {
                    t.ringing -> TextButton(colors = ButtonDefaults.textButtonColors(contentColor = LocalEnamel.current.onHeat), onClick = { scope.launch { Timers.addMinute(context, t.id) } }) { Text(stringResource(R.string.timer_plus_minute)) }
                    t.endsAt != null -> FilledTonalIconButton(onClick = { scope.launch { Timers.pause(context, t.id) } }) { Icon(Icons.Rounded.Pause, stringResource(R.string.timer_pause)) }
                    else -> FilledTonalIconButton(onClick = { scope.launch { Timers.resume(context, t.id) } }) { Icon(Icons.Rounded.PlayArrow, stringResource(R.string.timer_resume)) }
                }
            }
            IconButton(onClick = { scope.launch { Timers.cancel(context, t.id) } }) {
                Icon(Icons.Rounded.Close, stringResource(if (t.ringing) R.string.timer_stop else R.string.cancel))
            }
        }
    }
}
