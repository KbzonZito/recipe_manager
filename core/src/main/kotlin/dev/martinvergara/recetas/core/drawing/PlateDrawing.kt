package dev.martinvergara.recetas.core.drawing

import dev.martinvergara.recetas.core.units.normalize

/**
 * What the plate of a recipe without a photo shows: a small line drawing, like the ones painted on
 * enamelware. [fill] goes under in a soft color and [line] over it, both SVG paths on a 48 × 48 canvas.
 */
enum class PlateDrawing(val fill: String, val line: String) {
    PIZZA(
        "M24 42L9 15Q24 6 39 15Z",
        "M24 42L9 15Q24 6 39 15Z M11.5 19.5Q24 12 36.5 19.5 M18 23a2.4 2.4 0 1 0 4.8 0a2.4 2.4 0 1 0 -4.8 0 M26 28a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0",
    ),
    BREAD(
        "M7 28Q7 15 24 15Q41 15 41 28Q41 35 35 35H13Q7 35 7 28Z",
        "M7 28Q7 15 24 15Q41 15 41 28Q41 35 35 35H13Q7 35 7 28Z M15 25L19 18 M23 25L27 17.5 M31 25L34.5 19",
    ),
    EMPANADA(
        "M6 31Q8 13 24 13Q40 13 42 31Q24 37 6 31Z",
        "M6 31Q8 13 24 13Q40 13 42 31Q24 37 6 31Z M10 28L12 32.5 M16.5 29.5L17.5 34 M24 30V34.5 M31.5 29.5L30.5 34 M38 28L36 32.5 M20 19Q24 17 28 19",
    ),
    PASTA(
        "M8 25H40Q39 38 24 38Q9 38 8 25Z",
        "M8 25H40Q39 38 24 38Q9 38 8 25Z M12 25Q12 17 18 17Q24 17 24 25 M18 25Q18 14 25 14Q32 14 32 25 M26 25Q27 18 32 18Q37 18 37 25 M29 14L38 6 M32 16L41 9",
    ),
    SOUP(
        "M7 25H41Q40 39 24 39Q8 39 7 25Z",
        "M7 25H41Q40 39 24 39Q8 39 7 25Z M17 39.5H31 M17 20Q14 16.5 17 13.5Q20 10.5 17 7.5 M24 20Q21 16.5 24 13.5Q27 10.5 24 7.5 M31 20Q28 16.5 31 13.5Q34 10.5 31 7.5",
    ),
    SALAD(
        "M7 26H41Q40 39 24 39Q8 39 7 26Z",
        "M7 26H41Q40 39 24 39Q8 39 7 26Z M12 26Q7 17 15 13Q21 17 19 26 M15 16V23 M19 21Q20 9 28 9Q32 16 27 26 M26.5 13L24 23 M30 26a5 5 0 1 1 8.5 -1",
    ),
    CAKE(
        "M8 24L38 14Q41 18 41 24V37H8Z",
        "M8 24L38 14Q41 18 41 24V37H8Z M8 24H41 M8 30.5H41 M22 19V15 M19.5 12a2.8 2.8 0 1 0 5.6 0a2.8 2.8 0 1 0 -5.6 0",
    ),
    PIE(
        "M7 25H41L36 37H12Z",
        "M7 25H41L36 37H12Z M9 25Q10 14 24 14Q38 14 39 25 M19 18.5V21.5 M24 17.5V21 M29 18.5V21.5 M17 25.5L19 36.5 M24 25.5V36.5 M31 25.5L29 36.5",
    ),
    COOKIE(
        "M24 8A16 16 0 1 0 40 24Q35 25 34 20Q28 20 29 14Q24 13 24 8Z",
        "M24 8A16 16 0 1 0 40 24Q35 25 34 20Q28 20 29 14Q24 13 24 8Z M17 18h.1 M15 27h.1 M23 24h.1 M24 33h.1 M31 29h.1",
    ),
    EGG(
        "M22 9Q32 7 37 15Q44 23 37 31Q34 41 23 38Q10 39 9 28Q5 19 13 14Q16 10 22 9Z",
        "M22 9Q32 7 37 15Q44 23 37 31Q34 41 23 38Q10 39 9 28Q5 19 13 14Q16 10 22 9Z M17 24a7 7 0 1 0 14 0a7 7 0 1 0 -14 0 M21 23Q22 20.5 24.5 20.5",
    ),
    FISH(
        "M6 24Q17 10 33 23L42 15V33L33 25Q17 38 6 24Z",
        "M6 24Q17 10 33 23.5L42 15V33L33 24.5Q17 38 6 24Z M13 22h.1 M19 18.5Q22 24 19 29.5 M25 21Q26.5 24 25 27",
    ),
    MEAT(
        "M12 13Q24 5 35 13Q44 22 37 32Q31 40 22 35Q17 31 12 31Q4 29 6 21Q7 16 12 13Z",
        "M12 13Q24 5 35 13Q44 22 37 32Q31 40 22 35Q17 31 12 31Q4 29 6 21Q7 16 12 13Z M12 20a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0 M25 15Q34 18 32 28 M24 22Q28 24 26 29",
    ),
    CHICKEN(
        "M27 8Q39 8 40 20Q40 29 30 30Q24 30.5 20 33L15 28Q18 24 18 18Q19 9 27 8Z",
        "M27 8Q39 8 40 20Q40 29 30 30Q24 30.5 20 33L15 28Q18 24 18 18Q19 9 27 8Z M15.5 28.5L11 33Q7 32 7 35.5Q7 38 10 38Q10 41 12.5 41Q16 41 15 37L19.5 32.5 M28 13Q34 13 35 19",
    ),
    RICE(
        "M7 26H41Q40 39 24 39Q8 39 7 26Z",
        "M7 26H41Q40 39 24 39Q8 39 7 26Z M10 26Q12 13 24 13Q36 13 38 26 M17 21L19 19 M23 18H25.5 M30 19L32 21 M22 23.5L24 22 M28 24H30",
    ),
    LEGUME(
        "M8 15Q12 12 16 17Q26 18 33 27Q38 29 40 36Q26 38 16 29Q8 23 8 15Z",
        "M8 15Q12 12 16 17Q26 18 33 27Q38 29 40 36Q26 38 16 29Q8 23 8 15Z M8 15L5.5 10.5 M14.5 21a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0 -5.2 0 M21.5 26a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0 -5.2 0 M28.5 31a2.4 2.4 0 1 0 4.8 0a2.4 2.4 0 1 0 -4.8 0",
    ),
    CORN(
        "M24 6Q32 11 32 24Q32 34 24 38Q16 34 16 24Q16 11 24 6Z",
        "M24 6Q32 11 32 24 M24 6Q16 11 16 24 M24 42Q10 38 11 21Q21 25 24 42Q27 25 37 21Q38 38 24 42Z M24 11V26 M20 16V23 M28 16V23 M18 18H30 M17 23H31",
    ),
    BURGER(
        "M9 21Q10 10 24 10Q38 10 39 21Z M9 32H39Q39 39 33 39H15Q9 39 9 32Z",
        "M9 21Q10 10 24 10Q38 10 39 21Z M7.5 26.5Q11.5 23 15.5 26.5T24 26.5T32.5 26.5T40.5 26.5 M9 32H39Q39 39 33 39H15Q9 39 9 32Z M19 15.5h.1 M25 14h.1 M31 16.5h.1",
    ),
    TACO(
        "M6 33Q7 13 23 13Q39 13 42 33Z",
        "M6 33Q7 15 22 15Q36 15 38 33Z M38 33H42Q41 13 25 11.5Q22 11 19 14.5 M27 12Q29 8 32 11Q36 9 36.5 14Q41 15 40 20 M15 25h.1 M22 22h.1 M27 27h.1",
    ),
    SAUCE(
        "M13 18H35Q38 20 38 25V35Q38 40 33 40H15Q10 40 10 35V25Q10 20 13 18Z",
        "M13 18H35Q38 20 38 25V35Q38 40 33 40H15Q10 40 10 35V25Q10 20 13 18Z M13 11H35V18H13Z M10 27Q14 24.5 17.5 27T24.5 27T31.5 27T38 27",
    ),
    DRINK(
        "M12 21H36L33 41H15Z",
        "M10.5 11H37.5L33 41H15Z M12 21H36 M25 11L28 5H34 M18.5 26H24V31.5H18.5Z",
    ),
    FRUIT(
        "M24 16Q31 11 36 17Q41 25 35 34Q30 42 24 38Q18 42 13 34Q7 25 12 17Q17 11 24 16Z",
        "M24 16Q31 11 36 17Q41 25 35 34Q30 42 24 38Q18 42 13 34Q7 25 12 17Q17 11 24 16Z M24 16Q23.5 11 26 7 M26.5 11Q29 5 35.5 7Q33.5 13 26.5 11Z M14 23Q14 20 17 19",
    ),
    VEGETABLE(
        "M30 18Q35 23 27 31Q18 39 8 41Q9 30 17 21Q25 13 30 18Z",
        "M30 18Q35 23 27 31Q18 39 8 41Q9 30 17 21Q25 13 30 18Z M30 18Q28 10 32 6Q35 10 33 15 M30 18Q38 21 42 16Q38 12 33 15 M33 15L39 8 M19 23L23 27 M14 29L17 32",
    ),
    CHEESE(
        "M6 26L30 11Q41 15 42 26V37H6Z",
        "M6 26L30 11Q41 15 42 26V37H6Z M6 26H42 M13 31.5a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0 M28 31.5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0 M27 20.5a2.4 2 0 1 0 4.8 0a2.4 2 0 1 0 -4.8 0",
    ),
    POT(
        "M10 20H38V33Q38 39 32 39H16Q10 39 10 33Z",
        "M10 20H38V33Q38 39 32 39H16Q10 39 10 33Z M7 20H41 M10 25H5.5V29H10 M38 25H42.5V29H38 M12 20Q13 12 24 12Q35 12 36 20 M22 12Q22 8.5 24 8.5Q26 8.5 26 12",
    ),
    ;

