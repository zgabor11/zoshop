package app.zoshop.model

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*

fun portions(f: Family): Double = f.adults + 0.6 * f.kids

fun forWhom(f: Family): String = t("${f.adults + f.kids} főre (${f.adults} felnőtt, ${f.kids} gyerek)", "${f.adults + f.kids} people (${f.adults} adults, ${f.kids} kids)")

fun amounts(meal: Meal, f: Family): List<String> =
    scale(meal, f.adults, f.kids).map { listOf(it.shownQty, shown(it.name).lowercase()).filter(String::isNotEmpty).joinToString(" ") }

/** Az átírt sorokból recept; a változatlan sor megtartja az eredeti, kerekítetlen mennyiséget. */
fun editedMeal(original: Meal, f: Family, text: String): Meal? {
    val before = scale(original, f.adults, f.kids).map { it.display() }.zip(original.ingredients).toMutableList()
    val ingredients = text.lines().mapNotNull { line ->
        val i = before.indexOfFirst { it.first == line.trim() }
        if (i >= 0) before.removeAt(i).second else ownMeal(original.name, portions(f), line)?.ingredients?.single()
    }
    if (ingredients.isEmpty()) return null
    return original.copy(vegetarian = ingredients.all { Diet.VEGETARIAN.accepts(it.name) }, ingredients = ingredients)
}
