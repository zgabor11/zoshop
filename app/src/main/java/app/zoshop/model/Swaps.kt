package app.zoshop.model

/** Csere egy hozzávalóra; factor: mennyivel szorozzuk a mennyiséget. */
data class Swap(val name: String, val factor: Double = 1.0)

private fun lower(s: String) = s.replaceFirstChar { it.lowercase() }

private val cheeses = "sajt,cheese,parmezan,parmesan,mozzarella,trappista,feta,cheddar,gouda,edami,ementali,emmental,mascarpone,ricotta,camembert,brie,gorgonzola,halloumi,provolone".split(',')

/** A hozzávaló olyan változata, amely az adott étrendbe belefér. */
fun substitute(diet: Diet, name: String): Swap {
    val n = fold(name)
    return when (diet) {
        Diet.GLUTEN_FREE -> if ("bulgur" in n || "kuszkusz" in n) Swap("Köles") else Swap("Gluténmentes ${lower(name)}")
        Diet.LACTOSE_FREE -> Swap("Laktózmentes ${lower(name)}")
        Diet.DAIRY_FREE -> Swap(
            when {
                "tejfol" in n -> "Növényi tejföl"
                "turo" in n -> "Tofu"
                "joghurt" in n || "kefir" in n -> "Növényi joghurt"
                "vaj" in n -> "Növényi margarin"
                cheeses.any { it in n } -> "Növényi sajt"
                else -> "Növényi tejital"
            },
        )
        Diet.EGG_FREE -> Swap(if ("majonez" in n || "mayo" in n) "Növényi majonéz" else "Tojáspótló")
        Diet.VEGAN -> when {
            !Diet.VEGETARIAN.accepts(name) -> substitute(Diet.VEGETARIAN, name)
            !Diet.DAIRY_FREE.accepts(name) -> substitute(Diet.DAIRY_FREE, name)
            !Diet.EGG_FREE.accepts(name) -> substitute(Diet.EGG_FREE, name)
            else -> Swap("Juharszirup")
        }
        Diet.NUT_FREE -> Swap(
            when {
                "tej" in n || "milk" in n -> "Rizsital"
                "muzli" in n || "muesli" in n || "granola" in n -> "Diómentes müzli"
                else -> "Napraforgómag"
            },
        )
        Diet.PORK_FREE -> Swap(
            when {
                "daralt" in n || "minced" in n || "ground" in n -> "Darált marhahús"
                "virsli" in n -> "Csirkevirsli"
                "kolbasz" in n || "sausage" in n || "szalami" in n || "salami" in n -> "Pulykakolbász"
                "sonka" in n || "szalonna" in n || "bacon" in n || "ham" in n -> "Pulykasonka"
                "zselatin" in n || "gelatin" in n -> "Agar-agar"
                else -> "Pulykamell"
            },
        )
        Diet.VEGETARIAN -> when {
            "zselatin" in n || "gelatin" in n -> Swap("Agar-agar")
            "daralt" in n -> Swap("Szójagranulátum", 0.35) // szárazon mérve jóval kevesebb kell
            "kolbasz" in n || "virsli" in n || "sonka" in n || "szalonna" in n -> Swap("Növényi kolbász")
            else -> Swap("Tofu")
        }
    }
}

/** Az egész ételt átírja úgy, hogy minden bekapcsolt étrendnek megfeleljen. */
fun adapt(meal: Meal, diets: Set<Diet>): Meal {
    val ingredients = meal.ingredients.map { original ->
        Diet.entries.filter { it in diets }.fold(original) { i, d ->
            if (d.accepts(i.name)) i else substitute(d, i.name).let { Ingredient(i.qty * it.factor, i.unit, it.name) }
        }
    }
    return meal.copy(ingredients = ingredients, vegetarian = ingredients.all { Diet.VEGETARIAN.accepts(it.name) })
}

private val general = listOf(
    "csirkemell" to "Pulykamell", "pulykamell" to "Csirkemell", "marhahus" to "Sertéshús", "sertes" to "Pulykamell",
    "lazac" to "Tőkehal", "tokehal" to "Lazac", "tejfol" to "Görög joghurt", "trappista" to "Mozzarella",
    "rizs" to "Köles", "rizs" to "Bulgur", "krumpli" to "Édesburgonya", "kolbasz" to "Gomba", "brokkoli" to "Karfiol",
    "karfiol" to "Brokkoli", "cukkini" to "Gomba", "vorosbab" to "Csicseriborsó", "lencse" to "Vörösbab",
)

/** Javaslatok egy hozzávaló helyett; csak olyan, ami a bekapcsolt étrendnek is megfelel. */
fun alternatives(name: String, diets: Set<Diet>): List<Swap> {
    val n = fold(name)
    val free = Diet.entries.filter { !it.accepts(name) }.map { substitute(it, name) }
    return (free + general.filter { it.first in n }.map { Swap(it.second) })
        .filter { s -> fold(s.name) != n && diets.all { it.accepts(s.name) } }
        .distinctBy { it.name }
}

/** Az itthoni alapanyagokból melyik étel jön ki leginkább. */
data class Idea(val meal: Meal, val missing: List<Ingredient>)

fun ideas(meals: List<Meal>, have: Set<String>): List<Idea> {
    val own = have.map(::fold).toSet()
    return meals.map { m -> Idea(m, m.ingredients.filter { fold(it.name) !in own }) }
        .filter { it.missing.size < it.meal.ingredients.size }
        .sortedWith(compareBy<Idea> { it.missing.size.toDouble() / it.meal.ingredients.size }.thenBy { it.missing.size })
}
