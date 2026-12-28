package dev.martinvergara.recetas.core

import dev.martinvergara.recetas.core.drawing.PlateDrawing
import dev.martinvergara.recetas.core.drawing.PlateDrawing.*
import dev.martinvergara.recetas.core.parse.Oven
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlateTest {
    @Test fun titleSaysWhatTheDishIs() {
        val expected = mapOf(
            "Pizza margarita" to PIZZA, "Pan pizza" to PIZZA, "Empanadas de pino" to EMPANADA, "Pie de limón" to PIE,
            "Pastel de choclo" to CORN, "Ceviche de reineta" to FISH, "Pebre" to SAUCE, "Pan amasado" to BREAD, "Pesto de albahaca" to SAUCE,
            "Ensalada de pollo" to SALAD, "Chicken salad" to SALAD, "Sopa de pollo" to SOUP, "Pollo con salsa de mostaza" to CHICKEN,
            "Pan-fried salmon" to FISH, "Sheet pan chicken" to CHICKEN, "Sweet and sour pork" to MEAT, "Arroz con leche" to RICE,
            "Torta de mil hojas" to CAKE, "Chocolate chip cookies" to COOKIE, "Porotos con riendas" to LEGUME, "Pasta al pesto" to PASTA,
            "Tomato sauce" to SAUCE, "Pancakes" to BREAD, "Pisco sour" to DRINK, "Tortilla de papas" to EGG, "Lentejas" to LEGUME,
        )
        for ((title, drawing) in expected) assertEquals(title, drawing, PlateDrawing.of(title))
    }

    @Test fun ingredientsWhenTheTitleDoesNot() {
        assertEquals(CHICKEN, PlateDrawing.of("Lo de la abuela", listOf("arroz", "cebolla", "trutros de pollo")))
        assertEquals(CAKE, PlateDrawing.of("Receta de Ana", listOf("harina", "azúcar", "huevos", "leche")))
        assertEquals(BREAD, PlateDrawing.of("Sunday", listOf("flour", "water", "yeast", "salt")))
        assertEquals(VEGETABLE, PlateDrawing.of("Lo de siempre", listOf("caldo de pollo", "zapallo")))
        assertEquals(POT, PlateDrawing.of("Lo de siempre", listOf("agua", "sal")))
        assertEquals(POT, PlateDrawing.of(""))
    }

    @Test fun ovenTemperature() {
        assertEquals(200, Oven.find(listOf("Mezclar todo.", "Hornear a 200 °C por 20 min.")))
        assertEquals(180, Oven.find(listOf("Preheat the oven to 180°C (350°F).")))
        assertEquals(180, Oven.find(listOf("Precalentar el horno a 180 grados")))
        assertNull(Oven.find(listOf("Preheat the oven to 350°F")))
        assertNull(Oven.find(listOf("Freír en aceite a 170 °C")))
        assertNull(Oven.find(listOf("Bake 25 min")))
    }
}
