package dev.martinvergara.recetas.ui.plan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.plan.Suggestion
import dev.martinvergara.recetas.core.plan.Why
import dev.martinvergara.recetas.data.RecipeCard
import dev.martinvergara.recetas.ui.components.RecipePlate
import dev.martinvergara.recetas.ui.components.minutesText
import dev.martinvergara.recetas.ui.recipes.drawingOf

/** Three plates for today and why each one. */
@Composable
fun TodayPlates(cards: List<RecipeCard>, picks: List<Suggestion>, onOpen: (RecipeCard) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Text(stringResource(R.string.today_question), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 8.dp).semantics { heading() })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            picks.forEach { s ->
                val card = cards.firstOrNull { it.recipe.id == s.id } ?: return@forEach
                Column(Modifier.weight(1f).clip(MaterialTheme.shapes.extraLarge).clickable { onOpen(card) }.padding(bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    RecipePlate(card.photo, drawingOf(card), Modifier.widthIn(max = 120.dp).fillMaxWidth().aspectRatio(1f))
                    Text(card.recipe.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    whyText(s)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
                }
            }
        }
    }
}

@Composable
private fun whyText(s: Suggestion): String? = when (s.why) {
    Why.HAVE_IT -> if (s.value == 0) stringResource(R.string.you_have_everything) else pluralStringResource(R.plurals.why_missing, s.value, s.value)
    Why.QUICK -> minutesText(s.value)
    Why.LONG_AGO -> if (s.value >= 60) pluralStringResource(R.plurals.why_months, s.value / 30, s.value / 30) else pluralStringResource(R.plurals.made_days_ago, s.value, s.value)
    Why.NEVER -> stringResource(R.string.why_never)
    Why.LOVED -> stringResource(R.string.why_loved)
    Why.ANY -> null
}
