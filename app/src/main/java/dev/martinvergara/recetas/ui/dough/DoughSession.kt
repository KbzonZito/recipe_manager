package dev.martinvergara.recetas.ui.dough

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.core.dough.DoughParams
import dev.martinvergara.recetas.core.dough.DoughStyle
import dev.martinvergara.recetas.core.dough.withCurrentYeast
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

fun encodeParams(p: DoughParams): String = json.encodeToString(p)
fun decodeParams(s: String): DoughParams? = runCatching { json.decodeFromString<DoughParams>(s) }.getOrNull()

/**
 * The dough on the calculator, shared by the tab and by "open" buttons elsewhere, and kept across
 * restarts so the last dough is there when the app opens again.
 */
object DoughSession {
    private val prefs by lazy { Graph.app.getSharedPreferences("dough", Context.MODE_PRIVATE) }

    var params by mutableStateOf(DoughStyle.PIZZA.defaults())
        private set
    /** Saved formula being edited, if any. */
    var formulaId by mutableStateOf<Long?>(null)
        private set
    var formulaName by mutableStateOf("")
        private set
    private var loaded = false

    fun ensureLoaded() {
        if (loaded) return
        loaded = true
        prefs.getString("params", null)?.let(::decodeParams)?.let { params = it }
        formulaId = prefs.getLong("formula_id", -1).takeIf { it >= 0 }
        formulaName = prefs.getString("formula_name", "").orEmpty()
        // 0.1 opened on an untouched Neapolitan; the app now opens on Pizza. Anything changed or saved stays.
        if (!prefs.contains("since") && formulaId == null && params.style == DoughStyle.NEAPOLITAN && params.count == 4 && params.ballWeight == 250.0) params = DoughStyle.PIZZA.defaults()
        if (prefs.getInt("since", 0) < 3 && formulaId == null) params = params.withCurrentYeast()
        prefs.edit().putInt("since", 3).apply()
        persist()
    }

    fun update(p: DoughParams) {
        params = p
        persist()
    }

    fun load(p: DoughParams, id: Long?, name: String) {
        loaded = true
        params = p
        formulaId = id
        formulaName = name
        persist()
    }

    fun newStyle(style: DoughStyle) = load(style.defaults(), null, "")

    private fun persist() {
        prefs.edit()
            .putString("params", encodeParams(params))
            .putLong("formula_id", formulaId ?: -1)
            .putString("formula_name", formulaName)
            .apply()
    }
}
