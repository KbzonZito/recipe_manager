package dev.martinvergara.recetas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.martinvergara.recetas.settings.Accent
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.read
import dev.martinvergara.recetas.settings.write
import dev.martinvergara.recetas.ui.theme.enamelLook
import androidx.datastore.preferences.core.intPreferencesKey
import dev.martinvergara.recetas.settings.RecipeLayout
import dev.martinvergara.recetas.ui.Tab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LookTest {
    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test fun everyPaletteIsReadable() {
        val problems = mutableListOf<String>()
        for (accent in Accent.entries) for (dark in listOf(false, true)) {
            val (s, e) = enamelLook(accent, dark)
            fun check(name: String, fg: Color, bg: Color, min: Double) {
                val c = contrast(fg, bg)
                if (c < min) problems += "$accent ${if (dark) "dark" else "light"} $name: %.2f < $min".format(c)
            }
            for ((name, bg) in listOf("background" to s.background, "tile" to s.surfaceContainer, "soft" to s.surfaceContainerHighest)) {
                check("text on $name", s.onSurface, bg, 4.5)
                check("secondary text on $name", s.onSurfaceVariant, bg, 4.5)
                check("brand on $name", s.primary, bg, 4.5)
                check("heat on $name", e.heat, bg, if (name == "soft") 3.0 else 4.0)
                check("error on $name", s.error, bg, if (name == "soft") 3.0 else 4.5)
            }
            check("rim on background", e.rim, s.background, 3.0)
            check("rim on tile", e.rim, s.surfaceContainer, 3.0)
            check("drawing over its fill", e.rim, s.secondaryContainer, 3.0)
            check("button", s.onPrimary, s.primary, 4.5)
            check("chosen", s.onSecondaryContainer, s.secondaryContainer, 4.5)
            check("container", s.onPrimaryContainer, s.primaryContainer, 4.5)
            check("heat button", e.onHeat, e.heat, 4.5)
            check("error container", s.onErrorContainer, s.errorContainer, 4.5)
            check("snackbar", s.inverseOnSurface, s.inverseSurface, 4.5)
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    private val dynamic = booleanPreferencesKey("dynamic_color")
    private val accent = stringPreferencesKey("accent")

    @Test fun settingsFrom01MoveToTheNewLook() {
        // Never opened settings, or changed something else: 0.1 wrote its defaults
        assertEquals(AppSettings(), mutablePreferencesOf().read())
        val untouched = mutablePreferencesOf(dynamic to true, accent to "Terracotta").read()
        assertEquals(false to Accent.Enamel, untouched.dynamicColor to untouched.accent)
        // Had picked a color
        val picked = mutablePreferencesOf(dynamic to false, accent to "Olive").read()
        assertEquals(false to Accent.Olive, picked.dynamicColor to picked.accent)
    }

    @Test fun choicesAfterTheUpdateStay() {
        val p = mutablePreferencesOf(dynamic to true, accent to "Terracotta")
        p.write(p.read().copy(dynamicColor = true, advancedDough = true))
        assertEquals(true, p.read().dynamicColor)
        assertEquals(true, p.read().advancedDough)
        p.write(p.read().copy(dynamicColor = false, accent = Accent.Plum))
        assertEquals(Accent.Plum, p.read().accent)
    }

    @Test fun recipesBecomePlatesOnce() {
        val layout = stringPreferencesKey("layout")
        // 0.2 saved the grid along with any other change
        val p = mutablePreferencesOf(intPreferencesKey("look") to 2, layout to "Grid", accent to "Plum")
        assertEquals(RecipeLayout.List, p.read().layout)
        assertEquals(Accent.Plum, p.read().accent)
        p.write(p.read().copy(layout = RecipeLayout.Grid, startTab = Tab.Dough, hiddenTabs = setOf(Tab.Shopping)))
        assertEquals(RecipeLayout.Grid, p.read().layout)
        assertEquals(Tab.Dough, p.read().startTab)
        assertEquals(setOf(Tab.Shopping), p.read().hiddenTabs)
    }
}
