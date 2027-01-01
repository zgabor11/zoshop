package app.zoshop.model

import kotlin.math.roundToInt

/** Becsült értékek 100 g nyers vagy száraz alapanyagra, szokásos táblázati nagyságrendek. */
data class Macros(val kcal: Double, val protein: Double, val carbs: Double, val fat: Double) {
    operator fun plus(o: Macros) = Macros(kcal + o.kcal, protein + o.protein, carbs + o.carbs, fat + o.fat)
    operator fun times(f: Double) = Macros(kcal * f, protein * f, carbs * f, fat * f)
    fun line() = "${kcal.roundToInt()} kcal · fehérje ${protein.roundToInt()} g · szénhidrát ${carbs.roundToInt()} g · zsír ${fat.roundToInt()} g"
}

private val table: List<Pair<String, Macros>> = """
spagetti 360 12 72 1.5;banan 89 1.1 23 0.3;alma 52 0.3 14 0.2;narancs 47 0.9 12 0.1;kenyer 250 9 49 2;cukor 400 0 100 0;olaj 900 0 0 100;uborka 15 0.7 3.6 0.1;kaposzta 25 1.3 6 0.1;virsli 270 12 2 24;margarin 720 0 0 80;tejszin 290 2.3 3 30;teszta 360 12 72 1.5;penne 360 12 72 1.5;daralt hus 250 17 0 20;passzirozott paradicsom 35 1.6 6 0.2
voroshagyma 40 1.1 9 0.1;hagyma 40 1.1 9 0.1;fokhagyma 150 6 33 0.5;trappista 350 25 1 27;sajt 330 23 2 25;parmezan 400 35 3 28;mozzarella 280 20 2 22
csirkecomb 180 18 0 12;csirkemell 110 23 0 1.5;pulykamell 110 24 0 1;marhahus 180 20 0 11;sertes 210 19 0 15;kolbasz 420 16 2 39
lazac 200 20 0 13;tokehal 80 18 0 0.7;tejfol 200 3 4 20;tej 60 3.3 4.7 2.8;vaj 740 0.8 0.6 82;turo 130 15 3 6;gorog joghurt 120 6 4 9;joghurt 60 4 5 3
tojas 140 12.5 1 10;liszt 350 11 72 1.2;zsemlemorzsa 390 12 75 4;zsemle 280 9 55 2;toast 270 9 50 4;rizs 355 7 79 0.7;bulgur 340 12 76 1.3;koles 370 11 73 4
krumpli 77 2 17 0.1;edesburgonya 86 1.6 20 0.1;sargarepa 40 0.9 10 0.2;paprika 27 1 6 0.2;paradicsom 18 0.9 3.9 0.2;brokkoli 34 2.8 7 0.4
karfiol 25 1.9 5 0.3;cukkini 17 1.2 3 0.3;gomba 22 3 3 0.3;spenot 23 2.9 3.6 0.4;citrom 29 1.1 9 0.3;kukorica 90 3 19 1.2
zoldborso 80 5 14 0.4;csicseriborso 360 19 61 6;vorosbab 330 22 60 1.5;lencse 350 25 60 1;lekvar 250 0.4 60 0.1
novenyi tejital 45 1 6 2;novenyi tejfol 150 2 6 13;novenyi sajt 290 1 22 22;novenyi margarin 720 0 0 80;novenyi joghurt 60 4 3 3
novenyi kolbasz 260 18 8 17;tofu 120 13 2 7;tojaspotlo 80 2 10 4;szojagranulatum 340 50 30 1
tejszin 290 2 3 30;szalonna 500 12 1 49
pulykasonka 105 18 2 3;agar-agar 26 0 7 0;juharszirup 260 0 67 0;napraforgomag 580 21 20 51;rizsital 50 0.3 10 1;diomentes muzli 370 10 65 7
""".trim().split('\n', ';').map {
    val p = it.trim().split(' ')
    val n = p.takeLast(4).map(String::toDouble)
    p.dropLast(4).joinToString(" ") to Macros(n[0], n[1], n[2], n[3])
}.sortedByDescending { it.first.length }

/** Egy darab súlya grammban. */
private val pieces = listOf(
    "tojaspotlo" to 55.0, "tojas" to 55.0, "voroshagyma" to 100.0, "fokhagyma" to 40.0, "paprika" to 120.0,
    "paradicsom" to 100.0, "citrom" to 80.0, "banan" to 120.0, "zsemle" to 55.0, "toast" to 30.0,
)

fun macrosOf(i: Ingredient): Macros? {
    val n = fold(i.name)
    val per100 = table.firstOrNull { it.first in n }?.second ?: return null
    val grams = when (i.unit) {
        "g", "ml" -> i.qty
        "kg", "l" -> i.qty * 1000
        "dkg" -> i.qty * 10
        "dl" -> i.qty * 100
        "cl" -> i.qty * 10
        "x", "db" -> pieces.firstOrNull { it.first in n }?.let { i.qty * it.second }
        else -> null
    }
    return if (grams == null || grams <= 0) null else per100 * (grams / 100)
}

/** A listatétel teljes mennyiségének kalóriája; null, ha nem tudjuk megbecsülni. */
fun itemKcal(name: String, qty: Double?, unit: String): Int? {
    val amount = qty ?: 1.0
    macrosOf(Ingredient(amount, unit, name))?.let { return it.kcal.roundToInt() }
    if (unit != "x" && unit != "db") return null
    // Csomagban vett tételnél a darabár és a kilóár hányadosa adja a csomag súlyát.
    val piece = priceOf(name, 1.0, "x") ?: return null
    val kilo = priceOf(name, 1.0, "kg")?.takeIf { it > 0 } ?: return null
    return macrosOf(Ingredient(amount * 1000 * piece / kilo, "g", name))?.kcal?.roundToInt()
}

/** Egy felnőtt adag; missing: amit nem tudtunk beszámolni. */
fun nutrition(meal: Meal): Pair<Macros, List<String>> {
    val parts = meal.ingredients.map { it.name to macrosOf(it) }
    return parts.mapNotNull { it.second }.fold(Macros(0.0, 0.0, 0.0, 0.0), Macros::plus) to parts.filter { it.second == null }.map { it.first }
}
