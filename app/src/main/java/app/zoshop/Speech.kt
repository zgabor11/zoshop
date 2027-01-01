package app.zoshop

import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

/** A még meg nem vett tételek felolvasható mondatokban; a darabszámot „darab”-nak mondjuk. */
fun speechText(items: List<Item>): String {
    val open = items.filter { !it.done }.sortedBy { it.section }
    if (open.isEmpty()) return t("A bevásárlólista üres.", "The shopping list is empty.")
    val lines = open.joinToString(". ") { i ->
        val qty = i.shownQty
        val said = if (qty.endsWith("x")) t("${qty.dropLast(1)} darab", qty.dropLast(1)) else qty
        listOf(shown(i.name), said).filter { it.isNotEmpty() }.joinToString(", ")
    }
    return t("A bevásárlólistán ${open.size} tétel van. ", "${open.size} items on the shopping list. ") + lines + "."
}

/** A telefon saját felolvasójával; hálózat és külön engedély nem kell. */
@Composable
fun ReadAloudButton(items: List<Item>) {
    val context = LocalContext.current
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    var speaking by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { engine?.shutdown() } }
    fun stop() {
        engine?.shutdown()
        engine = null
        speaking = false
    }
    fun start() {
        val text = speechText(items)
        speaking = true
        engine = TextToSpeech(context.applicationContext) { status ->
            val tts = engine
            val ok = status == TextToSpeech.SUCCESS && tts != null &&
                tts.setLanguage(Locale.forLanguageTag(t("hu-HU", "en-US"))) >= TextToSpeech.LANG_AVAILABLE
            if (ok) tts!!.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lista")
            else {
                Toast.makeText(context, t("Nincs magyar felolvasó a telefonon.", "No speech voice on this phone."), Toast.LENGTH_LONG).show()
                stop()
            }
        }
    }
    Button(
        onClick = { if (speaking) stop() else start() },
        Modifier.fillMaxWidth().height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
    ) { Text(if (speaking) t("⏹ Felolvasás leállítása", "⏹ Stop reading") else t("🔊 Lista felolvasása", "🔊 Read the list aloud")) }
}
