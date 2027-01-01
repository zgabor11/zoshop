package app.zoshop.sync

import app.zoshop.data.Product
import app.zoshop.data.State
import app.zoshop.data.decode
import app.zoshop.data.itemFromJson
import app.zoshop.data.itemJson
import app.zoshop.data.product
import app.zoshop.data.safePhotoName
import app.zoshop.model.Item
import app.zoshop.model.fold
import app.zoshop.model.t
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

// ---- Közös családi lista: a logika Firebase nélkül, hogy tesztelhető legyen. ----

const val INVITE_PREFIX = "HKS1:"

/** A QR-kód tartalmának eleje; csak az app saját beolvasója fogadja el. */
const val INVITE_LINK = "zoshop://join/"

/** Egy család saját Firebase projektje és a lista titkosító kulcsa. Titok: csak a család kapja meg. */
data class FamilyLink(val projectId: String, val appId: String, val apiKey: String, val familyId: String, val key: String) {
    private fun json() = JSONObject().put("p", projectId).put("a", appId).put("k", apiKey).put("f", familyId).put("s", key)
    fun stored(): String = json().toString()
    fun invite(): String = t("ZoShop meghívó a közös bevásárlólistához. Oszd meg ezt az üzenetet a ZoShoppal:", "ZoShop invite to the shared shopping list. Share this message to ZoShop:") +
        "\n" + code()

    fun link(): String = INVITE_LINK + code()

    private fun code() = INVITE_PREFIX + Base64.getEncoder().encodeToString(json().toString().toByteArray())

    companion object {
        fun fromStored(text: String): FamilyLink? = try {
            val j = JSONObject(text)
            FamilyLink(j.getString("p"), j.getString("a"), j.getString("k"), j.getString("f"), j.getString("s")).takeIf { it.valid() }
        } catch (e: Exception) {
            null
        }

        fun fromInvite(text: String): FamilyLink? = try {
            val code = text.substringAfter(INVITE_PREFIX).trim().takeWhile { !it.isWhitespace() }
            if (INVITE_PREFIX !in text || code.length > 2000) null else fromStored(String(Base64.getDecoder().decode(code)))
        } catch (e: IllegalArgumentException) {
            null
        }

        /** A Firebase konzolról letöltött google-services.json; null, ha nem ehhez az apphoz való. */
        fun fromConfig(text: String, random: SecureRandom = SecureRandom()): FamilyLink? = try {
            val j = JSONObject(text)
            val clients = j.getJSONArray("client")
            val client = (0 until clients.length()).map { clients.getJSONObject(it) }
                .first { it.getJSONObject("client_info").getJSONObject("android_client_info").getString("package_name") == "app.zoshop" }
            fun bytes(n: Int) = ByteArray(n).also(random::nextBytes)
            FamilyLink(
                j.getJSONObject("project_info").getString("project_id"),
                client.getJSONObject("client_info").getString("mobilesdk_app_id"),
                client.getJSONArray("api_key").getJSONObject(0).getString("current_key"),
                bytes(16).joinToString("") { "%02x".format(it) },
                Base64.getEncoder().encodeToString(bytes(32)),
            ).takeIf { it.valid() }
        } catch (e: Exception) {
            null
        }
    }

    private fun valid() = projectId.matches(Regex("[a-z0-9-]{4,40}")) && appId.isNotBlank() && apiKey.isNotBlank() &&
        familyId.matches(Regex("[a-f0-9]{32}")) && runCatching { Base64.getDecoder().decode(key).size == 32 }.getOrDefault(false)
}

/** Az azonosító is benne van a hitelesítésben, így a dokumentumokat nem lehet felcserélni. */
fun seal(key: String, uid: String, text: String): String {
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(Base64.getDecoder().decode(key), "AES"))
    c.updateAAD(uid.toByteArray())
    val body = c.doFinal(text.toByteArray())
    return Base64.getEncoder().encodeToString(c.iv + body)
}

