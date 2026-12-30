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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.ConverterRoute
import dev.martinvergara.recetas.ui.DiaryRoute
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.PantryRoute
import dev.martinvergara.recetas.ui.SettingsRoute
import dev.martinvergara.recetas.ui.Tab
import dev.martinvergara.recetas.ui.TablesRoute
import dev.martinvergara.recetas.ui.TimersRoute
import dev.martinvergara.recetas.ui.TogetherRoute
import dev.martinvergara.recetas.ui.WeekRoute
import dev.martinvergara.recetas.ui.components.FitText
import dev.martinvergara.recetas.ui.components.Plate
import dev.martinvergara.recetas.ui.components.TimerPill
import dev.martinvergara.recetas.ui.theme.LocalEnamel

private data class Tool(val icon: ImageVector, val title: Int, val body: String, val route: NavKey? = null, val tab: Tab? = null)

@Composable
fun ToolsScreen(navigator: Navigator) {
    val timers by remember { Graph.db.timers().observe() }.collectAsStateWithLifecycle(emptyList())
    val hidden = LocalAppSettings.current.hiddenTabs
    val tools = listOfNotNull(
        if (Tab.Dough in hidden) Tool(Icons.Rounded.LocalPizza, R.string.tab_dough, stringResource(R.string.tool_dough_body), tab = Tab.Dough) else null,
        if (Tab.Shopping in hidden) Tool(Icons.Rounded.ShoppingCart, R.string.tab_shopping, stringResource(R.string.tool_shopping_body), tab = Tab.Shopping) else null,
        Tool(Icons.Rounded.Timer, R.string.tool_timers, if (timers.isEmpty()) stringResource(R.string.tool_timers_body) else pluralStringResource(R.plurals.active_timers, timers.size, timers.size), TimersRoute),
        Tool(Icons.Rounded.SwapHoriz, R.string.tool_converter, stringResource(R.string.tool_converter_body), ConverterRoute),
        Tool(Icons.Rounded.TableChart, R.string.tool_tables, stringResource(R.string.tool_tables_body), TablesRoute),
        Tool(Icons.Rounded.RoomService, R.string.tool_together, stringResource(R.string.tool_together_body), TogetherRoute()),
        Tool(Icons.Rounded.CalendarMonth, R.string.tool_week, stringResource(R.string.tool_week_body), WeekRoute),
        Tool(Icons.Rounded.Kitchen, R.string.tool_pantry, stringResource(R.string.tool_pantry_body), PantryRoute),
        Tool(Icons.Rounded.AutoStories, R.string.tool_diary, stringResource(R.string.tool_diary_body), DiaryRoute()),
        Tool(Icons.Rounded.Settings, R.string.settings, stringResource(R.string.settings_body), SettingsRoute),
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth > 600.dp) 4 else 3
        // The plates sit at the bottom, close to the thumb
        Column(Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.tab_tools), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.statusBarsPadding().padding(top = 24.dp, bottom = 24.dp))
            Spacer(Modifier.weight(1f))
            TimerPill(Modifier.padding(bottom = 16.dp)) { navigator.open(TimersRoute) }
            tools.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { tool ->
                        Column(
                            Modifier.weight(1f).clip(MaterialTheme.shapes.extraLarge).clickable(role = Role.Button) { tool.route?.let(navigator::open) ?: tool.tab?.let(navigator::home) }.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Plate(Modifier.size(88.dp)) { Icon(tool.icon, null, Modifier.size(36.dp), tint = LocalEnamel.current.rim) }
                            Spacer(Modifier.height(10.dp))
                            // A single long word shrinks; two words may take two lines
                            if (' ' in stringResource(tool.title)) Text(stringResource(tool.title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            else CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.titleMedium) { FitText(stringResource(tool.title)) }
                            Text(tool.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
