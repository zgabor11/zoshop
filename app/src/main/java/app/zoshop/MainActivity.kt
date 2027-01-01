package app.zoshop

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zoshop.data.Theme
import app.zoshop.model.Lang
import app.zoshop.model.Units
import app.zoshop.ui.App
import app.zoshop.ui.KosarTheme

class MainActivity : ComponentActivity() {
    private var shared by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = Kosar.store(applicationContext)
        if (savedInstanceState == null) take(intent)
        setContent {
            Lang.en = store.state.language.english
            Units.apply(store.state)
            val dark = when (store.state.theme) {
                Theme.LIGHT -> false
                Theme.DARK -> true
                Theme.SYSTEM -> isSystemInDarkTheme()
            }
            // Az állapotsor ikonjai a választott témát kövessék, ne a rendszerét.
            SideEffect {
                val bar = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(bar, bar)
            }
            KosarTheme(dark, store.state.accent, store.state.colors) {
                App(store, shared, { shared = null }, ::keepScreenOn)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        take(intent)
    }

    /** Más appból megosztott szöveg: előbb megmutatjuk, csak jóváhagyásra kerül a listára. */
    private fun take(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) shared = intent.getStringExtra(Intent.EXTRA_TEXT)
    }

    private fun keepScreenOn(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
