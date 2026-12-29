package dev.martinvergara.recetas.ui.dough

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.core.ai.DoughAdvice
import dev.martinvergara.recetas.core.ai.HaikuTask
import dev.martinvergara.recetas.ui.components.isSpanish
import dev.martinvergara.recetas.ui.recipes.HaikuState
import dev.martinvergara.recetas.ui.recipes.rememberHaikuCall

/** "What happened to my dough?": the formula and what was seen go to Haiku, likely causes come back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DoughAdviceSheet(formula: String, onDismiss: () -> Unit) {
    val call = rememberHaikuCall<DoughAdvice>()
    val spanish = isSpanish()
    var note by rememberSaveable { mutableStateOf("") }
    var advice by remember { mutableStateOf<DoughAdvice?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.dough_help), style = MaterialTheme.typography.headlineSmall)
            advice?.let { a ->
                Text(a.summary, style = MaterialTheme.typography.bodyLarge)
                a.causes.forEach { c ->
                    Column {
                        Text(c.cause, style = MaterialTheme.typography.titleMedium)
                        Text(c.fix, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.dough_help_what)) }, placeholder = { Text(stringResource(R.string.dough_help_hint)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.sends_dough), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HaikuState(call)
            Button(
                onClick = { call.ask({ Assistant.dough(HaikuTask.Dough(formula, note.trim(), spanish)) }) { advice = it } },
                enabled = note.isNotBlank() && !call.working, modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(stringResource(R.string.ask_haiku), style = MaterialTheme.typography.titleMedium) }
        }
    }
}
