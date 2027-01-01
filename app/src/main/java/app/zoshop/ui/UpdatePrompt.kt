package app.zoshop.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import app.zoshop.BuildConfig
import app.zoshop.model.t
import app.zoshop.update.Release
import app.zoshop.update.checkRelease
import app.zoshop.update.downloadAndInstall
import app.zoshop.update.openOutside
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Induláskor magától megnézi, van-e új verzió; manual: a Család fül gombja, visszajelzéssel. */
@Composable
fun UpdatePrompt(manual: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var release by remember { mutableStateOf<Release?>(null) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    // Az első frissítés előtt a telefonon engedélyezni kell, hogy a ZoShop telepíthessen.
    var permissionNeeded by remember { mutableStateOf(false) }
    fun check() = scope.launch {
        status = ""
        try {
            release = withContext(Dispatchers.IO) { checkRelease() }
            if (release == null) status = t("Ez a legújabb verzió.", "You have the latest version.")
        } catch (e: java.io.IOException) {
            status = t("Nem sikerült ellenőrizni.", "Could not check for updates.")
        }
    }
    val configured = BuildConfig.UPDATE_URL.isNotEmpty()
    if (!manual) LaunchedEffect(Unit) { if (configured) check() }
    else {
        Text(t("Verzió: ${BuildConfig.VERSION_NAME}", "Version: ${BuildConfig.VERSION_NAME}"))
        if (configured) OutlinedButton(onClick = { check() }) { Text(t("Frissítés keresése", "Check for updates")) }
        else Text(t("Ebben a változatban még nincs beállítva letöltési hely, ezért nem frissül magától.", "No download location is set in this build, so it does not update itself yet."), style = MaterialTheme.typography.bodySmall)
        if (status.isNotEmpty()) Text(status)
    }
    release?.let { r ->
        AlertDialog(
            onDismissRequest = { if (!busy) release = null },
            title = { Text(t("Új verzió: ${r.name}", "New version: ${r.name}")) },
            text = {
                Text(
                    if (busy) t("Letöltés…", "Downloading…")
                    else if (permissionNeeded) t("Engedélyezd a ZoShopnak a telepítést a megnyílt képernyőn, lépj vissza, majd koppints újra a Frissítés gombra.", "On the screen that opened, allow ZoShop to install apps, come back, then tap Update again.")
                    else t("Letöltöd és telepíted? A listád megmarad.", "Download and install? Your list is kept."),
                )
            },
            confirmButton = {
                Button(enabled = !busy, onClick = {
                    if (!context.packageManager.canRequestPackageInstalls()) {
                        permissionNeeded = true
                        openOutside(context, Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                        return@Button
                    }
                    busy = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { downloadAndInstall(context.applicationContext, r) }
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            // A telepítő biztonsági hibát is dobhat; ettől nem állhat le az app.
                            Toast.makeText(context, t("A frissítés nem sikerült: ", "The update failed: ") + e.message.orEmpty(), Toast.LENGTH_LONG).show()
                        } finally {
                            busy = false
                            release = null
                        }
                    }
                }) { Text(t("Frissítés", "Update")) }
            },
            dismissButton = {
                Row {
                    TextButton(enabled = !busy, onClick = { openOutside(context, Intent(Intent.ACTION_VIEW, Uri.parse(r.apk))); release = null }) { Text(t("Böngészőben", "In browser")) }
                    TextButton(enabled = !busy, onClick = { release = null }) { Text(t("Később", "Later")) }
                }
            },
        )
    }
}
