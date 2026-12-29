package dev.martinvergara.recetas.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.plan.AtHome
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.core.units.normalize
import dev.martinvergara.recetas.data.PantryEntity
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.PillField
import dev.martinvergara.recetas.ui.recipes.FlowChips
import dev.martinvergara.recetas.ui.tools.ToolScaffold
import kotlinx.coroutines.launch

/** What is always at home: it is not bought, and it counts when suggesting what to cook. */
@Composable
fun PantryScreen(navigator: Navigator) {
    val dao = Graph.db.plan()
    val items by remember { dao.observePantry() }.collectAsStateWithLifecycle(null)
    val cards by remember { Graph.recipes.cards }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    val names = items.orEmpty().map { it.name }
    val often = remember(cards, names) {
        cards.flatMap { c -> c.ingredientNames.distinct() }.filter { !Shopping.isStaple(it) && names.none { n -> AtHome.same(n, it) } }
            .groupingBy { normalize(it) }.eachCount().entries.sortedByDescending { it.value }.take(16).map { it.key }
    }
    fun add(names: List<String>) = scope.launch { dao.addToPantry(names.map { it.trim() }.filter { it.isNotEmpty() }.map { PantryEntity(it) }) }

    ToolScaffold(stringResource(R.string.tool_pantry), navigator::back) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = PanelOverlap + 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.pantry_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowChips(items.orEmpty()) { p ->
                InputChip(selected = true, onClick = { scope.launch { dao.removeFromPantry(p.name) } }, label = { Text(p.name, style = MaterialTheme.typography.bodyLarge) }, trailingIcon = { Icon(Icons.Rounded.Close, stringResource(R.string.remove), Modifier.size(18.dp)) })
            }
            if (often.isNotEmpty()) {
                Text(stringResource(R.string.pantry_often), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
                FlowChips(often) { n -> AssistChip(onClick = { add(listOf(n)) }, label = { Text(n) }, leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)) }) }
            }
        }
        EnamelPanel {
            Row(Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PillField(text, { text = it }, stringResource(R.string.pantry_add), Modifier.weight(1f), Icons.Rounded.Kitchen) {}
                Button(onClick = { add(text.split(',', '\n')); text = "" }, enabled = text.isNotBlank(), modifier = Modifier.height(52.dp)) { Text(stringResource(R.string.add)) }
            }
        }
    }
}
