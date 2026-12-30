package dev.martinvergara.recetas.core.plan

import dev.martinvergara.recetas.core.units.normalize

/** What there is at home against what a recipe asks for. */
object AtHome {
    private fun words(s: String) = normalize(s).split(' ').filter { it.isNotBlank() }.map { singular(it) }

    private fun singular(w: String) = when {
        w.length > 4 && w.endsWith("es") -> w.dropLast(2)
        w.length > 3 && w.endsWith("s") -> w.dropLast(1)
        else -> w
    }.trimEnd('e')

    /** Good enough to cook with: "aceite" is there for "aceite de oliva", but "sal" is not for "salsa". */
    fun covers(have: String, name: String): Boolean {
        val h = words(have)
        return h.isNotEmpty() && words(name).containsAll(h)
    }

    /** The same thing, so it needs no buying: having "leche" says nothing about "leche condensada". */
    fun same(have: String, name: String): Boolean = words(have).toSet() == words(name).toSet()
}

object Language {
    private val es = Regex("""\b(el|la|los|las|de|del|con|en|y|una?|por|hasta|sobre|mezclar|agregar|hornear)\b|[ñ¿¡]|ción""", RegexOption.IGNORE_CASE)
    private val en = Regex("""\b(the|an?|of|with|in|and|to|until|for|over|mix|add|bake|into)\b""", RegexOption.IGNORE_CASE)

    /** Null when it says too little to tell. */
    fun isSpanish(text: String): Boolean? {
        val s = es.findAll(text).count()
        val e = en.findAll(text).count()
        return if (s == e) null else s > e
    }
}
