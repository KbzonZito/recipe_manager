package dev.martinvergara.recetas.ui.dough

import android.icu.text.ListFormatter
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.dough.DoughCalculator
import dev.martinvergara.recetas.core.dough.DoughParams
import dev.martinvergara.recetas.core.dough.DoughResult
import dev.martinvergara.recetas.core.dough.DoughStep
import dev.martinvergara.recetas.core.dough.DoughStepKind
import dev.martinvergara.recetas.core.dough.DoughSteps
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.TimersRoute
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.locale
import dev.martinvergara.recetas.ui.components.minutesText
import dev.martinvergara.recetas.ui.components.styleName
import dev.martinvergara.recetas.ui.recipes.CookIngredient
import dev.martinvergara.recetas.ui.recipes.CookPager
import dev.martinvergara.recetas.ui.recipes.CookStep
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Cook mode for the dough on the calculator, with the grams of each step in it. */
@Composable
fun DoughCookScreen(navigator: Navigator) {
    DoughSession.ensureLoaded()
    val p = DoughSession.params
    val result = remember(p) { DoughCalculator.calculate(p) }
    val steps = remember(p) { DoughSteps.of(p, result) }.map { step ->
        CookStep(
            text = doughStepText(step, p, result),
            uses = step.lines.map { CookIngredient(weighed(it.grams), lineName(it, p).lowercase(locale())) },
            seconds = when (step.kind) {
                DoughStepKind.MIX -> listOf(120L)
                DoughStepKind.KNEAD -> listOf(600L)
                // Days in the fridge are a matter for the reminders, not for a countdown
                DoughStepKind.COLD -> emptyList()
                else -> if (step.hours > 0) listOf((step.hours * 60).roundToInt() * 60L) else emptyList()
            },
        )
    }
    val name = DoughSession.formulaName.ifBlank { styleName(p.style) }
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val loggedMsg = stringResource(R.string.bake_logged)
    var logging by remember { mutableStateOf(false) }
    CookPager(name, steps, result.totals.map { CookIngredient(weighed(it.grams), lineName(it, p)) }, navigator::back, { navigator.open(TimersRoute) }) {
        Text(stringResource(R.string.dough_ready), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        Button(onClick = { logging = true }) { Text(stringResource(R.string.log_bake)) }
    }
    if (logging) BakeDialog(onDismiss = { logging = false }) { notes, rating ->
        logging = false
        scope.launch { logBake(p, name, notes, rating); snacks.show(loggedMsg) }
        navigator.back()
    }
}

/** "3 days", "18 h", "5 h 20 min". */
@Composable
internal fun restText(hours: Double): String {
    val days = (hours / 24).roundToInt()
    return if (hours >= 48 && hours == days * 24.0) pluralStringResource(R.plurals.days_n, days, days) else minutesText((hours * 60).roundToInt())
}

@Composable
internal fun doughStepText(step: DoughStep, p: DoughParams, r: DoughResult): String {
    val names = ListFormatter.getInstance(locale()).format(step.lines.map { lineName(it, p).lowercase(locale()) })
    val time = restText(step.hours)
    return when (step.kind) {
        DoughStepKind.PREFERMENT -> stringResource(R.string.step_preferment, prefermentName(r.preferment!!.type), names, time)
        DoughStepKind.DISSOLVE -> stringResource(R.string.step_dissolve, names)
        DoughStepKind.MIX -> stringResource(R.string.step_mix, names)
        DoughStepKind.MIX_ALL -> stringResource(R.string.step_mix_all, names)
        DoughStepKind.KNEAD -> if (step.lines.isEmpty()) stringResource(R.string.step_knead) else stringResource(R.string.step_knead_with, names)
        DoughStepKind.REST -> stringResource(R.string.step_rest, time)
        DoughStepKind.DIVIDE -> if (r.pieces > 1) stringResource(R.string.step_divide, r.pieces, weighed(r.pieceWeight)) else stringResource(R.string.step_shape)
        DoughStepKind.COLD -> stringResource(R.string.step_cold, time) + if (p.style.coldRested && p.coldHours >= 48) " " + stringResource(R.string.step_cold_note) else ""
        DoughStepKind.TEMPER -> stringResource(R.string.step_temper, time)
        DoughStepKind.FINAL_REST -> stringResource(R.string.step_final_rest, time)
    }
}
