package dev.martinvergara.recetas.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.drawing.PlateDrawing
import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.data.TimerEntity
import dev.martinvergara.recetas.ui.theme.LocalEnamel
import dev.martinvergara.recetas.ui.theme.TABULAR
import kotlinx.coroutines.delay

/** A white plate with its rim and something on it. */
@Composable
fun Plate(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.background(MaterialTheme.colorScheme.surfaceContainer, CircleShape).border(3.dp, LocalEnamel.current.rim, CircleShape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** The plate of a recipe: its photo, or a drawing of what it is. */
@Composable
fun RecipePlate(photo: String?, drawing: PlateDrawing, modifier: Modifier = Modifier) {
    Plate(modifier) {
        if (photo != null) {
            AsyncImage(
                Graph.photos.file(photo), null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(7.dp).clip(CircleShape),
            )
        } else {
            DrawingArt(drawing, Modifier.fillMaxSize(0.64f))
        }
    }
}

@Composable
fun DrawingArt(drawing: PlateDrawing, modifier: Modifier = Modifier) {
    val fill = remember(drawing) { PathParser().parsePathString(drawing.fill).toPath() }
    val line = remember(drawing) { PathParser().parsePathString(drawing.line).toPath() }
    val soft = MaterialTheme.colorScheme.secondaryContainer
    val rim = LocalEnamel.current.rim
    Canvas(modifier) {
        scale(size.minDimension / 48f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(fill, soft)
            drawPath(line, rim, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Lets a recipe's plate travel between the list and its page. Null where both show at once (tablet). */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalPlateTravel = compositionLocalOf<SharedTransitionScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.travels(recipeId: Long, visibility: AnimatedVisibilityScope): Modifier {
    val shared = LocalPlateTravel.current ?: return this
    return with(shared) { this@travels.sharedElement(rememberSharedContentState("plate-$recipeId"), visibility) }
}

/** A circle that fills with a tick, to cross things off. */
@Composable
fun CheckCircle(checked: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (checked) scheme.primary else scheme.primary.copy(alpha = 0f), label = "check")
    Box(modifier.size(24.dp).background(fill, CircleShape).border(2.dp, if (checked) scheme.primary else scheme.outline, CircleShape), contentAlignment = Alignment.Center) {
        if (checked) Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = scheme.onPrimary)
    }
}

/** What is cooking right now, in the color of heat. Shows up only while a timer runs. */
@Composable
fun TimerPill(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val timers by remember { Graph.db.timers().observe() }.collectAsStateWithLifecycle(emptyList())
    val running = timers.filter { !it.reminder && (it.ringing || it.endsAt != null) }
    val next = running.minByOrNull { if (it.ringing) 0L else it.endsAt ?: Long.MAX_VALUE }
    // Keeps the last one while the pill folds away
    var last by remember { mutableStateOf<TimerEntity?>(null) }
    if (next != null) last = next
    AnimatedVisibility(next != null, modifier, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val t = last ?: return@AnimatedVisibility
        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(250) } }
        val heat = LocalEnamel.current
        Row(
            Modifier.padding(bottom = 8.dp).fillMaxWidth().clip(CircleShape).background(heat.heat).clickable(onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Timer, null, tint = heat.onHeat)
            Spacer(Modifier.width(12.dp))
            Text(
                t.label.ifBlank { stringResource(R.string.timer) } + if (running.size > 1) " +${running.size - 1}" else "",
                color = heat.onHeat, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                if (t.ringing) stringResource(R.string.timer_done) else Durations.clock((((t.endsAt ?: now) - now).coerceAtLeast(0) + 999) / 1000),
                color = heat.onHeat, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TABULAR),
            )
        }
    }
}
