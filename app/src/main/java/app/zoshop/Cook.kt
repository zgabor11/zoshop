package app.zoshop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

fun portions(f: Family): Double = f.adults + 0.6 * f.kids
fun forWhom(f: Family): String = t("${f.adults + f.kids} főre (${f.adults} felnőtt, ${f.kids} gyerek)", "${f.adults + f.kids} people (${f.adults} adults, ${f.kids} kids)")

fun amounts(meal: Meal, f: Family): List<String> =
    scale(meal, f.adults, f.kids).map { listOf(it.shownQty, shown(it.name).lowercase()).filter(String::isNotEmpty).joinToString(" ") }

/** Az átírt sorokból recept; a változatlan sor megtartja az eredeti, kerekítetlen mennyiséget. */
fun editedMeal(original: Meal, f: Family, text: String): Meal? {
    val before = scale(original, f.adults, f.kids).map { it.display() }.zip(original.ingredients).toMutableList()
    val ingredients = text.lines().mapNotNull { line ->
        val i = before.indexOfFirst { it.first == line.trim() }
        if (i >= 0) before.removeAt(i).second else ownMeal(original.name, portions(f), line)?.ingredients?.single()
    }
    if (ingredients.isEmpty()) return null
    return original.copy(vegetarian = ingredients.all { Diet.VEGETARIAN.accepts(it.name) }, ingredients = ingredients)
}

