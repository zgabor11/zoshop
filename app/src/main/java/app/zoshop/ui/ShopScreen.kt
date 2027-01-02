@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop.ui

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zoshop.ai.AskDialog
import app.zoshop.data.Product
import app.zoshop.data.Store
import app.zoshop.data.Trip
import app.zoshop.data.product
import app.zoshop.model.Diet
import app.zoshop.model.Item
import app.zoshop.model.Section
import app.zoshop.model.approx
import app.zoshop.model.fold
import app.zoshop.model.iconFor
import app.zoshop.model.isTemplate
import app.zoshop.model.itemKcal
import app.zoshop.model.listItems
import app.zoshop.model.listNames
import app.zoshop.model.listTitle
import app.zoshop.model.onShoppingList
import app.zoshop.model.parseList
import app.zoshop.model.priceOf
import app.zoshop.model.sampleList
import app.zoshop.model.shown
import app.zoshop.model.shownQty
import app.zoshop.model.t
import app.zoshop.model.tipFor
import app.zoshop.model.toShopping
import app.zoshop.model.totalPrice
import java.util.Date
import kotlinx.coroutines.launch

/** Fent a haladás és a kártyák, lent, hüvelykujj-közelben a beírás. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListScreen(store: Store, undoable: (String, () -> Unit) -> Unit) {
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var coloring by remember { mutableStateOf<Section?>(null) }
    var closed by rememberSaveable { mutableStateOf(listOf<String>()) }
    val haptic = LocalHapticFeedback.current
    val items = store.state.listItems
    var asking by rememberSaveable { mutableStateOf(false) }
    var clearing by rememberSaveable { mutableStateOf(false) }
    val open = items.filter { !it.done }
    val done = items.filter { it.done }
    val template = store.state.isTemplate
    val context = LocalContext.current
    fun copy(from: List<Item>) {
        val added = from.count { !store.state.onShoppingList(it) }
        store.update { toShopping(it, from) }
        val message = if (added == 0) t("Már rajta van a Bevásárlólistán", "Already on the shopping list")
        else t("$added tétel a Bevásárlólistára másolva", "$added items copied to the shopping list")
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    fun toggle(item: Item) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (template) copy(listOf(item)) else store.toggle(item.id)
    }
    fun remove(item: Item) = undoable(t("${shown(item.name)} törölve", "${shown(item.name)} deleted")) { store.delete(item.id) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (template) Button(onClick = { copy(items) }, Modifier.weight(1f), enabled = items.isNotEmpty()) { Text(t("🛒 Mindet a bevásárlásba", "🛒 Add all to shopping")) }
            else Box(Modifier.weight(1f)) {
                var picking by remember { mutableStateOf(false) }
                val saved = store.state.listNames.filter { it.isNotEmpty() }
                OutlinedButton(onClick = { picking = true }, Modifier.fillMaxWidth(), enabled = saved.isNotEmpty()) { Text(t("📋 Hozzáadás listából", "📋 Add from a list")) }
                DropdownMenu(picking, { picking = false }) {
                    saved.forEach { name ->
                        val from = store.state.items.filter { it.list == name }
                        DropdownMenuItem(text = { Text("$name (${from.size})") }, onClick = { picking = false; copy(from) })
                    }
                }
            }
            FilledTonalButton(onClick = { asking = true }) { Text("✨ AI") }
        }
        if (asking) AskDialog(store) { asking = false }
        if (!template) NewFromFamily(store)
        if (template) Text(t("Mentett lista: a vásárlás nem módosítja.", "Saved list: shopping never changes it."), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall)
        if (items.isNotEmpty() && !template) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(t("${done.size} / ${items.size} a kosárban", "${done.size} / ${items.size} in the basket"), style = MaterialTheme.typography.labelLarge)
                LinearProgressIndicator(progress = { done.size.toFloat() / items.size }, Modifier.fillMaxWidth().padding(top = 4.dp).height(8.dp))
                val (sum, known) = totalPrice(items)
                if (known > 0) Text(t("Becsült végösszeg: ${approx(sum)} ($known/${items.size} tétel)", "Estimated total: ${approx(sum)} ($known of ${items.size} items)"), style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { clearing = true }) { Text(t("🗑 Lista ürítése", "🗑 Empty the list")) }
            }
        }
        if (items.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (template) t("Üres a mentett lista.\nÍrd be lent, mi legyen rajta.", "This saved list is empty.\nType below what belongs on it.") else t("Üres a lista.\nÍrj be valamit lent, vagy válassz a heti menüből.", "The list is empty.\nType something below or pick from the weekly menu."), Modifier.padding(32.dp))
                    FilledTonalButton(onClick = { store.add(parseList(sampleList), store.state.list) }) { Text(t("Mintalista betöltése", "Load sample list")) }
                }
            }
        } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            open.sortedBy { fold(shown(it.name)) }.groupBy { it.section }.toSortedMap().forEach { (section, list) ->
                item(key = section.name) {
                    val folded = section.name in closed
                    SectionCard(
                        title = shown(section.label), count = list.size, color = section.color(), folded = folded,
                        fold = { closed = if (folded) closed - section.name else closed + section.name },
                        recolor = { coloring = section },
                    ) {
                        list.forEach { item -> key(item.id) { SwipeRow(item, store.state.product(item.name), store.state.family.diets, { toggle(item) }, { remove(item) }, template, template && store.state.onShoppingList(item)) { editing = item.id } } }
                    }
                }
            }
            if (done.isNotEmpty()) item(key = "done") {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Text(t("Kosárban · ${done.size}", "In basket · ${done.size}"), Modifier.padding(start = 16.dp, top = 12.dp), style = MaterialTheme.typography.titleMedium)
                    done.sortedBy { fold(shown(it.name)) }.forEach { item -> key(item.id) { SwipeRow(item, store.state.product(item.name), store.state.family.diets, { toggle(item) }, { remove(item) }, template, template && store.state.onShoppingList(item)) { editing = item.id } } }
                    Button(
                        onClick = { undoable(t("Vásárlás lezárva", "Trip finished")) { store.finishTrip() } },
                        Modifier.fillMaxWidth().padding(12.dp).height(52.dp),
                    ) { Text(t("Vásárlás kész", "Finish trip")) }
                }
            }
        }
        AddBar(store)
    }

    coloring?.let { section ->
        ModalBottomSheet(onDismissRequest = { coloring = null }) {
            Column(Modifier.padding(16.dp).navigationBarsPadding()) {
                Text(t("${shown(section.label)}: válassz színt", "${shown(section.label)}: pick a colour"), style = MaterialTheme.typography.titleMedium)
                Swatches(palette.map { it.second to it.third }, colorIndex(section, store.state.colors), palette.map { shown(it.first) }) { i ->
                    store.update { it.copy(colors = it.colors + (section to i)) }
                    coloring = null
                }
            }
        }
    }
    if (clearing) AlertDialog(
        onDismissRequest = { clearing = false },
        title = { Text(t("Kiüríted a listát?", "Empty the list?")) },
        text = { Text(t("A(z) „${listTitle(store.state.list)}” lista mind a(z) ${items.size} tétele törlődik, a közös listán a családnál is.", "All ${items.size} items of “${listTitle(store.state.list)}” are deleted, on the shared list for your family too.")) },
        confirmButton = { Button(onClick = { clearing = false; undoable(t("Lista kiürítve", "List emptied")) { store.update { s -> s.copy(items = s.items.filter { it.list != s.list }) } } }) { Text(t("Ürítés", "Empty")) } },
        dismissButton = { TextButton(onClick = { clearing = false }) { Text(t("Mégse", "Cancel")) } },
    )
    items.firstOrNull { it.id == editing }?.let { item -> EditSheet(store, item, { remove(item) }) { editing = null } }
}

/** Vásárlás közben is látszik, ha valaki a családból most írt fel valamit; az OK-ig fent marad. */
@Composable
private fun NewFromFamily(store: Store) {
    val new = store.state.items.filter { it.uid in store.incoming && it.list.isEmpty() && !it.done }
    if (new.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(new.size) { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.tertiaryContainer)) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("🔔 Új a listán", "🔔 New on the list"), style = MaterialTheme.typography.titleSmall)
                new.groupBy { it.by }.forEach { (who, items) ->
                    val names = items.joinToString { shown(it.name) }
                    Text(if (who.isEmpty()) names else "${shown(who)}: $names", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                }
            }
            TextButton(onClick = { store.seenIncoming() }) { Text("OK") }
        }
    }
}

