package app.zoshop

import app.zoshop.sync.Change
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import app.zoshop.data.Accent
import app.zoshop.data.State
import app.zoshop.data.Store
import app.zoshop.data.familyMessage
import app.zoshop.data.mergeShared
import app.zoshop.data.readFamily
import app.zoshop.data.toJson
import app.zoshop.model.Diet
import app.zoshop.model.Item
import app.zoshop.model.Section
import app.zoshop.model.parseLine
import app.zoshop.model.parseList
import app.zoshop.model.sampleList
import app.zoshop.ui.App
import app.zoshop.ui.KosarTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w393dp-h851dp-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()
    private fun store() = Store(ApplicationProvider.getApplicationContext())

    private fun show(store: Store, tab: Int, dark: Boolean = false) =
        rule.setContent { KosarTheme(dark, store.state.accent, store.state.colors) { androidx.compose.material3.Surface { App(store, null, {}, {}, tab) } } }

    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/screenshots/$name.png")

    @Test fun addCheckAndReload() {
        val s = store()
        show(s, 2)
        rule.onNodeWithText("pl. 2x tej, 500g darált hús").performTextInput("2x tej, 500g darált hús, kenyér és 6 banán")
        rule.onNodeWithText("2x tej, 500g darált hús, kenyér és 6 banán").performImeAction()
        rule.onNodeWithText("Kenyér").performClick()
        rule.waitForIdle()
        assertEquals(4, s.state.items.size)
        assertTrue(s.state.items.single { it.name == "Kenyér" }.done)
        shot("lista")
        assertEquals(s.state, store().state)
    }

    @Test fun unitMigrationKeepsTimestamps() {
        val dir = ApplicationProvider.getApplicationContext<android.content.Context>().filesDir
        val old = State(items = listOf(Item("Tej", 1.0, "x", Section.DAIRY, id = 1, uid = "a", updated = 5)))
        java.io.File(dir, "kosar.json").writeText(toJson(old).toString())
        java.io.File(dir, "egysegek-1").delete()
        val item = store().state.items.single()
        assertEquals("l", item.unit)
        assertEquals(5L, item.updated)
    }

    @Test fun menuToList() {
        val s = store()
        show(s, 1, dark = true)
        rule.onNodeWithText("Bolognai spagetti").performClick()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Lecsó"))
        rule.onNodeWithText("Lecsó").performClick()
        shot("menu")
        rule.onNodeWithText("Hozzávalók a listára (2 étel)").performClick()
        rule.waitForIdle()
        assertTrue(s.state.items.isNotEmpty() && s.state.chosen.isEmpty())
        shot("lista-menubol")
    }

    @Test fun sampleAndTrip() {
        val s = store()
        show(s, 2)
        rule.onNodeWithText("Mintalista betöltése").performClick()
        shot("minta-vilagos")
        rule.onNodeWithText("Kenyér").performClick()
        rule.waitForIdle()
        s.finishTrip()
        assertEquals(listOf("1x Kenyér"), s.state.trips.single().lines)
        assertEquals(1, s.state.deleted.size)
    }

    @Test fun sampleDark() {
        val s = store()
        s.add(parseList(sampleList))
        show(s, 2, dark = true)
        shot("minta-sotet")
    }

    @Test fun ownColors() {
        val s = store()
        s.add(parseList(sampleList))
        s.update { it.copy(accent = Accent.PURPLE, colors = mapOf(Section.PRODUCE to 5)) }
        show(s, 2)
        rule.onNodeWithContentDescription("Zöldség, gyümölcs színe").performClick()
        rule.onNodeWithContentDescription("Narancs").performClick()
        rule.waitForIdle()
        assertEquals(1, s.state.colors[Section.PRODUCE])
        assertEquals(s.state, store().state)
        shot("lila")
    }

    @Test fun everyItemGetsAQuantity() {
        val s = store()
        s.add(listOf(parseLine("vöröshagyma")!!))
        s.add(listOf(parseLine("vöröshagyma")!!))
        assertEquals("2 kg Vöröshagyma", s.state.items.single().line())
    }

    @Test fun adaptedMealDetails() {
        val s = store()
        s.update { it.copy(family = it.family.copy(diets = setOf(Diet.GLUTEN_FREE, Diet.DAIRY_FREE))) }
        show(s, 1)
        shot("menu-mentes")
        rule.onAllNodesWithText("Részletek").onFirst().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Egy felnőtt adag (becsült)").assertExists()
    }

    @Test fun deleteCanBeUndone() {
        val s = store()
        s.add(parseList("2x tej\nalma"))
        val before = s.state
        s.delete(before.items.first().id)
        assertEquals(1, s.state.items.size)
        s.restore(before)
        assertEquals(2, s.state.items.size)
        assertEquals(2, mergeShared(s.state, readFamily(familyMessage(s.state))!!).items.size)
    }

    @Test fun undoKeepsWhatWasAddedMeanwhile() {
        val s = store()
        s.add(parseList("2x tej\nalma"))
        val before = s.state
        s.delete(before.items.first().id)
        s.add(parseList("vaj"))
        s.restore(before)
        assertEquals(listOf("Tej", "Alma", "Vaj"), s.state.items.map { it.name })
        assertEquals(3, s.state.items.map { it.id }.toSet().size)
        assertTrue(s.state.deleted.isEmpty())
    }

    @Test fun newFromFamilyIsShownUntilSeen() {
        val s = store()
        s.add(parseList("2x tej\nalma"))
        val theirs = s.state.items.first().copy(name = "Kenyér", uid = "tole", updated = Long.MAX_VALUE, by = "Anya", note = "a barnából")
        s.receive(listOf(Change("tole", theirs.updated, theirs)))
        assertEquals(setOf("tole"), s.incoming)
        show(s, 2)
        rule.onNodeWithText("Anya: Kenyér").assertExists()
        rule.onNodeWithText("📝 a barnából", useUnmergedTree = true).assertExists()
        shot("uj-tetel")
        rule.onNodeWithText("OK").performClick()
        rule.onNodeWithText("Anya: Kenyér").assertDoesNotExist()
    }

    @Test fun home() {
        val s = store()
        s.add(parseList(sampleList))
        show(s, 0)
        rule.onNodeWithText("Heti ételek kiválasztása").assertExists()
        shot("kezdolap")
    }

    @Test fun family() {
        show(store(), 3)
        shot("csalad")
    }
}
