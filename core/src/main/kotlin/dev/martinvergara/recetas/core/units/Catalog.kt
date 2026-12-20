package dev.martinvergara.recetas.core.units

import kotlinx.serialization.Serializable
import java.text.Normalizer

/** Supermarket sections the shopping list groups by, in walking order. */
@Serializable
enum class Aisle { PRODUCE, BAKERY, MEAT, FISH, DAIRY, PANTRY, SPICES, FROZEN, DRINKS, OTHER }

/**
 * A known ingredient. Densities are grams per millilitre, derived from the King Arthur Baking
 * "Ingredient Weight Chart" (grams per US cup ÷ 236.6 ml) and, for liquids, physical densities.
 * They are used only to turn spoons and cups into grams.
 */
data class CatalogIngredient(
    val id: String,
    val en: String,
    val es: String,
    val aliases: List<String>,
    val aisle: Aisle,
    val density: Double? = null,
    /** Better weighed than measured by volume (dry goods). */
    val preferMass: Boolean = false,
    /** Typical weight of one piece, in grams (edible part). */
    val pieceGrams: Double? = null,
    /** Things almost every kitchen has; the shopping list can hide them. */
    val staple: Boolean = false,
)

object Catalog {
    val all: List<CatalogIngredient> = listOf(
        // Flours and starches
        dry("flour", "flour", "harina", 0.507, "flour", "all-purpose flour", "plain flour", "bread flour", "harina", "harina 00", "harina 0000", "harina 000", "harina de trigo", "harina panadera", "harina de fuerza", "tipo 00", "00 flour", aisle = Aisle.PANTRY),
        dry("whole_wheat_flour", "whole wheat flour", "harina integral", 0.478, "whole wheat flour", "wholemeal flour", "harina integral", aisle = Aisle.PANTRY),
        dry("rye_flour", "rye flour", "harina de centeno", 0.43, "rye flour", "harina de centeno", aisle = Aisle.PANTRY),
        dry("semolina", "semolina", "sémola", 0.689, "semolina", "semola", "semola rimacinata", "durum", aisle = Aisle.PANTRY),
        dry("cornmeal", "cornmeal", "harina de maíz", 0.583, "cornmeal", "polenta", "harina de maiz", "harina de maíz", aisle = Aisle.PANTRY),
        dry("cornstarch", "cornstarch", "maicena", 0.473, "cornstarch", "corn starch", "cornflour", "maicena", "fecula de maiz", "almidon de maiz", aisle = Aisle.PANTRY),
        // Sugars and sweeteners
        dry("sugar", "sugar", "azúcar", 0.837, "sugar", "granulated sugar", "white sugar", "caster sugar", "azucar", "azucar blanca", "azucar granulada", aisle = Aisle.PANTRY, staple = true),
        dry("brown_sugar", "brown sugar", "azúcar rubia", 0.90, "brown sugar", "azucar rubia", "azucar morena", "azucar mascabo", "azucar moreno", aisle = Aisle.PANTRY),
        dry("powdered_sugar", "powdered sugar", "azúcar flor", 0.478, "powdered sugar", "icing sugar", "confectioners sugar", "azucar flor", "azucar glas", "azucar impalpable", "azucar glass", aisle = Aisle.PANTRY),
        liquid("honey", "honey", "miel", 1.42, "honey", "miel", aisle = Aisle.PANTRY, preferMass = true),
        liquid("maple_syrup", "maple syrup", "jarabe de arce", 1.32, "maple syrup", "jarabe de arce", "sirope de arce", aisle = Aisle.PANTRY),
        // Leavening and salt
        dry("salt", "salt", "sal", 1.22, "salt", "table salt", "fine salt", "sea salt", "sal", "sal fina", "sal de mesa", "sal de mar", aisle = Aisle.SPICES, staple = true),
        dry("instant_yeast", "instant yeast", "levadura instantánea", 0.62, "instant yeast", "dry yeast", "active dry yeast", "levadura seca", "levadura instantanea", "levadura en polvo", aisle = Aisle.BAKERY),
        dry("fresh_yeast", "fresh yeast", "levadura fresca", null, "fresh yeast", "levadura fresca", "levadura prensada", aisle = Aisle.DAIRY),
        dry("baking_powder", "baking powder", "polvo de hornear", 0.80, "baking powder", "polvo de hornear", "polvos de hornear", "levadura quimica", "royal", aisle = Aisle.BAKERY),
        dry("baking_soda", "baking soda", "bicarbonato", 1.20, "baking soda", "bicarbonate of soda", "bicarbonato", "bicarbonato de sodio", aisle = Aisle.BAKERY),
        // Fats and dairy
        dry("butter", "butter", "mantequilla", 0.96, "butter", "unsalted butter", "salted butter", "mantequilla", "manteca", "mantequilla sin sal", aisle = Aisle.DAIRY),
        liquid("olive_oil", "olive oil", "aceite de oliva", 0.91, "olive oil", "extra virgin olive oil", "evoo", "aceite de oliva", "aceite de oliva extra virgen", "aceite de oliva virgen extra", aisle = Aisle.PANTRY, staple = true),
        liquid("oil", "oil", "aceite", 0.92, "oil", "vegetable oil", "canola oil", "sunflower oil", "aceite", "aceite vegetal", "aceite de maravilla", "aceite de girasol", "aceite de canola", aisle = Aisle.PANTRY, staple = true),
        liquid("milk", "milk", "leche", 1.03, "milk", "whole milk", "leche", "leche entera", "leche descremada", aisle = Aisle.DAIRY),
        liquid("cream", "cream", "crema", 1.0, "cream", "heavy cream", "whipping cream", "double cream", "crema", "crema de leche", "nata", "crema para batir", aisle = Aisle.DAIRY),
        liquid("buttermilk", "buttermilk", "suero de leche", 1.03, "buttermilk", "suero de leche", aisle = Aisle.DAIRY),
        liquid("yogurt", "yogurt", "yogur", 1.03, "yogurt", "yoghurt", "greek yogurt", "yogur", "yogurt griego", "yogur griego", aisle = Aisle.DAIRY),
        dry("parmesan", "parmesan", "parmesano", 0.42, "parmesan", "parmigiano", "grated parmesan", "parmesano", "queso parmesano", aisle = Aisle.DAIRY),
        dry("mozzarella", "mozzarella", "mozzarella", 0.47, "mozzarella", "fior di latte", "mozarella", "queso mozzarella", aisle = Aisle.DAIRY),
        dry("cheese", "cheese", "queso", 0.47, "cheese", "shredded cheese", "grated cheese", "queso", "queso rallado", "queso gauda", "queso mantecoso", aisle = Aisle.DAIRY),
        piece("egg", "egg", "huevo", 50.0, "egg", "eggs", "large egg", "large eggs", "huevo", "huevos", aisle = Aisle.DAIRY),
        piece("egg_yolk", "egg yolk", "yema", 18.0, "egg yolk", "egg yolks", "yolk", "yolks", "yema", "yemas", aisle = Aisle.DAIRY),
        piece("egg_white", "egg white", "clara", 32.0, "egg white", "egg whites", "clara", "claras", aisle = Aisle.DAIRY),
        // Liquids
        liquid("water", "water", "agua", 1.0, "water", "warm water", "cold water", "agua", "agua tibia", "agua fria", aisle = Aisle.OTHER, staple = true),
        liquid("wine", "wine", "vino", 0.99, "wine", "white wine", "red wine", "vino", "vino blanco", "vino tinto", aisle = Aisle.DRINKS),
        liquid("stock", "stock", "caldo", 1.0, "stock", "broth", "chicken stock", "beef stock", "vegetable stock", "caldo", "fondo", "caldo de pollo", "caldo de verduras", aisle = Aisle.PANTRY),
        liquid("vinegar", "vinegar", "vinagre", 1.01, "vinegar", "vinagre", "vinagre de vino", "aceto balsamico", "balsamic vinegar", aisle = Aisle.PANTRY),
        liquid("soy_sauce", "soy sauce", "salsa de soya", 1.15, "soy sauce", "salsa de soya", "salsa de soja", "shoyu", aisle = Aisle.PANTRY),
        liquid("lemon_juice", "lemon juice", "jugo de limón", 1.03, "lemon juice", "jugo de limon", "zumo de limon", aisle = Aisle.PRODUCE),
        // Grains, nuts and others
        dry("rice", "rice", "arroz", 0.837, "rice", "white rice", "arborio", "arroz", "arroz blanco", "arroz grado 1", aisle = Aisle.PANTRY),
        dry("oats", "rolled oats", "avena", 0.376, "oats", "rolled oats", "avena", "avena en hojuelas", "copos de avena", aisle = Aisle.PANTRY),
        dry("cocoa", "cocoa powder", "cacao en polvo", 0.355, "cocoa", "cocoa powder", "cacao", "cacao en polvo", aisle = Aisle.PANTRY),
        dry("chocolate_chips", "chocolate chips", "chips de chocolate", 0.719, "chocolate chips", "chocolate chunks", "chips de chocolate", "chispas de chocolate", aisle = Aisle.PANTRY),
        dry("nuts", "chopped nuts", "nueces picadas", 0.478, "walnuts", "chopped walnuts", "pecans", "nueces", "nueces picadas", "almendras", "almonds", aisle = Aisle.PANTRY),
        dry("breadcrumbs", "breadcrumbs", "pan rallado", 0.473, "breadcrumbs", "bread crumbs", "pan rallado", aisle = Aisle.BAKERY),
        dry("tomato_paste", "tomato paste", "pasta de tomate", 1.1, "tomato paste", "pasta de tomate", "concentrado de tomate", aisle = Aisle.PANTRY),
        liquid("tomato_sauce", "tomato sauce", "salsa de tomate", 1.03, "tomato sauce", "passata", "crushed tomatoes", "tomate triturado", "salsa de tomate", "pomodoro", "pelati", aisle = Aisle.PANTRY),
        // Produce (counted)
        piece("garlic", "garlic clove", "diente de ajo", 5.0, "garlic", "garlic clove", "garlic cloves", "clove garlic", "cloves garlic", "ajo", "diente de ajo", "dientes de ajo", aisle = Aisle.PRODUCE),
        piece("onion", "onion", "cebolla", 150.0, "onion", "onions", "yellow onion", "cebolla", "cebollas", aisle = Aisle.PRODUCE),
        piece("lemon", "lemon", "limón", 100.0, "lemon", "lemons", "limon", "limones", aisle = Aisle.PRODUCE),
        piece("tomato", "tomato", "tomate", 120.0, "tomato", "tomatoes", "tomate", "tomates", aisle = Aisle.PRODUCE),
        piece("potato", "potato", "papa", 200.0, "potato", "potatoes", "papa", "papas", "patata", "patatas", aisle = Aisle.PRODUCE),
        piece("carrot", "carrot", "zanahoria", 70.0, "carrot", "carrots", "zanahoria", "zanahorias", aisle = Aisle.PRODUCE),
        piece("basil", "basil", "albahaca", null, "basil", "fresh basil", "albahaca", aisle = Aisle.PRODUCE),
        // Spices
        dry("pepper", "black pepper", "pimienta", 0.45, "pepper", "black pepper", "pimienta", "pimienta negra", aisle = Aisle.SPICES, staple = true),
        dry("oregano", "oregano", "orégano", 0.18, "oregano", "dried oregano", "oregano", aisle = Aisle.SPICES),
        dry("cinnamon", "cinnamon", "canela", 0.52, "cinnamon", "ground cinnamon", "canela", "canela molida", aisle = Aisle.SPICES),
        dry("paprika", "paprika", "pimentón", 0.46, "paprika", "pimenton", "aji color", "merken", aisle = Aisle.SPICES),
        dry("cumin", "cumin", "comino", 0.40, "cumin", "comino", aisle = Aisle.SPICES),
        liquid("vanilla", "vanilla extract", "esencia de vainilla", 0.88, "vanilla", "vanilla extract", "vainilla", "esencia de vainilla", "extracto de vainilla", aisle = Aisle.PANTRY),
        dry("diastatic_malt", "diastatic malt", "malta diastásica", 0.6, "malt", "diastatic malt", "malta", "malta diastasica", aisle = Aisle.BAKERY),
    )

