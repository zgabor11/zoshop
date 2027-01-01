@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.zoshop.ai.AiJob
import app.zoshop.data.FAMILY_PREFIX
import app.zoshop.data.RECIPE_PREFIX
import app.zoshop.data.Store
import app.zoshop.data.familyMessage
import app.zoshop.data.readFamily
import app.zoshop.model.Family
import app.zoshop.model.export
import app.zoshop.model.listItems
import app.zoshop.model.listTitle
import app.zoshop.model.meals
import app.zoshop.model.parseList
import app.zoshop.model.t
import app.zoshop.sync.INVITE_PREFIX
import app.zoshop.sync.JoinDialog
import kotlinx.coroutines.launch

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
