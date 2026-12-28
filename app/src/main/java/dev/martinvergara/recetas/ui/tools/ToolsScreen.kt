package dev.martinvergara.recetas.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.ui.ConverterRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.SettingsRoute
import dev.martinvergara.recetas.ui.TablesRoute
import dev.martinvergara.recetas.ui.TimersRoute
import dev.martinvergara.recetas.ui.components.Plate
import dev.martinvergara.recetas.ui.components.TimerPill
import dev.martinvergara.recetas.ui.theme.LocalEnamel

private data class Tool(val icon: ImageVector, val title: Int, val body: String, val route: NavKey)

@Composable
fun ToolsScreen(navigator: Navigator) {
    val timers by remember { Graph.db.timers().observe() }.collectAsStateWithLifecycle(emptyList())
    val tools = listOf(
        Tool(Icons.Rounded.Timer, R.string.tool_timers, if (timers.isEmpty()) stringResource(R.string.tool_timers_body) else pluralStringResource(R.plurals.active_timers, timers.size, timers.size), TimersRoute),
        Tool(Icons.Rounded.SwapHoriz, R.string.tool_converter, stringResource(R.string.tool_converter_body), ConverterRoute),
        Tool(Icons.Rounded.TableChart, R.string.tool_tables, stringResource(R.string.tool_tables_body), TablesRoute),
        Tool(Icons.Rounded.Settings, R.string.settings, stringResource(R.string.settings_body), SettingsRoute),
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth > 600.dp) 4 else 2
        // The plates sit at the bottom, close to the thumb
        Column(Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.tab_tools), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.statusBarsPadding().padding(top = 24.dp, bottom = 24.dp))
            Spacer(Modifier.weight(1f))
            TimerPill(Modifier.padding(bottom = 16.dp)) { navigator.open(TimersRoute) }
            tools.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { tool ->
                        Column(
                            Modifier.weight(1f).clip(MaterialTheme.shapes.extraLarge).clickable(role = Role.Button) { navigator.open(tool.route) }.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Plate(Modifier.size(104.dp)) { Icon(tool.icon, null, Modifier.size(40.dp), tint = LocalEnamel.current.rim) }
                            Spacer(Modifier.height(10.dp))
                            Text(stringResource(tool.title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            Text(tool.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
