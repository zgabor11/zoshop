@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.zoshop.data.Product
import app.zoshop.data.Shared
import app.zoshop.data.Store
import app.zoshop.data.product
import app.zoshop.data.withProduct
import app.zoshop.model.Item
import app.zoshop.model.Section
import app.zoshop.model.Units
import app.zoshop.model.keepQuantity
import app.zoshop.model.parseLine
import app.zoshop.model.shown
import app.zoshop.model.shownQty
import app.zoshop.model.stepped
import app.zoshop.model.t
import app.zoshop.model.tipFor
import app.zoshop.model.unitChoices
import app.zoshop.model.unitLabel
import app.zoshop.model.withUnit

/** Alulról felcsúszó szerkesztő, nagy mennyiség-léptetővel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditSheet(store: Store, item: Item, remove: () -> Unit, close: () -> Unit) {
    var line by remember(item.id) { mutableStateOf(listOf(item.shownQty, shown(item.name)).filter { it.isNotEmpty() }.joinToString(" ")) }
    var section by remember(item.id) { mutableStateOf(item.section) }
    var who by remember(item.id) { mutableStateOf(item.tag) }
    var note by rememberSaveable(item.id) { mutableStateOf(item.note) }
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
            OutlinedTextField(note, { note = it.take(80) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(t("Megjegyzés (pl. csak ha akciós)", "Note (e.g. only if on offer)")) })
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
                        val changed = item.copy(name = p.name, qty = p.qty, unit = p.unit, section = section, tag = who, note = note.trim())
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
