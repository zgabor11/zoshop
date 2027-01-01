package app.zoshop

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// ---- Több, névvel ellátott bevásárlólista. A lista neve a tételen utazik, így a család is látja. ----

/** Az alaplista neve kiírva; tárolva üres szöveg. */
fun listTitle(name: String): String = name.ifEmpty { t("Bevásárlólista", "Shopping list") }

/** A mostani lista tételei. */
val State.listItems: List<Item> get() = items.filter { it.list == list }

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

/** Az alaplista nem törölhető. */
fun deleteList(s: State, name: String): State =
    if (name.isEmpty()) s
    else s.copy(items = s.items.filter { it.list != name }, lists = s.lists - name, list = if (s.list == name) "" else s.list)

/** A listák vízszintes választója. */
@Composable
internal fun ListChips(store: Store, picked: () -> Unit = {}) {
    val s = store.state
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        s.listNames.forEach { name ->
            val count = s.items.count { it.list == name && !it.done }
            FilterChip(selected = s.list == name, onClick = { store.update { it.copy(list = name) }; picked() }, label = { Text("${listTitle(name)} ($count)") })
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

@Composable
internal fun ListsDialog(store: Store, close: () -> Unit, opened: () -> Unit) {
    val s = store.state
    var replacing by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf<Boolean?>(null) }
    fun load(from: String, replace: Boolean) {
        store.update { loadList(it, from, replace) }
        close()
        opened()
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(t("Listáim", "My lists")) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { naming = false }, Modifier.fillMaxWidth()) { Text(t("+ Új lista", "+ New list")) }
                OutlinedButton(onClick = { naming = true }, Modifier.fillMaxWidth()) { Text(t("A mostani mentése új néven", "Save the current one as…")) }
                s.listNames.forEach { name ->
                    val items = s.items.filter { it.list == name }
                    Card {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text("${listTitle(name)} (${items.size})", style = MaterialTheme.typography.titleSmall)
                            if (items.isNotEmpty()) Text(items.joinToString(", ") { it.display() }, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                            if (name == s.list) Text(t("✓ Ezt használod most", "✓ In use now"), color = MaterialTheme.colorScheme.primary)
                            else {
                                Button(onClick = { store.update { it.copy(list = name) }; close(); opened() }, Modifier.fillMaxWidth()) { Text(t("Megnyitás", "Open")) }
                                if (items.isNotEmpty()) {
                                    OutlinedButton(onClick = { load(name, false) }, Modifier.fillMaxWidth()) { Text(t("Hozzáadás a mostanihoz", "Add to the current list")) }
                                    OutlinedButton(onClick = { if (s.listItems.any { !it.done }) replacing = name else load(name, true) }, Modifier.fillMaxWidth()) { Text(t("A mostani lecserélése erre", "Replace the current list")) }
                                }
                            }
                            if (name.isNotEmpty()) TextButton(onClick = { removing = name }) { Text(t("Lista törlése", "Delete list")) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(t("Bezárás", "Close")) } },
    )
    naming?.let { copy -> NameListDialog(store, copy) { naming = null } }
    replacing?.let { from ->
        AlertDialog(
            onDismissRequest = { replacing = null },
            title = { Text(t("Lecseréled a listát?", "Replace the list?")) },
            text = { Text(t("A(z) „${listTitle(s.list)}” még meg nem vett tételei törlődnek (a családnál is), és a(z) „${listTitle(from)}” tételei kerülnek a helyükre.", "Items not yet bought on “${listTitle(s.list)}” are removed (for your family too) and the items of “${listTitle(from)}” take their place.")) },
            confirmButton = { Button(onClick = { load(from, true) }) { Text(t("Lecserélés", "Replace")) } },
            dismissButton = { TextButton(onClick = { replacing = null }) { Text(t("Mégse", "Cancel")) } },
        )
    }
    removing?.let { name ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(t("Törlöd a listát?", "Delete the list?")) },
            text = { Text(t("„$name” minden tétele törlődik, a családnál is.", "All items of “$name” are deleted, for your family too.")) },
            confirmButton = { Button(onClick = { store.update { deleteList(it, name) }; removing = null }) { Text(t("Törlés", "Delete")) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(t("Mégse", "Cancel")) } },
        )
    }
}
