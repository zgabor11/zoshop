package app.zoshop.ai

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.zoshop.data.State
import app.zoshop.data.Store
import app.zoshop.model.Diet
import app.zoshop.model.listItems
import app.zoshop.model.shown
import app.zoshop.model.t
import app.zoshop.ui.SpeakButton
import app.zoshop.ui.color
import app.zoshop.ui.share
import app.zoshop.ui.spokenLines
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---- Kérdés vásárlás közben, a mostani lista ismeretében, a saját kulccsal. ----

private val questions = listOf(
    "Mi hol található egy boltban?" to "Where is each item in a shop?",
    "Milyen típust vegyek?" to "Which kind should I buy?",
    "Mivel helyettesíthető, ha nincs?" to "What can replace it if sold out?",
    "Hiányzik valami?" to "Am I missing anything?",
)

/** Csak a tételek, az étrend és a kérdés megy ki; név, márkafotó és családi adat nem. */
fun askPrompt(s: State, question: String, history: List<Pair<String, String>> = emptyList()): String {
    val items = s.listItems.filter { !it.done }.joinToString("\n") { "- ${it.display()}" }
    val diets = s.family.diets.joinToString { shown(it.label) }
    return listOf(
        t("Bevásárlás közben segítesz. Válaszolj magyarul, röviden és tagoltan. Egy konkrét bolt elrendezését nem ismered: ha helyet kérdeznek, a szokásos polcsort mondd, és jelezd, hogy boltonként eltérhet. A választ felolvassák: sima mondatokat írj, jelölések nélkül.", "You help during shopping. Answer briefly and clearly in English. You do not know any particular shop's layout: if asked where something is, name the usual aisle and say it varies by shop. The answer is read aloud: write plain sentences without markup."),
        if (diets.isEmpty()) "" else t("Étrend: $diets.", "Diet: $diets."),
        if (items.isEmpty()) "" else t("A listám:", "My list:") + "\n" + items,
        // A szolgáltató nem emlékszik: az utolsó váltásokat minden kérdéssel újra elküldjük.
        history.takeLast(5).joinToString("\n") { (q, a) -> t("Korábbi kérdés: ", "Earlier question: ") + q + "\n" + t("Válaszod: ", "Your answer: ") + a.take(1500) },
        t("Kérdés: ", "Question: ") + question,
    ).filter { it.isNotEmpty() }.joinToString("\n")
}

@Composable
internal fun AskDialog(store: Store, close: () -> Unit) {
    val context = LocalContext.current
    val keys = remember { Keys(context) }
    val provider = keys.provider
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var question by rememberSaveable { mutableStateOf("") }
    // Felváltva kérdés és válasz.
    var talk by rememberSaveable { mutableStateOf(listOf<String>()) }
    var listening by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var fresh by remember { mutableIntStateOf(0) }
    fun ask() {
        focus.clearFocus()
        val key = keys.get(provider)
        if (key == null) { error = t("A mentett kulcs nem olvasható, írd be újra.", "The saved key cannot be read; enter it again."); return }
        val asked = question.trim()
        if (asked.isEmpty() || busy) return
        val prompt = askPrompt(store.state, asked, talk.chunked(2).map { it[0] to it[1] })
        val model = keys.model(provider)
        busy = true
        error = ""
        scope.launch {
            try {
                val answer = withContext(Dispatchers.IO) { askAi(provider, key, model, prompt) }
                talk = talk + asked + answer
                question = ""
                fresh++
            } catch (e: AiError) {
                error = e.message.orEmpty()
            } catch (e: org.json.JSONException) {
                error = t("Váratlan válasz érkezett.", "Unexpected response.")
            }
            busy = false
        }
    }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        listening = false
        // A kimondott kérdés azonnal elmegy; kulcs nélkül a mezőben marad a küldéshez.
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let {
            question = it.take(500)
            if (keys.has(provider)) ask()
        }
    }
    fun listen() {
        focus.clearFocus()
        // A felolvasás ne szóljon bele a kérdésbe.
        listening = true
        fresh = 0
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, t("hu-HU", "en-US"))
        try { speech.launch(i) } catch (e: ActivityNotFoundException) {
            listening = false
            error = t("Nincs beszédfelismerő a telefonon.", "No speech recogniser on this phone.")
        }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(t("✨ Kérdezd az AI-t", "✨ Ask the AI")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (talk.isEmpty()) questions.forEach { (hu, en) -> SuggestionChip(onClick = { question = t(hu, en) }, label = { Text(t(hu, en)) }) }
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        talk.chunked(2).forEach { (q, a) ->
                            Text(q, fontWeight = FontWeight.Bold)
                            Text(a)
                        }
                    }
                }
                if (talk.isNotEmpty() && !busy && !listening) SpeakButton(t("🔊 Utolsó válasz felolvasása", "🔊 Read the last answer"), fresh) { spokenLines(talk.last()) }
                FilledTonalButton(onClick = ::listen, Modifier.fillMaxWidth().height(56.dp), enabled = !busy) { Text(if (talk.isEmpty()) t("🎤 Kérdezek szóban", "🎤 Ask by voice") else t("🎤 Folytatom szóban", "🎤 Continue by voice")) }
                OutlinedTextField(question, { question = it.take(500) }, Modifier.fillMaxWidth(), label = { Text(t("A kérdésed", "Your question")) })
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                Text(
                    if (keys.has(provider)) t("A(z) ${provider.label} a nyitott tételeket, az étrendet és a kérdést kapja meg; a saját kulcsod számlájára megy.", "${provider.label} receives the open items, diet and your question; billed to your own key.")
                    else t("Nincs ${provider.label} kulcs (Beállítások → AI tervező). Addig a kérdést elküldheted egy AI appnak.", "No ${provider.label} key (Settings → AI planner). Meanwhile you can send the question to an AI app."),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            if (keys.has(provider)) Button(enabled = !busy && question.isNotBlank(), onClick = ::ask) { Text(t("Kérdezem", "Ask")) }
            else Button(enabled = question.isNotBlank(), onClick = { share(context, askPrompt(store.state, question)) }) { Text(t("Küldés appnak", "Send to app")) }
        },
        dismissButton = { TextButton(onClick = close) { Text(t("Bezárás", "Close")) } },
    )
}
