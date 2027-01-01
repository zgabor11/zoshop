@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop.model

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import app.zoshop.data.State

// ---- Több, névvel ellátott bevásárlólista. A lista neve a tételen utazik, így a család is látja. ----

/** Az alaplista neve kiírva; tárolva üres szöveg. */
fun listTitle(name: String): String = name.ifEmpty { t("Bevásárlólista", "Shopping list") }

/** A mostani lista tételei. */
/** A névvel mentett lista sablon: abból csak másolunk, ott nincs kosár és a vásárlás nem fogyaszt belőle. */
val State.isTemplate: Boolean get() = list.isNotEmpty()

val State.listItems: List<Item> get() = items.filter { it.list == list }.let { mine -> if (isTemplate) mine.map { it.copy(done = false) } else mine }

/** Rajta van-e már (és még nincs megvéve) a Bevásárlólistán. */
fun State.onShoppingList(item: Item): Boolean =
    items.any { it.list.isEmpty() && !it.done && fold(it.name) == fold(item.name) && it.unit == item.unit && it.tag == item.tag }

/** A hiányzó tételek másolata a Bevásárlólistára; a forrás változatlan, ismételve sem dupláz. */
fun toShopping(s: State, from: List<Item>): State = s.copy(items = s.adding(copies(from.filter { !s.onShoppingList(it) }, "")))

/** Az alaplista, utána a többi névsorban: a helyben felvett üresek és a családtól érkezettek is. */
val State.listNames: List<String>
    get() = listOf("") + (lists + items.map { it.list } + list).filter { it.isNotEmpty() }.distinct().sortedBy(::fold)

fun addList(s: State, name: String): State {
    val n = name.trim().take(30)
    return if (n.isEmpty()) s else s.copy(lists = (s.lists + n).distinct(), list = n)
}

private fun copies(items: List<Item>, into: String) =
    items.map { it.copy(list = into, done = false, id = 0, uid = "", updated = 0, by = "") }

private fun State.adding(items: List<Item>): List<Item> {
    var nextId = (this.items.maxOfOrNull { it.id } ?: 0) + 1
    // A merge az azonosítót a megadott listán belül osztja; a többi listával ne ütközzön.
    return merge(this.items, items).map { if (it.uid.isEmpty()) it.copy(id = nextId++) else it }
}

/** A mostani lista teljes tartalma új (vagy felülírt) nevű listába; a mostani marad a kiválasztott. */
fun copyList(s: State, name: String): State {
    val n = name.trim().take(30)
    if (n.isEmpty() || n == s.list || s.listItems.isEmpty()) return s
    val rest = s.copy(items = s.items.filter { it.list != n }, lists = (s.lists + n).distinct())
    return rest.copy(items = rest.adding(copies(s.listItems, n)))
}

/** Egy másik lista tételei a mostaniba: hozzáadva, vagy a még meg nem vett tételek helyére. */
fun loadList(s: State, from: String, replace: Boolean): State {
    val source = copies(s.items.filter { it.list == from }, s.list)
    val base = if (replace) s.copy(items = s.items.filter { it.list != s.list || it.done }) else s
    return base.copy(items = base.adding(source))
}

/** Törlésjel idő nélkül: a mentés írja rá a pillanatot. */
const val REMOVED_NOW = 0L

/** Mentett lista új néven; foglalt vagy üres névre nem nevez át. */
fun renameList(s: State, from: String, to: String): State {
    val n = to.trim().take(30)
    if (from.isEmpty() || n.isEmpty() || n in s.listNames) return s
    return s.copy(items = s.items.map { if (it.list == from) it.copy(list = n) else it }, lists = s.lists - from + n, list = if (s.list == from) n else s.list, listMarks = s.listMarks + (from to REMOVED_NOW))
}

/** Mentett lista másolata új néven. */
fun duplicateList(s: State, from: String, to: String): State {
    val n = to.trim().take(30)
    if (n.isEmpty() || n in s.listNames) return s
    return s.copy(items = s.adding(copies(s.items.filter { it.list == from }, n)), lists = s.lists + n)
}

/** A tételek törlődnek, a lista megmarad. */
fun clearList(s: State, name: String): State =
    s.copy(items = s.items.filter { it.list != name }, lists = if (name.isEmpty()) s.lists else (s.lists + name).distinct())

private val utc get() = java.util.TimeZone.getTimeZone("UTC")

/** A naptárválasztó UTC éjfélben számol; ez a helyi nap megfelelője. */
fun pickerDay(time: Long, zone: java.util.TimeZone = java.util.TimeZone.getDefault()): Long {
    val local = java.util.Calendar.getInstance(zone).apply { timeInMillis = time }
    return java.util.Calendar.getInstance(utc).apply {
        clear()
        set(local.get(java.util.Calendar.YEAR), local.get(java.util.Calendar.MONTH), local.get(java.util.Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

/** A választott nap, a napon belüli idő megtartásával. */
fun onDay(time: Long, picked: Long, zone: java.util.TimeZone = java.util.TimeZone.getDefault()): Long {
    val chosen = java.util.Calendar.getInstance(utc).apply { timeInMillis = picked }
    return java.util.Calendar.getInstance(zone).apply {
        timeInMillis = time
        set(chosen.get(java.util.Calendar.YEAR), chosen.get(java.util.Calendar.MONTH), chosen.get(java.util.Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

/** Az alaplista nem törölhető. */
fun deleteList(s: State, name: String): State =
    if (name.isEmpty()) s
    else s.copy(items = s.items.filter { it.list != name }, lists = s.lists - name, list = if (s.list == name) "" else s.list, listMarks = s.listMarks + (name to REMOVED_NOW))