fun unseal(key: String, uid: String, sealed: String): String? = try {
    val bytes = Base64.getDecoder().decode(sealed)
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.DECRYPT_MODE, SecretKeySpec(Base64.getDecoder().decode(key), "AES"), GCMParameterSpec(128, bytes, 0, 12))
    c.updateAAD(uid.toByteArray())
    String(c.doFinal(bytes, 12, bytes.size - 12))
} catch (e: Exception) {
    null
}

/** Egy tétel vagy a törlése (item == null), a változás idejével. */
data class Change(val uid: String, val updated: Long, val item: Item?)

fun changeText(c: Change): String = c.item?.let { itemJson(it).toString() } ?: "{}"

fun readChange(uid: String, updated: Long, text: String): Change? = try {
    val j = JSONObject(text)
    Change(uid, updated, if (j.length() == 0) null else itemFromJson(j).copy(uid = uid, updated = updated))
} catch (e: Exception) {
    null
}

/** Ami nálunk újabb annál, amit a közös listán láttunk. */
fun outgoing(s: State, known: Map<String, Long>): List<Change> =
    s.items.filter { it.uid.isNotEmpty() && it.updated > (known[it.uid] ?: -1) }.map { Change(it.uid, it.updated, it) } +
        s.deleted.filter { (uid, at) -> at > (known[uid] ?: -1) }.map { Change(it.key, it.value, null) }

/** A többiektől érkező változások; tételenként az újabb nyer. Az időbélyegeket nem írjuk át. */
fun applyRemote(s: State, changes: List<Change>, now: Long): State {
    val items = s.items.toMutableList()
    val deleted = s.deleted.toMutableMap()
    var nextId = (items.maxOfOrNull { it.id } ?: 0) + 1
    for (c in changes) {
        val i = items.indexOfFirst { it.uid == c.uid }
        val theirs = c.item
        if (theirs == null) {
            if (i >= 0 && items[i].updated > c.updated) continue
            if (i >= 0) items.removeAt(i)
            deleted[c.uid] = maxOf(deleted[c.uid] ?: 0, c.updated)
            continue
        }
        if ((deleted[c.uid] ?: -1) >= c.updated) continue
        deleted.remove(c.uid)
        if (i >= 0) {
            if (c.updated > items[i].updated) items[i] = theirs.copy(id = items[i].id)
            // A 7.7 előtti app a lista nevét eldobta; frissítés után ugyanazzal az időbélyeggel jön meg újra.
            else if (c.updated == items[i].updated && items[i].list.isEmpty() && theirs.list.isNotEmpty()) items[i] = items[i].copy(list = theirs.list)
            continue
        }
        // Ketten külön vették fel ugyanazt: mindkét telefon a kisebb azonosítójút tartja meg.
        val twin = items.indexOfFirst {
            !it.done && !theirs.done && it.list == theirs.list && fold(it.name) == fold(theirs.name) && it.unit == theirs.unit && it.tag == theirs.tag
        }
        when {
            twin < 0 -> items += theirs.copy(id = nextId++)
            theirs.uid < items[twin].uid -> {
                deleted[items[twin].uid] = maxOf(now, items[twin].updated + 1)
                items[twin] = theirs.copy(id = items[twin].id)
            }
            else -> deleted[theirs.uid] = maxOf(now, theirs.updated + 1)
        }
    }
    return s.copy(items = items, deleted = deleted)
}

// ---- Márka és fotó a közös listán: ugyanabban a gyűjteményben, „p-” kezdetű azonosítóval. ----

const val PRODUCT_PREFIX = "p-"

const val MAX_PHOTO_BYTES = 400_000

data class ProductChange(val name: String, val product: Product)

/** Az azonosító a családi kulccsal kevert lenyomat, így a terméknév nem látszik a felhőben. */
fun productId(key: String, name: String): String = PRODUCT_PREFIX +
    java.security.MessageDigest.getInstance("SHA-256").digest("$key\n$name".toByteArray()).take(16).joinToString("") { "%02x".format(it) }

fun outgoingProducts(s: State, known: Map<String, Long>, key: String): List<Pair<String, ProductChange>> =
    s.products.mapNotNull { (name, p) ->
        val id = productId(key, name)
        if (p.updated > (known[id] ?: -1)) id to ProductChange(name, p) else null
    }

