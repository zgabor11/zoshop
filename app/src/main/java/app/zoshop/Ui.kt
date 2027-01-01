@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val tags = listOf("", "Apa", "Anya", "Gyerek")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(store: Store, shared: String?, sharedDone: () -> Unit, keepScreenOn: (Boolean) -> Unit, startTab: Int = 0) {
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    var importing by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var pastTrips by remember { mutableStateOf(false) }
    var savingList by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun undoable(message: String, action: () -> Unit) {
        val before = store.state
        action()
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(message, t("Visszavonás", "Undo"), duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) store.restore(before)
        }
    }
    LaunchedEffect(AiJob.result) { AiJob.result?.let { importing = it; AiJob.result = null } }
    LaunchedEffect(shared) { if (shared != null) { importing = shared; sharedDone() } }
    LaunchedEffect(tab) { keepScreenOn(tab == 2) }
    /** Fülváltáskor a megnyitott mentett lista bezárul: a Bevásárlás mindig a bevásárlólista. */
    fun go(to: Int, list: String = "") {
        if (store.state.list != list) store.update { it.copy(list = list) }
        tab = to
    }
    // Újraindítás után se maradjon kiválasztva egy mentett lista, ha nem azt szerkesztjük.
    LaunchedEffect(Unit) { if (tab != 4 && store.state.list.isNotEmpty()) store.update { it.copy(list = "") } }
    val editing = tab == 4 && store.state.list.isNotEmpty()
    BackHandler(enabled = editing) { go(4) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(listOf("ZoShop", t("Ételek a családnak", "Family meals"), listTitle(""), t("Beállítások", "Settings"), if (editing) store.state.list else t("Listáim", "My lists"))[tab], fontWeight = FontWeight.Bold) },
                navigationIcon = { if (editing) IconButton(onClick = { go(4) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Vissza a listáimhoz", "Back to my lists")) } },
                actions = {
                    if (tab == 2 || editing) {
                        IconButton(onClick = { share(context, familyMessage(store.state)) }) { Icon(Icons.Default.Share, t("Megosztás a családdal", "Share with family")) }
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, t("Továbbiak", "More")) }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(text = { Text(t("Mentés új néven", "Save as a new list")) }, onClick = { menu = false; savingList = true })
                            DropdownMenuItem(text = { Text(t("Listáim", "My lists")) }, onClick = { menu = false; go(4) })
                            DropdownMenuItem(text = { Text(t("Korábbi vásárlások", "Past trips")) }, onClick = { menu = false; pastTrips = true })
                            DropdownMenuItem(text = { Text(t("Lista beillesztése", "Paste a list")) }, onClick = { menu = false; importing = "" })
                            DropdownMenuItem(
                                text = { Text(t("Sima lista küldése (Keep)", "Send plain list (Keep)")) },
                                onClick = { menu = false; share(context, export(store.state.listItems, store.state.headers)) },
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                listOf(
                    Triple(0, t("Kezdőlap", "Home"), Icons.Default.Home), Triple(1, t("Ételek", "Meals"), Icons.Default.DateRange),
                    Triple(2, t("Bevásárlás", "Shop"), Icons.Default.ShoppingCart), Triple(4, t("Listáim", "My lists"), Icons.AutoMirrored.Filled.List),
                    Triple(3, t("Beállítások", "Settings"), Icons.Default.Settings),
                ).forEach { (i, label, icon) ->
                    NavigationBarItem(selected = tab == i, onClick = { go(i) }, icon = { Icon(icon, null) }, label = { Text(label, maxLines = 1) })
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).consumeWindowInsets(pad).imePadding().fillMaxSize()) {
            when (tab) {
                0 -> HomeScreen(store, { go(1) }, { go(2) }, { go(3) }, { go(4, it) })
                1 -> MenuScreen(store) { go(2) }
                2 -> ListScreen(store, ::undoable)
                4 -> if (editing) ListScreen(store, ::undoable) else SavedListsScreen(store) { go(2) }
                else -> FamilyScreen(store)
            }
        }
    }
    UpdatePrompt(manual = false)
    if (pastTrips) TripsDialog(store) { pastTrips = false }
    if (savingList) NameListDialog(store, copy = true) { savingList = false }
    importing?.takeIf { INVITE_PREFIX in it }?.let { JoinDialog(store, it) { importing = null } }
    importing?.takeIf { RECIPE_PREFIX in it }?.let { RecipeImportDialog(store, it) { importing = null } }
    importing?.takeIf { INVITE_PREFIX !in it && RECIPE_PREFIX !in it }?.let { text ->
        val family = readFamily(text)
        val parsed = if (family == null && FAMILY_PREFIX !in text) parseList(text) else emptyList()
        AlertDialog(
            onDismissRequest = { importing = null },
            title = { Text(if (family != null) t("Családi lista", "Family list") else t("Lista beillesztése", "Paste a list")) },
            text = {
                Column {
                    if (family != null) Text(t("${family.items.size} tétel érkezett. Összefésüljük a tiéddel: tételenként az újabb változat marad.", "${family.items.size} items received. They are merged with yours; the newer version of each item wins."))
                    else {
                        OutlinedTextField(text, { importing = it }, Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 320.dp), placeholder = { Text(t("Soronként egy tétel, vagy a kapott családi üzenet", "One item per line, or the family message you received")) })
                        Text(if (FAMILY_PREFIX in text) t("A családi kód sérült vagy hiányos; kérd újra.", "The family code is damaged or incomplete; ask for it again.") else t("${parsed.size} tétel", "${parsed.size} items"), style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
            confirmButton = {
                Button(enabled = family != null || parsed.isNotEmpty(), onClick = {
                    if (family != null) store.mergeFamily(family) else store.add(parsed)
                    importing = null; go(2)
                }) { Text(if (family != null) t("Összefésülés", "Merge") else t("Hozzáadás", "Add")) }
            },
            dismissButton = { TextButton(onClick = { importing = null }) { Text(t("Mégse", "Cancel")) } },
        )
    }
}

@Composable
internal fun TripsDialog(store: Store, close: () -> Unit) {
    val trips = store.state.trips
    val dates = remember { SimpleDateFormat(t("MMMM d., EEEE", "EEEE, d MMMM"), Locale(t("hu", "en"))) }
    // A törlés második koppintásra történik; a szerkesztett vásárlást az ideje azonosítja.
    var sure by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(t("Korábbi vásárlások", "Past trips")) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (trips.isEmpty()) item { Text(t("Még nincs. A „Vásárlás kész” gomb ide menti a kosárba tett tételeket.", "Nothing yet. “Finish trip” saves the items in your basket here.")) }
                items(trips, key = { it.time }) { trip ->
                    Card {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            if (trip.name.isNotEmpty()) Text(trip.name, style = MaterialTheme.typography.titleMedium)
                            Text(t("✓ Megvásárolva: ", "✓ Bought: ") + dates.format(Date(trip.time)), fontWeight = FontWeight.Bold)
                            Text(trip.lines.mapNotNull { parseLine(it) }.joinToString(", ") { it.display() }, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { store.add(trip.lines.mapNotNull { parseLine(it) }); close() }) { Text(t("Újra a listára", "Add again")) }
                            FlowRow {
                                TextButton(onClick = { editing = trip.time }) { Text(t("Név, dátum", "Name, date")) }
                                TextButton(onClick = {
                                    if (sure == trip.time) store.update { s -> s.copy(trips = s.trips.filter { it.time != trip.time }) } else sure = trip.time
                                }) { Text(if (sure == trip.time) t("Biztos? Koppints újra", "Sure? Tap again") else t("Törlés", "Delete"), color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(t("Bezárás", "Close")) } },
    )
    trips.firstOrNull { it.time == editing }?.let { trip -> EditTrip(store, trip) { editing = null } }
}

/** Saját név és a vásárlás napja; a napon belüli idő megmarad. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTrip(store: Store, trip: Trip, close: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(trip.name) }
    var time by rememberSaveable { mutableStateOf(trip.time) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val day = remember { SimpleDateFormat(t("yyyy. MM. dd.", "d MMM yyyy"), Locale(t("hu", "en"))) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(t("Név és dátum", "Name and date")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.take(30) }, singleLine = true, label = { Text(t("Név, pl. Nagybevásárlás", "Name, e.g. Big shop")) })
                OutlinedButton(onClick = { picking = true }, Modifier.fillMaxWidth()) { Text("📅 " + day.format(Date(time))) }
            }
        },
        confirmButton = {
            Button(onClick = {
                store.update { s -> s.copy(trips = s.trips.map { if (it.time == trip.time) it.copy(name = name.trim(), time = time) else it }.sortedByDescending { it.time }) }
                close()
            }) { Text(t("Mentés", "Save")) }
        },
        dismissButton = { TextButton(onClick = close) { Text(t("Mégse", "Cancel")) } },
    )
    if (picking) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = pickerDay(time))
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { time = onDay(time, it) }
                    picking = false
                }) { Text("OK") }
            },
        ) { DatePicker(picker) }
    }
}

internal fun share(context: android.content.Context, text: String) {
    if (text.isBlank()) {
        Toast.makeText(context, t("Nincs mit megosztani.", "Nothing to share."), Toast.LENGTH_SHORT).show()
        return
    }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, t("Megosztás", "Share")))
}

/** Fent a haladás és a kártyák, lent, hüvelykujj-közelben a beírás. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListScreen(store: Store, undoable: (String, () -> Unit) -> Unit) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddBar(store: Store) {
    // A javaslatok és a névgombok csak gépelés közben látszanak, különben eltakarnák a listát.
    val keyboardUp = WindowInsets.isImeVisible
    var text by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    // Beírás vagy diktálás után a billentyűzet ne takarja a listát.
    fun done() { focus.clearFocus(); keyboard?.hide() }
    fun add(lines: String) {
        store.add(lines.split(Regex(",(?!\\d)|\\n| és | and ")).mapNotNull { parseLine(it) }.map { if (it.tag.isEmpty()) it.copy(tag = tag) else it }, store.state.list)
    }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { add(splitDictation(it).joinToString("\n")) }
        done()
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            val typing = keyboardUp || text.isNotBlank()
            val suggestions = if (typing) store.suggestions(text) else emptyList()
            if (suggestions.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.forEach { s -> SuggestionChip(onClick = { add(s); text = "" }, label = { Text("+ ${shown(s)}") }) }
            }
            @OptIn(ExperimentalLayoutApi::class)
            // A kiválasztott név látható marad, különben észrevétlenül kerülne a következő tételekre.
            if (typing || tag.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { w -> FilterChip(selected = tag == w, onClick = { tag = w }, label = { Text(shown(w).ifEmpty { t("Közös", "Shared") }) }) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    text, { text = it }, Modifier.weight(1f),
                    placeholder = { Text(t("pl. 2x tej, 500g darált hús", "e.g. 2x milk, 500g minced meat")) },
                    singleLine = true, shape = RoundedCornerShape(28.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add(text); text = ""; done() }),
                )
                FilledIconButton(
                    modifier = Modifier.padding(start = 8.dp).size(56.dp),
                    onClick = {
                        if (text.isNotBlank()) { add(text); text = ""; done() }
                        else {
                            done()
                            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, t("hu-HU", "en-US"))
                                // Felsorolás közben tarthasson szünetet (nem minden felismerő veszi figyelembe).
                                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
                                .putExtra(RecognizerIntent.EXTRA_PROMPT, t("Sorold fel egyben, pl. két kiló krumpli, tej, tíz tojás", "Say it all at once, e.g. two kilos potatoes, milk, ten eggs"))
                            try { speech.launch(i) } catch (e: ActivityNotFoundException) {
                                Toast.makeText(context, t("Nincs beszédfelismerő a telefonon.", "No speech recogniser on this phone."), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                ) {
                    if (text.isBlank()) Text("🎤", Modifier.semantics { contentDescription = t("Diktálás", "Dictate") })
                    else Icon(Icons.Default.Add, t("Hozzáadás", "Add"))
                }
            }
        }
    }
}

/** Alulról felcsúszó szerkesztő, nagy mennyiség-léptetővel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSheet(store: Store, item: Item, remove: () -> Unit, close: () -> Unit) {
    var line by remember(item.id) { mutableStateOf(listOf(item.shownQty, shown(item.name)).filter { it.isNotEmpty() }.joinToString(" ")) }
    var section by remember(item.id) { mutableStateOf(item.section) }
    var who by remember(item.id) { mutableStateOf(item.tag) }
    var brand by rememberSaveable(item.id) { mutableStateOf(store.state.product(item.name)?.brand.orEmpty()) }
    var type by rememberSaveable(item.id) { mutableStateOf(store.state.product(item.name)?.type.orEmpty()) }
    var photo by rememberSaveable(item.id) { mutableStateOf(store.state.product(item.name)?.photo.orEmpty()) }
    fun step(direction: Int) {
        val p = parseLine(line) ?: return
        // A léptetés a mező tartalmából indul; változatlan mennyiségnél a tárolt, pontos értékből.
        val next = stepped(keepQuantity(item, p), direction)
        line = "${next.shownQty} ${shown(next.name)}"
    }
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(shown(item.name), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = close) { Icon(Icons.Default.Close, t("Bezárás módosítás nélkül", "Close without changes")) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = { step(-1) }, Modifier.size(56.dp), contentPadding = PaddingValues(0.dp)) { Text("−", style = MaterialTheme.typography.headlineSmall) }
                OutlinedTextField(line, { line = it }, Modifier.weight(1f).padding(horizontal = 8.dp), singleLine = true)
                FilledTonalButton(onClick = { step(1) }, Modifier.size(56.dp), contentPadding = PaddingValues(0.dp)) { Text("+", style = MaterialTheme.typography.headlineSmall) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val current = parseLine(line)
                unitChoices().forEach { unit ->
                    FilterChip(selected = current?.unit?.ifEmpty { "x" } == unit, label = { Text(unitLabel(unit)) }, onClick = {
                        val p = parseLine(line) ?: return@FilterChip
                        val number = p.qty ?: 1.0
                        val next = withUnit(keepQuantity(item, p), unit)
                        // Angolszász egységnél a beírt számot a beolvasás váltja át.
                        line = if (Units.imperial && unit in listOf("lb", "oz", "fl oz", "qt")) "${number.toString().removeSuffix(".0")} $unit ${shown(p.name)}"
                        else "${next.shownQty} ${shown(next.name)}"
                    })
                }
            }
            OutlinedTextField(brand, { brand = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(t("Márka (nem kötelező)", "Brand (optional)")) })
            OutlinedTextField(type, { type = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(t("Típus / kiszerelés (pl. szénsavmentes, 1,5 l)", "Type / size (e.g. still, 1.5 l)")) })
            PhotoPicker(photo) { photo = it }
            tipFor(item.name, store.state.family.diets)?.let { tip ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(t("Mit érdemes venni?", "What to buy"), style = MaterialTheme.typography.titleSmall)
                        Text(tip.type, style = MaterialTheme.typography.bodyMedium)
                        tip.brand?.let { Text(t("Márka: $it", "Brand: $it"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) }
                        if (tip.brand != null) Text(t("Régebbi teszt: a termék azóta változhatott.", "Older test: the product may have changed."), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { w -> FilterChip(selected = who == w, onClick = { who = w }, label = { Text(shown(w).ifEmpty { t("Közös", "Shared") }) }) }
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Section.entries.forEach { s -> FilterChip(selected = section == s, onClick = { section = s }, label = { Text(shown(s.label)) }) }
            }
            Button(
                onClick = {
                    parseLine(line)?.let { typed ->
                        val p = keepQuantity(item, typed)
                        val changed = item.copy(name = p.name, qty = p.qty, unit = p.unit, section = section, tag = who)
                        store.update { s -> s.copy(items = s.items.map { if (it.id == item.id) changed else it }).withProduct(changed.name, Product(brand.trim(), photo, type = type.trim())) }
                    }
                    close()
                },
                Modifier.fillMaxWidth().height(52.dp),
            ) { Text(t("Mentés", "Save")) }
            TextButton(onClick = { remove(); close() }, Modifier.fillMaxWidth()) { Text(t("Törlés", "Delete")) }
        }
    }
}

@Composable
internal fun Counter(label: String, value: Int, min: Int, change: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        OutlinedButton(onClick = { change(value - 1) }, enabled = value > min) { Text("−") }
        Text("$value", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
        OutlinedButton(onClick = { change(value + 1) }, enabled = value < 12) { Text("+") }
    }
}
