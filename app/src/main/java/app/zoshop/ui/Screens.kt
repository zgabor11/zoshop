package app.zoshop.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.zoshop.ai.AiJob
import app.zoshop.ai.Keys
import app.zoshop.ai.Provider
import app.zoshop.ai.askAi
import app.zoshop.ai.validKey
import app.zoshop.data.Accent
import app.zoshop.data.MAX_STEPS
import app.zoshop.data.RECIPE_LINK
import app.zoshop.data.Shared
import app.zoshop.data.Store
import app.zoshop.data.Theme
import app.zoshop.model.Currency
import app.zoshop.model.Diet
import app.zoshop.model.Family
import app.zoshop.model.Language
import app.zoshop.model.Meal
import app.zoshop.model.Units
import app.zoshop.model.adapt
import app.zoshop.model.aiPrompt
import app.zoshop.model.amounts
import app.zoshop.model.approx
import app.zoshop.model.forWhom
import app.zoshop.model.meals
import app.zoshop.model.nutrition
import app.zoshop.model.ownMeal
import app.zoshop.model.portions
import app.zoshop.model.priceNote
import app.zoshop.model.rate
import app.zoshop.model.sampleWeeks
import app.zoshop.model.scale
import app.zoshop.model.shown
import app.zoshop.model.t
import app.zoshop.model.totalPrice
import app.zoshop.model.unknownIngredients
import app.zoshop.model.weekItems
import app.zoshop.model.wishOptions
import app.zoshop.model.wishText
import app.zoshop.sync.Change
import app.zoshop.sync.SyncSettings
import app.zoshop.sync.scanQr
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MenuScreen(store: Store, toList: () -> Unit) {
    val s = store.state
    val context = LocalContext.current
    // Ami nem fér bele az étrendbe, azt nem rejtjük el, hanem átalakítva mutatjuk.
    val visible = s.allMeals.map { adapt(it, s.family.diets) }
    var details by rememberSaveable { mutableStateOf<String?>(null) }
    var pantry by rememberSaveable { mutableStateOf(false) }
    val chosen = visible.filter { it.name in s.chosen }
    var newMeal by remember { mutableStateOf(false) }
    var received by rememberSaveable { mutableStateOf<String?>(null) }
    var scanProblem by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column {
                    Text(t("Jelöld ki a hét ételeit. Minden mennyiség ${forWhom(s.family)} szól.", "Pick this week's meals. All amounts are for ${forWhom(s.family)}."))
                    Button(onClick = { AiJob.open = true }, Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp)) { Text(t("✨ Tervezze meg az AI", "✨ Let AI plan it"), style = MaterialTheme.typography.titleMedium) }
                    FilledTonalButton(onClick = { pantry = true }, Modifier.fillMaxWidth()) { Text(t("Mit főzzek abból, ami itthon van?", "What can I cook from what I have?")) }
                    OutlinedButton(onClick = { newMeal = true }, Modifier.fillMaxWidth()) { Text(t("+ Saját recept", "+ Own recipe")) }
                    OutlinedButton(onClick = {
                        scanProblem = ""
                        scanQr(context, RECIPE_LINK, t("Ez nem ZoShop recept.", "This is not a ZoShop recipe."), { received = it }) { scanProblem = it }
                    }, Modifier.fillMaxWidth()) { Text(t("📷 Recept beolvasása", "📷 Scan a recipe")) }
                    if (scanProblem.isNotEmpty()) Text(scanProblem, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        sampleWeeks.forEach { (name, list) ->
                            SuggestionChip(onClick = { store.update { it.copy(chosen = list.toSet()) } }, label = { Text(t("Minta: ${shown(name)}", "Sample: ${shown(name)}")) })
                        }
                    }
                }
            }
            items(visible, key = { it.name }) { m ->
                val on = m.name in s.chosen
                val adapted = s.allMeals.first { it.name == m.name }.ingredients != m.ingredients
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer),
                    border = if (on) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                            .toggleable(value = on, role = Role.Checkbox) { store.update { st -> st.copy(chosen = if (on) st.chosen - m.name else st.chosen + m.name) } }
                            .padding(12.dp),
                    ) {
                        Text((if (on) "✓ " else "") + shown(m.name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(nutrition(m).first.line() + t(" / adag", " / serving"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        val cost = totalPrice(scale(m, s.family.adults, s.family.kids)).first
                        Text(t("Hozzávalók ára: ${approx(cost)}", "Ingredients: ${approx(cost)}"), style = MaterialTheme.typography.labelMedium)
                        Text(amounts(m, s.family).joinToString(" · "), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val free = Diet.entries.filter {
                                // Allergia- és sertéscímkét csak kérésre írunk ki, hogy ne legyen minden kártya teli.
                                it != Diet.LACTOSE_FREE && ((it != Diet.NUT_FREE && it != Diet.PORK_FREE) || it in s.family.diets) && it.certifies(m)
                            }.joinToString(" · ") { shown(it.label).lowercase() }
                            Text(
                                listOf(if (adapted) t("Átalakítva", "Adapted") else "", free, if (s.family.diets.isNotEmpty() && unknownIngredients(m).isNotEmpty()) t("Ellenőrizd a hozzávalókat", "Check the ingredients") else "")
                                    .filter { it.isNotEmpty() }.joinToString(": "),
                                Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                            )
                            TextButton(onClick = { details = m.name }) { Text(t("Részletek", "Details")) }
                        }
                    }
                }
            }
            item { Text(priceNote(), style = MaterialTheme.typography.bodySmall) }
        }
        Button(
            onClick = {
                store.add(weekItems(chosen, s.family.adults, s.family.kids, s.family.atHome))
                store.update { it.copy(chosen = emptySet()) }
                toList()
            },
            enabled = chosen.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) { Text(t("Hozzávalók a listára (${chosen.size} étel)", "Add ingredients to list (${chosen.size} meals)")) }
    }
    if (newMeal) MealDialog(store) { newMeal = false }
    received?.let { RecipeImportDialog(store, it) { received = null } }
    details?.let { MealSheet(store, it) { details = null } }
    if (pantry) PantrySheet(store, toList) { pantry = false }
    if (AiJob.open) AiDialog(store, aiPrompt(s.family, chosen.map { it.name })) { share(context, it) }
}

