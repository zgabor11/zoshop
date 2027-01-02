package app.zoshop

import app.zoshop.sync.Change
import app.zoshop.model.guessSection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import app.zoshop.ai.AiJob
import app.zoshop.data.Accent
import app.zoshop.data.Product
import app.zoshop.data.Shared
import app.zoshop.data.State
import app.zoshop.data.Store
import app.zoshop.data.familyMessage
import app.zoshop.data.savePhoto
import app.zoshop.data.withProduct
import app.zoshop.model.Diet
import app.zoshop.model.Item
import app.zoshop.model.Lang
import app.zoshop.model.Units
import app.zoshop.model.copyList
import app.zoshop.model.loadDemo
import app.zoshop.model.meals
import app.zoshop.sync.FamilyLink
import app.zoshop.sync.InviteQr
import app.zoshop.ui.App
import app.zoshop.ui.KosarTheme
import app.zoshop.ui.color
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

    private fun show(english: Boolean, tab: Int, dark: Boolean = false, shared: String? = null, prepare: (Store) -> Unit = {}) {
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
        prepare(store)
        rule.setContent { KosarTheme(dark, store.state.accent, store.state.colors) { androidx.compose.material3.Surface { App(store, shared, {}, {}, tab) } } }
    }

    private fun shot(english: Boolean, name: String) {
        rule.waitForIdle()
        captureScreenRoboImage("build/screenshots/doc/${if (english) "en" else "hu"}-$name.png")
    }

    private fun tap(text: String) = rule.onAllNodesWithText(text).onFirst().performClick()

    private fun home(en: Boolean) { show(en, 0); shot(en, "home") }
    private fun homeShopping(en: Boolean) { show(en, 0) { s -> s.update { st -> st.copy(items = st.items.mapIndexed { i, x -> x.copy(done = i < 3) }) } }; shot(en, "home-shopping") }
    private fun homeEmpty(en: Boolean) {
        show(en, 0) { s -> s.update { copyList(it, if (en) "Weekly" else "Heti") }; s.update { st -> st.copy(items = st.items.filter { it.list.isNotEmpty() }, list = "") } }
        shot(en, "home-empty")
    }
    private fun helpLists(en: Boolean) { show(en, 3); rule.onNodeWithText(if (en) "Help" else "Súgó").performScrollTo().performClick()
        rule.onNodeWithText(if (en) "▸ My lists (saved lists)" else "▸ Listáim (mentett listák)").performScrollTo().performClick()
        rule.onNodeWithText(if (en) "▾ My lists (saved lists)" else "▾ Listáim (mentett listák)").performScrollTo(); shot(en, "help-lists") }
    private fun fromFamily(en: Boolean) {
        show(en, 2) { s ->
            val theirs = Item("Paradicsom", 1.0, "kg", guessSection("Paradicsom"), uid = "tole", updated = Long.MAX_VALUE, by = "Anya", note = if (en) "ripe ones" else "az érettebbből")
            s.receive(listOf(Change("tole", theirs.updated, theirs)))
        }
        shot(en, "from-family")
    }
    private fun list(en: Boolean) { show(en, 2); shot(en, "list") }
    private fun edit(en: Boolean) { show(en, 2)
        val pencil = if (en) "Edit Milk" else "Tej módosítása"
        rule.onNode(androidx.compose.ui.test.hasScrollToNodeAction()).performScrollToNode(androidx.compose.ui.test.hasContentDescription(pencil))
        rule.onNodeWithContentDescription(pencil).performClick(); shot(en, "edit") }
    private fun lists(en: Boolean) {
        show(en, 4) { s -> s.update { copyList(it, if (en) "Weekend" else "Hétvége") }; s.update { copyList(it, if (en) "Party" else "Buli") } }
        shot(en, "lists")
    }
    private fun saved(en: Boolean) {
        show(en, 4) { s -> s.update { copyList(it, if (en) "Weekly" else "Heti") }; s.update { it.copy(list = if (en) "Weekly" else "Heti") } }
        shot(en, "saved")
    }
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

    /** A Beállítások egyik lenyitott csoportja, a képernyő tetejére görgetve. */
    private fun group(en: Boolean, name: String, title: String, then: () -> Unit = {}) {
        show(en, 3)
        rule.onNodeWithText(title).performScrollTo().performClick()
        then()
        rule.waitForIdle()
        val y = rule.onNodeWithText(title).fetchSemanticsNode().positionInRoot.y
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, y - 200f) }
        shot(en, name)
    }
    private fun family(en: Boolean) { show(en, 3); shot(en, "family") }
    private fun diet(en: Boolean) = group(en, "diet", if (en) "Diet" else "Étrend")
    private fun look(en: Boolean) = group(en, "look", if (en) "Appearance" else "Megjelenés")
    private fun units(en: Boolean) = group(en, "units", if (en) "Units and currency" else "Mértékegység és pénznem")
    private fun backup(en: Boolean) = group(en, "backup", if (en) "Backup" else "Biztonsági mentés")
    private fun sync(en: Boolean) = group(en, "sync", if (en) "Shared family list" else "Közös családi lista") {
        rule.onNodeWithText(if (en) "Start a new shared list" else "Új közös lista indítása").performScrollTo().performClick()
    }
    private fun join(en: Boolean) {
        // Kitalált projektadatok, csak a kép kedvéért.
        val invite = FamilyLink("example-family", "1:1:android:1", "example", "0".repeat(32), java.util.Base64.getEncoder().encodeToString(ByteArray(32))).invite()
        // A beviteli mezős ablaknál a teszt órája nem nyugszik meg, mint az AI-ablaknál.
        rule.mainClock.autoAdvance = false
        show(en, 2, shared = invite) { s -> s.update { it.copy(me = if (en) "Dad" else "Apa") } }
        rule.mainClock.advanceTimeBy(2000)
        captureScreenRoboImage("build/screenshots/doc/${if (en) "en" else "hu"}-join.png")
    }
    private fun bought(en: Boolean) {
        show(en, 2) { s ->
            s.update { it.copy(me = if (en) "Mum" else "Anya") }
            s.state.items.take(3).forEach { s.toggle(it.id) }
        }
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(if (en) "✓ Mum" else "✓ Anya", substring = true))
        shot(en, "bought")
    }
    private fun trips(en: Boolean) {
        show(en, 2)
        rule.onNodeWithContentDescription(if (en) "More" else "Továbbiak").performClick()
        tap(if (en) "Past trips" else "Korábbi vásárlások")
        shot(en, "trips")
    }
    private fun received(en: Boolean) {
        Lang.en = en
        val message = familyMessage(State(items = listOf(Item("Uborka", 2.0, "x", uid = "a", id = 1))))
        show(en, 2, shared = message)
        shot(en, "received")
    }
    private fun darkHome(en: Boolean) { show(en, 0, dark = true); shot(en, "dark-home") }
    private fun darkList(en: Boolean) { show(en, 2, dark = true); shot(en, "dark-list") }

    @Test fun huFamily() = family(false)
    @Test fun enFamily() = family(true)
    @Test fun huDiet() = diet(false)
    @Test fun enDiet() = diet(true)
    @Test fun huLook() = look(false)
    @Test fun enLook() = look(true)
    @Test fun huUnits() = units(false)
    @Test fun enUnits() = units(true)
    @Test fun huBackup() = backup(false)
    @Test fun enBackup() = backup(true)
    @Test fun huSync() = sync(false)
    @Test fun enSync() = sync(true)
    @Test fun huJoin() = join(false)
    @Test fun enJoin() = join(true)
    @Test fun huBought() = bought(false)
    @Test fun enBought() = bought(true)
    @Test fun huTrips() = trips(false)
    @Test fun enTrips() = trips(true)
    @Test fun huReceived() = received(false)
    @Test fun enReceived() = received(true)
    @Test fun huDarkHome() = darkHome(false)
    @Test fun enDarkHome() = darkHome(true)
    @Test fun huDarkList() = darkList(false)
    @Test fun enDarkList() = darkList(true)
    private fun qr(en: Boolean) {
        Lang.en = en
        val link = FamilyLink("example-family", "1:1:android:1", "example", "0".repeat(32), java.util.Base64.getEncoder().encodeToString(ByteArray(32)))
        rule.setContent { KosarTheme(false, Accent.GREEN, emptyMap()) { InviteQr(link) {} } }
        shot(en, "qr")
    }
    @Test fun huQr() = qr(false)
    @Test fun enQr() = qr(true)
    @Test fun huFromFamily() = fromFamily(false)
    @Test fun enFromFamily() = fromFamily(true)
    @Test fun huHomeEmpty() = homeEmpty(false)
    @Test fun enHomeEmpty() = homeEmpty(true)
    @Test fun huHomeShopping() = homeShopping(false)
    @Test fun enHomeShopping() = homeShopping(true)
    @Test fun huHelpLists() = helpLists(false)
    @Test fun enHelpLists() = helpLists(true)
    @Test fun huLists() = lists(false)
    @Test fun enLists() = lists(true)
    @Test fun huSaved() = saved(false)
    @Test fun enSaved() = saved(true)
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
