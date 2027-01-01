package app.zoshop.sync

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.zoshop.data.Shared
import app.zoshop.data.Store
import app.zoshop.data.product
import app.zoshop.model.t
import app.zoshop.ui.color
import app.zoshop.ui.share
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

private const val MAX_CONFIG = 100_000

private fun readText(context: Context, uri: android.net.Uri): String? = try {
    context.contentResolver.openInputStream(uri)?.use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (out.size() <= MAX_CONFIG) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
        }
        if (out.size() > MAX_CONFIG) null else out.toString("UTF-8")
    }
} catch (e: java.io.IOException) {
    null
}

/** Beállítások → Közös családi lista. */
@Composable
fun SyncSettings(store: Store) {
    val context = LocalContext.current
    var problem by remember { mutableStateOf("") }
    var leaving by remember { mutableStateOf(false) }
    var guide by remember { mutableStateOf(false) }
    var qr by remember { mutableStateOf(false) }
    var scanned by remember { mutableStateOf<String?>(null) }
    val small = MaterialTheme.typography.bodySmall
    OutlinedTextField(store.state.me, { v -> store.update { it.copy(me = v.take(20)) } }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(t("A neved (pl. Anya)", "Your name (e.g. Mum)")) })
    val link = Cloud.link
    if (link == null) {
        Text(t("Meghívót kaptál? Olvasd be a QR-kódját, vagy oszd meg az üzenetet a ZoShoppal, vagy a Bevásárlás fülön ⋮ → Lista beillesztése.", "Got an invite? Scan its QR code, share the message to ZoShop, or on the Shop tab use ⋮ → Paste a list."), style = small)
        Button(onClick = {
            problem = ""
            scanQr(context, INVITE_LINK, t("Ez nem ZoShop meghívó.", "This is not a ZoShop invite."), { scanned = it }) { problem = it }
        }, Modifier.fillMaxWidth()) { Text(t("📷 QR-kód beolvasása", "📷 Scan QR code")) }
        val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val family = readText(context, uri)?.let { FamilyLink.fromConfig(it) }
            if (family == null) problem = t("Ez nem az app.zoshop alkalmazáshoz letöltött google-services.json.", "This is not a google-services.json downloaded for app.zoshop.")
            else { problem = ""; Cloud.join(context, family) }
        }
        OutlinedButton(onClick = { guide = !guide }, Modifier.fillMaxWidth()) { Text(t("Új közös lista indítása", "Start a new shared list")) }
        if (guide) {
            Text(t(
                "Ezt csak a család egy tagja csinálja meg, egyszer.\n1. console.firebase.google.com: Create project (az Analytics kikapcsolható).\n2. Build → Firestore Database → Create database (production mode, europe).\n3. Firestore → Rules: illeszd be a lenti szabályokat, majd Publish.\n4. Build → Authentication → Sign-in method → Anonymous: Enable.\n5. Project settings → Add app → Android, csomagnév: app.zoshop, majd töltsd le a google-services.json fájlt.\n6. Juttasd a telefonra, és töltsd be lent.",
                "Only one family member does this, once.\n1. console.firebase.google.com: Create project (Analytics can be off).\n2. Build → Firestore Database → Create database (production mode, europe).\n3. Firestore → Rules: paste the rules below, then Publish.\n4. Build → Authentication → Sign-in method → Anonymous: Enable.\n5. Project settings → Add app → Android, package name: app.zoshop, then download google-services.json.\n6. Get it onto the phone and load it below.",
            ), style = small)
            TextButton(onClick = {
                context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Firestore rules", FIRESTORE_RULES))
            }) { Text(t("Szabályok másolása", "Copy the rules")) }
            Button(onClick = { open.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }, Modifier.fillMaxWidth()) {
                Text(t("google-services.json betöltése", "Load google-services.json"))
            }
        }
    } else {
        Text(when (Cloud.status) {
            SyncStatus.ON -> t("✓ Közös lista bekapcsolva.", "✓ Shared list is on.")
            SyncStatus.ERROR -> t("Nem sikerült csatlakozni. Ellenőrizd a szabályokat és a névtelen bejelentkezést, majd indítsd újra az appot.", "Could not connect. Check the rules and anonymous sign-in, then restart the app.") + "\n" + Cloud.error
            else -> t("Csatlakozás…", "Connecting…")
        }, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { share(context, link.invite()) }, Modifier.fillMaxWidth()) { Text(t("Meghívó küldése a családnak", "Send invite to the family")) }
        OutlinedButton(onClick = { qr = true }, Modifier.fillMaxWidth()) { Text(t("Meghívó QR-kóddal", "Invite with a QR code")) }
        if (qr) InviteQr(link) { qr = false }
        Text(t("A meghívó a lista titkos kulcsa: csak családtagnak küldd el.", "The invite is the secret key of the list: send it to family only."), style = small)
        TextButton(onClick = { leaving = true }) { Text(t("Kilépés a közös listából", "Leave the shared list")) }
    }
    scanned?.let { JoinDialog(store, it) { scanned = null } }
    if (problem.isNotEmpty()) Text(problem, color = MaterialTheme.colorScheme.error, style = small)
    if (leaving) AlertDialog(
        onDismissRequest = { leaving = false },
        title = { Text(t("Kilépsz a közös listából?", "Leave the shared list?")) },
        text = { Text(t("A mostani lista a telefonodon marad, de nem szinkronizál tovább. Visszalépni új meghívóval lehet.", "The current list stays on your phone but stops syncing. You can return with an invite.")) },
        confirmButton = { Button(onClick = { Cloud.leave(context); leaving = false }) { Text(t("Kilépés", "Leave")) } },
        dismissButton = { TextButton(onClick = { leaving = false }) { Text(t("Mégse", "Cancel")) } },
    )
}

