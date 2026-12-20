package dev.martinvergara.recetas.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.tables.Tables
import dev.martinvergara.recetas.core.tables.TempRow
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.isSpanish
import kotlinx.coroutines.launch

@Composable
fun TablesScreen(navigator: Navigator) {
    val spanish = isSpanish()
    val tabs = listOf(R.string.table_oven, R.string.table_safe, R.string.table_doneness, R.string.table_subs)
    val pager = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()
    ToolScaffold(stringResource(R.string.tool_tables), navigator::back) {
        PrimaryScrollableTabRow(selectedTabIndex = pager.currentPage, edgePadding = 16.dp) {
            tabs.forEachIndexed { i, t ->
                Tab(selected = pager.currentPage == i, onClick = { scope.launch { pager.animateScrollToPage(i) } }, text = { Text(stringResource(t)) })
            }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                when (page) {
                    0 -> {
                        item { Note(stringResource(R.string.fan_note, Tables.FAN_OFFSET_C)) }
                        items(Tables.oven) { row ->
                            TableRow(
                                "${row.celsius} °C", "${row.fahrenheit} °F · ${stringResource(R.string.gas_short)} ${row.gas}",
                                row.label.get(spanish),
                            )
                        }
                    }
                    1 -> {
                        item { Note(stringResource(R.string.safe_note)) }
                        items(Tables.safeTemps) { TempLine(it, spanish) }
                    }
                    2 -> {
                        item { Note(stringResource(R.string.doneness_note)) }
                        items(Tables.doneness) { TempLine(it, spanish) }
                    }
                    else -> items(Tables.substitutions) { s ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text("${s.ingredient.get(spanish)} — ${s.amount.get(spanish)}", style = MaterialTheme.typography.titleSmall)
                            Text(s.replacement.get(spanish), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider(Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun TempLine(row: TempRow, spanish: Boolean) {
    TableRow("${row.celsius} °C", "${row.fahrenheit} °F", row.food.get(spanish) + (row.note?.let { " · ${it.get(spanish)}" } ?: ""))
}

@Composable
private fun TableRow(main: String, secondary: String, label: String) {
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(112.dp)) {
                Text(main, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                Text(secondary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
        HorizontalDivider()
    }
}
