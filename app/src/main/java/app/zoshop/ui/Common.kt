@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.zoshop.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.zoshop.model.t

internal val tags = listOf("", "Apa", "Anya", "Gyerek")

internal fun share(context: android.content.Context, text: String) {
    if (text.isBlank()) {
        Toast.makeText(context, t("Nincs mit megosztani.", "Nothing to share."), Toast.LENGTH_SHORT).show()
        return
    }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, t("Megosztás", "Share")))
}

@Composable
internal fun Counter(label: String, value: Int, min: Int, change: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        OutlinedButton(onClick = { change(value - 1) }, enabled = value > min) { Text("−") }
        Text("$value", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
        OutlinedButton(onClick = { change(value + 1) }, enabled = value < 12) { Text("+") }
    }
}
