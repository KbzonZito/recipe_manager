package dev.martinvergara.recetas

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.martinvergara.recetas.settings.AppSettings
import dev.martinvergara.recetas.settings.LocalAppSettings
import dev.martinvergara.recetas.timers.Timers
import dev.martinvergara.recetas.ui.AppRequest
import dev.martinvergara.recetas.ui.RecetasApp
import dev.martinvergara.recetas.ui.theme.RecetasTheme
import dev.martinvergara.recetas.ui.theme.isDark
import kotlinx.coroutines.launch

// AppCompatActivity: lets the in-app language picker work on every Android version
class MainActivity : AppCompatActivity() {
    private var request by mutableStateOf<AppRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)

        setContent {
            val loaded: AppSettings? by Graph.settings.settings.collectAsStateWithLifecycle(initialValue = null)
            // Keep the splash until settings load, so the theme never flashes
            splash.setKeepOnScreenCondition { loaded == null }
            val settings = loaded ?: return@setContent
            val dark = settings.isDark()

            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            CompositionLocalProvider(LocalAppSettings provides settings) {
                RecetasTheme(settings) {
                    RecetasApp(
                        onUpdateSettings = { transform -> lifecycleScope.launch { Graph.settings.update(transform) } },
                        request = request,
                        onRequestHandled = { request = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** Only what another app hands over: a file path could point inside this one. */
    private fun foreign(uri: Uri) = uri.scheme == "content" && uri.authority != "$packageName.files"

    private fun handle(intent: Intent?) {
        intent ?: return
        request = when {
            intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SEND_MULTIPLE -> {
                val files = if (intent.action == Intent.ACTION_SEND) listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
                else IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
                val mine = files.filter { foreign(it) }
                if (mine.isNotEmpty()) AppRequest.Files(mine) else intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }?.let { AppRequest.Import(it) }
            }
            intent.data?.scheme == "recetario" && intent.data?.host == "recipe" -> intent.data?.lastPathSegment?.toLongOrNull()?.let { AppRequest.Recipe(it) }
            intent.action == Intent.ACTION_VIEW && intent.data?.let { foreign(it) } == true -> AppRequest.Files(listOf(intent.data!!))
            intent.getBooleanExtra(Timers.EXTRA_OPEN_TIMERS, false) -> AppRequest.Timers
            intent.data?.host == "dough" -> AppRequest.Dough
            intent.data?.host == "timers" -> AppRequest.Timers
            else -> null
        } ?: request
        intent.removeExtra(Timers.EXTRA_OPEN_TIMERS)
    }
}
