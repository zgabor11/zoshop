package app.zoshop.ui

import android.content.ActivityNotFoundException
import android.graphics.BitmapFactory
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
import app.zoshop.data.Product
import app.zoshop.data.decode
import app.zoshop.data.photoDir
import app.zoshop.data.savePhoto
import app.zoshop.model.t
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