/** QR beolvasása az appon belül: weboldalról vagy más appból így nem nyitható meg semmi. */
internal fun scanQr(context: Context, prefix: String, wrong: String, found: (String) -> Unit, failed: (String) -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    GmsBarcodeScanning.getClient(context, options).startScan()
        .addOnSuccessListener { code ->
            val text = code.rawValue.orEmpty()
            if (text.startsWith(prefix)) found(text) else failed(wrong)
        }
        .addOnFailureListener { failed(t("A beolvasó még nem elérhető. Próbáld újra kicsit később, vagy kérd üzenetben.", "The scanner is not ready yet. Try again shortly, or ask for it as a message.")) }
}

/** A QR-kód pontjai; a szélén a beolvasáshoz szükséges üres sávval. */
fun qrBitmap(text: String): android.graphics.Bitmap {
    val m = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0)
    val pixels = IntArray(m.width * m.height) { if (m.get(it % m.width, it / m.width)) android.graphics.Color.BLACK else android.graphics.Color.WHITE }
    return android.graphics.Bitmap.createBitmap(pixels, m.width, m.height, android.graphics.Bitmap.Config.ARGB_8888)
}

@Composable
fun InviteQr(link: FamilyLink, close: () -> Unit) {
    val image = remember(link) { qrBitmap(link.link()).asImageBitmap() }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(t("Meghívó QR-kód", "Invite QR code")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Éles pontok: nagyításkor nem simítunk.
                Image(image, t("Meghívó QR-kód", "Invite QR code"), Modifier.fillMaxWidth().aspectRatio(1f), filterQuality = FilterQuality.None)
                Text(t("A családtag a ZoShopban olvassa be: Beállítások → Közös családi lista → QR-kód beolvasása. Csak családtagnak mutasd.", "A family member scans it in ZoShop: Settings → Shared family list → Scan QR code. Show it to family only."), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(t("Bezárás", "Close")) } },
    )
}

/** Megosztott vagy beillesztett meghívó: csak jóváhagyás után csatlakozunk. */
@Composable
fun JoinDialog(store: Store, invite: String, close: () -> Unit) {
    val context = LocalContext.current
    val family = remember(invite) { FamilyLink.fromInvite(invite) }
    var name by remember { mutableStateOf(store.state.me) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(t("Meghívó a közös listára", "Invite to a shared list")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (family == null) Text(t("A meghívó sérült vagy hiányos; kérd újra.", "The invite is damaged or incomplete; ask for it again."))
                else {
                    Text(t("A mostani listád, a márkákkal és termékfotókkal együtt, bekerül a közös listába, és mindenki látja. Csak a saját családod meghívóját fogadd el.", "Your current list, with brands and product photos, is added to the shared list and everyone sees it. Only accept an invite from your own family."))
                    OutlinedTextField(name, { name = it.take(20) }, singleLine = true, label = { Text(t("A neved (pl. Anya)", "Your name (e.g. Mum)")) })
                }
            }
        },
        confirmButton = {
            if (family != null) Button(enabled = name.isNotBlank(), onClick = {
                store.update { it.copy(me = name.trim()) }
                Cloud.join(context, family)
                close()
            }) { Text(t("Csatlakozás", "Join")) }
        },
        dismissButton = { TextButton(onClick = close) { Text(t("Mégse", "Cancel")) } },
    )
}
