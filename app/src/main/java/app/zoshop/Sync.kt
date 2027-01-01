package app.zoshop

import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

// ---- Közös családi lista: a logika Firebase nélkül, hogy tesztelhető legyen. ----

const val INVITE_PREFIX = "HKS1:"
/** A QR-kód linkje: a kamera ezzel nyitja meg az appot. */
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
            continue
        }
        // Ketten külön vették fel ugyanazt: mindkét telefon a kisebb azonosítójút tartja meg.
        val twin = items.indexOfFirst {
            !it.done && !theirs.done && fold(it.name) == fold(theirs.name) && it.unit == theirs.unit && it.tag == theirs.tag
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
