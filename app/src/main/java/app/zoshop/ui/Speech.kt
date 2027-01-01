package app.zoshop.ui

import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
import app.zoshop.model.Item
import app.zoshop.model.shown
import app.zoshop.model.shownQty
import app.zoshop.model.t
import java.util.Locale

private const val LAST = "vege"

/** A még meg nem vett tételek mondatonként; a darabszámot „darab”-nak mondjuk. */
fun speechLines(items: List<Item>): List<String> {
    val open = items.filter { !it.done }.sortedBy { it.section }
    if (open.isEmpty()) return listOf(t("A bevásárlólista üres.", "The shopping list is empty."))
    return listOf(t("A bevásárlólistán ${open.size} tétel van.", "${open.size} items on the shopping list.")) + open.map { i ->
        val qty = i.shownQty
        val said = if (i.unit == "x" || i.unit == "db") t("${qty.substringBefore(' ')} darab", qty.substringBefore(' ')) else qty
        listOf(shown(i.name), said).filter { it.isNotEmpty() }.joinToString(", ") + "."
    }
}

/** A telefon saját felolvasójával; hálózat és külön engedély nem kell. */
@Composable
fun ReadAloudButton(items: List<Item>) = SpeakButton(t("🔊 Lista felolvasása", "🔊 Read the list aloud")) { speechLines(items) }

/** Az AI válasza felolvasáshoz: jelölések nélkül, a felolvasó hosszkorlátja alatti darabokban. */
fun spokenLines(text: String): List<String> = text.lines()
    .map { it.replace(Regex("[*#`_|>]+"), " ").replace(Regex("^\\s*[-•]\\s+"), "").replace(Regex("\\s+"), " ").trim() }
    .filter { line -> line.any { it.isLetterOrDigit() } }
    .flatMap { it.chunked(3000) }

/** Az auto változásakor magától elindul; a gombbal leállítható és újraindítható. */
@Composable
fun SpeakButton(label: String, auto: Int = 0, text: () -> List<String>) {
    val context = LocalContext.current
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    var speaking by remember { mutableStateOf(false) }
    val main = remember { Handler(Looper.getMainLooper()) }
    DisposableEffect(Unit) { onDispose { engine?.shutdown() } }
    fun stop() {
        engine?.shutdown()
        engine = null
        speaking = false
    }
    fun start() {
        val lines = text()
        if (lines.isEmpty()) return
        speaking = true
        engine = TextToSpeech(context.applicationContext) { status ->
            val tts = engine
            val ok = status == TextToSpeech.SUCCESS && tts != null &&
                tts.setLanguage(Locale.forLanguageTag(t("hu-HU", "en-US"))) >= TextToSpeech.LANG_AVAILABLE
            if (ok) {
                // Tételenként, mert egy hívás hossza korlátozott; az utolsó után a gomb visszaáll.
                tts!!.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { if (id == LAST) main.post { if (engine === tts) stop() } }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { main.post { if (engine === tts) stop() } }
                })
                lines.forEachIndexed { i, line -> tts.speak(line, TextToSpeech.QUEUE_ADD, null, if (i == lines.lastIndex) LAST else "t$i") }
            } else {
                Toast.makeText(context, t("Nincs magyar felolvasó a telefonon.", "No speech voice on this phone."), Toast.LENGTH_LONG).show()
                stop()
            }
        }
    }
    LaunchedEffect(auto) { if (auto > 0) { stop(); start() } }
    Button(
        onClick = { if (speaking) stop() else start() },
        Modifier.fillMaxWidth().height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
    ) { Text(if (speaking) t("⏹ Felolvasás leállítása", "⏹ Stop reading") else label) }
}
