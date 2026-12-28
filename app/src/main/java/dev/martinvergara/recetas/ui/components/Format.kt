package dev.martinvergara.recetas.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.dough.DoughStyle
import dev.martinvergara.recetas.core.dough.FatType
import dev.martinvergara.recetas.core.dough.LiquidType
import dev.martinvergara.recetas.core.dough.YeastType
import dev.martinvergara.recetas.core.units.Aisle
import dev.martinvergara.recetas.core.units.Amounts
import dev.martinvergara.recetas.core.units.Convert
import dev.martinvergara.recetas.core.units.MetricUnit
import dev.martinvergara.recetas.core.units.SourceUnit
import dev.martinvergara.recetas.core.units.VolumeSystem
import java.text.DecimalFormatSymbols
import java.util.Locale

@Composable
@ReadOnlyComposable
fun locale(): Locale = LocalConfiguration.current.locales[0]

@Composable
@ReadOnlyComposable
fun isSpanish(): Boolean = locale().language == "es"

@Composable
@ReadOnlyComposable
fun decimalSeparator(): Char = DecimalFormatSymbols.getInstance(locale()).decimalSeparator

/** "250 g", "1,5 kg", "2–3", "1 pizca", "a gusto". */
@Composable
fun amountText(amount: Double?, unit: MetricUnit, amountMax: Double? = null): String {
    val sep = decimalSeparator()
    if (unit == MetricUnit.TO_TASTE || amount == null) return stringResource(R.string.unit_to_taste)
    val (a, label) = Amounts.format(amount, unit, sep)
    val max = amountMax?.let { Amounts.format(it, unit, sep) }
    val number = if (max != null) {
        if (max.second == label) "$a–${max.first}" else "$a $label – ${max.first}"
    } else a
    return when (unit) {
        MetricUnit.PINCH -> pluralStringResource(R.plurals.unit_pinch, if (amount > 1) 2 else 1, number)
        MetricUnit.PIECE -> number
        else -> if (max != null && max.second != label) "$number ${max.second}" else "$number $label"
    }
}

/** "≈ 1 cda" for small volumes, when the setting is on. */
@Composable
fun spoonHintText(ml: Double, system: VolumeSystem): String? {
    val hint = Convert.spoonHint(ml, system) ?: return null
    val count = Amounts.fraction(hint.count)
    val unit = when (hint.unit) {
        SourceUnit.CUP -> pluralStringResource(R.plurals.cups, if (hint.count > 1) 2 else 1)
        SourceUnit.TABLESPOON -> stringResource(R.string.tbsp_short)
        else -> stringResource(R.string.tsp_short)
    }
    return "≈ $count $unit"
}

@Composable
fun minutesText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> stringResource(R.string.minutes_short, m)
        m == 0 -> stringResource(R.string.hours_short, h)
        else -> stringResource(R.string.hours_minutes_short, h, m)
    }
}

@Composable
fun number(value: Double, decimals: Int = 1): String = Amounts.number(value, decimals, decimalSeparator())

@Composable
fun grams(value: Double): String = Amounts.format(value, MetricUnit.G, decimalSeparator()).let { "${it.first} ${it.second}" }

@Composable
fun aisleName(aisle: Aisle): String = stringResource(
    when (aisle) {
        Aisle.PRODUCE -> R.string.aisle_produce
        Aisle.BAKERY -> R.string.aisle_bakery
        Aisle.MEAT -> R.string.aisle_meat
        Aisle.FISH -> R.string.aisle_fish
        Aisle.DAIRY -> R.string.aisle_dairy
        Aisle.PANTRY -> R.string.aisle_pantry
        Aisle.SPICES -> R.string.aisle_spices
        Aisle.FROZEN -> R.string.aisle_frozen
        Aisle.DRINKS -> R.string.aisle_drinks
        Aisle.OTHER -> R.string.aisle_other
    },
)

@Composable
fun styleName(style: DoughStyle): String = stringResource(
    when (style) {
        DoughStyle.PIZZA -> R.string.style_pizza
        DoughStyle.NEAPOLITAN -> R.string.style_neapolitan
        DoughStyle.NEW_YORK -> R.string.style_new_york
        DoughStyle.ROMAN_TEGLIA -> R.string.style_teglia
        DoughStyle.PAN_PIZZA -> R.string.style_pan
        DoughStyle.FOCACCIA -> R.string.style_focaccia
        DoughStyle.BREAD -> R.string.style_bread
        DoughStyle.SOURDOUGH_BREAD -> R.string.style_sourdough
        DoughStyle.FRESH_PASTA -> R.string.style_pasta
        DoughStyle.EMPANADAS -> R.string.style_empanadas
        DoughStyle.CUSTOM -> R.string.style_custom
    },
)

@Composable
fun yeastName(type: YeastType): String = stringResource(
    when (type) {
        YeastType.FRESH -> R.string.yeast_fresh
        YeastType.ACTIVE_DRY -> R.string.yeast_active_dry
        YeastType.INSTANT -> R.string.yeast_instant
        YeastType.SOURDOUGH -> R.string.yeast_sourdough
        YeastType.NONE -> R.string.yeast_none
    },
)

@Composable
fun liquidName(type: LiquidType): String = stringResource(
    when (type) {
        LiquidType.WATER -> R.string.liquid_water
        LiquidType.MILK -> R.string.liquid_milk
        LiquidType.EGG -> R.string.liquid_egg
    },
)

@Composable
fun fatName(type: FatType): String = stringResource(
    when (type) {
        FatType.OLIVE_OIL -> R.string.fat_olive_oil
        FatType.OIL -> R.string.fat_oil
        FatType.BUTTER -> R.string.fat_butter
        FatType.LARD -> R.string.fat_lard
    },
)
