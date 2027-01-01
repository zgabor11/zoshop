package app.zoshop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Kezdőlap: mi a teendő most, egy koppintással. */
/** A kártyák saját színe: a háttérre halványan rákeverve, így sötét témában is olvasható. */
private val listHue = Color(0xFF2E7D32)
private val tripHue = Color(0xFFEF6C00)
private val mealHue = Color(0xFFC2185B)
private val ideaHue = Color(0xFF1565C0)
private val familyHue = Color(0xFF00838F)
private val sampleHue = Color(0xFF6A1B9A)
private val staples = listOf("Tej", "Kenyér", "Tojás", "Vaj", "Alma", "Banán", "Csirkemell", "Rizs")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeScreen(store: Store, toMeals: () -> Unit, toList: () -> Unit, toSettings: () -> Unit, toLists: (String) -> Unit) {
    val s = store.state
    var pantry by rememberSaveable { mutableStateOf(false) }
    var pastTrips by rememberSaveable { mutableStateOf(false) }
    val shopping = s.items.filter { it.list.isEmpty() }
    val open = shopping.filter { !it.done }
    val (sum, known) = totalPrice(open)
    // Naponta más ötlet; a gombbal tovább lehet lapozni.
    var skip by rememberSaveable { mutableIntStateOf(0) }
    val ideas = s.allMeals.map { adapt(it, s.family.diets) }.filter { it.name !in s.chosen }
    val idea = if (ideas.isEmpty()) null else ideas[(java.time.LocalDate.now().toEpochDay() + skip).mod(ideas.size)]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Tile(t("📋 Listáim", "📋 My lists"), listHue) {
            s.listNames.filter { it.isNotEmpty() }.forEach { name ->
                OutlinedButton(onClick = { toLists(name) }, Modifier.fillMaxWidth()) {
                    Text(name, Modifier.weight(1f))
                    Text("${s.items.count { it.list == name }} ›")
                }
            }
            FilledTonalButton(onClick = { toLists("") }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Listáim megnyitása", "Open my lists")) }
        }
        Tile("🛒 " + listTitle(""), listHue) {
            Text(if (open.isEmpty()) t("Üres", "Empty") else t("${open.size} tétel", "${open.size} items"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            if (known > 0) Text(approx(sum), style = MaterialTheme.typography.titleMedium)
            Button(onClick = toList, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Lista megnyitása", "Open the list")) }
            if (open.isNotEmpty()) ReadAloudButton(shopping)
        }
        // A leggyakrabban vett dolgok; amíg nincs előzmény, néhány alapélelmiszer.
        val onList = open.map { fold(it.name) }.toSet()
        val often = store.suggestions("").ifEmpty { staples.filter { fold(it) !in onList } }.take(6)
        if (often.isNotEmpty()) Tile(t("💡 Kell még valami?", "💡 Anything else?"), ideaHue) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                often.forEach { name -> SuggestionChip(onClick = { store.add(listOfNotNull(parseLine(name))) }, label = { Text("+ ${shown(name)}") }) }
            }
        }
        if (idea != null) Tile(t("🍽️ Mai ötlet", "🍽️ Idea for today"), mealHue) {
            Text(shown(idea.name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(idea.ingredients.joinToString(", ") { shown(it.name) }, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { store.update { it.copy(chosen = it.chosen + idea.name) }; toMeals() }, Modifier.weight(1f)) { Text(t("Ezt főzzük", "Let's cook it")) }
                OutlinedButton(onClick = { skip++ }, Modifier.weight(1f)) { Text(t("Másikat", "Another")) }
            }
        }
        Tile(t("🧾 Korábbi vásárlások", "🧾 Past trips"), tripHue) {
            val last = s.trips.firstOrNull()
            if (last == null) Text(t("Még nincs. A Lista „Vásárlás kész” gombja ide menti a kosárba tett tételeket.", "Nothing yet. “Finish trip” on the list saves the items in your basket here."))
            else {
                Text(last.lines.mapNotNull { parseLine(it) }.joinToString(", ") { it.display() }, maxLines = 2, overflow = TextOverflow.Ellipsis)
                FilledTonalButton(onClick = { pastTrips = true }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Megnyitás és újra a listára", "Open and add again")) }
            }
        }
        Tile(t("👨‍🍳 Ételek a családnak", "👨‍🍳 Family meals"), mealHue) {
            if (s.chosen.isNotEmpty()) Text(t("Kijelölve: ", "Picked: ") + s.chosen.joinToString { shown(it) })
            Button(onClick = toMeals, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Heti ételek kiválasztása", "Pick this week's meals")) }
            FilledTonalButton(onClick = { pantry = true }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Mit főzzek abból, ami itthon van?", "What can I cook from what I have?")) }
        }
        Tile(t("✨ Próbáld ki", "✨ Try it out"), sampleHue) {
            if (s.demo.isEmpty()) {
                Text(t("Mintaadatok: lista, heti ételek, itthoni alapanyagok és egy korábbi vásárlás. A saját tételeid megmaradnak.", "Sample data: a list, this week's meals, pantry items and a past trip. Your own items stay."))
                OutlinedButton(onClick = { store.update { loadDemo(it, System.currentTimeMillis()) } }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Minta betöltése", "Load sample")) }
            } else {
                Text(t("A minta be van töltve. Nézd meg az Ételek és a Lista fület; a korábbi vásárlás itt, a Kezdőlapon is megvan.", "The sample is loaded. See the Meals and List tabs; the past trip is here on Home too."))
                OutlinedButton(onClick = { store.update(::removeDemo) }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Minta törlése", "Remove sample")) }
            }
        }
        Tile(t("🏠 Család", "🏠 Family"), familyHue) {
            Text(forWhom(s.family))
            if (s.family.diets.isNotEmpty()) Text(s.family.diets.joinToString { shown(it.label) })
            TextButton(onClick = toSettings) { Text(t("Beállítások", "Settings")) }
        }
    }
    if (pantry) PantrySheet(store, toList) { pantry = false }
    if (pastTrips) TripsDialog(store) { pastTrips = false }
}

@Composable
private fun Tile(title: String, hue: Color, content: @Composable ColumnScope.() -> Unit) {
    val base = MaterialTheme.colorScheme.surface
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = hue.copy(alpha = 0.16f).compositeOver(base))) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
