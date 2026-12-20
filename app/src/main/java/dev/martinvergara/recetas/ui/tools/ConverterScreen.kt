package dev.martinvergara.recetas.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.parse.IngredientParser
import dev.martinvergara.recetas.core.scale.Pan
import dev.martinvergara.recetas.core.scale.Scaler
import dev.martinvergara.recetas.core.units.Catalog
import dev.martinvergara.recetas.core.units.Convert
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.core.units.SourceUnit
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.components.AnimatedNumber
import dev.martinvergara.recetas.ui.components.SectionCard
import dev.martinvergara.recetas.ui.components.amountText
import dev.martinvergara.recetas.ui.components.isSpanish
import dev.martinvergara.recetas.ui.components.number
import dev.martinvergara.recetas.ui.recipes.PanInput

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConverterScreen(navigator: Navigator) {
    ToolScaffold(stringResource(R.string.tool_converter), navigator::back) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            UnitConverter()
            TemperatureConverter()
            PanConverter()
            LengthConverter()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitConverter() {
    val settings = LocalAppSettings.current
    val spanish = isSpanish()
    var amount by rememberSaveable { mutableStateOf("1") }
    var unit by rememberSaveable { mutableStateOf(SourceUnit.CUP) }
    var ingredientId by rememberSaveable { mutableStateOf<String?>("flour") }
    val ingredient = Catalog.byId(ingredientId)
    val value = IngredientParser.parseNumber(amount)
    val units = listOf(
        SourceUnit.CUP, SourceUnit.TABLESPOON, SourceUnit.TEASPOON, SourceUnit.FLUID_OUNCE, SourceUnit.OUNCE, SourceUnit.POUND,
        SourceUnit.STICK, SourceUnit.PINT, SourceUnit.QUART, SourceUnit.GALLON, SourceUnit.GRAM, SourceUnit.MILLILITRE,
    )
    SectionCard(stringResource(R.string.unit_converter), icon = Icons.Rounded.SwapHoriz) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                amount, { amount = it }, label = { Text(stringResource(R.string.amount)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), modifier = Modifier.weight(1f),
            )
            Dropdown(
                unitName(unit), units, { unitName(it) }, { unit = it }, stringResource(R.string.unit), Modifier.weight(1.4f),
            )
        }
        Dropdown(
            ingredient?.let { if (spanish) it.es else it.en } ?: stringResource(R.string.no_ingredient),
            listOf<String?>(null) + Catalog.all.filter { it.density != null }.sortedBy { if (spanish) it.es else it.en }.map { it.id },
            { id -> Catalog.byId(id)?.let { if (spanish) it.es else it.en } ?: stringResource(R.string.no_ingredient) },
            { ingredientId = it }, stringResource(R.string.ingredient), Modifier.fillMaxWidth(),
        )
        HorizontalDivider()
        if (value != null) {
            val system = settings.cup.system
            val metric = value * unit.metricFactor(system)
            when (unit.kind) {
                SourceUnit.Kind.MASS -> {
                    ResultLine(stringResource(R.string.weight), amountText(metric, MetricUnit.G))
                    ingredient?.density?.let { ResultLine(stringResource(R.string.volume), amountText(metric / it, MetricUnit.ML)) }
                }
                SourceUnit.Kind.VOLUME -> {
                    ResultLine(stringResource(R.string.volume), amountText(metric, MetricUnit.ML))
                    ingredient?.density?.let { ResultLine(stringResource(R.string.weight), amountText(metric * it, MetricUnit.G)) }
                    if (ingredient == null) Text(stringResource(R.string.choose_ingredient_for_weight), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SourceUnit.Kind.PINCH -> {}
            }
            Text(
                stringResource(R.string.cup_note, number(system.cupMl, 0), number(system.tablespoonMl, 0)),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TemperatureConverter() {
    var celsius by rememberSaveable { mutableStateOf("180") }
    var fahrenheit by rememberSaveable { mutableStateOf("356") }
    val sep = dev.martinvergara.recetas.ui.components.decimalSeparator()
    fun whole(v: Double) = dev.martinvergara.recetas.core.units.Amounts.number(v, 0, sep)
    SectionCard(stringResource(R.string.temperature), icon = Icons.Rounded.Thermostat) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                celsius, { c ->
                    celsius = c
                    IngredientParser.parseNumber(c)?.let { fahrenheit = whole(Convert.celsiusToFahrenheit(it)) }
                },
                label = { Text("°C") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                fahrenheit, { f ->
                    fahrenheit = f
                    IngredientParser.parseNumber(f)?.let { celsius = whole(Convert.fahrenheitToCelsius(it)) }
                },
                label = { Text("°F") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
            )
        }
        IngredientParser.parseNumber(celsius)?.let { c ->
            Convert.gasMarkFor(c)?.let { ResultLine(stringResource(R.string.gas_mark), it) }
            ResultLine(stringResource(R.string.fan_oven), "${number(c - 20, 0)} °C")
        }
    }
}

@Composable
private fun PanConverter() {
    var fromRound by rememberSaveable { mutableStateOf(true) }
    var toRound by rememberSaveable { mutableStateOf(false) }
    var fromA by rememberSaveable { mutableStateOf("24") }
    var fromB by rememberSaveable { mutableStateOf("") }
    var toA by rememberSaveable { mutableStateOf("20") }
    var toB by rememberSaveable { mutableStateOf("30") }
    fun pan(round: Boolean, a: String, b: String): Pan? {
        val x = IngredientParser.parseNumber(a) ?: return null
        return if (round) Pan.Round(x) else Pan.Rectangle(x, IngredientParser.parseNumber(b) ?: return null)
    }
    SectionCard(stringResource(R.string.pan_converter), icon = Icons.Rounded.Scale) {
        PanInput(stringResource(R.string.pan_recipe), fromRound, { fromRound = it }, fromA, { fromA = it }, fromB, { fromB = it })
        PanInput(stringResource(R.string.pan_mine), toRound, { toRound = it }, toA, { toA = it }, toB, { toB = it })
        val from = pan(fromRound, fromA, fromB)
        val to = pan(toRound, toA, toB)
        if (from != null && to != null) {
            HorizontalDivider()
            ResultLine(stringResource(R.string.area), "${number(from.areaCm2, 0)} → ${number(to.areaCm2, 0)} cm²")
            ResultLine(stringResource(R.string.multiply_by), "× ${number(Scaler.byPan(from, to), 2)}")
        }
    }
}

@Composable
private fun LengthConverter() {
    var inches by rememberSaveable { mutableStateOf("9") }
    SectionCard(stringResource(R.string.length), icon = Icons.Rounded.Straighten) {
        OutlinedTextField(
            inches, { inches = it }, label = { Text(stringResource(R.string.inches)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(),
        )
        IngredientParser.parseNumber(inches)?.let { ResultLine("cm", number(Convert.inchesToCm(it), 1)) }
    }
}

@Composable
private fun ResultLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        AnimatedNumber(value, style = MaterialTheme.typography.titleLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Dropdown(current: String, options: List<T>, label: @Composable (T) -> String, onSelect: (T) -> Unit, title: String, modifier: Modifier) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded, { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = current, onValueChange = {}, readOnly = true, singleLine = true,
            label = { Text(title) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded, { expanded = false }) {
            options.forEach { o -> DropdownMenuItem(text = { Text(label(o)) }, onClick = { onSelect(o); expanded = false }) }
        }
    }
}

@Composable
private fun unitName(u: SourceUnit): String = stringResource(
    when (u) {
        SourceUnit.CUP -> R.string.u_cup
        SourceUnit.TABLESPOON -> R.string.u_tbsp
        SourceUnit.TEASPOON -> R.string.u_tsp
        SourceUnit.FLUID_OUNCE -> R.string.u_floz
        SourceUnit.OUNCE -> R.string.u_oz
        SourceUnit.POUND -> R.string.u_lb
        SourceUnit.STICK -> R.string.u_stick
        SourceUnit.PINT -> R.string.u_pint
        SourceUnit.QUART -> R.string.u_quart
        SourceUnit.GALLON -> R.string.u_gallon
        SourceUnit.GRAM -> R.string.u_g
        SourceUnit.MILLILITRE -> R.string.u_ml
        else -> R.string.u_g
    },
)
