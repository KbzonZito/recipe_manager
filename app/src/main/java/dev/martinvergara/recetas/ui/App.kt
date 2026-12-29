package dev.martinvergara.recetas.ui

import android.net.Uri
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.shopping.Shopping
import dev.martinvergara.recetas.data.RecipeCard
import dev.martinvergara.recetas.data.RecipeDraft
import dev.martinvergara.recetas.intake.Files
import dev.martinvergara.recetas.intake.Intake
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.ui.components.LocalPlateTravel
import dev.martinvergara.recetas.ui.components.LocalSnacks
import dev.martinvergara.recetas.ui.components.Snacks
import dev.martinvergara.recetas.ui.dough.DoughCookScreen
import dev.martinvergara.recetas.ui.intake.InboxScreen
import dev.martinvergara.recetas.ui.intake.ScanScreen
import dev.martinvergara.recetas.ui.plan.DiaryScreen
import dev.martinvergara.recetas.ui.plan.PantryScreen
import dev.martinvergara.recetas.ui.plan.TogetherScreen
import dev.martinvergara.recetas.ui.plan.WeekScreen
import dev.martinvergara.recetas.ui.recipes.CookModeScreen
import dev.martinvergara.recetas.ui.recipes.ImportScreen
import dev.martinvergara.recetas.ui.recipes.RecipeDetailScreen
import dev.martinvergara.recetas.ui.recipes.RecipeEditScreen
import dev.martinvergara.recetas.ui.tools.ConverterScreen
import dev.martinvergara.recetas.ui.tools.SettingsScreen
import dev.martinvergara.recetas.ui.tools.TablesScreen
import dev.martinvergara.recetas.ui.tools.TimersScreen
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.add

@Serializable data object MainRoute : NavKey
@Serializable data class RecipeRoute(val id: Long) : NavKey
/** Editing a recipe; [draftKey] points to a prepared draft (from an import) in [Drafts]. */
@Serializable data class EditRoute(val id: Long = 0, val draftKey: String? = null) : NavKey
@Serializable data class ImportRoute(val text: String = "", val pasteMode: Boolean = false, val dictate: Boolean = false) : NavKey
/** Pages of a recipe to photograph, or to choose from a PDF ([pdf] is its uri). */
@Serializable data class ScanRoute(val camera: Boolean = false, val pdf: String? = null) : NavKey
/** What waits to become a recipe; [open] goes to the editor by itself when it is read. */
@Serializable data class InboxRoute(val open: Long = 0) : NavKey
@Serializable data class CookRoute(val id: Long, val factor: Double = 1.0) : NavKey
/** Cook mode for the dough on the calculator. */
@Serializable data object DoughCookRoute : NavKey
@Serializable data object TimersRoute : NavKey
@Serializable data object ConverterRoute : NavKey
@Serializable data object TablesRoute : NavKey
@Serializable data object SettingsRoute : NavKey
@Serializable data object WeekRoute : NavKey
@Serializable data object PantryRoute : NavKey
/** What was cooked; [edit] is an entry to write on. */
@Serializable data class DiaryRoute(val edit: Long = 0) : NavKey
/** Several recipes ready at once, starting with [first]. */
@Serializable data class TogetherRoute(val first: Long = 0) : NavKey

/** Something the activity was asked to do from outside (share, notification, shortcut). */
sealed interface AppRequest {
    data class Import(val text: String) : AppRequest
    data class Files(val uris: List<Uri>) : AppRequest
    data class Recipe(val id: Long) : AppRequest
    data object Timers : AppRequest
    data object Dough : AppRequest
}

/** Imported drafts waiting for the editor, kept in memory only. */
object Drafts {
    private val drafts = HashMap<String, Pair<RecipeDraft, ImportInfo?>>()
    fun put(draft: RecipeDraft, info: ImportInfo?): String = java.util.UUID.randomUUID().toString().also { drafts[it] = draft to info }
    fun get(key: String?): Pair<RecipeDraft, ImportInfo?>? = key?.let { drafts[it] }
}

/** What the editor tells the user about an import, and where it came from. */
data class ImportInfo(
    val converted: Int = 0,
    val approximate: List<String> = emptyList(),
    val doubts: List<String> = emptyList(),
    /** What the assistant changed and why. */
    val note: String = "",
    /** The original: page images, or the text. */
    val pages: List<String> = emptyList(),
    val text: String = "",
    /** Leaves "To review" when it is saved. */
    val inboxId: Long = 0,
)

enum class Tab { Recipes, Dough, Shopping, Tools }

class Navigator(private val backStack: MutableList<NavKey>, selected: MutableState<Long?>, private val selectTab: (Tab) -> Unit) {
    /** Room for the list and a recipe side by side. */
    var wide by mutableStateOf(false)

    /** The recipe next to the list, when [wide]. */
    var selected by selected

    /** A recipe that was just saved, until its plate settles in the list. */
    var landed by mutableStateOf<Long?>(null)

    /** The card that was tapped, so its plate shows before the whole recipe is read. */
    var peek: RecipeCard? = null
        private set

    fun openRecipe(card: RecipeCard) {
        peek = card
        if (wide) selected = card.recipe.id else open(RecipeRoute(card.recipe.id))
    }

    /** Opens a recipe from anywhere: next to the list when that is what shows. */
    fun showRecipe(id: Long) {
        if (wide && backStack.size == 1) selected = id else open(RecipeRoute(id))
    }

    fun recipeAdded(id: Long) {
        landed = id
        selected = id
        home(Tab.Recipes)
    }