@Composable
private fun SectionCard(
    title: String, count: Int, color: Color, folded: Boolean, fold: () -> Unit, recolor: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(Modifier.fillMaxWidth().animateContentSize(), shape = RoundedCornerShape(24.dp)) {
        Row(
            Modifier.fillMaxWidth().background(color.copy(alpha = 0.16f)).clickable(onClickLabel = if (folded) t("Kinyitás", "Expand") else t("Összecsukás", "Collapse"), onClick = fold),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clickable(role = Role.Button, onClick = recolor).semantics { contentDescription = t("$title színe", "$title colour") },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(22.dp).background(color, CircleShape)) }
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text("$count ${if (folded) "▸" else "▾"}", Modifier.padding(end = 16.dp), color = color, fontWeight = FontWeight.Bold)
        }
        if (!folded) content()
    }
}

/** Jobbra húzva kosárba (vagy vissza), balra húzva törlés. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeRow(item: Item, product: Product?, diets: Set<Diet>, toggle: () -> Unit, remove: () -> Unit, template: Boolean, copied: Boolean, edit: () -> Unit) {
    val swipe = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = swipe,
        onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.StartToEnd) toggle() else remove()
            scope.launch { swipe.reset() }
        },
        backgroundContent = {
            val deleting = swipe.dismissDirection == SwipeToDismissBoxValue.EndToStart
            if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) Box(
                Modifier.fillMaxSize()
                    .background(if (deleting) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (deleting) Alignment.CenterEnd else Alignment.CenterStart,
            ) { Icon(if (deleting) Icons.Default.Delete else if (template) Icons.Default.Add else Icons.Default.Check, null) }
        },
    ) { ItemRow(item, product, diets, toggle, remove, template, copied, edit) }
}

/** A sor koppintásra pipál; a mennyiség gombja szerkeszt. */
@Composable
private fun ItemRow(item: Item, product: Product?, diets: Set<Diet>, toggle: () -> Unit, remove: () -> Unit, template: Boolean, copied: Boolean, edit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
            .toggleable(value = item.done || copied, role = Role.Checkbox, onValueChange = { toggle() })
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A pipa helyén a kosár gomb: egy koppintás a kosárba, még egy vissza.
        FilledTonalIconButton(onClick = toggle, Modifier.padding(start = 8.dp, end = 6.dp).size(44.dp)) {
            if (copied) Icon(Icons.Default.Check, t("${shown(item.name)} már a Bevásárlólistán", "${shown(item.name)} already on the shopping list"))
            else if (template) Icon(Icons.Default.Add, t("${shown(item.name)} a Bevásárlólistára", "${shown(item.name)} to the shopping list"))
            else if (item.done) Text("↩", Modifier.semantics { contentDescription = t("${shown(item.name)} vissza a listára", "${shown(item.name)} back to the list") }, fontSize = 24.sp)
            else Icon(Icons.Default.ShoppingCart, t("${shown(item.name)} a kosárba", "${shown(item.name)} to basket"))
        }
        val style = if (item.done) MaterialTheme.typography.titleMedium.copy(textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.outline)
        else MaterialTheme.typography.titleMedium
        // A saját fotó felülírja az alapikont; az ikont a képernyőolvasó nem olvassa fel külön.
        if (!product?.photo.isNullOrEmpty()) Photo(product!!.photo, Modifier.padding(end = 8.dp).size(36.dp))
        else Box(Modifier.padding(end = 8.dp).size(36.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) { Text(iconFor(item.name, item.section), fontSize = 24.sp) }
        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
            Text(shown(item.name), style = style)
            if (item.done && item.by.isNotEmpty()) Text("✓ ${shown(item.by)} · ${clock(item.updated)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            if (item.note.isNotEmpty()) Text("📝 ${item.note}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            val wanted = listOf(product?.brand.orEmpty(), product?.type.orEmpty()).filter { it.isNotEmpty() }.joinToString(" · ")
            if (wanted.isNotEmpty()) Text(wanted, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
            // A sorban csak a mentes figyelmeztetés; a tesztgyőztes márka és a teljes tanács a szerkesztőben.
            val tip = if (item.done) null else tipFor(item.name, diets)
            val hint = tip?.warning
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            val price = if (item.done) null else priceOf(item.name, item.qty, item.unit)
            val kcal = if (item.done) null else itemKcal(item.name, item.qty, item.unit)
            val facts = listOfNotNull(price?.let(::approx), kcal?.let { "$it kcal" }).joinToString(" · ")
            if (facts.isNotEmpty()) Text(facts, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
        }
        if (item.tag.isNotEmpty()) Text(
            shown(item.tag), Modifier.background(tagColor(item.tag).copy(alpha = 0.18f), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium, color = tagColor(item.tag),
        )
        // A mennyiségre koppintva szerkeszthető; a törlés tőle külön, a sor szélén.
        Box(
            Modifier.padding(start = 6.dp).heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer)
                .clickable(role = Role.Button, onClick = edit).semantics { contentDescription = t("${shown(item.name)} módosítása", "Edit ${shown(item.name)}"); stateDescription = item.shownQty }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) { Text("${item.shownQty} ✎", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer) }
        IconButton(onClick = remove, Modifier.padding(start = 8.dp).size(44.dp)) { Icon(Icons.Default.Close, t("${shown(item.name)} törlése", "Delete ${shown(item.name)}"), tint = MaterialTheme.colorScheme.outline) }
    }
}

private fun clock(time: Long): String = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(time))
