package app.zoshop.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import app.zoshop.data.RECIPE_LINK
import app.zoshop.data.Store
import app.zoshop.data.addRecipe
import app.zoshop.data.readRecipe
import app.zoshop.data.recipeCode
import app.zoshop.data.recipeMessage
import app.zoshop.model.Family
import app.zoshop.model.Meal
import app.zoshop.model.amounts
import app.zoshop.model.shown
import app.zoshop.model.stepsOf
import app.zoshop.model.t
import app.zoshop.sync.qrBitmap

@Composable
internal fun RecipeShareDialog(context: Context, meal: Meal, family: Family, close: () -> Unit) {
    // A beépített étel leírását a fogadó a saját nyelvén látja, ezért csak a sajátot küldjük.
    val image = remember(meal) { runCatching { qrBitmap(RECIPE_LINK + recipeCode(meal)).asImageBitmap() }.getOrNull() }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(t("Recept átadása", "Share the recipe")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(shown(meal.name), style = MaterialTheme.typography.titleMedium)
                if (image != null) Image(image, t("Recept QR-kód", "Recipe QR code"), Modifier.fillMaxWidth().aspectRatio(1f), filterQuality = FilterQuality.None)
                else Text(t("Ez a recept QR-kódnak túl hosszú; küldd el üzenetben.", "This recipe is too long for a QR code; send it as a message."))
                Text(t("Vendég ZoShoppal: Ételek → Recept beolvasása. Akinek nincs appja: Küldés üzenetben, olvasható receptet kap. Csak a recept megy át, a listád nem.", "Guest with ZoShop: Meals → Scan a recipe. Without the app: Send as a message, and they get a readable recipe. Only the recipe is passed on, not your list."), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { share(context, recipeMessage(meal, family)) }, Modifier.fillMaxWidth()) { Text(t("Küldés üzenetben", "Send as a message")) }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(t("Bezárás", "Close")) } },
    )
}

/** Beolvasott vagy megosztott recept: csak jóváhagyásra kerül a sajátok közé. */
@Composable
internal fun RecipeImportDialog(store: Store, text: String, close: () -> Unit) {
    val meal = remember(text) { readRecipe(text) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(t("Recept érkezett", "Recipe received")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (meal == null) Text(t("A recept sérült vagy hiányos; kérd újra.", "The recipe is damaged or incomplete; ask for it again."))
                else {
                    Text(shown(meal.name), style = MaterialTheme.typography.titleMedium)
                    Text(amounts(meal, store.state.family).joinToString("\n"))
                    Text(stepsOf(meal))
                }
            }
        },
        confirmButton = {
            if (meal != null) Button(onClick = { store.update { addRecipe(it, meal) }; close() }) { Text(t("Hozzáadás a receptjeimhez", "Add to my recipes")) }
        },
        dismissButton = { TextButton(onClick = close) { Text(if (meal == null) t("Bezárás", "Close") else t("Mégse", "Cancel")) } },
    )
}
