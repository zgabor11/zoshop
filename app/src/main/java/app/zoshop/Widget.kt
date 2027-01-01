package app.zoshop

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.zoshop.data.Store
import app.zoshop.model.Item
import app.zoshop.model.Lang
import app.zoshop.model.Section
import app.zoshop.model.Units
import app.zoshop.model.shown
import app.zoshop.model.shownQty
import app.zoshop.model.t
import app.zoshop.sync.Cloud
import app.zoshop.ui.color
import app.zoshop.ui.swatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Az app és a widget ugyanazt a példányt használja, különben felülírnák egymás mentését. */
object Kosar {
    private var store: Store? = null

    @Synchronized
    fun store(context: Context): Store = store ?: Store(context.applicationContext).also { s ->
        val app = context.applicationContext
        s.onSaved = {
            CoroutineScope(Dispatchers.Default).launch { KosarWidget().updateAll(app) }
            CoroutineScope(Dispatchers.Main).launch { Cloud.push() }
        }
        store = s
        Cloud.start(app, s)
    }
}

private val itemKey = ActionParameters.Key<Long>("item")

class TickAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        parameters[itemKey]?.let { Kosar.store(context).toggle(it) }
    }
}

class KosarWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = Kosar.store(context)
        provideContent {
            Lang.en = store.state.language.english
            Units.apply(store.state)
            GlanceTheme { Content(store.state.items.filter { it.list.isEmpty() }.filter { !it.done }.sortedBy { it.section }, store.state.colors) }
        }
    }

    @Composable
    private fun Content(open: List<Item>, colors: Map<Section, Int>) {
        val text = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 14.sp)
        Column(GlanceModifier.fillMaxSize().background(GlanceTheme.colors.widgetBackground).cornerRadius(20.dp).padding(12.dp)) {
            Text(
                "ZoShop · ${open.size}",
                GlanceModifier.fillMaxWidth().padding(bottom = 6.dp).clickable(actionStartActivity<MainActivity>()),
                style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 16.sp, fontWeight = FontWeight.Bold),
            )
            if (open.isEmpty()) Text(t("Üres a lista.", "The list is empty."), style = text)
            else LazyColumn {
                items(open, itemId = { it.id }) { item ->
                    Row(
                        GlanceModifier.fillMaxWidth().padding(vertical = 6.dp)
                            .clickable(actionRunCallback<TickAction>(actionParametersOf(itemKey to item.id))),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val (day, night) = swatch(item.section, colors)
                        Box(GlanceModifier.size(10.dp).cornerRadius(5.dp).background(ColorProvider(Color(day), Color(night)))) {}
                        Text(listOf(item.shownQty, shown(item.name)).filter { it.isNotEmpty() }.joinToString(" "), GlanceModifier.padding(start = 8.dp), style = text, maxLines = 1)
                    }
                }
            }
        }
    }
}

class KosarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = KosarWidget()
}