    companion object {
        /** From the title when it names a dish; else from what goes in it, the most telling ingredient first. */
        fun of(title: String, ingredients: List<String> = emptyList()): PlateDrawing {
            val name = words(title).replace(PAN_COOKED, " ")
            // "Pollo con salsa de mostaza" is chicken: what comes before "con" says what the dish is
            for (part in listOf(name.split(SIDES).first() + " ", name).distinct()) for (group in listOf(dishes, foods)) {
                group.firstOrNull { (_, keys) -> keys.any { part.has(it) } }?.let { return it.first }
            }
            val all = ingredients.map(::words)
            fun any(vararg keys: String) = keys.any { k -> all.any { it.has(k) } }
            if (any("harina", "flour")) {
                if (any("azucar", "sugar") && any("huevo", "egg", "mantequilla", "butter")) return CAKE
                if (any("levadura", "yeast", "masa madre", "sourdough starter")) return BREAD
            }
            // Broth or fish sauce say nothing about the dish
            val telling = all.filterNot { w -> seasonings.any { w.has(it) } }
            return foods.firstOrNull { (_, keys) -> telling.any { w -> keys.any { w.has(it) } } }?.first ?: POT
        }

        private val SIDES = Regex(" (con|with|al|a la|en|in|and|y) ")
        /** In English a pan is a pan. */
        private val PAN_COOKED = Regex(" (pan (fried|seared|roasted|fry|sear)|(sheet|one|frying) pan) ")

        private fun words(text: String) = " ${normalize(text).replace('/', ' ')} "

        /** Whole words, in singular or plural. */
        private fun String.has(key: String) = contains(" $key ") || contains(" ${key}s ") || contains(" ${key}es ")

        private fun keys(text: String) = text.split(',').map { it.trim() }

        private val seasonings = keys("caldo,broth,stock,sauce,salsa,aceite,oil,vinagre,vinegar,polvo,powder,jugo,juice,vino,wine,extracto,extract")

        // Order matters: the first that matches wins ("ensalada de pollo" is a salad, "pan pizza" a pizza)
        private val dishes = listOf(
            PIZZA to keys("pizza,pizzeta,calzone,faina"),
            BURGER to keys("hamburguesa,burger,hamburger,sandwich,sanguche,sandwiche,completo,hot dog,hotdog,churrasco,chacarero"),
            TACO to keys("taco,burrito,quesadilla,fajita,enchilada,nacho,wrap,arepa"),
            EMPANADA to keys("empanada,empanadita,sopaipilla,gyoza,dumpling,samosa,pierogi"),
            COOKIE to keys("galleta,galletita,cookie,biscuit,alfajor,brownie,macaron"),
            PIE to keys("pie,tarta,tart,tartaleta,quiche,kuchen,galette,crumble"),
            SALAD to keys("ensalada,salad,slaw,tabule,tabbouleh"),
            SOUP to keys("sopa,soup,crema de,caldo,cazuela,consome,chowder,stew,guiso,ramen,pho,minestrone,gazpacho,estofado,carbonada,charquican,curry,chili"),
            PASTA to keys("pasta,spaghetti,espagueti,tallarin,fideo,noodle,lasagna,lasagne,lasana,ravioli,raviole,noqui,gnocchi,macaroni,macarron,penne,fettuccine,fetuccini,linguine,carbonara,canelon"),
            RICE to keys("arroz con leche,risotto,paella,sushi,arroz,rice,pilaf"),
            CORN to keys("pastel de choclo,humita,tamal,polenta"),
            CAKE to keys("torta,cake,queque,bizcocho,cheesecake,muffin,cupcake,panque,pastel,budin,pudding,tiramisu,flan,mousse,brazo de reina,donut,berlin"),
            BREAD to keys("pan,bread,focaccia,marraqueta,hallulla,baguette,brioche,bagel,pancake,panqueque,waffle,crepe,scone,naan,bun,roll,loaf,toast,tostada"),
            SAUCE to keys("salsa,sauce,pesto,pebre,mermelada,jam,chutney,aderezo,dressing,mayonesa,mayonnaise,hummus,guacamole,chimichurri,dip,pickle,encurtido,conserva,manjar,dulce de leche"),
            DRINK to keys("jugo,juice,batido,smoothie,limonada,lemonade,te,tea,cafe,coffee,coctel,cocktail,pisco sour,whisky sour,mojito,ponche,leche de,chocolate caliente,hot chocolate,cola de mono,terremoto"),
            EGG to keys("omelette,omelet,tortilla,frittata,huevo,egg,shakshuka"),
            FISH to keys("ceviche,paila marina"),
        )
        private val foods = listOf(
            FISH to keys("pescado,fish,salmon,atun,tuna,reineta,merluza,congrio,bacalao,cod,trucha,trout,camaron,shrimp,prawn,marisco,seafood,mejillon,mussel,almeja,clam,ostion,scallop,pulpo,octopus,calamar,squid,corvina,tilapia,jurel,sardina,sardine,macha"),
            CHICKEN to keys("pollo,chicken,pavo,turkey,pato,duck"),
            MEAT to keys("carne,meat,beef,vacuno,cerdo,pork,cordero,lamb,posta,lomo,steak,bistec,asado,costilla,costillar,rib,chuleta,chop,longaniza,chorizo,sausage,salchicha,tocino,bacon,jamon,ham,albondiga,meatball,plateada,osobuco,brisket,mince"),
            LEGUME to keys("poroto,frijol,bean,lenteja,lentil,garbanzo,chickpea,arveja,pea,haba,edamame"),
            PASTA to keys("pasta,spaghetti,tallarin,fideo,noodle,macaroni"),
            RICE to keys("arroz,rice,quinoa,couscous,cuscus"),
            CORN to keys("choclo,maiz,corn,elote"),
            EGG to keys("huevo,egg"),
            CHEESE to keys("queso,cheese,ricotta,mozzarella,parmesano,parmesan,feta"),
            FRUIT to keys("manzana,apple,pera,pear,platano,banana,frutilla,strawberry,strawberries,arandano,blueberry,blueberries,frambuesa,raspberry,raspberries,durazno,peach,peaches,mango,naranja,orange,pina,pineapple,fruta,fruit,cherry,cherries,cereza,uva,grape,ciruela,plum,kiwi,sandia,melon"),
            VEGETABLE to keys("zanahoria,carrot,papa,potato,zapallo,pumpkin,squash,zucchini,berenjena,eggplant,brocoli,broccoli,coliflor,cauliflower,espinaca,spinach,acelga,champinon,mushroom,verdura,vegetable,tomate,tomato,pimenton,pepper,repollo,cabbage,betarraga,beet,palta,avocado,alcachofa,artichoke,esparrago,asparagus,cebolla,onion"),
        )
    }
}
