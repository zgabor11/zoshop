package app.zoshop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Kezdőlap: mi a teendő most, egy koppintással. */
@Composable
internal fun HomeScreen(store: Store, toMeals: () -> Unit, toList: () -> Unit, toSettings: () -> Unit) {
    val s = store.state
    var pantry by rememberSaveable { mutableStateOf(false) }
    var pastTrips by rememberSaveable { mutableStateOf(false) }
    val open = s.items.filter { !it.done }
    val (sum, known) = totalPrice(open)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Tile(t("Bevásárlólista", "Shopping list")) {
            Text(if (open.isEmpty()) t("Üres", "Empty") else t("${open.size} tétel", "${open.size} items"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            if (known > 0) Text(approx(sum), style = MaterialTheme.typography.titleMedium)
            Button(onClick = toList, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Lista megnyitása", "Open the list")) }
        }
        Tile(t("Korábbi vásárlások", "Past trips")) {
            val last = s.trips.firstOrNull()
            if (last == null) Text(t("Még nincs. A Lista „Vásárlás kész” gombja ide menti a kosárba tett tételeket.", "Nothing yet. “Finish trip” on the list saves the items in your basket here."))
            else {
                Text(last.lines.mapNotNull { parseLine(it) }.joinToString(", ") { it.display() }, maxLines = 2, overflow = TextOverflow.Ellipsis)
                FilledTonalButton(onClick = { pastTrips = true }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Megnyitás és újra a listára", "Open and add again")) }
            }
        }
        Tile(t("Ételek a családnak", "Family meals")) {
            if (s.chosen.isNotEmpty()) Text(t("Kijelölve: ", "Picked: ") + s.chosen.joinToString { shown(it) })
            Button(onClick = toMeals, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Heti ételek kiválasztása", "Pick this week's meals")) }
            FilledTonalButton(onClick = { pantry = true }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Mit főzzek abból, ami itthon van?", "What can I cook from what I have?")) }
        }
        Tile(t("Próbáld ki", "Try it out")) {
            if (s.demo.isEmpty()) {
                Text(t("Mintaadatok: lista, heti ételek, itthoni alapanyagok és egy korábbi vásárlás. A saját tételeid megmaradnak.", "Sample data: a list, this week's meals, pantry items and a past trip. Your own items stay."))
                OutlinedButton(onClick = { store.update { loadDemo(it, System.currentTimeMillis()) } }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Minta betöltése", "Load sample")) }
            } else {
                Text(t("A minta be van töltve. Nézd meg az Ételek és a Lista fület; a korábbi vásárlás itt, a Kezdőlapon is megvan.", "The sample is loaded. See the Meals and List tabs; the past trip is here on Home too."))
                OutlinedButton(onClick = { store.update(::removeDemo) }, Modifier.fillMaxWidth().height(56.dp)) { Text(t("Minta törlése", "Remove sample")) }
            }
        }
        Tile(t("Család", "Family")) {
            Text(forWhom(s.family))
            if (s.family.diets.isNotEmpty()) Text(s.family.diets.joinToString { shown(it.label) })
            TextButton(onClick = toSettings) { Text(t("Beállítások", "Settings")) }
        }
    }
    if (pantry) PantrySheet(store, toList) { pantry = false }
    if (pastTrips) TripsDialog(store) { pastTrips = false }
}

@Composable
private fun Tile(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
