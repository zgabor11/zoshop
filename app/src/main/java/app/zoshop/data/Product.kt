package app.zoshop.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import app.zoshop.model.fold
import app.zoshop.model.scale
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
internal fun decode(context: Context, uri: Uri): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
        val side = max(info.size.width, info.size.height)
        if (side > PHOTO_SIDE) decoder.setTargetSampleSize(side / PHOTO_SIDE)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
