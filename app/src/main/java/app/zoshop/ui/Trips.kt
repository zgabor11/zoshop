@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.zoshop.data.Store
import app.zoshop.data.Trip
import app.zoshop.model.onDay
import app.zoshop.model.parseLine
import app.zoshop.model.pickerDay
import app.zoshop.model.t
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
