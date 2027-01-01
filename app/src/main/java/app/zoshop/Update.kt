package app.zoshop

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class Release(val code: Int, val name: String, val apk: String, val sha256: String)

/** A kiadás leírója: {"versionCode":7,"versionName":"5.1","apk":"https://…","sha256":"…"}. Csak https és ép ujjlenyomat jöhet szóba. */
fun parseRelease(json: String, installed: Int): Release? = try {
    val j = JSONObject(json)
    Release(j.getInt("versionCode"), j.getString("versionName"), j.getString("apk"), j.getString("sha256").lowercase())
        .takeIf { it.code > installed && it.apk.startsWith("https://") && it.sha256.matches(Regex("[0-9a-f]{64}")) }
} catch (e: org.json.JSONException) {
    null
}

private fun open(url: String): HttpURLConnection {
    require(url.startsWith("https://"))
    return (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 60_000
        if (responseCode != 200) throw java.io.IOException("HTTP $responseCode")
    }
}

/** Háttérszálon: van-e újabb kiadás. */
fun checkRelease(): Release? = open(BuildConfig.UPDATE_URL).run {
    try { parseRelease(inputStream.bufferedReader().readText(), BuildConfig.VERSION_CODE) } finally { disconnect() }
}

/** Háttérszálon: letölti, ellenőrzi és átadja a rendszer telepítőjének, amely jóváhagyást kér. */
fun downloadAndInstall(context: Context, release: Release) {
    val file = File(context.cacheDir, "update.apk")
    val digest = MessageDigest.getInstance("SHA-256")
    val c = open(release.apk)
    try {
        c.inputStream.use { input ->
            file.outputStream().use { out ->
                val buf = ByteArray(65536)
                var total = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > 100_000_000) throw java.io.IOException("too large")
                    digest.update(buf, 0, n)
                    out.write(buf, 0, n)
                }
            }
        }
    } finally {
        c.disconnect()
    }
    if (digest.digest().joinToString("") { "%02x".format(it) } != release.sha256) {
        file.delete()
        throw java.io.IOException("checksum")
    }
    val installer = context.packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(context.packageName) }
    val id = installer.createSession(params)
    installer.openSession(id).use { session ->
        session.openWrite("zoshop", 0, file.length()).use { out ->
            file.inputStream().use { it.copyTo(out) }
            session.fsync(out)
        }
        val intent = Intent(context, InstallReceiver::class.java)
        session.commit(PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE).intentSender)
    }
}

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> {}
            else -> {
                // A rendszer indoka látszódjon, különben nem derül ki, miért akadt el.
                val why = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                Toast.makeText(context, t("A frissítés telepítése nem sikerült. Próbáld a „Böngészőben” gombbal. ", "The update could not be installed. Try the “In browser” button. ") + why, Toast.LENGTH_LONG).show()
            }
        }
    }
}

/** A böngésző letölti a fájlt; ez akkor is működik, ha az alkalmazáson belüli telepítést a telefon letiltja. */
private fun openOutside(context: Context, intent: Intent) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: android.content.ActivityNotFoundException) {
        Toast.makeText(context, t("Ezt a telefon nem tudja megnyitni.", "This phone cannot open that."), Toast.LENGTH_LONG).show()
    }
}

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
