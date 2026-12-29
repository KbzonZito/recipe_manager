package dev.martinvergara.recetas.ui.tools

import androidx.compose.foundation.selection.toggleable
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import dev.martinvergara.recetas.BuildConfig
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.backup.Backup
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.settings.Accent
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.CupSize
import dev.martinvergara.recetas.settings.Density
import dev.martinvergara.recetas.settings.Hand
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.settings.RecipeLayout
import dev.martinvergara.recetas.settings.ThemeMode
import dev.martinvergara.recetas.ui.Navigator
import dev.martinvergara.recetas.ui.Tab
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.PillChoice
import dev.martinvergara.recetas.ui.components.decimalSeparator
import dev.martinvergara.recetas.ui.components.isSpanish
import dev.martinvergara.recetas.ui.recipes.FlowChips
import dev.martinvergara.recetas.ui.recipes.exportNotes
import dev.martinvergara.recetas.ui.theme.enamelLook
import dev.martinvergara.recetas.ui.theme.isDark
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(navigator: Navigator, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val s = LocalAppSettings.current
    val dark = s.isDark()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snacks = LocalSnacks.current
    val exportedMsg = stringResource(R.string.backup_exported)
    val importedFmt = stringResource(R.string.backup_imported)
    val failedMsg = stringResource(R.string.backup_failed)
    val autoOnMsg = stringResource(R.string.auto_backup_on)

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { Backup.export(context, uri) }
                .onSuccess { snacks.show(String.format(exportedMsg, it)) }
                .onFailure { snacks.show(failedMsg) }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { Backup.import(context, uri) }
                .onSuccess { snacks.show(String.format(importedFmt, it.recipes, it.formulas, it.skipped)) }
                .onFailure { snacks.show(failedMsg) }
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        onUpdate { it.copy(backupFolder = uri.toString()) }
        Backup.schedule(context, true)
        scope.launch {
            if (Backup.exportToFolder(context, uri.toString())) {
                onUpdate { it.copy(lastBackupAt = System.currentTimeMillis()) }
                snacks.show(autoOnMsg)
            } else snacks.show(failedMsg)
        }
    }

    val spanish = isSpanish()
    val decimal = decimalSeparator()
    val notesFmt = stringResource(R.string.notes_exported)
    val notesFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { exportNotes(context, uri, spanish, decimal) }
                .onSuccess { snacks.show(String.format(notesFmt, it)) }
                .onFailure { snacks.show(failedMsg) }
        }
    }

    ToolScaffold(stringResource(R.string.settings), navigator::back) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            Header(stringResource(R.string.settings_personalize))
            Segmented(
                listOf(ThemeMode.System to stringResource(R.string.follow_system), ThemeMode.Light to stringResource(R.string.theme_light), ThemeMode.Dark to stringResource(R.string.theme_dark)),
                s.themeMode,
            ) { m -> onUpdate { it.copy(themeMode = m) } }
            Toggle(stringResource(R.string.dynamic_color), stringResource(R.string.dynamic_color_body), s.dynamicColor) { v -> onUpdate { it.copy(dynamicColor = v) } }
            if (!s.dynamicColor) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Accent.entries.forEach { a ->
                        // Each option is a small enamel plate with that rim
                        val rim = remember(a, dark) { enamelLook(a, dark).enamel.rim }
                        val name = stringResource(accentName(a))
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer).border(5.dp, rim, CircleShape)
                                .selectable(a == s.accent, role = Role.RadioButton) { onUpdate { it.copy(accent = a) } }
                                .semantics { contentDescription = name },
                            contentAlignment = Alignment.Center,
                        ) { if (a == s.accent) Icon(Icons.Rounded.Check, null, tint = rim) }
                    }
                }
            }
            Label(stringResource(R.string.density))
            Segmented(listOf(Density.Comfortable to stringResource(R.string.density_comfortable), Density.Compact to stringResource(R.string.density_compact)), s.density) { d -> onUpdate { it.copy(density = d) } }
            Label(stringResource(R.string.layout))
            Segmented(listOf(RecipeLayout.List to stringResource(R.string.layout_list), RecipeLayout.Grid to stringResource(R.string.layout_grid)), s.layout) { l -> onUpdate { it.copy(layout = l) } }
            Label(stringResource(R.string.hand))
            Segmented(listOf(Hand.Right to stringResource(R.string.hand_right), Hand.Left to stringResource(R.string.hand_left)), s.hand) { h -> onUpdate { it.copy(hand = h) } }
            Label(stringResource(R.string.start_tab))
            Segmented(
                listOf(Tab.Recipes to stringResource(R.string.tab_recipes), Tab.Dough to stringResource(R.string.tab_dough), Tab.Shopping to stringResource(R.string.tab_shopping), Tab.Tools to stringResource(R.string.tab_tools)),
                s.startTab,
            ) { t -> onUpdate { it.copy(startTab = t) } }
            Toggle(stringResource(R.string.bar_dough), stringResource(R.string.bar_body), Tab.Dough !in s.hiddenTabs) { v -> onUpdate { it.copy(hiddenTabs = if (v) it.hiddenTabs - Tab.Dough else it.hiddenTabs + Tab.Dough) } }
            Toggle(stringResource(R.string.bar_shopping), stringResource(R.string.bar_body), Tab.Shopping !in s.hiddenTabs) { v -> onUpdate { it.copy(hiddenTabs = if (v) it.hiddenTabs - Tab.Shopping else it.hiddenTabs + Tab.Shopping) } }

            Header(stringResource(R.string.settings_language))
            val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            Segmented(
                listOf("" to stringResource(R.string.follow_system), "en" to "English", "es" to "Español"),
                selected = when { current.startsWith("es") -> "es"; current.startsWith("en") -> "en"; else -> "" },
            ) { tag -> AppCompatDelegate.setApplicationLocales(if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)) }

            Header(stringResource(R.string.settings_kitchen))
            Label(stringResource(R.string.cup_size))
            Segmented(listOf(CupSize.Us to stringResource(R.string.cup_us), CupSize.Metric to stringResource(R.string.cup_metric)), s.cup) { c -> onUpdate { it.copy(cup = c) } }
            Toggle(stringResource(R.string.spoon_hints), stringResource(R.string.spoon_hints_body), s.spoonHints) { v -> onUpdate { it.copy(spoonHints = v) } }
            Toggle(stringResource(R.string.advanced_dough), stringResource(R.string.advanced_dough_body), s.advancedDough) { v -> onUpdate { it.copy(advancedDough = v) } }
            Toggle(stringResource(R.string.keep_screen_on), stringResource(R.string.keep_screen_on_body), s.keepScreenOnCooking) { v -> onUpdate { it.copy(keepScreenOnCooking = v) } }
            Toggle(stringResource(R.string.haptics), stringResource(R.string.haptics_body), s.haptics) { v -> onUpdate { it.copy(haptics = v) } }

            Header(stringResource(R.string.settings_assistant))
            AssistantSettings(onUpdate)

            Header(stringResource(R.string.settings_backup))
            Text(stringResource(R.string.backup_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
            FlowChips(listOf(0, 1)) { i ->
                if (i == 0) FilledTonalButton(onClick = { exporter.launch(Backup.fileName()) }, modifier = Modifier.padding(start = 16.dp)) { Text(stringResource(R.string.export_backup)) }
                else OutlinedButton(onClick = { importer.launch(arrayOf("application/zip", "application/octet-stream")) }) { Text(stringResource(R.string.import_backup)) }
            }
            ListItem(
                headlineContent = { Text(stringResource(R.string.auto_backup)) },
                supportingContent = {
                    Text(
                        if (s.backupFolder == null) stringResource(R.string.auto_backup_off)
                        else stringResource(R.string.auto_backup_last, if (s.lastBackupAt > 0) android.text.format.DateFormat.getMediumDateFormat(context).format(s.lastBackupAt) else "—"),
                    )
                },
                trailingContent = {
                    if (s.backupFolder == null) TextButton(onClick = { folderPicker.launch(null) }) { Text(stringResource(R.string.choose_folder)) }
                    else TextButton(onClick = { onUpdate { it.copy(backupFolder = null) }; Backup.schedule(context, false) }) { Text(stringResource(R.string.turn_off)) }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.export_notes)) },
                supportingContent = { Text(stringResource(R.string.export_notes_body)) },
                trailingContent = { TextButton(onClick = { notesFolder.launch(null) }) { Text(stringResource(R.string.choose_folder)) } },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )

            Header(stringResource(R.string.about))
            ListItem(
                headlineContent = { Text(stringResource(R.string.app_name)) },
                supportingContent = { Text(stringResource(R.string.about_body, BuildConfig.VERSION_NAME)) },
                modifier = Modifier.clickable { context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/KbzonZito/recipe_manager".toUri())) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
        }
    }
}

private fun accentName(a: Accent) = when (a) {
    Accent.Enamel -> R.string.accent_enamel
    Accent.Terracotta -> R.string.accent_terracotta
    Accent.Basil -> R.string.accent_basil
    Accent.Saffron -> R.string.accent_saffron
    Accent.Olive -> R.string.accent_olive
    Accent.Plum -> R.string.accent_plum
    Accent.Ocean -> R.string.accent_ocean
}

@Composable
private fun Header(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 8.dp).semantics { heading() })
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp))
}

@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(if (options.size == 4) 2 else 3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (value, label) -> PillChoice(label, value == selected, Modifier.weight(1f)) { onSelect(value) } }
            }
        }
    }
}

@Composable
private fun Toggle(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(body) },
        trailingContent = { Switch(checked, null) },
        // One control for the screen reader: the name with its switch
        modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}
