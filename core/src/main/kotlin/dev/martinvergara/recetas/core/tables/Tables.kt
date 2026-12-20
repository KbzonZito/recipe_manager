package dev.martinvergara.recetas.core.tables

/** Text in both app languages. */
data class Text(val en: String, val es: String) {
    fun get(spanish: Boolean) = if (spanish) es else en
}

data class OvenRow(val celsius: Int, val fahrenheit: Int, val gas: String, val label: Text)

data class TempRow(val food: Text, val celsius: Int, val fahrenheit: Int, val note: Text? = null)

data class Substitution(val ingredient: Text, val amount: Text, val replacement: Text)

/**
 * Reference tables. Safe internal temperatures are the USDA Food Safety and Inspection Service
 * "Safe Minimum Internal Temperature Chart"; doneness temperatures are common chef references
 * (a preference, not a safety limit).
 */
object Tables {
    val oven = listOf(
        OvenRow(120, 250, "½", Text("Very low: meringues, drying", "Muy bajo: merengues, secar")),
        OvenRow(140, 275, "1", Text("Low: slow roasts", "Bajo: asados lentos")),
        OvenRow(150, 300, "2", Text("Low: custards, cheesecake", "Bajo: flanes, cheesecake")),
        OvenRow(160, 325, "3", Text("Moderately low: rich cakes", "Moderado bajo: queques densos")),
        OvenRow(180, 350, "4", Text("Moderate: most cakes and cookies", "Moderado: la mayoría de queques y galletas")),
        OvenRow(190, 375, "5", Text("Moderately hot: muffins, pies", "Moderado alto: muffins, tartas")),
        OvenRow(200, 400, "6", Text("Hot: roast vegetables, bread", "Caliente: verduras asadas, pan")),
        OvenRow(220, 425, "7", Text("Hot: bread, puff pastry", "Caliente: pan, hojaldre")),
        OvenRow(230, 450, "8", Text("Very hot: pan pizza, crusty bread", "Muy caliente: pizza al molde, pan rústico")),
        OvenRow(250, 480, "9", Text("Maximum home oven: pizza on steel/stone", "Máximo de horno casero: pizza en piedra/acero")),
        OvenRow(430, 800, "—", Text("Wood/gas pizza oven: Neapolitan (60–90 s)", "Horno de pizza a leña/gas: napolitana (60–90 s)")),
    )

    /** Fan (convection) ovens run hotter: lower the temperature by about this much. */
    const val FAN_OFFSET_C = 20

    val safeTemps = listOf(
        TempRow(Text("Poultry (whole, pieces, ground)", "Aves (enteras, presas, molidas)"), 74, 165),
        TempRow(Text("Ground beef, pork, lamb", "Carne molida de vacuno, cerdo, cordero"), 71, 160),
        TempRow(Text("Beef, pork, lamb, veal (steaks, roasts, chops)", "Vacuno, cerdo, cordero, ternera (cortes, asados)"), 63, 145, Text("Rest 3 minutes", "Reposar 3 minutos")),
        TempRow(Text("Fish and shellfish", "Pescados y mariscos"), 63, 145),
        TempRow(Text("Egg dishes", "Preparaciones con huevo"), 71, 160),
        TempRow(Text("Leftovers and casseroles", "Sobras y guisos recalentados"), 74, 165),
    )

    val doneness = listOf(
        TempRow(Text("Beef: rare", "Vacuno: jugoso / a la inglesa"), 52, 125),
        TempRow(Text("Beef: medium rare", "Vacuno: a punto menos"), 57, 135),
        TempRow(Text("Beef: medium", "Vacuno: a punto"), 63, 145),
        TempRow(Text("Beef: medium well", "Vacuno: tres cuartos"), 66, 150),
        TempRow(Text("Beef: well done", "Vacuno: bien cocido"), 71, 160),
        TempRow(Text("Pork: juicy", "Cerdo: jugoso"), 63, 145),
        TempRow(Text("Bread: lean loaf done", "Pan: miga cocida (pan magro)"), 96, 205),
        TempRow(Text("Bread: enriched (brioche)", "Pan: enriquecido (brioche)"), 88, 190),
        TempRow(Text("Sugar: soft ball (fudge)", "Azúcar: bola blanda"), 115, 239),
        TempRow(Text("Sugar: hard crack (toffee)", "Azúcar: caramelo duro"), 150, 302),
    )

