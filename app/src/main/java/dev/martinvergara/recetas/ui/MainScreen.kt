package dev.martinvergara.recetas.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.LocalPizza
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.components.enamelTop
import dev.martinvergara.recetas.ui.components.rememberHaptic
import dev.martinvergara.recetas.ui.components.FitText
import dev.martinvergara.recetas.ui.dough.DoughScreen
import dev.martinvergara.recetas.ui.recipes.RecipesScreen
import dev.martinvergara.recetas.ui.shopping.ShoppingScreen
import dev.martinvergara.recetas.ui.theme.LocalEnamel
import dev.martinvergara.recetas.ui.tools.ToolsScreen

@OptIn(ExperimentalLayoutApi::class)
/** The four tabs, with the bar at the bottom where the thumb is. */
@Composable
fun MainScreen(
    navigator: Navigator,
    tabState: MutableIntState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val tab = Tab.entries[tabState.intValue]
    val onTab: (Tab) -> Unit = { tabState.intValue = it.ordinal }
    val haptic = rememberHaptic()
    val hideStaples = LocalAppSettings.current.hideStaples
    val hidden = LocalAppSettings.current.hiddenTabs
    // A tab that left the bar opens from Tools, so back returns there
    BackHandler(tab in hidden) { onTab(Tab.Tools) }
    val shoppingCount by remember { Graph.db.shopping().observe() }.collectAsStateWithLifecycle(emptyList())
    val timers by remember { Graph.db.timers().observe() }.collectAsStateWithLifecycle(emptyList())
    val pending = shoppingCount.count { !it.checked && !(hideStaples && Shopping.isStaple(it.name)) }

    // While typing, the keyboard takes the place of the bar
    val typing = WindowInsets.isImeVisible
    Column(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally(tween(260)) { it / 8 * dir } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(200)) { -it / 8 * dir } + fadeOut(tween(160)))
                },
                label = "tab",
            ) { current ->
                when (current) {
                    Tab.Recipes -> RecipesScreen(navigator, onUpdateSettings)
                    Tab.Dough -> DoughScreen(navigator, onUpdateSettings)
                    Tab.Shopping -> ShoppingScreen(navigator, onUpdateSettings)
                    Tab.Tools -> ToolsScreen(navigator)
                }
            }
        }
        // Most tabs bring their own panel, and the bar is the bottom of it
        if (!typing) NavigationBar(
            containerColor = Color.Transparent,
            modifier = if (tab != Tab.Tools) Modifier.background(MaterialTheme.colorScheme.surfaceContainer) else Modifier.enamelTop(),
        ) {
            Tab.entries.filter { it !in hidden }.forEach { t ->
                val selected = t == if (tab in hidden) Tab.Tools else tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { haptic(); onTab(t) },
                    icon = {
                        when (t) {
                            Tab.Recipes -> Icon(if (selected) Icons.AutoMirrored.Rounded.MenuBook else Icons.AutoMirrored.Outlined.MenuBook, null)
                            Tab.Dough -> Icon(if (selected) Icons.Rounded.LocalPizza else Icons.Outlined.LocalPizza, null)
                            Tab.Shopping -> BadgedBox(badge = { if (pending > 0) Badge { Text("$pending") } }) {
                                Icon(if (selected) Icons.Rounded.ShoppingCart else Icons.Outlined.ShoppingCart, null)
                            }
                            Tab.Tools -> BadgedBox(badge = { if (timers.isNotEmpty()) Badge(containerColor = LocalEnamel.current.heat, contentColor = LocalEnamel.current.onHeat) { Text("${timers.size}") } }) {
                                Icon(if (selected) Icons.Rounded.Handyman else Icons.Outlined.Handyman, null)
                            }
                        }
                    },
                    label = {
                        FitText(
                            stringResource(
                                when (t) {
                                    Tab.Recipes -> R.string.tab_recipes
                                    Tab.Dough -> R.string.tab_dough
                                    Tab.Shopping -> R.string.tab_shopping
                                    Tab.Tools -> R.string.tab_tools
                                },
                            ),
                        )
                    },
                )
            }
        }
    }
}
