package app.zoshop.data

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import app.zoshop.model.Diet
import app.zoshop.model.Family
import app.zoshop.model.Ingredient
import app.zoshop.model.Meal
import app.zoshop.model.amounts
import app.zoshop.model.forWhom
import app.zoshop.model.shown
import app.zoshop.model.stepsOf
import app.zoshop.model.t
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import org.json.JSONArray
import org.json.JSONObject

// ---- Egy recept átadása: csak a recept utazik, a bevásárlólista és a család adatai nem. ----

const val RECIPE_PREFIX = "HKR1:"

const val RECIPE_LINK = "zoshop://recipe/"

const val MAX_STEPS = 1500

private const val APP_PAGE = "https://github.com/zgabor11/zoshop/releases/latest"

fun recipeCode(meal: Meal): String {
    val j = JSONObject().put("n", meal.name).put("s", meal.steps)
        .put("i", JSONArray(meal.ingredients.map { JSONArray().put(it.qty).put(it.unit).put(it.name) }))
    val bytes = ByteArrayOutputStream()
    GZIPOutputStream(bytes).use { it.write(j.toString().toByteArray()) }
    return RECIPE_PREFIX + Base64.getEncoder().encodeToString(bytes.toByteArray())
}

/** null, ha nem recept vagy sérült. Idegentől jön, ezért minden méret korlátozott. */
fun readRecipe(text: String): Meal? = try {
    val code = text.substringAfter(RECIPE_PREFIX, "").trim().takeWhile { !it.isWhitespace() }
    require(code.length in 1..8000)
    val raw = GZIPInputStream(Base64.getDecoder().decode(code).inputStream()).use { input ->
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            require(out.size() <= 20_000)
        }
        out.toByteArray()
    }
    val j = JSONObject(String(raw))
    val list = j.getJSONArray("i")
    require(list.length() in 1..40)
    val ingredients = (0 until list.length()).map { k ->
        val i = list.getJSONArray(k)
        val qty = i.getDouble(0)
        val name = i.getString(2).trim().take(60)
        require(qty >= 0 && qty <= 100_000 && name.isNotEmpty())
        Ingredient(qty, i.getString(1).take(10), name)
    }
    val name = j.getString("n").trim().take(80)
    require(name.isNotEmpty())
    Meal(name, ingredients.all { Diet.VEGETARIAN.accepts(it.name) }, ingredients, j.optString("s").take(MAX_STEPS))
} catch (e: Exception) {
    null
}

/** A kapott recept a saját receptek közé: azonos nevű, de más receptet nem ír felül. */
fun addRecipe(s: State, meal: Meal): State {
    val taken = s.allMeals.associateBy { it.name }
    if (taken[meal.name]?.let { it.ingredients == meal.ingredients && stepsOf(it) == stepsOf(meal) } == true) return s
    var name = meal.name
    var n = 2
    while (name in taken) name = "${meal.name} (${n++})"
    // Átnevezés után a beépített leírás már nem találna rá, ezért elmentjük.
    return s.copy(own = s.own + meal.copy(name = name, steps = if (name == meal.name) meal.steps else stepsOf(meal)))
}

/** Olvasható recept, alatta a kód: annak is elküldhető, aki már elment. */
fun recipeMessage(meal: Meal, f: Family): String = listOf(
    shown(meal.name) + " (" + forWhom(f) + ")",
    amounts(meal, f).joinToString("\n") { "- $it" },
    stepsOf(meal),
    t("Van ZoShopod? Oszd meg vele ezt az üzenetet. Nincs? Innen letöltheted (Android): $APP_PAGE", "Got ZoShop? Share this message to it. If not, get it here (Android): $APP_PAGE") + "\n" + recipeCode(meal),
).filter { it.isNotBlank() }.joinToString("\n\n")
