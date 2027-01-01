@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.zoshop.data.State
import app.zoshop.data.Store
import app.zoshop.model.Item
import app.zoshop.model.addList
import app.zoshop.model.clearList
import app.zoshop.model.copyList
import app.zoshop.model.deleteList
import app.zoshop.model.duplicateList
import app.zoshop.model.listItems
import app.zoshop.model.listNames
import app.zoshop.model.listTitle
import app.zoshop.model.loadList
import app.zoshop.model.renameList
import app.zoshop.model.shown
import app.zoshop.model.t
import app.zoshop.model.toShopping

/** A listák vízszintes választója. */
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

/** A mentett listák egy helyen: koppintásra szerkeszthető, egy gombbal a bevásárlásba tehető. */
@Composable
internal fun SavedListsScreen(store: Store, shop: () -> Unit) {
    val s = store.state
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var naming by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val saved = s.listNames.filter { it.isNotEmpty() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(t("Ide írod össze, amit rendszeresen veszel. A vásárlás ezeket nem módosítja.", "Keep what you buy regularly here. Shopping never changes these."), style = MaterialTheme.typography.bodyMedium)
        saved.forEach { name ->
            val items = s.items.filter { it.list == name }
            Card(onClick = { store.update { it.copy(list = name) } }, Modifier.fillMaxWidth()) {
                Column(Modifier.padding(start = 16.dp, top = 4.dp, end = 8.dp, bottom = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        Text(t("${items.size} tétel", "${items.size} items"), style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = { picked = name }, Modifier.semantics { contentDescription = t("$name műveletei", "Actions for $name") }) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
                    }
                    if (items.isNotEmpty()) {
                        Text(items.take(5).joinToString(", ") { shown(it.name) } + if (items.size > 5) "…" else "", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Button(onClick = { store.update { toShopping(it, items).copy(list = "") }; shop() }, Modifier.fillMaxWidth().padding(top = 8.dp, end = 8.dp)) { Text(t("🛒 Mindet a bevásárlásba", "🛒 Add all to shopping")) }
                    }
                }
            }
        }
        if (saved.isEmpty()) Text(t("Még nincs lista. Pl. Heti, Havi, Buli.", "No lists yet, e.g. Weekly, Monthly, Party."))
        Button(onClick = { naming = false }, Modifier.fillMaxWidth().height(52.dp)) { Text(t("+ Új lista", "+ New list")) }
        if (s.items.any { it.list.isEmpty() }) OutlinedButton(onClick = { naming = true }, Modifier.fillMaxWidth()) { Text(t("A bevásárlólista mentése listaként", "Save the shopping list as a list")) }
    }
    naming?.let { copy -> NameListDialog(store, copy) { naming = null } }
    picked?.let { name -> ListActions(store, name, { picked = null }) { picked = null } }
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
                    action("add", t("Hozzáadom ide: $current", "Add into $current"), t("$other → $current: ami még nincs rajta, hozzákerül; semmi nem törlődik.", "$other → $current: whatever is missing is added, nothing is deleted."), false) { toShopping(it, incoming).copy(list = "") }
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
