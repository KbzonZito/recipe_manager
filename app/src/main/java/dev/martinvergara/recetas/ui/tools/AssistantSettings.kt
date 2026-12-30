package dev.martinvergara.recetas.ui.tools

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.core.ai.HaikuException
import dev.martinvergara.recetas.intake.IntakeProblem
import dev.martinvergara.recetas.intake.asIntake
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PillChoice
import dev.martinvergara.recetas.ui.components.number
import dev.martinvergara.recetas.ui.intake.problemText
import kotlinx.coroutines.launch

private val KEYS = "https://platform.claude.com/settings/keys"

/** The assistant: off until somebody pastes their own key. */
@Composable
fun AssistantSettings(onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val s = LocalAppSettings.current
    val ready by Assistant.ready.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val context = LocalContext.current
    var key by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<IntakeProblem?>(null) }
    val okMsg = stringResource(R.string.ai_works)
    fun check(block: suspend () -> Unit) {
        working = true
        problem = null
        scope.launch {
            try { block(); key = ""; snacks.show(okMsg) } catch (e: HaikuException) { problem = e.problem.asIntake() } finally { working = false }
        }
    }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(if (ready) R.string.ai_on_body else R.string.ai_off_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!ready) {
            OutlinedTextField(
                key, { key = it.trim() }, label = { Text(stringResource(R.string.ai_key)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            )
        }
        problem?.let { Text(problemText(it.name), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (ready) {
                FilledTonalButton(onClick = { check { Assistant.check() } }, enabled = !working) { Text(stringResource(R.string.ai_test)) }
                TextButton(onClick = { Assistant.forget() }, enabled = !working) { Text(stringResource(R.string.ai_forget)) }
            } else {
                Button(onClick = { check { Assistant.connect(key) } }, enabled = key.length > 20 && !working) { Text(stringResource(R.string.ai_connect)) }
                TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, KEYS.toUri())) } }) { Text(stringResource(R.string.ai_get_key)) }
            }
            if (working) CircularProgressIndicator(Modifier.size(24.dp))
        }
        if (ready) {
            Text(stringResource(R.string.ai_cap), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(50, 100, 500).forEach { c -> PillChoice("US$" + number(c / 100.0, 2), s.aiCapCents == c, Modifier.weight(1f)) { onUpdate { it.copy(aiCapCents = c) } } }
            }
            Text(stringResource(R.string.ai_spent, "US$" + number(Assistant.spentThisMonth(s) / 1_000_000.0, 3)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
