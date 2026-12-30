package dev.martinvergara.recetas.ui.plan

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.data.PlanEntity
import dev.martinvergara.recetas.data.ShoppingActions
import dev.martinvergara.recetas.data.toData
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.EnamelPanel
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PanelOverlap
import dev.martinvergara.recetas.ui.components.RecipePlate
import dev.martinvergara.recetas.ui.components.minutesText
import dev.martinvergara.recetas.ui.intake.SheetAction
import dev.martinvergara.recetas.ui.recipes.drawingOf
import dev.martinvergara.recetas.ui.tools.ToolScaffold
import java.time.LocalDate
import kotlinx.coroutines.launch
import kotlinx.serialization.json.add

/** What will be cooked in the next seven days, and from there the shopping list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekScreen(navigator: Navigator) {
    val dao = Graph.db.plan()
    val today = remember { LocalDate.now().toEpochDay() }
    val plan by remember { dao.observeDays(today, today + 6) }.collectAsStateWithLifecycle(emptyList())
    val cards by remember { Graph.recipes.cards }.collectAsStateWithLifecycle(emptyList())
    val byId = remember(cards) { cards.associateBy { it.recipe.id } }
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val context = LocalContext.current
    var addTo by remember { mutableStateOf<Long?>(null) }
    var open by remember { mutableStateOf<PlanEntity?>(null) }
    var moving by remember { mutableStateOf<PlanEntity?>(null) }

    ToolScaffold(stringResource(R.string.tool_week), navigator::back) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 8.dp, bottom = PanelOverlap + 16.dp)) {
            items((0..6).map { today + it }, key = { it }) { day ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(dayName(day), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { addTo = day }) { Icon(Icons.Rounded.Add, stringResource(R.string.add_to_day, dayName(day)), tint = MaterialTheme.colorScheme.primary) }
                    }
                    plan.filter { it.day == day }.forEach { p ->
                        val card = byId[p.recipeId] ?: return@forEach
                        Row(
                            Modifier.fillMaxWidth().clip(CircleShape).clickable { open = p }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            RecipePlate(card.photo, drawingOf(card), Modifier.size(60.dp))
                            Column(Modifier.weight(1f)) {
                                Text(card.recipe.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                card.recipe.totalMinutes?.let { Text(minutesText(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    }
                }
            }
        }
        EnamelPanel {
            Button(
                enabled = plan.isNotEmpty(),
                onClick = {
                    scope.launch {
                        var skipped = 0
                        plan.forEach { p -> Graph.recipes.get(p.recipeId)?.let { full -> skipped += ShoppingActions.add(full.ingredients.map { it.toData() }, full.recipe.title) } }
                        snacks.show(addedText(context, skipped))
                    }
                },
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp).height(56.dp),
            ) { Text(stringResource(R.string.week_to_shopping), style = MaterialTheme.typography.titleMedium) }
        }
    }

    addTo?.let { day ->
        RecipePicker(dayName(day), emptySet(), { addTo = null }) { card -> addTo = null; scope.launch { dao.addToPlan(listOf(PlanEntity(day = day, recipeId = card.recipe.id))) } }
    }
    open?.let { p ->
        ModalBottomSheet(onDismissRequest = { open = null }) {
            Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 24.dp)) {
                Text(byId[p.recipeId]?.recipe?.title.orEmpty(), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(12.dp))
                SheetAction(Icons.Rounded.Delete, stringResource(R.string.remove_from_week)) { open = null; scope.launch { dao.removeFromPlan(p.id) } }
                SheetAction(Icons.Rounded.CalendarMonth, stringResource(R.string.move_day)) { open = null; moving = p }
                SheetAction(Icons.AutoMirrored.Rounded.MenuBook, stringResource(R.string.open_recipe)) { open = null; navigator.showRecipe(p.recipeId) }
            }
        }
    }
    moving?.let { p -> DaySheet({ moving = null }) { day -> moving = null; scope.launch { dao.movePlan(p.id, day) } } }
}

/** "Added", and how much was left out for being at home. */
fun addedText(context: android.content.Context, skipped: Int): String =
    if (skipped == 0) context.getString(R.string.added_to_shopping) else context.resources.getQuantityString(R.plurals.added_skipping, skipped, skipped)
