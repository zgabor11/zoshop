@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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

/** A listák vízszintes választója. */
/** Egyforma lapok két oszlopban: kevés helyet foglalnak, és mind látszik. Az [extra] az utolsó szabad helyre kerül. */
@Composable
internal fun ListChips(store: Store, picked: () -> Unit = {}, extra: (@Composable (Modifier) -> Unit)? = null) {
    val s = store.state
    val cells: List<@Composable (Modifier) -> Unit> = s.listNames.map { name ->
        val count = s.items.count { it.list == name && (name.isNotEmpty() || !it.done) }
        val cell: @Composable (Modifier) -> Unit = { m -> ListTile(listTitle(name), count, s.list == name, m) { store.update { it.copy(list = name) }; picked() } }
        cell
    } + listOfNotNull(extra)
    Column {
        cells.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { it(Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ListTile(title: String, count: Int, on: Boolean, modifier: Modifier, pick: () -> Unit) {
    Surface(
        selected = on, onClick = pick, modifier = modifier.height(48.dp).padding(vertical = 3.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text("$count", Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun NameListDialog(store: Store, copy: Boolean, close: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val s = store.state
    val empty = copy && s.listItems.isEmpty()
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (copy) t("Lista mentése új néven", "Save the list under a new name") else t("Új lista", "New list")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (empty) Text(t("A lista üres, nincs mit menteni.", "The list is empty; nothing to save."))
                else {
                    OutlinedTextField(name, { name = it.take(30) }, singleLine = true, label = { Text(t("A lista neve, pl. Hétvége", "List name, e.g. Weekend")) })
                    if (copy && name.trim() in s.listNames) Text(t("Ilyen nevű lista már van; a tartalma felülíródik.", "A list with this name exists; its contents are overwritten."), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            if (!empty) Button(enabled = name.isNotBlank() && !(copy && name.trim() == s.list), onClick = {
                store.update { if (copy) copyList(it, name) else addList(it, name) }
                close()
            }) { Text(if (copy) t("Mentés", "Save") else t("Létrehozás", "Create")) }
        },
        dismissButton = { TextButton(onClick = close) { Text(t("Mégse", "Cancel")) } },
    )
}

/** Felül, amiből vásárolunk; alatta a mentett listák, egy-egy sorban. */
@Composable
internal fun ListsDialog(store: Store, close: () -> Unit, opened: () -> Unit) {
    val s = store.state
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var naming by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val main = s.items.filter { it.list.isEmpty() }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(t("Listáim", "My lists")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(onClick = { store.update { it.copy(list = "") }; close(); opened() }, Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("🛒 ${listTitle("")} (${main.count { !it.done }})", style = MaterialTheme.typography.titleMedium)
                        Text(t("Ebből vásárolsz. Koppints a megnyitásához.", "You shop from this one. Tap to open."), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(t("Mentett listák – a vásárlás nem módosítja őket", "Saved lists – shopping never changes them"), style = MaterialTheme.typography.labelLarge)
                val saved = s.listNames.filter { it.isNotEmpty() }
                if (saved.isEmpty()) Text(t("Még nincs. Pl. Heti, Havi, Buli.", "None yet, e.g. Weekly, Monthly, Party."), style = MaterialTheme.typography.bodySmall)
                saved.forEach { name ->
                    OutlinedCard(onClick = { picked = name }, Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${if (name == s.list) "✓ " else ""}$name (${s.items.count { it.list == name }})", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            Text("›", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                OutlinedButton(onClick = { naming = false }, Modifier.fillMaxWidth()) { Text(t("+ Új üres mentett lista", "+ New empty saved list")) }
                // A másolás a kiválasztott listából dolgozik, ezért előbb a Bevásárlólistára váltunk.
                OutlinedButton(onClick = { store.update { it.copy(list = "") }; naming = true }, Modifier.fillMaxWidth(), enabled = main.isNotEmpty()) { Text(t("A Bevásárlólista mentése", "Save the shopping list")) }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(t("Bezárás", "Close")) } },
    )
    naming?.let { copy -> NameListDialog(store, copy) { naming = null } }
    picked?.let { name -> ListActions(store, name, { picked = null }) { picked = null; close(); opened() } }
}

/** Egy lista műveletei: mindegyik kiírja, mi honnan hova kerül, és mi törlődik. */
@Composable
private fun ListActions(store: Store, name: String, close: () -> Unit, done: () -> Unit) {
    val s = store.state
    // Hozzáadni és lecserélni mindig a Bevásárlólistát lehet; mentett listát ez nem ír át.
    val current = listTitle("")
    val other = listTitle(name)
    val incoming = s.items.filter { it.list == name }
    val lost = s.items.filter { it.list.isEmpty() && !it.done }
    // A veszélyes művelet második koppintásra hajtódik végre.
    var sure by rememberSaveable(name) { mutableStateOf("") }
    fun run(change: (State) -> State) {
        store.update(change)
        done()
    }
    @Composable
    fun action(key: String, label: String, explain: String, danger: Boolean, change: (State) -> State) {
        Button(
            onClick = { if (!danger || sure == key) run(change) else sure = key },
            Modifier.fillMaxWidth(),
            colors = if (danger) ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError) else ButtonDefaults.buttonColors(),
        ) { Text(if (sure == key) t("Biztos? Koppints újra", "Sure? Tap again") else label) }
        Text(explain, style = MaterialTheme.typography.bodySmall)
    }
    fun names(items: List<Item>) = items.take(6).joinToString(", ") { shown(it.name) } + if (items.size > 6) "…" else ""
    // null: nincs névbekérés; false: átnevezés, true: másolás.
    var duplicating by rememberSaveable(name) { mutableStateOf<Boolean?>(null) }
    var newName by rememberSaveable(name) { mutableStateOf("") }
    duplicating?.let { copy ->
        AlertDialog(
            onDismissRequest = { duplicating = null },
            title = { Text(if (copy) t("„$other” másolása", "Copy “$other”") else t("„$other” átnevezése", "Rename “$other”")) },
            text = {
                Column {
                    OutlinedTextField(newName, { newName = it.take(30) }, singleLine = true, label = { Text(t("Új név", "New name")) })
                    if (newName.trim() in s.listNames && (copy || newName.trim() != name)) Text(t("Ilyen nevű lista már van.", "A list with this name exists."), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(enabled = newName.isNotBlank() && newName.trim() !in s.listNames, onClick = {
                    store.update { if (copy) duplicateList(it, name, newName) else renameList(it, name, newName) }
                    duplicating = null
                    close()
                }) { Text(t("Mentés", "Save")) }
            },
            dismissButton = { TextButton(onClick = { duplicating = null }) { Text(t("Mégse", "Cancel")) } },
        )
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("$other (${incoming.size})") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (incoming.isNotEmpty()) Text(names(incoming), style = MaterialTheme.typography.bodySmall)
                action("open", t("Megnyitás, szerkesztés", "Open and edit"), t("Megnézheted és átírhatod a mentett listát.", "See and change the saved list."), false) { it.copy(list = name) }
                if (incoming.isNotEmpty()) {
                    action("add", t("Hozzáadom ide: $current", "Add into $current"), t("$other → $current: ${incoming.size} tétel kerül hozzá, semmi nem törlődik.", "$other → $current: ${incoming.size} items are added, nothing is deleted."), false) { loadList(it.copy(list = ""), name, false) }
                        action("replace", t("Lecserélem: $current", "Replace $current"),
                            t("$current új tartalma: $other. ", "$current gets the items of $other. ") +
                                if (lost.isEmpty()) t("Nem törlődik semmi.", "Nothing is deleted.") else t("Törlődik ${lost.size} tétel (a családnál is): ${names(lost)}", "${lost.size} items are deleted (for family too): ${names(lost)}"),
                            lost.isNotEmpty()) { loadList(it.copy(list = ""), name, true) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { newName = name; duplicating = false }, Modifier.weight(1f)) { Text(t("Átnevezés", "Rename")) }
                    OutlinedButton(onClick = { newName = ""; duplicating = true }, Modifier.weight(1f)) { Text(t("Másolás", "Copy")) }
                }
                if (incoming.isNotEmpty()) action("clear", t("Tartalom törlése", "Delete contents"), t("A ${incoming.size} tétel törlődik (a családnál is), a lista megmarad.", "The ${incoming.size} items are deleted (for family too); the list stays."), true) { clearList(it, name) }
                action("delete", t("„$other” törlése", "Delete “$other”"), t("A lista és ${incoming.size} tétele törlődik, a családnál is.", "The list and its ${incoming.size} items are deleted, for family too."), true) { deleteList(it, name) }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(t("Vissza", "Back")) } },
    )
}
