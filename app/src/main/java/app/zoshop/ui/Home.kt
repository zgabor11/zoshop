package app.zoshop.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.zoshop.data.Store
import app.zoshop.model.Family
import app.zoshop.model.Idea
import app.zoshop.model.adapt
import app.zoshop.model.approx
import app.zoshop.model.fold
import app.zoshop.model.forWhom
import app.zoshop.model.ideas
import app.zoshop.model.listNames
import app.zoshop.model.loadDemo
import app.zoshop.model.meals
import app.zoshop.model.parseLine
import app.zoshop.model.removeDemo
import app.zoshop.model.shown
import app.zoshop.model.splitDictation
import app.zoshop.model.t
import app.zoshop.model.toShopping
import app.zoshop.model.totalPrice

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
    val context = LocalContext.current
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { said ->
            val heard = splitDictation(said).mapNotNull { parseLine(it) }
            if (heard.isNotEmpty()) {
                store.add(heard)
                // Látszódjon, mit értett a felismerő.
                Toast.makeText(context, t("Felírva: ", "Added: ") + heard.joinToString(", ") { shown(it.name) }, Toast.LENGTH_LONG).show()
            }
        }
    }
    val shopping = s.items.filter { it.list.isEmpty() }
    val open = shopping.filter { !it.done }
    val (sum, known) = totalPrice(open)
    // Naponta más ötlet; a gombbal tovább lehet lapozni.
    var skip by rememberSaveable { mutableIntStateOf(0) }
    val ideas = s.allMeals.map { adapt(it, s.family.diets) }.filter { it.name !in s.chosen }
    val idea = if (ideas.isEmpty()) null else ideas[(java.time.LocalDate.now().toEpochDay() + skip).mod(ideas.size)]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // A felső kártya mindig a következő teendőt mutatja: összeállítás, indulás vagy folytatás.
        val inBasket = shopping.size - open.size
        Tile(
            when {
                shopping.isEmpty() -> t("🛒 Készüljünk a bevásárláshoz", "🛒 Let's get ready to shop")
                inBasket == 0 -> t("🛒 Vár a bevásárlás", "🛒 Shopping is waiting")
                else -> t("🛒 Vásárolsz", "🛒 You are shopping")
            },
            listHue,
        ) {
            val saved = s.listNames.filter { name -> name.isNotEmpty() && s.items.any { it.list == name } }
            val weekly = saved.firstOrNull { "heti" in fold(it) || "week" in fold(it) } ?: saved.firstOrNull()
            if (shopping.isEmpty()) {
                if (weekly != null) {
                    Button(onClick = { store.update { st -> toShopping(st, st.items.filter { it.list == weekly }) } }, Modifier.fillMaxWidth().height(64.dp)) {
                        Text(t("$weekly betöltése", "Load $weekly"), style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = { toLists("") }) { Text(t("Másik listából", "From another list")) }
                } else Button(onClick = toList, Modifier.fillMaxWidth().height(64.dp)) { Text(t("Bevásárlólista összeállítása", "Make a shopping list")) }
            } else {
                Text(
                    if (inBasket == 0) t("${open.size} tétel vár", "${open.size} items waiting") else t("$inBasket / ${shopping.size} a kosárban", "$inBasket / ${shopping.size} in the basket"),
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                )
                if (inBasket > 0) LinearProgressIndicator(progress = { inBasket.toFloat() / shopping.size }, Modifier.fillMaxWidth().height(8.dp))
                if (known > 0) Text(approx(sum), style = MaterialTheme.typography.titleMedium)
                Button(onClick = toList, Modifier.fillMaxWidth().height(64.dp)) {
                    Text(if (inBasket == 0) t("Indulok vásárolni", "Start shopping") else t("Folytatom", "Continue"), style = MaterialTheme.typography.titleMedium)
                }
                if (open.isNotEmpty()) ReadAloudButton(shopping)
            }
        }
        // A leggyakrabban vett dolgok; amíg nincs előzmény, néhány alapélelmiszer.
        val onList = open.map { fold(it.name) }.toSet()
        val often = store.suggestions("").ifEmpty { staples.filter { fold(it) !in onList } }.take(6)
        Tile(t("💡 Kell még valami?", "💡 Anything else?"), ideaHue) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                often.forEach { name -> SuggestionChip(onClick = { store.add(listOfNotNull(parseLine(name))) }, label = { Text("+ ${shown(name)}") }) }
            }
            FilledTonalButton(onClick = {
                val ask = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, t("hu-HU", "en-US"))
                try { speech.launch(ask) } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, t("Nincs beszédfelismerő a telefonon.", "No speech recogniser on this phone."), Toast.LENGTH_SHORT).show()
                }
            }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("🎤 Mondd, mi kell", "🎤 Say what you need")) }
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
            if (last == null) Text(t("Még nincs. A Bevásárlás fül „Vásárlás kész” gombja ide menti a kosárba tett tételeket.", "Nothing yet. “Finish trip” on the Shop tab saves the items in your basket here."))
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
                Text(t("A minta be van töltve. Nézd meg az Ételek és a Bevásárlás fület; a korábbi vásárlás itt, a Kezdőlapon is megvan.", "The sample is loaded. See the Meals and Shop tabs; the past trip is here on Home too."))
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
