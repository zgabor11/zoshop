package app.zoshop.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zoshop.model.allowed
import app.zoshop.model.t
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class Provider(val label: String, val defaultModel: String) {
    CLAUDE("Claude", "claude-opus-5-6"),
    CHATGPT("ChatGPT", "gpt-6.2-sol"),
}

class AiError(message: String) : Exception(message)

/** A kulcs csak látható ASCII karakterekből állhat; mást a HTTP-fejléc sem enged. */
fun validKey(key: String): Boolean = key.trim().let { k -> k.isNotEmpty() && k.all { it.code in 0x21..0x7E } }

/** A kulcs a telefon Keystore-jával titkosítva, a biztonsági mentésből kihagyott mappában van. */
class Keys(context: Context) {
    private val dir = context.noBackupFilesDir
    private val prefs = context.getSharedPreferences("ai", Context.MODE_PRIVATE)

    var provider: Provider
        get() = Provider.valueOf(prefs.getString("provider", Provider.CLAUDE.name)!!)
        set(v) = prefs.edit().putString("provider", v.name).apply()

    fun model(p: Provider): String = prefs.getString("model_${p.name}", null) ?: p.defaultModel
    fun setModel(p: Provider, model: String) = prefs.edit().putString("model_${p.name}", model.trim().ifEmpty { p.defaultModel }).apply()

    private fun file(p: Provider) = File(dir, "key_${p.name}")
    fun has(p: Provider) = file(p).exists()
    fun remove(p: Provider) { file(p).delete() }

    fun set(p: Provider, key: String) {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, secret()) }
        file(p).writeBytes(c.iv + c.doFinal(key.trim().toByteArray()))
    }

    fun get(p: Provider): String? = try {
        val bytes = file(p).readBytes()
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, bytes, 0, 12))
        String(c.doFinal(bytes, 12, bytes.size - 12))
    } catch (e: Exception) {
        null
    }

    /** Egyéb titok (a közös lista kulcsa) ugyanígy titkosítva. */
    fun setSecretText(name: String, text: String) {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, secret()) }
        File(dir, name).writeBytes(c.iv + c.doFinal(text.toByteArray()))
    }

    fun secretText(name: String): String? = try {
        val bytes = File(dir, name).readBytes()
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, bytes, 0, 12))
        String(c.doFinal(bytes, 12, bytes.size - 12))
    } catch (e: Exception) {
        null
    }

    fun removeSecretText(name: String) { File(dir, name).delete() }

    private fun secret(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("hetikosar", null) as SecretKey?)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder("hetikosar", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build(),
            )
        }.generateKey()
    }
}

fun claudeBody(model: String, prompt: String): JSONObject = JSONObject()
    .put("model", model)
    .put("max_tokens", 16000)
    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
    // Ha a modell elutasítaná a kérést, a szerver egy tartalék modellel próbálja újra.
    .put("fallbacks", "default")

fun openAiBody(model: String, prompt: String): JSONObject = JSONObject()
    .put("model", model).put("input", prompt).put("store", false)

fun claudeText(r: JSONObject): String {
    when (r.optString("stop_reason")) {
        "refusal" -> throw AiError(t("A Claude nem vállalta ezt a kérést.", "Claude declined this request."))
        "max_tokens" -> throw AiError(t("A válasz félbeszakadt, próbáld rövidebb kéréssel.", "The answer was cut off; try a shorter request."))
    }
    val content = r.getJSONArray("content")
    return (0 until content.length()).map { content.getJSONObject(it) }
        .filter { it.optString("type") == "text" }.joinToString("") { it.getString("text") }
        .ifBlank { throw AiError(t("Üres válasz érkezett.", "Empty response.")) }
}

fun openAiText(r: JSONObject): String {
    if (r.optString("status") == "incomplete") throw AiError(t("A válasz félbeszakadt, próbáld rövidebb kéréssel.", "The answer was cut off; try a shorter request."))
    val output = r.getJSONArray("output")
    return (0 until output.length()).map { output.getJSONObject(it) }
        .filter { it.optString("type") == "message" }
        .flatMap { m -> m.getJSONArray("content").let { c -> (0 until c.length()).map { c.getJSONObject(it) } } }
        .filter { it.optString("type") == "output_text" }.joinToString("") { it.getString("text") }
        .ifBlank { throw AiError(t("Üres válasz érkezett.", "Empty response.")) }
}

fun errorText(code: Int, body: String): String {
    val detail = try { JSONObject(body).getJSONObject("error").getString("message") } catch (e: Exception) { "" }
    val what = when (code) {
        401 -> t("Hibás API-kulcs.", "Invalid API key.")
        403 -> t("A kulcsnak nincs ehhez jogosultsága.", "The key is not allowed to do this.")
        404 -> t("Ismeretlen modellnév.", "Unknown model name.")
        429 -> t("Elfogyott a keret, vagy túl sok a kérés.", "Quota used up or too many requests.")
        else -> t("A szolgáltató hibát adott ($code).", "The provider returned an error ($code).")
    }
    return if (detail.isEmpty()) what else "$what\n$detail"
}

/** A folyamatban lévő kérés az Activity-n kívül él, így elforgatáskor vagy témaváltáskor nem vész el a válasz. */
object AiJob {
    var open by mutableStateOf(false)
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
    var result by mutableStateOf<String?>(null)
    private var job: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun start(ask: () -> String) {
        busy = true
        error = ""
        job = scope.launch {
            try {
                result = withContext(Dispatchers.IO) { ask() }
                open = false
            } catch (e: AiError) {
                error = e.message.orEmpty()
            } catch (e: org.json.JSONException) {
                error = t("Váratlan válasz érkezett.", "Unexpected response.")
            }
            busy = false
        }
    }

    fun cancel() {
        job?.cancel()
        busy = false
        error = ""
        open = false
    }
}

/** Háttérszálon hívandó. */
fun askAi(provider: Provider, key: String, model: String, prompt: String): String {
    if (!validKey(key)) throw AiError(t("A mentett kulcs hibás karaktert tartalmaz, írd be újra.", "The saved key contains invalid characters; enter it again."))
    val url = if (provider == Provider.CLAUDE) "https://api.anthropic.com/v1/messages" else "https://api.openai.com/v1/responses"
    val c = URL(url).openConnection() as HttpURLConnection
    try {
        c.requestMethod = "POST"
        c.connectTimeout = 20_000
        c.readTimeout = 180_000
        c.doOutput = true
        c.instanceFollowRedirects = false
        c.setRequestProperty("Content-Type", "application/json")
        val body = if (provider == Provider.CLAUDE) {
            c.setRequestProperty("x-api-key", key)
            c.setRequestProperty("anthropic-version", "2026-10-21")
            c.setRequestProperty("anthropic-beta", "server-side-fallback-2026-07-01")
            claudeBody(model, prompt)
        } else {
            c.setRequestProperty("Authorization", "Bearer $key")
            openAiBody(model, prompt)
        }
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = c.responseCode
        val text = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code >= 300) throw AiError(errorText(code, text))
        val json = JSONObject(text)
        return if (provider == Provider.CLAUDE) claudeText(json) else openAiText(json)
    } catch (e: java.io.IOException) {
        throw AiError(t("Nem sikerült elérni a szolgáltatót. Van internet?", "Could not reach the provider. Are you online?"))
    } finally {
        c.disconnect()
    }
}