@Composable
private fun MealDialog(store: Store, close: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var lines by rememberSaveable { mutableStateOf("") }
    var portions by rememberSaveable { mutableIntStateOf(4) }
    var steps by rememberSaveable { mutableStateOf("") }
    val meal = ownMeal(name, portions.toDouble(), lines)?.copy(steps = steps.trim())
    AlertDialog(
        onDismissRequest = close,
        title = { Text(t("Saját recept", "Own recipe")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(t("Étel neve", "Meal name")) }, singleLine = true)
                Counter(t("Hány adag?", "Servings"), portions, 1) { portions = it }
                OutlinedTextField(lines, { lines = it }, Modifier.heightIn(min = 120.dp), label = { Text(t("Hozzávalók, soronként", "Ingredients, one per line")) }, placeholder = { Text(t("500g csirkemell\n2 tojás", "500g chicken breast\n2 eggs")) })
                OutlinedTextField(steps, { steps = it.take(MAX_STEPS) }, Modifier.heightIn(min = 100.dp), label = { Text(t("Elkészítés (nem kötelező)", "How to make it (optional)")) })
            }
        },
        confirmButton = {
            Button(enabled = meal != null, onClick = {
                store.update { s -> s.copy(own = s.own.filter { it.name != meal!!.name } + meal!!) }
                close()
            }) { Text(t("Mentés", "Save")) }
        },
        dismissButton = { TextButton(onClick = close) { Text(t("Mégse", "Cancel")) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiDialog(store: Store, base: String, send: (String) -> Unit) {
    val context = LocalContext.current
    val keys = remember { Keys(context) }
    val provider = keys.provider
    var wish by rememberSaveable { mutableStateOf("") }
    val busy = AiJob.busy
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { said -> wish = listOf(wish.trim(), said).filter { it.isNotEmpty() }.joinToString(", ") }
    }
    val wishes = store.state.wishes
    val asked = wishText(wishes, wish)
    val prompt = if (asked.isEmpty()) base else t("$base Külön kérés: $asked", "$base Extra wishes: $asked")
    AlertDialog(
        onDismissRequest = { if (!busy) AiJob.cancel() },
        title = { Text(t("AI heti lista", "AI weekly list")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t("Koppints, ami kell:", "Tap what you want:"), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    wishOptions.forEach { (hu, en) ->
                        val on = hu in wishes
                        Choice(selected = on, onClick = { store.update { it.copy(wishes = if (on) it.wishes - hu else it.wishes + hu) } }, label = { Text(t(hu, en)) })
                    }
                }
                OutlinedTextField(
                    wish, { wish = it }, Modifier.fillMaxWidth(),
                    label = { Text(t("Külön kérés (nem kötelező)", "Extra wish (optional)")) }, placeholder = { Text(t("pl. pénteken hal legyen", "e.g. fish on Friday")) },
                )
                // A párbeszédablaknak saját fókuszkezelője van.
                val dialogFocus = LocalFocusManager.current
                FilledTonalButton(onClick = {
                    dialogFocus.clearFocus()
                    val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, t("hu-HU", "en-US"))
                    try { speech.launch(i) } catch (e: ActivityNotFoundException) { AiJob.error = t("Nincs beszédfelismerő a telefonon.", "No speech recogniser on this phone.") }
                }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("🎤 Diktálás", "🎤 Dictate")) }
                Text(
                    if (keys.has(provider)) t("A(z) ${provider.label} kapja meg a létszámot, az étrendet, az itthon lévőket és a kérésedet. A hívás a saját kulcsod számlájára megy.", "${provider.label} receives the headcount, diet, what you have at home and your wish. The call is billed to your own key.")
                    else t("Nincs ${provider.label} kulcs. Írd be itt: Beállítások → AI tervező, vagy küldd el a kérést egy AI appnak.", "No ${provider.label} key. Enter it under Settings → AI planner, or send the request to an AI app."),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (AiJob.error.isNotEmpty()) Text(AiJob.error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            if (keys.has(provider)) Button(enabled = !busy, onClick = {
                val key = keys.get(provider)
                val model = keys.model(provider)
                val ask = prompt
                if (key == null) AiJob.error = t("A mentett kulcs nem olvasható, írd be újra.", "The saved key cannot be read; enter it again.")
                else AiJob.start { askAi(provider, key, model, ask) }
            }) { Text(t("Kérem a listát", "Get the list")) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { send(prompt) }, enabled = !busy) { Text(t("Küldés appnak", "Send to app")) }
                TextButton(onClick = { AiJob.cancel() }) { Text(t("Mégse", "Cancel")) }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FamilyScreen(store: Store) {
    val s = store.state
    fun family(change: (Family) -> Family) = store.update { it.copy(family = change(it.family)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Group(t("Súgó", "Help")) { HelpContent() }
      Heading(t("Család és étkezés", "Family and food"))
      Group(t("Család", "Family"), open = true) {
        Counter(t("Felnőttek", "Adults"), s.family.adults, 1) { n -> family { it.copy(adults = n) } }
        Counter(t("Gyerekek", "Kids"), s.family.kids, 0) { n -> family { it.copy(kids = n) } }

      }
      Group(t("Étrend", "Diet")) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Diet.entries.forEach { d ->
                val on = d in s.family.diets
                Choice(selected = on, onClick = { family { it.copy(diets = if (on) it.diets - d else it.diets + d) } }, label = { Text(shown(d.label)) })
            }
        }
        OutlinedTextField(s.family.diet, { v -> family { it.copy(diet = v) } }, Modifier.fillMaxWidth(),
            label = { Text(t("Válogatósság (az AI veszi figyelembe)", "Picky eating (used by the AI)")) }, placeholder = { Text(t("pl. a kicsi nem eszik gombát", "e.g. the little one hates mushrooms")) })
        OutlinedTextField(s.family.atHome, { v -> family { it.copy(atHome = v) } }, Modifier.fillMaxWidth(),
            label = { Text(t("Ami mindig van itthon (vesszővel)", "Always at home (comma separated)")) })

      }
      Heading(t("Alkalmazás", "App"))
      Group(t("Megjelenés", "Appearance")) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Theme.entries.forEach { t -> Choice(selected = s.theme == t, onClick = { store.update { it.copy(theme = t) } }, label = { Text(shown(t.label)) }) }
        }
        Text(t("Az app színe: ${s.accent.label}", "App colour: ${shown(s.accent.label)}"))
        Swatches(Accent.entries.map { it.light to it.dark }, s.accent.ordinal, Accent.entries.map { shown(it.label) }) { i -> store.update { it.copy(accent = Accent.entries[i]) } }
        Text(t("A polcsorok színét a lista kártyáinak fejlécében, a színes körre koppintva állíthatod.", "Change aisle colours by tapping the dot in a card header on the list."), style = MaterialTheme.typography.bodySmall)
        if (s.colors.isNotEmpty()) TextButton(onClick = { store.update { it.copy(colors = emptyMap()) } }) { Text(t("Polcsorszínek visszaállítása", "Reset aisle colours")) }
        Row(Modifier.fillMaxWidth().toggleable(value = s.headers, role = Role.Switch) { v -> store.update { it.copy(headers = v) } }, verticalAlignment = Alignment.CenterVertically) {
            Text(t("Polcsor-fejlécek a Keep-listában", "Aisle headers in the Keep list"), Modifier.weight(1f))
            Switch(checked = s.headers, onCheckedChange = null)
        }

      }
      Group("Nyelv / Language") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Language.entries.forEach { l -> Choice(selected = s.language == l, onClick = { store.update { it.copy(language = l) } }, label = { Text(l.label) }) }
        }
      }
      Group(t("Mértékegység és pénznem", "Units and currency")) { UnitSettings(store) }
      Group(t("AI tervező", "AI planner")) { AiSettings() }
      Heading(t("Adatok", "Data"))
      Group(t("Családi megosztás", "Family sharing")) {
        Text(
            t("A Bevásárlás fülön koppints a megosztás ikonra, és küldd el üzenetben. A másik telefonon oszd meg az üzenetet a ZoShoppal, vagy illeszd be a ⋮ menüből.", "Tap the share icon on the Shop tab and send the message. On the other phone, share it to ZoShop or paste it from the ⋮ menu."),
            style = MaterialTheme.typography.bodySmall,
        )
      }
      Group(t("Közös családi lista", "Shared family list")) { SyncSettings(store) }
      Group(t("Biztonsági mentés", "Backup")) { BackupSection(store) }
      Group(t("Frissítés", "Updates")) { UpdatePrompt(manual = true) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitSettings(store: Store) {
    val s = store.state
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Choice(selected = !s.imperial, onClick = { store.update { it.copy(imperial = false) } }, label = { Text(t("Metrikus (g, l)", "Metric (g, l)")) })
        Choice(selected = s.imperial, onClick = { store.update { it.copy(imperial = true) } }, label = { Text(t("Angolszász (lb, fl oz)", "US (lb, fl oz)")) })
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Currency.entries.forEach { c -> Choice(selected = s.currency == c, onClick = { store.update { it.copy(currency = c) } }, label = { Text("${c.name} (${c.symbol})") }) }
    }
    if (s.currency != Currency.HUF) {
        var rate by remember(s.currency) { mutableStateOf(s.rate(s.currency).toString()) }
        OutlinedTextField(rate, { v ->
            rate = v
            v.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }?.let { r -> store.update { it.copy(rates = it.rates + (s.currency to r)) } }
        }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(t("1 ${s.currency.name} hány forint", "Forints per 1 ${s.currency.name}")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Text(t("Alapértelmezés: MNB, 2026. december 30. Az árfolyam nem frissül magától.", "Default: Hungarian National Bank, 30 December 2026. The rate does not update itself."), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Heading(text: String) = Text(text, Modifier.padding(start = 8.dp, top = 8.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

/** Koppintásra nyílik; a nyitott állapot megmarad. */
@Composable
private fun Group(title: String, open: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable(title) { mutableStateOf(open) }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded }.heightIn(min = 56.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(if (expanded) "▾" else "▸")
            }
            if (expanded) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}

@Composable
private fun AiSettings() {
    val context = LocalContext.current
    val keys = remember { Keys(context) }
    var provider by remember { mutableStateOf(keys.provider) }
    var key by remember(provider) { mutableStateOf("") }
    var saved by remember(provider) { mutableStateOf(keys.has(provider)) }
    val focus = LocalFocusManager.current
    var model by remember(provider) { mutableStateOf(keys.model(provider)) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Provider.entries.forEach { p -> Choice(selected = provider == p, onClick = { provider = p; keys.provider = p }, label = { Text(p.label) }) }
    }
    OutlinedTextField(
        key, { key = it }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(if (saved) t("${provider.label} API-kulcs (mentve)", "${provider.label} API key (saved)") else t("${provider.label} API-kulcs", "${provider.label} API key")) },
        visualTransformation = PasswordVisualTransformation(),
    )
    if (saved && key.isEmpty()) Text(
        t("✓ A kulcs el van mentve. A mező biztonsági okból üres marad.", "✓ The key is saved. The field stays empty for safety."),
        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
    )
    if (key.isNotBlank() && !validKey(key)) Text(t("Ez nem API-kulcs: szóköz vagy ékezetes karakter van benne.", "This is not an API key: it contains a space or a non-ASCII character."), color = MaterialTheme.colorScheme.error)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(enabled = validKey(key), onClick = { keys.set(provider, key); key = ""; saved = true; focus.clearFocus() }) { Text(t("Kulcs mentése", "Save key")) }
        if (saved) OutlinedButton(onClick = { keys.remove(provider); saved = false }) { Text(t("Kulcs törlése", "Delete key")) }
    }
    OutlinedTextField(model, { model = it; keys.setModel(provider, it) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(t("Modell", "Model")) })
    Text(t("A kulcs titkosítva marad ezen a telefonon, a családi üzenetbe nem kerül be. A használat a kulcs gazdájának számlájára megy.", "The key stays encrypted on this phone and is never put in the family message. Usage is billed to the key owner."), style = MaterialTheme.typography.bodySmall)
}
