package app.zoshop

import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max

/** Amit egy termékről megjegyzünk: a kedvelt márka és egy saját kis fotó (fájlnév). */
data class Product(val brand: String = "", val photo: String = "", val updated: Long = 0, val type: String = "") {
    val empty: Boolean get() = brand.isEmpty() && photo.isEmpty() && type.isEmpty()
}

private const val PHOTO_SIDE = 320

/** Mentésből vagy üzenetből jövő fájlnév nem mutathat a mappán kívülre. */
fun safePhotoName(name: String): String = if (name.matches(Regex("[a-f0-9]{1,32}\\.jpg"))) name else ""

fun photoDir(context: Context): File = File(context.filesDir, "photos").apply { mkdirs() }

/** A márka és a fotó a termék nevéhez tartozik, így legközelebb is ott van a tétel mellett. */
fun State.product(name: String): Product? = products[fold(name)]

fun State.withProduct(name: String, product: Product): State =
    // Törléskor üres bejegyzés marad, hogy a család is törölje; ha nem volt mit, nem jön létre.
    copy(products = if (product.empty && fold(name) !in products) products else products + (fold(name) to product))

/** Kicsinyítve menti a képet, és a fájlnevet adja vissza. */
fun savePhoto(context: Context, bitmap: Bitmap): String {
    val scale = minOf(1f, PHOTO_SIDE.toFloat() / max(bitmap.width, bitmap.height))
    val small = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true) else bitmap
    val name = UUID.randomUUID().toString().replace("-", "") + ".jpg"
    File(photoDir(context), name).outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }
    return name
}

/** A galériából választott kép; az ImageDecoder a fényképezés irányát is figyelembe veszi. */
private fun decode(context: Context, uri: Uri): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
        val side = max(info.size.width, info.size.height)
        if (side > PHOTO_SIDE) decoder.setTargetSampleSize(side / PHOTO_SIDE)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }

@Composable
fun Photo(name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val image = remember(name) { BitmapFactory.decodeFile(File(photoDir(context), name).path)?.asImageBitmap() }
    if (image != null) Image(image, t("Termékfotó", "Product photo"), modifier.clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
}

/** Fényképezés vagy választás a galériából; a kész fájl nevét adja vissza. Kamera-engedély nem kell. */
@Composable
fun PhotoPicker(photo: String, change: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun failed() = Toast.makeText(context, t("A képet nem sikerült betölteni.", "Could not load the picture."), Toast.LENGTH_SHORT).show()
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) change(savePhoto(context, bitmap))
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            try {
                change(withContext(Dispatchers.IO) { savePhoto(context, decode(context, uri)) })
            } catch (e: java.io.IOException) {
                failed()
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (photo.isNotEmpty()) Photo(photo, Modifier.size(72.dp))
        OutlinedButton(onClick = {
            try { camera.launch(null) } catch (e: ActivityNotFoundException) { failed() }
        }) { Text(t("📷 Fotó", "📷 Camera")) }
        OutlinedButton(onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text(t("🖼 Galéria", "🖼 Gallery")) }
    }
    if (photo.isNotEmpty()) TextButton(onClick = { change("") }) { Text(t("Fotó eltávolítása", "Remove photo")) }
}
