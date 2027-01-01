package app.zoshop.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast
import androidx.compose.material3.*
import androidx.compose.runtime.*
import app.zoshop.BuildConfig
import app.zoshop.InstallReceiver
import app.zoshop.model.t
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import org.json.JSONObject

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

/** A böngésző letölti a fájlt; ez akkor is működik, ha az alkalmazáson belüli telepítést a telefon letiltja. */
internal fun openOutside(context: Context, intent: Intent) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: android.content.ActivityNotFoundException) {
        Toast.makeText(context, t("Ezt a telefon nem tudja megnyitni.", "This phone cannot open that."), Toast.LENGTH_LONG).show()
    }
}
