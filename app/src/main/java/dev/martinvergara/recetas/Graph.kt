package dev.martinvergara.recetas

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.crossfade
import dev.martinvergara.recetas.ai.Assistant
import dev.martinvergara.recetas.backup.Backup
import dev.martinvergara.recetas.data.AppDatabase
import dev.martinvergara.recetas.data.PhotoStore
import dev.martinvergara.recetas.intake.Intake
import dev.martinvergara.recetas.data.RecipeRepository
import dev.martinvergara.recetas.settings.SettingsRepository
import dev.martinvergara.recetas.timers.Timers
import dev.martinvergara.recetas.widget.TodayWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The app's shared objects, created once. Small enough that a DI framework would cost more than it gives. */
object Graph {
    lateinit var app: Context
        private set
    val db by lazy { AppDatabase.create(app) }
    val settings by lazy { SettingsRepository(app) }
    val photos by lazy { PhotoStore(app) }
    /** Pages photographed or shared, big enough to read. */
    val pages by lazy { PhotoStore(app, "inbox", 2400) }
    val recipes by lazy { RecipeRepository(db, photos) }
    /** Work that must finish even if the screen that started it goes away (saving, deleting). */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(context: Context) {
        app = context.applicationContext
    }
}

class RecetasApplication : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        Graph.init(this)
        Timers.createChannels(this)
        Assistant.init()
        TodayWidget.follow(this)
        Graph.scope.launch {
            Graph.recipes.purgeOrphanPhotos()
            Intake.purge()
            Backup.schedule(this@RecetasApplication, Graph.settings.settings.first().backupFolder != null)
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .crossfade(true)
            .build()
}
