package app.zoshop.data

import app.zoshop.model.Currency
import app.zoshop.model.Diet
import app.zoshop.model.Family
import app.zoshop.model.Ingredient
import app.zoshop.model.Item
import app.zoshop.model.Language
import app.zoshop.model.Meal
import app.zoshop.model.Section
import app.zoshop.model.export
import app.zoshop.model.fold
import app.zoshop.model.listItems
import app.zoshop.model.listTitle
import app.zoshop.model.t
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import org.json.JSONArray
import org.json.JSONObject

private fun <T> JSONArray?.map(f: (JSONObject) -> T): List<T> = if (this == null) emptyList() else List(length()) { f(getJSONObject(it)) }

private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else List(length()) { getString(it) }

private fun item(i: Item) = JSONObject().put("id", i.id).put("name", i.name).put("qty", i.qty ?: JSONObject.NULL)
    .put("unit", i.unit).put("section", i.section.name).put("tag", i.tag).put("done", i.done).put("uid", i.uid).put("updated", i.updated).put("by", i.by).put("list", i.list).put("note", i.note)

private fun item(o: JSONObject) = Item(
    o.getString("name"), if (o.isNull("qty")) null else o.getDouble("qty"), o.optString("unit"),
    Section.valueOf(o.getString("section")), o.optString("tag"), o.optBoolean("done"), o.optLong("id"),
    o.optString("uid").ifEmpty { java.util.UUID.randomUUID().toString() }, o.optLong("updated"), o.optString("by").take(20), o.optString("list").take(30), o.optString("note").take(80),
)

fun itemJson(i: Item): JSONObject = item(i)

fun itemFromJson(o: JSONObject): Item = item(o)

private fun meal(m: Meal) = JSONObject().put("name", m.name).put("vegetarian", m.vegetarian)
    .put("ingredients", JSONArray(m.ingredients.map { JSONObject().put("qty", it.qty).put("unit", it.unit).put("name", it.name) }))
    .put("steps", m.steps)

private fun meal(o: JSONObject) = Meal(
    o.getString("name"), o.getBoolean("vegetarian"),
    o.getJSONArray("ingredients").map { Ingredient(it.getDouble("qty"), it.getString("unit"), it.getString("name")) },
    o.optString("steps").take(MAX_STEPS),
)

private fun products(map: Map<String, Product>, photos: Boolean): JSONObject = JSONObject().also { o ->
    map.forEach { (name, p) ->
        val entry = JSONObject().put("brand", p.brand).put("type", p.type)
        if (photos) entry.put("photo", p.photo).put("t", p.updated)
        if (photos || p.brand.isNotEmpty() || p.type.isNotEmpty()) o.put(name, entry)
    }
}

private fun products(o: JSONObject?): Map<String, Product> = o?.keys()?.asSequence()?.associateWith {
    val p = o.getJSONObject(it)
    Product(p.optString("brand").take(60), safePhotoName(p.optString("photo")), p.optLong("t"), p.optString("type").take(60))
} ?: emptyMap()

private fun longs(o: JSONObject?): Map<String, Long> = o?.keys()?.asSequence()?.associateWith { o.getLong(it) } ?: emptyMap()

fun toJson(s: State): JSONObject = JSONObject()
    .put("items", JSONArray(s.items.map(::item)))
    .put("adults", s.family.adults).put("kids", s.family.kids).put("diet", s.family.diet).put("atHome", s.family.atHome)
    .put("diets", JSONArray(s.family.diets.map { it.name }))
    .put("chosen", JSONArray(s.chosen.toList()))
    .put("history", JSONObject(s.history))
    .put("headers", s.headers)
    .put("theme", s.theme.name)
    .put("language", s.language.name)
    .put("imperial", s.imperial)
    .put("me", s.me)
    .put("currency", s.currency.name)
    .put("rates", JSONObject(s.rates.mapKeys { it.key.name }))
    .put("accent", s.accent.name)
    .put("colors", JSONObject(s.colors.mapKeys { it.key.name }))
    .put("own", JSONArray(s.own.map(::meal)))
    .put("trips", JSONArray(s.trips.map { JSONObject().put("time", it.time).put("lines", JSONArray(it.lines)).put("name", it.name) }))
    .put("deleted", JSONObject(s.deleted))
    .put("list", s.list)
    .put("lists", JSONArray(s.lists))
    .put("listMarks", JSONObject(s.listMarks))
    .put("products", products(s.products, true))
    .put("pantry", JSONArray(s.pantry.toList()))
    .put("wishes", JSONArray(s.wishes.toList()))
    .put("demo", JSONArray(s.demo.toList()))