    val substitutions = listOf(
        Substitution(Text("Buttermilk", "Suero de leche (buttermilk)"), Text("250 ml", "250 ml"), Text("250 ml milk + 15 ml lemon juice or vinegar, rest 10 min", "250 ml de leche + 15 ml de jugo de limón o vinagre, reposar 10 min")),
        Substitution(Text("Fresh yeast", "Levadura fresca"), Text("10 g", "10 g"), Text("4 g active dry or 3.3 g instant yeast", "4 g de levadura seca activa o 3,3 g de instantánea")),
        Substitution(Text("Instant yeast", "Levadura instantánea"), Text("3 g", "3 g"), Text("9 g fresh yeast", "9 g de levadura fresca")),
        Substitution(Text("Egg (in baking)", "Huevo (en repostería)"), Text("1 egg", "1 huevo"), Text("15 g ground flaxseed + 45 ml water, rest 5 min", "15 g de linaza molida + 45 ml de agua, reposar 5 min")),
        Substitution(Text("Butter", "Mantequilla"), Text("100 g", "100 g"), Text("80 g neutral oil (not for laminated doughs)", "80 g de aceite neutro (no para masas hojaldradas)")),
        Substitution(Text("Baking powder", "Polvo de hornear"), Text("5 g", "5 g"), Text("1.5 g baking soda + 3 g cream of tartar", "1,5 g de bicarbonato + 3 g de cremor tártaro")),
        Substitution(Text("Self-raising flour", "Harina con polvos de hornear"), Text("150 g", "150 g"), Text("150 g flour + 7 g baking powder + pinch of salt", "150 g de harina + 7 g de polvo de hornear + una pizca de sal")),
        Substitution(Text("Cake flour", "Harina para queques (cake flour)"), Text("120 g", "120 g"), Text("105 g flour + 15 g cornstarch", "105 g de harina + 15 g de maicena")),
        Substitution(Text("Bread flour", "Harina de fuerza"), Text("100 g", "100 g"), Text("98 g all-purpose flour + 2 g vital wheat gluten", "98 g de harina común + 2 g de gluten de trigo")),
        Substitution(Text("Heavy cream (for cooking)", "Crema (para cocinar)"), Text("250 ml", "250 ml"), Text("190 ml milk + 60 g melted butter", "190 ml de leche + 60 g de mantequilla derretida")),
        Substitution(Text("Brown sugar", "Azúcar rubia"), Text("100 g", "100 g"), Text("93 g sugar + 7 g molasses", "93 g de azúcar + 7 g de melaza")),
        Substitution(Text("Wine (in sauces)", "Vino (en salsas)"), Text("125 ml", "125 ml"), Text("125 ml stock + 5 ml vinegar", "125 ml de caldo + 5 ml de vinagre")),
        Substitution(Text("Diastatic malt", "Malta diastásica"), Text("1 %", "1 %"), Text("Leave out, or 1 % sugar for color (no enzymatic effect)", "Omitir, o 1 % de azúcar para el color (sin el efecto enzimático)")),
    )

    /** Common pan sizes (cm) for the pan scaler. */
    val roundPans = listOf(15.0, 18.0, 20.0, 22.0, 24.0, 26.0, 28.0, 30.0, 32.0, 35.0)
    val rectPans = listOf(20.0 to 20.0, 23.0 to 23.0, 20.0 to 30.0, 23.0 to 33.0, 25.0 to 35.0, 30.0 to 40.0, 40.0 to 60.0)
}