    fun open(route: NavKey) {
        backStack.add(route)
    }

    /** Replaces the current screen (import → editor). */
    fun replace(route: NavKey) {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        backStack.add(route)
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun home(tab: Tab) {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        selectTab(tab)
    }
}

private const val DURATION = 340

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RecetasApp(
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    request: AppRequest?,
    onRequestHandled: () -> Unit,
) {
    val backStack = rememberNavBackStack(MainRoute)
    val startTab = LocalAppSettings.current.startTab
    val tabState = rememberSaveable { mutableIntStateOf(startTab.ordinal) }
    val selected = rememberSaveable { mutableStateOf<Long?>(null) }
    val navigator = remember(backStack) { Navigator(backStack, selected) { tabState.intValue = it.ordinal } }
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    SideEffect { navigator.wide = width >= 840.dp }
    val snackbarHost = remember { SnackbarHostState() }
    val snacks = remember { Snacks(snackbarHost) }

    val notRecipe = stringResource(R.string.file_not_recipe)
    LaunchedEffect(request) {
        when (val r = request) {
            is AppRequest.Import -> navigator.open(InboxRoute(Intake.addText(r.text)))
            is AppRequest.Files -> openFiles(r.uris, navigator) { snacks.show(notRecipe) }
            is AppRequest.Recipe -> { navigator.home(Tab.Recipes); navigator.showRecipe(r.id) }
            AppRequest.Timers -> navigator.open(TimersRoute)
            AppRequest.Dough -> navigator.home(Tab.Dough)
            null -> {}
        }
        if (request != null) onRequestHandled()
    }

    CompositionLocalProvider(LocalSnacks provides snacks) {
        // The surface paints the theme background and sets the default text color for every screen
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Box(Modifier.fillMaxSize()) {
                SharedTransitionLayout { CompositionLocalProvider(LocalPlateTravel provides this) { NavDisplay(
                    backStack = backStack,
                    onBack = navigator::back,
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                    transitionSpec = { forward() },
                    popTransitionSpec = { backward() },
                    predictivePopTransitionSpec = { backward() },
                    entryProvider = entryProvider {
                        entry<MainRoute> { MainScreen(navigator, tabState, onUpdateSettings) }
                        // Only fades: what moves is the plate, from the list to its place on the page
                        entry<RecipeRoute>(
                            metadata = NavDisplay.transitionSpec { fade() } + NavDisplay.popTransitionSpec { fade() } + NavDisplay.predictivePopTransitionSpec { fade() },
                        ) { RecipeDetailScreen(it.id, navigator) }
                        entry<EditRoute> { RecipeEditScreen(it.id, it.draftKey, navigator) }
                        entry<ImportRoute> { ImportScreen(it.text, it.pasteMode, it.dictate, navigator) }
                        entry<ScanRoute> { ScanScreen(it.camera, it.pdf, navigator) }
                        entry<InboxRoute> { InboxScreen(it.open, navigator) }
                        entry<CookRoute> { CookModeScreen(it.id, it.factor, navigator) }
                        entry<DoughCookRoute> { DoughCookScreen(navigator) }
                        entry<TimersRoute> { TimersScreen(navigator) }
                        entry<ConverterRoute> { ConverterScreen(navigator) }
                        entry<TablesRoute> { TablesScreen(navigator) }
                        entry<WeekRoute> { WeekScreen(navigator) }
                        entry<PantryRoute> { PantryScreen(navigator) }
                        entry<DiaryRoute> { DiaryScreen(it.edit, navigator) }
                        entry<TogetherRoute> { TogetherScreen(it.first, navigator) }
                        entry<SettingsRoute> { SettingsScreen(navigator, onUpdateSettings) }
                    },
                ) } }
                // Content scrolls under the transparent status bar: keep the clock readable
                Box(
                    Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(MaterialTheme.colorScheme.surface),
                )
                SnackbarHost(
                    snackbarHost,
                    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = 164.dp),
                )
            }
        }
    }
}

/** Files from the picker or from another app: a PDF shows its pages, the rest goes to review. */
suspend fun openFiles(uris: List<Uri>, navigator: Navigator, onNothing: suspend () -> Unit) {
    val pdf = uris.singleOrNull()?.let { uri -> withContext(Dispatchers.IO) { Files.isPdf(uri) } } == true
    if (pdf) return navigator.open(ScanRoute(pdf = uris.single().toString()))
    val added = withContext(Dispatchers.IO) { Intake.addFiles(uris) }
    if (added.isEmpty()) onNothing() else navigator.open(InboxRoute(added.singleOrNull() ?: 0))
}

private fun fade(): ContentTransform = fadeIn(tween(220, delayMillis = 120)) togetherWith fadeOut(tween(140))

// Forward: the new screen grows in from slightly smaller; back: it shrinks away
private fun forward(): ContentTransform =
    (fadeIn(tween(DURATION, easing = FastOutSlowInEasing)) +
        scaleIn(tween(DURATION, easing = FastOutSlowInEasing), initialScale = 0.92f)) togetherWith
        (fadeOut(tween(DURATION / 2)) + scaleOut(tween(DURATION), targetScale = 1.04f))

private fun backward(): ContentTransform =
    (fadeIn(tween(DURATION)) + scaleIn(tween(DURATION), initialScale = 1.04f)) togetherWith
        (fadeOut(tween(DURATION / 2)) + scaleOut(tween(DURATION, easing = FastOutSlowInEasing), targetScale = 0.92f))
