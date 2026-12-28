package dev.martinvergara.recetas.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.settings.Accent

/*
 * The app's look: enamelware, white with a colored rim. One ornament (the rim) on few pieces per
 * screen, and red only for heat: oven, running timers, temperatures.
 */

/** Colors Material has no name for. */
@Immutable
data class EnamelColors(
    val rim: Color,
    /** Something is hot or cooking. Never used for errors. */
    val heat: Color,
    val onHeat: Color,
    val dough: Color,
    val doughShade: Color,
)

val LocalEnamel = staticCompositionLocalOf { DayEnamel }

data class Look(val scheme: ColorScheme, val enamel: EnamelColors)

private val DayEnamel = EnamelColors(
    rim = Color(0xFF1B3F7A), heat = Color(0xFFB0361A), onHeat = Color.White, dough = Color(0xFFF0DDB8), doughShade = Color(0xFFD8B981),
)
private val NightEnamel = EnamelColors(
    rim = Color(0xFF86A9DD), heat = Color(0xFFFF9E7D), onHeat = Color(0xFF3A1005), dough = Color(0xFFE6D0A6), doughShade = Color(0xFFB8965C),
)

private val DayScheme = scheme(
    lightColorScheme(), background = Color(0xFFC9D7DC), tile = Color(0xFFFDFEFE), text = Color(0xFF16222E), text2 = Color(0xFF465866),
    line = Color(0xFFA9B9C2), soft = Color(0xFFE3EBF3), chosen = Color(0xFFD0DEF0), brand = Color(0xFF1B3F7A), onBrand = Color.White,
).copy(
    error = Color(0xFF8A2459), onError = Color.White, errorContainer = Color(0xFFF7DCE9), onErrorContainer = Color(0xFF5C0F38),
    inverseSurface = Color(0xFF16222E), inverseOnSurface = Color(0xFFE9F0F4), inversePrimary = Color(0xFFA5C3F0),
)
private val NightScheme = scheme(
    darkColorScheme(), background = Color(0xFF0F161C), tile = Color(0xFF1C2831), text = Color(0xFFE9F0F4), text2 = Color(0xFFA9B9C4),
    line = Color(0xFF35454F), soft = Color(0xFF273848), chosen = Color(0xFF2F4763), brand = Color(0xFFA5C3F0), onBrand = Color(0xFF0E2145),
).copy(
    error = Color(0xFFF2A8C8), onError = Color(0xFF4A0D2D), errorContainer = Color(0xFF5E1E40), onErrorContainer = Color(0xFFFBDCE9),
    inverseSurface = Color(0xFFE9F0F4), inverseOnSurface = Color(0xFF16222E), inversePrimary = Color(0xFF1B3F7A),
)

/** The few colors of the design spread over Material's roles. */
private fun scheme(
    base: ColorScheme, background: Color, tile: Color, text: Color, text2: Color, line: Color, soft: Color, chosen: Color, brand: Color, onBrand: Color,
) = base.copy(
    primary = brand, onPrimary = onBrand, primaryContainer = chosen, onPrimaryContainer = text,
    secondary = brand, onSecondary = onBrand, secondaryContainer = chosen, onSecondaryContainer = text,
    tertiary = brand, onTertiary = onBrand, tertiaryContainer = soft, onTertiaryContainer = text,
    background = background, onBackground = text, surface = background, onSurface = text,
    surfaceVariant = soft, onSurfaceVariant = text2, surfaceTint = tile, outline = text2, outlineVariant = line,
    surfaceBright = tile, surfaceDim = background,
    surfaceContainerLowest = tile, surfaceContainerLow = tile, surfaceContainer = tile, surfaceContainerHigh = tile, surfaceContainerHighest = soft,
)

fun enamelLook(accent: Accent, dark: Boolean): Look = when (accent) {
    Accent.Enamel -> if (dark) Look(NightScheme, NightEnamel) else Look(DayScheme, DayEnamel)
    else -> enamelFrom(dynamicColorScheme(seedColor = accent.seed, isDark = dark, style = PaletteStyle.TonalSpot), dark)
}

/** White pieces on a tinted background with a colored rim, from any Material scheme (accents, wallpaper). */
fun enamelFrom(s: ColorScheme, dark: Boolean): Look {
    val scheme = scheme(
        s, background = if (dark) s.surfaceContainerLowest else s.surfaceDim, tile = if (dark) s.surfaceContainer else s.surfaceContainerLowest,
        text = s.onSurface, text2 = s.onSurfaceVariant, line = s.outlineVariant,
        soft = if (dark) s.surfaceContainerHighest else s.surfaceContainerHigh, chosen = s.secondaryContainer, brand = s.primary, onBrand = s.onPrimary,
    ).copy(onPrimaryContainer = s.onSecondaryContainer, onSecondaryContainer = s.onSecondaryContainer)
    return Look(scheme, (if (dark) NightEnamel else DayEnamel).copy(rim = s.primary))
}

val EnamelShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp), extraLarge = RoundedCornerShape(26.dp),
)

private val AlegreyaSans = FontFamily(
    Font(R.font.alegreya_sans_regular, FontWeight.Normal), Font(R.font.alegreya_sans_medium, FontWeight.Medium),
    Font(R.font.alegreya_sans_bold, FontWeight.Bold), Font(R.font.alegreya_sans_extrabold, FontWeight.ExtraBold),
)

/** Digits that share a baseline and a width, for amounts in columns. The font's own are old-style. */
const val TABULAR = "lnum, tnum"

val EnamelTypography = Typography().run {
    // Alegreya Sans has small lowercase letters: everything goes a bit larger than Material's sizes
    fun TextStyle.enamel(weight: FontWeight, scale: Float = 1.1f): TextStyle {
        fun TextUnit.by(k: Float) = this * k
        return copy(fontFamily = AlegreyaSans, fontWeight = weight, fontSize = fontSize.by(scale), letterSpacing = letterSpacing * 0, fontFeatureSettings = "lnum")
    }
    copy(
        displayLarge = displayLarge.enamel(FontWeight.ExtraBold), displayMedium = displayMedium.enamel(FontWeight.ExtraBold), displaySmall = displaySmall.enamel(FontWeight.ExtraBold),
        headlineLarge = headlineLarge.enamel(FontWeight.ExtraBold, 1.2f), headlineMedium = headlineMedium.enamel(FontWeight.ExtraBold), headlineSmall = headlineSmall.enamel(FontWeight.Bold),
        titleLarge = titleLarge.enamel(FontWeight.Bold), titleMedium = titleMedium.enamel(FontWeight.Bold, 1.15f), titleSmall = titleSmall.enamel(FontWeight.Bold, 1.15f),
        bodyLarge = bodyLarge.enamel(FontWeight.Normal), bodyMedium = bodyMedium.enamel(FontWeight.Normal), bodySmall = bodySmall.enamel(FontWeight.Normal, 1.15f),
        labelLarge = labelLarge.enamel(FontWeight.Bold, 1.15f), labelMedium = labelMedium.enamel(FontWeight.Medium, 1.12f), labelSmall = labelSmall.enamel(FontWeight.Medium, 1.12f),
    )
}
