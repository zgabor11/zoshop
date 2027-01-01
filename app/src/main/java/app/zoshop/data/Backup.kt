package app.zoshop.data

import androidx.compose.material3.*
import androidx.compose.runtime.*
import app.zoshop.model.withQuantity
import java.io.File
import java.util.Base64
import org.json.JSONObject

/** A teljes adat egy fájlban; az API-kulcsok nincsenek benne (azok nem részei az állapotnak). */
fun backupText(s: State, photos: File? = null): String {
    val images = JSONObject()
    if (photos != null) s.products.values.map { it.photo }.filter { it.isNotEmpty() }.forEach { name ->
        val file = File(photos, name)
        if (file.exists()) images.put(name, Base64.getEncoder().encodeToString(file.readBytes()))
    }
    return toJson(s).put("app", "zoshop").put("photoData", images).toString()
}

/** A mentésben lévő fotók visszaírása; csak szabályos nevű fájl jöhet létre. */
fun restorePhotos(text: String, photos: File) {
    val images = JSONObject(text).optJSONObject("photoData") ?: return
    images.keys().forEach { name ->
        if (safePhotoName(name).isNotEmpty()) File(photos, name).writeBytes(Base64.getDecoder().decode(images.getString(name)))
    }
}

/** null, ha a fájl nem ZoShop-mentés vagy sérült. */
fun readBackup(text: String): State? = try {
    val j = JSONObject(text)
    if (j.optString("app") != "zoshop" || !j.has("items")) null else fromJson(j).let { s -> s.copy(items = s.items.map(::withQuantity)) }
} catch (e: Exception) {
    null // idegen fájl: bármilyen hibás mező ugyanazt jelenti
}
