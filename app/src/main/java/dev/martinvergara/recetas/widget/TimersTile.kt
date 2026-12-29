package dev.martinvergara.recetas.widget

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.net.toUri
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.MainActivity
import dev.martinvergara.recetas.R
import kotlinx.coroutines.launch

/** The timers, one swipe away with the hands full of flour. */
class TimersTile : TileService() {
    override fun onStartListening() {
        Graph.scope.launch {
            val running = Graph.db.timers().all().filter { !it.reminder }
            qsTile?.apply {
                state = if (running.isEmpty()) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
                subtitle = if (running.isEmpty()) null else resources.getQuantityString(R.plurals.active_timers, running.size, running.size)
                updateTile()
            }
        }
    }

    // The Intent version is the only one before Android 14
    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    override fun onClick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) startActivityAndCollapse(TodayWidget.open(this, "recetario://timers", 3))
        else startActivityAndCollapse(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_VIEW).setData("recetario://timers".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    companion object {
        fun refresh(context: Context) = requestListeningState(context, ComponentName(context, TimersTile::class.java))
    }
}
