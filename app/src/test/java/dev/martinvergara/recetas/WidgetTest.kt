package dev.martinvergara.recetas

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import dev.martinvergara.recetas.widget.TodayWidget
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class WidgetTest {
    /** The launcher can draw it: only views and calls that widgets allow. */
    @Test fun drawsWithoutRecipesAndWithATimer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Graph.init(context)
        val empty = TodayWidget.views(context, null, null).apply(context, FrameLayout(context))
        assertEquals(context.getString(R.string.empty_recipes_title), empty.findViewById<TextView>(R.id.title).text.toString())
        assertEquals(View.GONE, empty.findViewById<View>(R.id.timer).visibility)
        val timer = dev.martinvergara.recetas.data.TimerEntity(label = "Horno", durationMs = 60_000, endsAt = System.currentTimeMillis() + 60_000)
        assertEquals(View.VISIBLE, TodayWidget.views(context, null, timer).apply(context, FrameLayout(context)).findViewById<View>(R.id.timer).visibility)
    }
}