/** Egy étel részletei: tápérték, hozzávalók cseréje és átírása. A módosítás saját változatként mentődik. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun MealSheet(store: Store, name: String, close: () -> Unit) {
    val s = store.state
    val original = s.allMeals.firstOrNull { it.name == name } ?: return close()
    val meal = adapt(original, s.family.diets)
    var text by remember(name) { mutableStateOf<String?>(null) }
    var swapping by remember(name) { mutableStateOf<Int?>(null) }
    var method by remember(name) { mutableStateOf<String?>(null) }
    var sharing by remember(name) { mutableStateOf(false) }
    val context = LocalContext.current
    fun save(m: Meal) = store.update { st -> st.copy(own = st.own.filter { it.name != m.name } + m) }
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(shown(meal.name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(forWhom(s.family), color = MaterialTheme.colorScheme.primary)
            val (macros, missing) = nutrition(meal)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(t("Egy felnőtt adag (becsült)", "One adult serving (estimate)"), style = MaterialTheme.typography.titleSmall)
                    Text(macros.line())
                    Text(t("Az itthoni olaj, zsír nincs benne: 1 evőkanál olaj kb. 120 kcal.", "Cooking oil is not included: 1 tbsp is about 120 kcal."), style = MaterialTheme.typography.bodySmall)
                    if (missing.isNotEmpty()) Text(t("Nincs adat: ${missing.joinToString()}", "No data: ${missing.joinToString { shown(it) }}"), style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(t("Hozzávalók ára: ${approx(totalPrice(scale(meal, s.family.adults, s.family.kids)).first)}", "Ingredients: ${approx(totalPrice(scale(meal, s.family.adults, s.family.kids)).first)}"), fontWeight = FontWeight.Bold)
            Text(priceNote(), style = MaterialTheme.typography.bodySmall)
            val edited = text
            if (edited == null) {
                Text(t("Hozzávalók (koppints a cseréhez)", "Ingredients (tap to swap)"), style = MaterialTheme.typography.titleSmall)
                amounts(meal, s.family).forEachIndexed { i, line ->
                    OutlinedButton(onClick = { swapping = if (swapping == i) null else i }, Modifier.fillMaxWidth()) { Text(line) }
                    if (swapping == i) {
                        val old = meal.ingredients[i]
                        val options = alternatives(old.name, s.family.diets)
                        if (options.isEmpty()) Text(t("Ehhez nincs javaslat.", "No suggestion for this one."), style = MaterialTheme.typography.bodySmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            options.forEach { o ->
                                SuggestionChip(label = { Text(shown(o.name)) }, onClick = {
                                    save(meal.copy(ingredients = meal.ingredients.mapIndexed { j, x -> if (j == i) Ingredient(x.qty * o.factor, x.unit, o.name) else x }))
                                    swapping = null
                                })
                            }
                        }
                    }
                }
                TextButton(onClick = { text = scale(meal, s.family.adults, s.family.kids).joinToString("\n") { it.display() } }) { Text(t("Hozzávalók átírása", "Edit ingredients")) }
                if (s.own.any { it.name == name }) TextButton(onClick = { store.update { st -> st.copy(own = st.own.filter { it.name != name }) } }) {
                    Text(if (meals.any { it.name == name }) t("Eredeti recept visszaállítása", "Restore original recipe") else t("Recept törlése", "Delete recipe"))
                }
            } else {
                OutlinedTextField(edited, { text = it }, Modifier.fillMaxWidth(), label = { Text(t("Soronként, ${(s.family.adults + s.family.kids)} főre", "One per line, for ${(s.family.adults + s.family.kids)} people")) })
                val changed = editedMeal(meal, s.family, edited)
                Button(enabled = changed != null, onClick = { if (changed != meal) save(changed!!); text = null }, modifier = Modifier.fillMaxWidth()) { Text(t("Mentés", "Save")) }
                TextButton(onClick = { text = null }) { Text(t("Mégse", "Cancel")) }
            }
            Text(t("Elkészítés", "How to make it"), style = MaterialTheme.typography.titleSmall)
            val how = method
            if (how == null) {
                val steps = stepsOf(meal)
                if (steps.isEmpty()) Text(t("Még nincs leírás.", "No instructions yet."), style = MaterialTheme.typography.bodySmall)
                else steps.lines().filter { it.isNotBlank() }.forEachIndexed { i, line -> Text("${i + 1}. $line") }
                if (meal.ingredients != (meals.firstOrNull { it.name == name }?.ingredients ?: meal.ingredients)) {
                    Text(t("A leírás az eredeti hozzávalókra szólhat; a cseréket vedd figyelembe.", "The instructions may refer to the original ingredients; allow for your swaps."), style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { method = steps }) { Text(if (steps.isEmpty()) t("+ Leírás hozzáadása", "+ Add instructions") else t("Leírás átírása", "Edit instructions")) }
            } else {
                OutlinedTextField(how, { method = it.take(MAX_STEPS) }, Modifier.fillMaxWidth().heightIn(min = 140.dp), label = { Text(t("Elkészítés, lépésenként egy sor", "One step per line")) })
                Button(onClick = { if (how != stepsOf(original)) save(original.copy(steps = how.trim())); method = null }, modifier = Modifier.fillMaxWidth()) { Text(t("Leírás mentése", "Save instructions")) }
                TextButton(onClick = { method = null }) { Text(t("Mégse", "Cancel")) }
            }
            FilledTonalButton(onClick = { sharing = true }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("📤 Recept átadása (QR-kód)", "📤 Share recipe (QR code)")) }
            if (sharing) RecipeShareDialog(context, original, s.family) { sharing = false }
            val unknown = unknownIngredients(meal)
            if (s.family.diets.isNotEmpty() && unknown.isNotEmpty()) Text(t("Nem ismert hozzávaló, ellenőrizd: ${unknown.joinToString()}", "Unknown ingredient, please check: ${unknown.joinToString()}"), color = MaterialTheme.colorScheme.error)
            Text(t("A mentes jelölés a hozzávalók nevéből készül; kész termékeknél olvasd el a címkét.", "Free-from labels come from ingredient names; check the label of processed foods."), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Fordított irány: bejelölöd, mi van itthon, és ételt javaslunk. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PantrySheet(store: Store, toList: () -> Unit, close: () -> Unit) {
    val s = store.state
    val adapted = s.allMeals.map { adapt(it, s.family.diets) }
    val names = adapted.flatMap { m -> m.ingredients.map { it.name } }.distinct().sortedBy { fold(it) }
    val staples = homeNames(s.family.atHome)
    val found = ideas(adapted, s.pantry + staples).filter { idea -> idea.meal.ingredients.any { it.name in s.pantry } }
    // Elöl, ami bevásárlás nélkül megfőzhető; utána csak az, amihez legfeljebb két dolog kell.
    val ready = found.filter { it.missing.isEmpty() }.take(10)
    val near = found.filter { it.missing.size in 1..2 }.take(6)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t("Mi van itthon?", "What do you have?"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (ready.isEmpty() && near.isEmpty()) Text(
                if (s.pantry.isEmpty()) t("Jelöld be, mi van itthon, és megmutatom, mit lehet belőle összerakni.", "Tick what you have and see what you can make of it.")
                else t("Ezekből még nem jön ki étel. Jelölj be többet is.", "No meal comes out of these yet. Tick some more."),
            )
            listOf(t("Ebből most megfőzhető", "You can cook now") to ready, t("1–2 dolog hiányzik hozzá", "Just 1–2 things missing") to near).forEach { (title, list) ->
                if (list.isNotEmpty()) Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                list.forEach { idea ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(shown(idea.meal.name), fontWeight = FontWeight.Bold)
                            Text(t("${forWhom(s.family)} · ${nutrition(idea.meal).first.kcal.roundToInt()} kcal/adag", "${forWhom(s.family)} · ${nutrition(idea.meal).first.kcal.roundToInt()} kcal/serving"), style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (idea.missing.isEmpty()) t("Minden megvan hozzá: ", "You have everything: ") + amounts(idea.meal, s.family).joinToString()
                                else t("Hiányzik: ", "Missing: ") + amounts(idea.meal.copy(ingredients = idea.missing), s.family).joinToString(),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (idea.missing.isNotEmpty()) TextButton(onClick = {
                                store.add(scale(idea.meal.copy(ingredients = idea.missing), s.family.adults, s.family.kids))
                                close(); toList()
                            }) { Text(t("Hiányzók a listára", "Add missing to list")) }
                        }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                names.forEach { n ->
                    val on = n in s.pantry
                    FilterChip(selected = on, onClick = { store.update { it.copy(pantry = if (on) it.pantry - n else it.pantry + n) } }, label = { Text(shown(n)) })
                }
            }
            if (s.pantry.isNotEmpty()) TextButton(onClick = { store.update { it.copy(pantry = emptySet()) } }) { Text(t("Jelölések törlése", "Clear ticks")) }
        }
    }
}
