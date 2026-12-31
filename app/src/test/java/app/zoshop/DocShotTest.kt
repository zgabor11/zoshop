package app.zoshop

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A leírások képei, mintaadatokkal, mindkét nyelven: build/screenshots/doc/<nyelv>-<név>.png */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w393dp-h851dp-xhdpi")
class DocShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        Lang.en = false
        AiJob.cancel()
    }

    private fun show(english: Boolean, tab: Int) {
        Lang.en = english
        val store = Store(ApplicationProvider.getApplicationContext())
        store.update { loadDemo(it, 1_798_700_000_000L) }
        // Rajzolt mintakép: a leírásokban nem szerepel valódi márka termékfotója.
        val picture = android.graphics.Bitmap.createBitmap(160, 160, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(picture).apply {
            drawColor(0xFFE3F2FD.toInt())
            val paint = android.graphics.Paint().apply { isAntiAlias = true; color = 0xFF1565C0.toInt() }
            drawRoundRect(48f, 36f, 112f, 148f, 10f, 10f, paint)
            drawRect(62f, 14f, 98f, 40f, paint)
            paint.color = 0xFFFFFFFF.toInt()
            drawRect(56f, 70f, 104f, 116f, paint)
        }
        val photo = savePhoto(ApplicationProvider.getApplicationContext(), picture)
        store.update { it.withProduct("Tej", Product(if (english) "Our usual" else "A megszokott", photo)) }
        rule.setContent { KosarTheme(false, store.state.accent, store.state.colors) { androidx.compose.material3.Surface { App(store, null, {}, {}, tab) } } }
    }

    private fun shot(english: Boolean, name: String) {
        rule.waitForIdle()
        captureScreenRoboImage("build/screenshots/doc/${if (english) "en" else "hu"}-$name.png")
    }

    private fun tap(text: String) = rule.onAllNodesWithText(text).onFirst().performClick()

    private fun home(en: Boolean) { show(en, 0); shot(en, "home") }
    private fun list(en: Boolean) { show(en, 2); shot(en, "list") }
    private fun edit(en: Boolean) { show(en, 2); rule.onNodeWithContentDescription(if (en) "Edit Milk" else "Tej módosítása").performClick(); shot(en, "edit") }
    private fun meals(en: Boolean) { show(en, 1); shot(en, "meals") }
    private fun details(en: Boolean) { show(en, 1); tap(if (en) "Details" else "Részletek"); shot(en, "details") }
    private fun pantry(en: Boolean) { show(en, 1); tap(if (en) "What can I cook from what I have?" else "Mit főzzek abból, ami itthon van?"); shot(en, "pantry") }
    // Az AI-ablaknál a teszt órája sosem nyugszik meg, ezért kézzel léptetjük.
    private fun ai(en: Boolean) {
        show(en, 1)
        rule.mainClock.autoAdvance = false
        tap(if (en) "✨ Let AI plan it" else "✨ Tervezze meg az AI")
        rule.mainClock.advanceTimeBy(2000)
        captureScreenRoboImage("build/screenshots/doc/${if (en) "en" else "hu"}-ai.png")
    }
    private fun settings(en: Boolean) { show(en, 3); shot(en, "settings") }
    private fun help(en: Boolean) { show(en, 3); rule.onNodeWithText(if (en) "Help" else "Súgó").performClick(); shot(en, "help") }

    @Test fun huHome() = home(false)
    @Test fun huList() = list(false)
    @Test fun huEdit() = edit(false)
    @Test fun huMeals() = meals(false)
    @Test fun huDetails() = details(false)
    @Test fun huPantry() = pantry(false)
    @Test fun huAi() = ai(false)
    @Test fun huSettings() = settings(false)
    @Test fun huHelp() = help(false)
    @Test fun enHome() = home(true)
    @Test fun enList() = list(true)
    @Test fun enEdit() = edit(true)
    @Test fun enMeals() = meals(true)
    @Test fun enDetails() = details(true)
    @Test fun enPantry() = pantry(true)
    @Test fun enAi() = ai(true)
    @Test fun enSettings() = settings(true)
    @Test fun enHelp() = help(true)
}