fun productText(c: ProductChange, photo: ByteArray?): String {
    val j = JSONObject().put("product", c.name).put("brand", c.product.brand).put("type", c.product.type).put("photo", c.product.photo)
    if (photo != null && photo.size <= MAX_PHOTO_BYTES) j.put("data", Base64.getEncoder().encodeToString(photo))
    return j.toString()
}

/** null, ha nem termékadat; a fotó neve és mérete itt is ellenőrzött, mert a felhőből jön. */
fun readProduct(updated: Long, text: String): Pair<ProductChange, ByteArray?>? = try {
    val j = JSONObject(text)
    val photo = safePhotoName(j.optString("photo"))
    val data = j.optString("data")
    val bytes = if (photo.isEmpty() || data.isEmpty() || data.length > MAX_PHOTO_BYTES * 2) null else Base64.getDecoder().decode(data)
    ProductChange(j.getString("product").take(100), Product(j.optString("brand").take(60), photo, updated, j.optString("type").take(60))) to bytes
} catch (e: Exception) {
    null
}

/** Termékenként az újabb változat marad. */
fun applyProducts(s: State, changes: List<ProductChange>): State {
    val products = s.products.toMutableMap()
    for (c in changes) {
        val mine = products[c.name]
        val theirs = c.product
        if (mine == null || theirs.updated > mine.updated) products[c.name] = theirs
        else if (theirs.updated == 0L && mine.updated == 0L) {
            // A 7.5 előtt megadott adatoknak nincs idejük: ami a felhőben van, az nyer, a hiányzót a sajátom pótolja.
            // Ha így több lett, mint a felhőben, időbélyeget kap, és felmegy a többieknek is.
            val both = Product(theirs.brand.ifEmpty { mine.brand }, theirs.photo.ifEmpty { mine.photo }, type = theirs.type.ifEmpty { mine.type })
            products[c.name] = if (both == theirs) theirs else both.copy(updated = 1)
        }
    }
    return s.copy(products = products)
}

// ---- A mentett listák neve, hogy az üres lista is megjelenjen a többieknél. ----

const val LIST_PREFIX = "l-"

data class ListChange(val name: String, val at: Long, val exists: Boolean)

fun listId(key: String, name: String): String = LIST_PREFIX + productId(key, "list\n$name").removePrefix(PRODUCT_PREFIX)

fun outgoingLists(s: State, known: Map<String, Long>, key: String): List<Pair<String, ListChange>> =
    (s.lists + s.listMarks.keys).distinct().mapNotNull { name ->
        val id = listId(key, name)
        // A régebben létrehozott listának még nincs ideje: a legkisebbel megy fel, bármi felülírja.
        val at = kotlin.math.abs(s.listMarks[name] ?: 1)
        if (at > (known[id] ?: -1)) id to ListChange(name, at, name in s.lists) else null
    }

fun listText(c: ListChange): String = JSONObject().put("list", c.name).put("exists", c.exists).toString()

fun readList(at: Long, text: String): ListChange? = try {
    val j = JSONObject(text)
    j.getString("list").take(30).takeIf { it.isNotEmpty() }?.let { ListChange(it, at, j.getBoolean("exists")) }
} catch (e: Exception) {
    null
}

/** Nevenként az újabb változás nyer. */
fun applyLists(s: State, changes: List<ListChange>): State {
    val next = changes.fold(s) { state, c ->
        val mine = state.listMarks[c.name]
        if (mine != null && kotlin.math.abs(mine) >= c.at) state
        else {
            val lists = if (c.exists) (state.lists + c.name).distinct() else state.lists - c.name
            state.copy(lists = lists, listMarks = state.listMarks + (c.name to if (c.exists) c.at else -c.at))
        }
    }
    // A törölt vagy átnevezett lista nem maradhat kiválasztva, ha a tételei is elmentek (akár később).
    val gone = next.list.isNotEmpty() && (next.listMarks[next.list] ?: 1) < 0 && next.items.none { it.list == next.list }
    return if (gone) next.copy(list = "") else next
}
