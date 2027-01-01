package app.zoshop.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import app.zoshop.data.State
import app.zoshop.data.Store
import app.zoshop.data.backupText
import app.zoshop.data.photoDir
import app.zoshop.data.readBackup
import app.zoshop.data.restorePhotos
import app.zoshop.model.t
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_BACKUP = 20_000_000

private fun write(context: Context, uri: Uri, text: String) {
    val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw java.io.IOException()
    out.use { it.write(text.toByteArray()) }
}

private fun read(context: Context, uri: Uri): String {
    val input = context.contentResolver.openInputStream(uri) ?: throw java.io.IOException()
    return input.use {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(65536)
        while (true) {
            val n = it.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            if (out.size() > MAX_BACKUP) throw java.io.IOException("too large")
        }
        out.toString("UTF-8")
    }
}

@Composable
fun BackupSection(store: Store) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<State?>(null) }
    var previous by remember { mutableStateOf<State?>(null) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val state = store.state
        scope.launch {
            status = try {
                withContext(Dispatchers.IO) { write(context, uri, backupText(state, photoDir(context))) }
                t("A mentés elkészült.", "Backup saved.")
            } catch (e: java.io.IOException) {
                t("Nem sikerült menteni. Próbálj másik mappát.", "Could not save. Try another folder.")
            }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            pending = try {
                withContext(Dispatchers.IO) {
                    val text = read(context, uri)
                    // A fotók csak érvényes mentésből íródnak ki; meglévő fájlt nem rontanak el, mert minden név egyedi.
                    readBackup(text)?.also { restorePhotos(text, photoDir(context)) }
                }
            } catch (e: java.io.IOException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
            status = if (pending == null) t("Ez nem olvasható ZoShop-mentés.", "This is not a readable ZoShop backup.") else ""
        }
    }

    Button(onClick = { save.launch("zoshop-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".json") }) { Text(t("Mentés fájlba", "Back up to file")) }
    OutlinedButton(onClick = { open.launch(arrayOf("*/*")) }) { Text(t("Visszaállítás fájlból", "Restore from file")) }
    Text(t("Az API-kulcsok nem kerülnek a mentésbe.", "API keys are not included in the backup."), style = MaterialTheme.typography.bodySmall)
    if (status.isNotEmpty()) Text(status)
    previous?.let { old ->
        TextButton(onClick = { store.update { old }; previous = null; status = t("Visszaállítás visszavonva.", "Restore undone.") }) { Text(t("Visszaállítás visszavonása", "Undo restore")) }
    }
    pending?.let { b ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(t("Visszaállítás", "Restore")) },
            text = {
                Text(t(
                    "A mentésben ${b.items.size} tétel, ${b.own.size} saját recept és ${b.trips.size} korábbi vásárlás van. A mostani adataidat lecseréli.",
                    "The backup has ${b.items.size} items, ${b.own.size} own recipes and ${b.trips.size} past trips. It replaces your current data.",
                ))
            },
            confirmButton = {
                Button(onClick = { previous = store.state; store.update { b }; pending = null; status = t("Visszaállítva.", "Restored.") }) { Text(t("Visszaállítás", "Restore")) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(t("Mégse", "Cancel")) } },
        )
    }
}
