package dev.martinvergara.recetas.settings

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.martinvergara.recetas.core.units.VolumeSystem
import dev.martinvergara.recetas.ui.Tab
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { System, Light, Dark }

/** Color of the enamel rim, offered when wallpaper colors are off. [Enamel] is the app's own blue. */
enum class Accent(val seed: Color) {
    Enamel(Color(0xFF1B3F7A)),
    Terracotta(Color(0xFFB33A1E)),
    Basil(Color(0xFF3D7A3A)),
    Saffron(Color(0xFFE0A100)),
    Olive(Color(0xFF6B6B2A)),
    Plum(Color(0xFF7B3F6E)),
    Ocean(Color(0xFF1F6FA3)),
}

enum class Hand { Right, Left }

enum class Density { Comfortable, Compact }

/** Tabs that can leave the bar. */
val OptionalTabs = listOf(Tab.Dough, Tab.Shopping)

enum class RecipeLayout { Grid, List }

/** Cup used when a recipe says "cup" and its origin does not tell (240 ml US, 250 ml metric). */
enum class CupSize(val system: VolumeSystem) { Us(VolumeSystem.US), Metric(VolumeSystem.METRIC) }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = false,
    val accent: Accent = Accent.Enamel,
    val hand: Hand = Hand.Right,
    val density: Density = Density.Comfortable,
    val layout: RecipeLayout = RecipeLayout.List,
    /** What the app opens on. */
    val startTab: Tab = Tab.Recipes,
    /** Tabs taken out of the bar; they wait in Tools. Recipes and Tools always stay. */
    val hiddenTabs: Set<Tab> = emptySet(),
    val cup: CupSize = CupSize.Us,
    /** "≈ 1 tbsp" next to small volumes. */
    val spoonHints: Boolean = true,
    val haptics: Boolean = true,
    /** Shopping list hides salt, oil, water… */
    val hideStaples: Boolean = true,
    /** Folder (SAF tree) for the weekly automatic backup; null = off. */
    val backupFolder: String? = null,
    val lastBackupAt: Long = 0,
    val keepScreenOnCooking: Boolean = true,
    /** Dough calculator with flour blends, preferments, water temperature… */
    val advancedDough: Boolean = false,
    /** Read each step aloud in cook mode. */
    val readAloud: Boolean = false,
    /** The most the assistant may spend in a month, in cents of a dollar. */
    val aiCapCents: Int = 100,
    /** Spent in [aiMonth] ("2026-12"), in millionths of a dollar. */
    val aiSpent: Long = 0,
    val aiMonth: String = "",
)

val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.dataStore.data.map { it.read() }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p -> p.write(transform(p.read())) }
    }
}

private object Keys {
    val theme = stringPreferencesKey("theme")
    val dynamicColor = booleanPreferencesKey("dynamic_color")
    val accent = stringPreferencesKey("accent")
    val hand = stringPreferencesKey("hand")
    val density = stringPreferencesKey("density")
    val layout = stringPreferencesKey("layout")
    val startTab = stringPreferencesKey("start_tab")
    val hiddenTabs = stringSetPreferencesKey("hidden_tabs")
    val cup = stringPreferencesKey("cup")
    val spoonHints = booleanPreferencesKey("spoon_hints")
    val haptics = booleanPreferencesKey("haptics")
    val hideStaples = booleanPreferencesKey("hide_staples")
    val backupFolder = stringPreferencesKey("backup_folder")
    val lastBackupAt = longPreferencesKey("last_backup_at")
    val keepScreenOn = booleanPreferencesKey("keep_screen_on")
    val advancedDough = booleanPreferencesKey("advanced_dough")
    val readAloud = booleanPreferencesKey("read_aloud")
    val aiCap = intPreferencesKey("ai_cap")
    val aiSpent = longPreferencesKey("ai_spent")
    val aiMonth = stringPreferencesKey("ai_month")
    /** Written since 0.2, when the app got its own colors (2); 3 since recipes are plates. */
    val look = intPreferencesKey("look")
}

internal fun Preferences.read(): AppSettings {
    val d = AppSettings()
    return AppSettings(
        themeMode = this[Keys.theme].toEnum(d.themeMode),
        // 0.1 saved "wallpaper colors" as on for everyone, chosen or not: those move to the new look.
        // Turning it off was a choice, so that accent stays.
        dynamicColor = if (this[Keys.look] == null) d.dynamicColor else this[Keys.dynamicColor] ?: d.dynamicColor,
        accent = if (this[Keys.look] == null && this[Keys.dynamicColor] != false) d.accent else this[Keys.accent].toEnum(d.accent),
        hand = this[Keys.hand].toEnum(d.hand),
        density = this[Keys.density].toEnum(d.density),
        // Until 0.2 the grid was the default and got saved along with any other change
        layout = if ((this[Keys.look] ?: 0) < 3) d.layout else this[Keys.layout].toEnum(d.layout),
        startTab = this[Keys.startTab].toEnum(d.startTab),
        hiddenTabs = OptionalTabs.filterTo(mutableSetOf()) { it.name in this[Keys.hiddenTabs].orEmpty() },
        cup = this[Keys.cup].toEnum(d.cup),
        spoonHints = this[Keys.spoonHints] ?: d.spoonHints,
        haptics = this[Keys.haptics] ?: d.haptics,
        hideStaples = this[Keys.hideStaples] ?: d.hideStaples,
        backupFolder = this[Keys.backupFolder],
        lastBackupAt = this[Keys.lastBackupAt] ?: 0,
        keepScreenOnCooking = this[Keys.keepScreenOn] ?: d.keepScreenOnCooking,
        advancedDough = this[Keys.advancedDough] ?: d.advancedDough,
        readAloud = this[Keys.readAloud] ?: d.readAloud,
        aiCapCents = this[Keys.aiCap] ?: d.aiCapCents,
        aiSpent = this[Keys.aiSpent] ?: 0,
        aiMonth = this[Keys.aiMonth].orEmpty(),
    )
}

internal fun MutablePreferences.write(s: AppSettings) {
    this[Keys.theme] = s.themeMode.name
    this[Keys.dynamicColor] = s.dynamicColor
    this[Keys.accent] = s.accent.name
    this[Keys.hand] = s.hand.name
    this[Keys.density] = s.density.name
    this[Keys.layout] = s.layout.name
    this[Keys.startTab] = s.startTab.name
    this[Keys.hiddenTabs] = s.hiddenTabs.map { it.name }.toSet()
    this[Keys.cup] = s.cup.name
    this[Keys.spoonHints] = s.spoonHints
    this[Keys.haptics] = s.haptics
    this[Keys.hideStaples] = s.hideStaples
    if (s.backupFolder != null) this[Keys.backupFolder] = s.backupFolder else remove(Keys.backupFolder)
    this[Keys.lastBackupAt] = s.lastBackupAt
    this[Keys.keepScreenOn] = s.keepScreenOnCooking
    this[Keys.advancedDough] = s.advancedDough
    this[Keys.readAloud] = s.readAloud
    this[Keys.aiCap] = s.aiCapCents
    this[Keys.aiSpent] = s.aiSpent
    this[Keys.aiMonth] = s.aiMonth
    this[Keys.look] = 3
}

/** Stored enum name back to its value; unknown names (renamed in an update) fall back to [default]. */
internal inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
    this?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