    private val index: List<Pair<String, CatalogIngredient>> =
        all.flatMap { item -> item.aliases.map { normalize(it) to item } }.sortedByDescending { it.first.length }

    private val byId = all.associateBy { it.id }

    fun byId(id: String?): CatalogIngredient? = id?.let { byId[it] }

    /** Best match for an ingredient name: the longest alias that appears in it as whole words. */
    fun match(name: String): CatalogIngredient? {
        val n = " ${normalize(name)} "
        return index.firstOrNull { (alias, _) -> n.contains(" $alias ") }?.second
    }

    /** Aisle of a name, from the catalog or keywords; [Aisle.OTHER] when unknown. */
    fun aisleFor(name: String): Aisle {
        match(name)?.let { return it.aisle }
        val n = " ${normalize(name)} "
        return aisleKeywords.firstOrNull { (words, _) -> words.any { n.contains(" $it") } }?.second ?: Aisle.OTHER
    }

    private val aisleKeywords: List<Pair<List<String>, Aisle>> = listOf(
        listOf("pollo", "chicken", "carne", "beef", "vacuno", "cerdo", "pork", "cordero", "lamb", "tocino", "bacon", "jamon", "ham", "salame", "salami", "pepperoni", "chorizo", "pavo", "turkey", "molida", "ground") to Aisle.MEAT,
        listOf("pescado", "fish", "salmon", "atun", "tuna", "merluza", "camaron", "shrimp", "prawn", "mariscos", "anchoa", "anchov", "choritos", "mussel") to Aisle.FISH,
        listOf("lechuga", "lettuce", "espinaca", "spinach", "pimiento", "pimenton rojo", "bell pepper", "zapallo", "pumpkin", "calabac", "zucchini", "champi", "mushroom", "hongo", "palta", "avocado", "manzana", "apple", "platano", "banana", "frutill", "strawberr", "cilantro", "perejil", "parsley", "romero", "rosemary", "tomillo", "thyme", "apio", "celery", "pepino", "cucumber", "brocoli", "broccoli", "naranja", "orange", "lima", "lime", "jengibre", "ginger", "berenjena", "eggplant", "aceituna", "olive", "rucula", "arugula", "cebollin", "scallion") to Aisle.PRODUCE,
        listOf("queso", "cheese", "ricotta", "mascarpone", "leche", "milk", "crema", "cream", "yogur", "butter") to Aisle.DAIRY,
        listOf("congelad", "frozen", "helado", "ice cream") to Aisle.FROZEN,
        listOf("cerveza", "beer", "vino", "wine", "jugo", "juice", "bebida", "soda") to Aisle.DRINKS,
        listOf("pan ", "bread", "tortilla", "masa de hoja") to Aisle.BAKERY,
        listOf("ají", "aji", "chili", "curry", "nuez moscada", "nutmeg", "clavo de olor", "laurel", "bay leaf", "especia", "spice") to Aisle.SPICES,
        listOf("pasta", "fideo", "spaghetti", "lenteja", "lentil", "garbanzo", "chickpea", "poroto", "bean", "atun en lata", "lata", "can ", "harina", "aceite", "salsa", "sauce", "mostaza", "mustard", "mayonesa", "mayo", "ketchup") to Aisle.PANTRY,
    )

    private fun dry(id: String, en: String, es: String, density: Double?, vararg aliases: String, aisle: Aisle, staple: Boolean = false) =
        CatalogIngredient(id, en, es, aliases.toList(), aisle, density, preferMass = true, staple = staple)

    private fun liquid(id: String, en: String, es: String, density: Double, vararg aliases: String, aisle: Aisle, preferMass: Boolean = false, staple: Boolean = false) =
        CatalogIngredient(id, en, es, aliases.toList(), aisle, density, preferMass = preferMass, staple = staple)

    private fun piece(id: String, en: String, es: String, grams: Double?, vararg aliases: String, aisle: Aisle) =
        CatalogIngredient(id, en, es, aliases.toList(), aisle, pieceGrams = grams)
}

/** Lowercase, no accents, single spaces: the form names are compared in. */
fun normalize(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9ñ/ ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
