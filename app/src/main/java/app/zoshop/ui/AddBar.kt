@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.zoshop.data.Shared
import app.zoshop.data.Store
import app.zoshop.model.parseLine
import app.zoshop.model.shown
import app.zoshop.model.splitDictation
import app.zoshop.model.t
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddBar(store: Store) {
    // A javaslatok és a névgombok csak gépelés közben látszanak, különben eltakarnák a listát.
    val keyboardUp = WindowInsets.isImeVisible
    var text by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    // Beírás vagy diktálás után a billentyűzet ne takarja a listát.
    fun done() { focus.clearFocus(); keyboard?.hide() }
    fun add(lines: String) {
        store.add(lines.split(Regex(",(?!\\d)|\\n| és | and ")).mapNotNull { parseLine(it) }.map { if (it.tag.isEmpty()) it.copy(tag = tag) else it }, store.state.list)
    }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { add(splitDictation(it).joinToString("\n")) }
        done()
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            val typing = keyboardUp || text.isNotBlank()
            val suggestions = if (typing) store.suggestions(text) else emptyList()
            if (suggestions.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.forEach { s -> SuggestionChip(onClick = { add(s); text = "" }, label = { Text("+ ${shown(s)}") }) }
            }
            @OptIn(ExperimentalLayoutApi::class)
            // A kiválasztott név látható marad, különben észrevétlenül kerülne a következő tételekre.
            if (typing || tag.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { w -> FilterChip(selected = tag == w, onClick = { tag = w }, label = { Text(shown(w).ifEmpty { t("Közös", "Shared") }) }) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    text, { text = it }, Modifier.weight(1f),
                    placeholder = { Text(t("pl. 2x tej, 500g darált hús", "e.g. 2x milk, 500g minced meat")) },
                    singleLine = true, shape = RoundedCornerShape(28.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add(text); text = ""; done() }),
                )
                FilledIconButton(
                    modifier = Modifier.padding(start = 8.dp).size(56.dp),
                    onClick = {
                        if (text.isNotBlank()) { add(text); text = ""; done() }
                        else {
                            done()
                            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, t("hu-HU", "en-US"))
                                // Felsorolás közben tarthasson szünetet (nem minden felismerő veszi figyelembe).
                                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
                                .putExtra(RecognizerIntent.EXTRA_PROMPT, t("Sorold fel egyben, pl. két kiló krumpli, tej, tíz tojás", "Say it all at once, e.g. two kilos potatoes, milk, ten eggs"))
                            try { speech.launch(i) } catch (e: ActivityNotFoundException) {
                                Toast.makeText(context, t("Nincs beszédfelismerő a telefonon.", "No speech recogniser on this phone."), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                ) {
                    if (text.isBlank()) Text("🎤", Modifier.semantics { contentDescription = t("Diktálás", "Dictate") })
                    else Icon(Icons.Default.Add, t("Hozzáadás", "Add"))
                }
            }
        }
    }
}
