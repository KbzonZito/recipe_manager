package dev.martinvergara.recetas.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import androidx.core.net.toUri
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.MainActivity
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.drawing.PlateDrawing
import dev.martinvergara.recetas.data.RecipeCard
import dev.martinvergara.recetas.data.TimerEntity
import dev.martinvergara.recetas.plan.suggestions
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** On the home screen: something to cook today and, while there is one, the next timer. */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Graph.scope.launch { try { refresh(context) } finally { pending.finish() } }
    }

    companion object {
        /** Keeps the widget and the tile up to date with what changes in the app. */
        @OptIn(FlowPreview::class)
        fun follow(context: Context) {
            combine(Graph.db.timers().observe(), Graph.recipes.cards) { _, _ -> }.debounce(600).onEach {
                runCatching { refresh(context); TimersTile.refresh(context) }
            }.launchIn(Graph.scope)
        }

        suspend fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidget::class.java))
            if (ids.isEmpty()) return
            val cards = Graph.recipes.cards.first()
            val pick = suggestions(cards, Graph.db.plan().pantry().map { it.name }, 1).firstOrNull()
            val card = cards.firstOrNull { it.recipe.id == pick?.id }
            val timer = Graph.db.timers().all().filter { !it.reminder && (it.endsAt ?: 0) > System.currentTimeMillis() }.minByOrNull { it.endsAt!! }
            manager.updateAppWidget(ids, views(context, card, timer))
        }

        fun views(context: Context, card: RecipeCard?, timer: TimerEntity?): RemoteViews = RemoteViews(context.packageName, R.layout.widget_today).apply {
            setTextViewText(R.id.title, card?.recipe?.title ?: context.getString(R.string.empty_recipes_title))
            setImageViewBitmap(R.id.plate, plate(context, card))
            setOnClickPendingIntent(android.R.id.background, open(context, if (card != null) "recetario://recipe/${card.recipe.id}" else null, 1))
            setViewVisibility(R.id.timer, if (timer == null) View.GONE else View.VISIBLE)
            if (timer != null) {
                setChronometer(R.id.timer, SystemClock.elapsedRealtime() + timer.endsAt!! - System.currentTimeMillis(), null, true)
                setContentDescription(R.id.timer, timer.label)
                setOnClickPendingIntent(R.id.timer, open(context, "recetario://timers", 2))
            } else setChronometer(R.id.timer, 0, null, false)
        }

        fun open(context: Context, uri: String?, code: Int): PendingIntent = PendingIntent.getActivity(
            context, code, Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).setData(uri?.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /** The recipe's plate as a picture: widgets draw no shapes of their own. */
        private fun plate(context: Context, card: RecipeCard?): Bitmap {
            val size = (56 * context.resources.displayMetrics.density).toInt()
            val out = createBitmap(size, size)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rim = 3 * context.resources.displayMetrics.density
            val middle = size / 2f
            canvas.drawCircle(middle, middle, middle, paint.apply { color = context.getColor(R.color.rim) })
            canvas.drawCircle(middle, middle, middle - rim, paint.apply { color = context.getColor(R.color.tile) })
            val photo = card?.photo?.let { name ->
                runCatching {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(Graph.photos.file(name))) { d, info, _ ->
                        val k = size.toFloat() / minOf(info.size.width, info.size.height)
                        d.setTargetSize((info.size.width * k).toInt().coerceAtLeast(1), (info.size.height * k).toInt().coerceAtLeast(1))
                        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                }.getOrNull()
            }
            if (photo != null) {
                val dx = (size - photo.width) / 2f
                val dy = (size - photo.height) / 2f
                canvas.withTranslation(dx, dy) {
                    drawCircle(middle - dx, middle - dy, middle - rim * 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) })
                }
            } else {
                val drawing = PlateDrawing.of(card?.recipe?.title.orEmpty(), card?.ingredientNames.orEmpty())
                val scale = size * 0.64f / 48f
                canvas.translate(size * 0.18f, size * 0.18f)
                canvas.scale(scale, scale)
                fun path(d: String) = PathParser().parsePathString(d).toPath().asAndroidPath()
                canvas.drawPath(path(drawing.fill), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.plate_soft) })
                canvas.drawPath(path(drawing.line), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.rim); style = Paint.Style.STROKE; strokeWidth = 2.2f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND })
            }
            return out
        }
    }
}