/** Az opt... hívások miatt az 1.0-s változat mentése is betölthető. */
fun fromJson(j: JSONObject): State {
    val history = j.optJSONObject("history")
    return State(
        items = j.optJSONArray("items").map(::item),
        family = Family(
            j.optInt("adults", 2), j.optInt("kids", 2), j.optString("diet"), j.optString("atHome"),
            j.optJSONArray("diets").strings().map { Diet.valueOf(it) }.toSet(),
        ),
        chosen = j.optJSONArray("chosen").strings().toSet(),
        history = history?.keys()?.asSequence()?.associateWith { history.getInt(it) } ?: emptyMap(),
        headers = j.optBoolean("headers"),
        language = Language.valueOf(j.optString("language", Language.SYSTEM.name)),
        imperial = j.optBoolean("imperial"),
        me = j.optString("me"),
        currency = Currency.valueOf(j.optString("currency", Currency.HUF.name)),
        rates = j.optJSONObject("rates")?.let { r -> r.keys().asSequence().associate { Currency.valueOf(it) to r.getDouble(it) } } ?: emptyMap(),
        theme = Theme.valueOf(j.optString("theme", Theme.SYSTEM.name)),
        accent = Accent.valueOf(j.optString("accent", Accent.GREEN.name)),
        colors = j.optJSONObject("colors")?.let { c -> c.keys().asSequence().associate { Section.valueOf(it) to c.getInt(it) } } ?: emptyMap(),
        own = j.optJSONArray("own").map(::meal),
        trips = j.optJSONArray("trips").map { Trip(it.getLong("time"), it.getJSONArray("lines").strings(), it.optString("name").take(30)) },
        deleted = longs(j.optJSONObject("deleted")),
        list = j.optString("list"),
        lists = j.optJSONArray("lists").strings(),
        listMarks = longs(j.optJSONObject("listMarks")),
        products = products(j.optJSONObject("products")),
        pantry = j.optJSONArray("pantry").strings().toSet(),
        wishes = j.optJSONArray("wishes").strings().toSet(),
        demo = j.optJSONArray("demo").strings().toSet(),
    )
}

// ---- Családi megosztás: a lista egy üzenetben utazik, szerver nélkül. ----

const val FAMILY_PREFIX = "HK1:"

data class Shared(val items: List<Item>, val deleted: Map<String, Long>, val own: List<Meal>, val brands: Map<String, Product> = emptyMap())

/** Olvasható lista, alatta a kód, amit a másik HetiKosár összefésül. Kulcs és családi beállítás nincs benne. */
fun familyMessage(s: State, now: Long = System.currentTimeMillis()): String {
    val json = JSONObject().put("items", JSONArray(s.items.map(::item)))
        .put("deleted", JSONObject(recent(s.deleted, now))).put("own", JSONArray(s.own.map(::meal)))
        // A márka utazik, a fotó nem: az üzenet kicsi marad.
        .put("products", products(s.products.filterKeys { k -> s.items.any { fold(it.name) == k } }, false))
    val bytes = java.io.ByteArrayOutputStream()
    GZIPOutputStream(bytes).use { it.write(json.toString().toByteArray()) }
    return listTitle(s.list) + ":\n${export(s.listItems, false)}\n\n" + t("Oszd meg ezt az üzenetet a ZoShoppal:", "Share this message to ZoShop:") + "\n" +
        FAMILY_PREFIX + Base64.getEncoder().encodeToString(bytes.toByteArray())
}

fun readFamily(text: String): Shared? {
    val code = text.substringAfter(FAMILY_PREFIX, "").trim().substringBefore('\n').trim()
    if (code.isEmpty()) return null
    return try {
        val raw = GZIPInputStream(Base64.getDecoder().decode(code).inputStream()).use { input ->
            // Idegen üzenetből jön: a kicsomagolt méretet korlátozzuk.
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                require(out.size() <= 1_000_000)
            }
            out.toByteArray()
        }
        val j = JSONObject(String(raw))
        Shared(j.optJSONArray("items").map(::item), longs(j.optJSONObject("deleted")), j.optJSONArray("own").map(::meal), products(j.optJSONObject("products")))
    } catch (e: Exception) {
        null
    }
}

/** Tételenként az újabb változat marad; a törlés is átjön, ha a törlés óta nem módosították. */
fun mergeShared(mine: State, other: Shared): State {
    val deleted = (mine.deleted.keys + other.deleted.keys).associateWith { maxOf(mine.deleted[it] ?: 0, other.deleted[it] ?: 0) }
    val items = mine.items.toMutableList()
    var nextId = (items.maxOfOrNull { it.id } ?: 0) + 1
    for (theirs in other.items) {
        var i = items.indexOfFirst { it.uid == theirs.uid }
        // Ketten külön vették fel ugyanazt: egy tétel legyen, közös azonosítóval.
        if (i < 0) i = items.indexOfFirst {
            !it.done && !theirs.done && it.list == theirs.list && fold(it.name) == fold(theirs.name) && it.unit == theirs.unit && it.tag == theirs.tag
        }
        if (i < 0) items += theirs.copy(id = nextId++)
        else {
            val old = items[i]
            val newer = if (theirs.updated > old.updated) theirs else old
            items[i] = newer.copy(id = old.id, uid = minOf(old.uid, theirs.uid))
        }
    }
    val own = mine.own + other.own.filter { o -> mine.own.none { it.name == o.name } }
    // Ami nálam már be van állítva, marad.
    val brands = other.brands.filter { mine.products[it.key]?.let { p -> p.brand.isEmpty() && p.type.isEmpty() } != false }
        .mapValues { (name, p) ->
            val old = mine.products[name]
            // Újabb időbélyeg, hogy a közös listára is felmenjen.
            if (p.brand.isEmpty() && p.type.isEmpty()) old ?: Product() else (old ?: Product()).copy(brand = p.brand, type = p.type, updated = if (old == null) 0 else old.updated + 1)
        }
    return mine.copy(items = items.filter { (deleted[it.uid] ?: -1) < it.updated }, deleted = deleted, own = own, products = mine.products + brands)
}
