package app.zoshop

import app.zoshop.ai.claudeText
import app.zoshop.ai.errorText
import app.zoshop.ai.openAiText
import app.zoshop.ai.validKey
import app.zoshop.data.KEEP_DELETED
import app.zoshop.data.Product
import app.zoshop.data.RECIPE_LINK
import app.zoshop.data.State
import app.zoshop.data.addRecipe
import app.zoshop.data.backupText
import app.zoshop.data.decode
import app.zoshop.data.familyMessage
import app.zoshop.data.fromJson
import app.zoshop.data.mergeShared
import app.zoshop.data.product
import app.zoshop.data.readBackup
import app.zoshop.data.readFamily
import app.zoshop.data.readRecipe
import app.zoshop.data.recipeCode
import app.zoshop.data.recipeMessage
import app.zoshop.data.restorePhotos
import app.zoshop.data.safePhotoName
import app.zoshop.data.stamp
import app.zoshop.data.toJson
import app.zoshop.data.withProduct
import app.zoshop.model.Currency
import app.zoshop.model.Diet
import app.zoshop.model.Family
import app.zoshop.model.Item
import app.zoshop.model.Lang
import app.zoshop.model.Section
import app.zoshop.model.Units
import app.zoshop.model.adapt
import app.zoshop.model.addList
import app.zoshop.model.aiPrompt
import app.zoshop.model.allowed
import app.zoshop.model.alternatives
import app.zoshop.model.approx
import app.zoshop.model.canonical
import app.zoshop.model.clearList
import app.zoshop.model.copyList
import app.zoshop.model.deleteList
import app.zoshop.model.duplicateList
import app.zoshop.model.editedMeal
import app.zoshop.model.export
import app.zoshop.model.guessSection
import app.zoshop.model.iconFor
import app.zoshop.model.ideas
import app.zoshop.model.isKnownIngredient
import app.zoshop.model.itemKcal
import app.zoshop.model.keepQuantity
import app.zoshop.model.listItems
import app.zoshop.model.listNames
import app.zoshop.model.loadDemo
import app.zoshop.model.loadList
import app.zoshop.model.meals
import app.zoshop.model.merge
import app.zoshop.model.nutrition
import app.zoshop.model.onDay
import app.zoshop.model.ownMeal
import app.zoshop.model.parseLine
import app.zoshop.model.parseList
import app.zoshop.model.pickerDay
import app.zoshop.model.priceOf
import app.zoshop.model.removeDemo
import app.zoshop.model.renameList
import app.zoshop.model.sampleList
import app.zoshop.model.sampleWeeks
import app.zoshop.model.scale
import app.zoshop.model.shown
import app.zoshop.model.shownQty
import app.zoshop.model.splitDictation
import app.zoshop.model.stepped
import app.zoshop.model.stepsOf
import app.zoshop.model.substitute
import app.zoshop.model.tipFor
import app.zoshop.model.toShopping
import app.zoshop.model.unitChoices
import app.zoshop.model.unknownIngredients
import app.zoshop.model.weekItems
import app.zoshop.model.wishText
import app.zoshop.model.withQuantity
import app.zoshop.model.withUnit
import app.zoshop.model.withUsualUnit
import app.zoshop.sync.Change
import app.zoshop.sync.FamilyLink
import app.zoshop.sync.ProductChange
import app.zoshop.sync.applyLists
import app.zoshop.sync.applyProducts
import app.zoshop.sync.applyRemote
import app.zoshop.sync.changeText
import app.zoshop.sync.listText
import app.zoshop.sync.outgoing
import app.zoshop.sync.outgoingLists
import app.zoshop.sync.outgoingProducts
import app.zoshop.sync.productText
import app.zoshop.sync.readChange
import app.zoshop.sync.readList
import app.zoshop.sync.readProduct
import app.zoshop.sync.seal
import app.zoshop.sync.unseal
import app.zoshop.ui.speechLines
import app.zoshop.ui.spokenLines
import app.zoshop.update.parseRelease
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test fun usualUnitsReplaceBarePieces() {
        assertEquals("1 l Tej", withQuantity(parseLine("tej")!!).line())
        assertEquals("1 kg Krumpli", withQuantity(parseLine("krumpli")!!).line())
        assertEquals("10x Tojás", withQuantity(parseLine("tojás")!!).line())
        assertEquals("2x Tej", withQuantity(parseLine("2 tej")!!).line())
        assertEquals("1 l Tej", withUsualUnit(parseLine("1x Tej")!!).line())
        assertEquals("3x Tej", withUsualUnit(parseLine("3x Tej")!!).line())
    }

    @Test fun calendarKeepsTheLocalDay() {
        val zone = java.util.TimeZone.getTimeZone("Europe/Budapest")
        val night = 1_798_846_200_000L // 2027-01-02 00:30 helyi idő
        assertEquals(night, onDay(night, pickerDay(night, zone), zone))
    }

    @Test fun copyingTwiceDoesNotDouble() {
        val saved = Item("Tej", 1.0, "x", Section.OTHER, uid = "a", id = 1, list = "Heti")
        val once = toShopping(State(items = listOf(saved)), listOf(saved))
        // Az azonosító még nincs kiosztva (azt a mentés adja), ezért a tartalmat hasonlítjuk.
        assertEquals(once.items.map { it.list to it.qty }, toShopping(once, listOf(saved)).items.map { it.list to it.qty })
    }

    @Test fun deletingAListKnownOnlyFromItemsIsAnnounced() {
        val old = State(items = listOf(Item("Tej", 1.0, "x", Section.OTHER, uid = "a", id = 1, list = "Heti")))
        assertEquals(-50L, stamp(old, deleteList(old, "Heti"), 50).listMarks["Heti"])
    }

    @Test fun removedListDoesNotStaySelected() {
        val emptied = State(list = "Heti", listMarks = mapOf("Heti" to -5L))
        assertEquals("", applyLists(emptied, emptyList()).list)
    }

    @Test fun emptyListReachesTheOtherPhone() {
        val mine = stamp(State(), State(lists = listOf("Havi")), 10)
        val sent = outgoingLists(mine, emptyMap(), "k").single().second
        val theirs = applyLists(State(), listOf(readList(sent.at, listText(sent))!!))
        assertEquals(listOf("Havi"), theirs.lists)
        val removed = outgoingLists(stamp(mine, mine.copy(lists = emptyList()), 20), emptyMap(), "k").single().second
        assertEquals(emptyList<String>(), applyLists(theirs, listOf(removed)).lists)
    }

    @Test fun savedListCanBeRenamedCopiedAndCleared() {
        val s = State(items = listOf(Item("Tej", 1.0, "x", Section.OTHER, uid = "a", id = 1, list = "Heti")), lists = listOf("Heti"))
        assertEquals(listOf("Havi"), renameList(s, "Heti", "Havi").items.map { it.list })
        assertEquals(listOf("Heti", "Buli"), duplicateList(s, "Heti", "Buli").items.map { it.list })
        val empty = clearList(s, "Heti")
        assertEquals(0, empty.items.size)
        assertEquals(listOf("Heti"), empty.lists)
    }

    @Test fun shoppingNeverConsumesASavedList() {
        val saved = Item("Tej", 1.0, "x", Section.OTHER, uid = "a", id = 1, list = "Heti", done = true)
        val s = State(items = listOf(saved), list = "Heti")
        assertFalse(s.listItems.single().done)
        val next = toShopping(s, s.listItems)
        assertEquals(saved, next.items.first())
        assertEquals("", next.items.last().list)
        assertFalse(next.items.last().done)
    }

    @Test fun listNameReturnsAfterUpgrade() {
        val stale = State(items = listOf(Item("Tej", 1.0, "x", Section.OTHER, uid = "a", updated = 5)))
        val cloud = stale.items[0].copy(list = "Heti")
        assertEquals("Heti", applyRemote(stale, listOf(Change("a", 5, cloud)), 9).items.single().list)
    }

    @Test fun parsesQuantityAndTag() {
        val i = parseLine("2x tej [Anya]")!!
        assertEquals("2x Tej [Anya]", i.line())
        assertEquals(Section.DAIRY, i.section)
        assertEquals("500g Darált hús", parseLine("- [ ] **500g darált hús**")!!.line())
        assertEquals("1,5 l Ásványvíz", parseLine("1,5 l ásványvíz")!!.line())
        assertEquals("3x Alma", parseLine("3 alma")!!.line())
        assertEquals("2x Gyümölcsjoghurt", parseLine("2 gyümölcsjoghurt")!!.line())
        assertEquals("Kenyér", parseLine("1. Kenyér")!!.line())
    }

    @Test fun guessesSections() {
        mapOf(
            "Zöldborsó" to Section.FROZEN, "Vörösbor" to Section.DRINKS, "Sűrített paradicsom" to Section.PANTRY,
            "Paradicsom" to Section.PRODUCE, "Só" to Section.PANTRY, "Almalé" to Section.DRINKS, "Csirkemell" to Section.MEAT,
            "Vaj" to Section.DAIRY, "WC papír" to Section.HOUSEHOLD, "Valami" to Section.OTHER,
        ).forEach { (name, s) -> assertEquals(name, s, guessSection(name)) }
    }

    @Test fun parsesAiAnswerWithHeaders() {
        val l = parseList("Zöldség, gyümölcs:\n6x banán\n\nEgyéb:\nGyertya [Gyerek]\n## Heti lista")
        assertEquals(listOf("6x Banán", "Gyertya [Gyerek]"), l.map { it.line() })
    }

    @Test fun mergesAndExportsInShopOrder() {
        val l = merge(emptyList(), parseList("2x tej\nbanán\n1x tej"))
        assertEquals("Banán\n3 db Tej", export(l, false))
        assertEquals(2, l.map { it.id }.toSet().size)
    }

    @Test fun scalesWeekAndSkipsStaples() {
        val pancake = meals.first { it.name == "Palacsinta" }
        val items = weekItems(listOf(pancake), 2, 2, "liszt, cukor").associateBy { it.name }
        assertTrue("Liszt" !in items)
        assertEquals("4x", items.getValue("Tojás").qtyText)
        assertEquals("650ml", items.getValue("Tej").qtyText)
    }

    @Test fun promptFollowsFamily() {
        val p = aiPrompt(Family(2, 1, "laktózmentes", "só"), listOf("Lecsó"))
        assertTrue(listOf("2 felnőttre és 1 gyerekre", "laktózmentes", "Lecsó", "hagyd ki: só").all { it in p })
    }
}

class SharingTest {
    private fun state(text: String, now: Long) = stamp(State(), State(items = merge(emptyList(), parseList(text))), now)

    @Test fun familyMessageCarriesTicksDeletionsAndNewItems() {
        val a = state("2x tej\nkenyér\nalma", 1000)
        var b = mergeShared(State(), readFamily(familyMessage(a))!!)
        assertEquals(3, b.items.size)
        b = stamp(b, b.copy(items = b.items.filter { it.name != "Alma" }.map { if (it.name == "Tej") it.copy(done = true) else it }), 2000)
        b = stamp(b, b.copy(items = merge(b.items, parseList("vaj"))), 2500)
        val back = mergeShared(a, readFamily(familyMessage(b, 3000))!!)
        assertEquals(setOf("Tej", "Kenyér", "Vaj"), back.items.map { it.name }.toSet())
        assertTrue(back.items.single { it.name == "Tej" }.done)
        assertEquals(back.items.size, back.items.map { it.id }.toSet().size)
        // Ugyanaz az üzenet kétszer sem duplikál.
        assertEquals(back.items, mergeShared(back, readFamily(familyMessage(b, 3000))!!).items)
    }

    @Test fun sameThingAddedOnTwoPhonesStaysOne() {
        val m = mergeShared(state("2x tej", 1000), readFamily(familyMessage(state("3x tej", 2000)))!!)
        assertEquals(listOf("3x Tej"), m.items.map { it.line() })
    }

    @Test fun rejectsBrokenCode() = assertEquals(null, readFamily("HK1:nem-jó"))

    @Test fun oldSaveStillLoads() {
        val old = """{"items":[{"id":1,"name":"Tej","qty":2,"unit":"x","section":"DAIRY","tag":"","done":false}],"adults":3,"kids":1,"diet":"","atHome":"só","chosen":[],"history":{"Tej":1},"headers":false}"""
        val s = fromJson(org.json.JSONObject(old))
        assertEquals("2x Tej", s.items.single().line())
        assertEquals(3, s.family.adults)
        assertEquals(s, fromJson(toJson(s)))
    }

    @Test fun dietsFilterMeals() {
        fun names(d: Diet) = meals.filter { allowed(it, setOf(d)) }.map { it.name }
        assertTrue("Lecsó" in names(Diet.VEGETARIAN) && "Gulyásleves" !in names(Diet.VEGETARIAN))
        assertTrue("Gulyásleves" in names(Diet.LACTOSE_FREE) && "Túrós tészta" !in names(Diet.LACTOSE_FREE))
        assertTrue("Sült lazac zöldséggel" in names(Diet.GLUTEN_FREE) && "Bolognai spagetti" !in names(Diet.GLUTEN_FREE))
        sampleWeeks.forEach { (_, list) -> assertTrue(list.all { n -> meals.any { it.name == n } }) }
    }

    @Test fun plentyOfGlutenAndDairyFreeMeals() {
        val both = setOf(Diet.GLUTEN_FREE, Diet.LACTOSE_FREE)
        val ok = meals.filter { allowed(it, both) }.map { it.name }
        assertTrue(ok.size >= 18)
        assertTrue(allowed(meals.single { it.name == "Csicseriborsó-curry" }, both + Diet.VEGETARIAN))
        assertTrue(sampleWeeks.single { it.first.startsWith("Glutén") }.second.all { it in ok })
        assertEquals(meals.size, meals.map { it.name }.toSet().size)
        // A vega jelölés egyezzen a hozzávalókkal, és minden hozzávaló kerüljön valamelyik polcsorba.
        meals.forEach { m -> assertEquals(m.name, m.vegetarian, Diet.VEGETARIAN.allows(m)) }
        meals.flatMap { it.ingredients }.forEach { assertTrue(it.name, guessSection(it.name) != Section.OTHER) }
    }

    @Test fun brandTipsRespectTheDiet() {
        assertTrue(tipFor("Trappista sajt", emptySet())!!.brand!!.startsWith("Mizo"))
        val lactose = tipFor("Trappista sajt", setOf(Diet.LACTOSE_FREE))!!
        assertEquals(null, lactose.brand)
        assertTrue(lactose.type.startsWith("Laktózmentes változatot"))
        assertTrue(tipFor("Spagetti", setOf(Diet.GLUTEN_FREE))!!.brand!!.startsWith("Le Veneziane"))
        assertEquals(null, tipFor("Spagetti", emptySet())!!.brand)
        assertTrue(tipFor("Tejföl", setOf(Diet.LACTOSE_FREE))!!.brand!!.startsWith("Milfina"))
        assertTrue(tipFor("Rizs", setOf(Diet.GLUTEN_FREE))!!.brand!!.startsWith("Riceland"))
        assertEquals(null, tipFor("WC papír", emptySet()))
    }

    @Test fun everyBuiltInIngredientHasNutrition() {
        meals.forEach { m -> assertEquals(m.name, emptyList<String>(), nutrition(m).second) }
        meals.forEach { m -> assertTrue(m.name, nutrition(m).first.kcal in 200.0..1300.0) }
    }

    @Test fun everyMealCanBeAdaptedToEveryDiet() {
        val all = Diet.entries.toSet()
        meals.forEach { m ->
            val a = adapt(m, all)
            all.forEach { assertTrue("${m.name} $it ${a.ingredients.map { i -> i.name }}", it.allows(a)) }
            assertEquals(a.name, emptyList<String>(), nutrition(a).second)
            assertTrue(a.ingredients.none { guessSection(it.name) == Section.OTHER })
            a.ingredients.forEach { i -> assertTrue(alternatives(i.name, all).all { s -> all.all { it.accepts(s.name) } }) }
        }
        assertTrue(alternatives("Tejföl", emptySet()).any { it.name == "Növényi tejföl" })
    }

    @Test fun suggestsFromWhatIsAtHome() {
        val best = ideas(meals, setOf("Paprika", "Paradicsom", "Vöröshagyma", "Tojás", "Zsemle")).first()
        assertEquals("Lecsó", best.meal.name)
        assertTrue(best.missing.isEmpty())
    }

    @Test fun noHalfEggs() = assertEquals("1x Tojás", withQuantity(parseLine("0,5 tojás")!!).line())

    @Test fun ownRecipeScales() {
        val m = ownMeal("Teszt", 4.0, "1 kg krumpli\n2 tojás\nsó")!!
        assertEquals(listOf("2 kg Krumpli", "4x Tojás", "Só"), scale(m, 8, 0).map { it.line() })
    }

    @Test fun readsAiAnswers() {
        val claude = org.json.JSONObject("""{"stop_reason":"end_turn","content":[{"type":"thinking","thinking":""},{"type":"text","text":"2x Tej"}]}""")
        val openai = org.json.JSONObject("""{"status":"completed","output":[{"type":"reasoning"},{"type":"message","content":[{"type":"output_text","text":"2x Tej"}]}]}""")
        assertEquals("2x Tej", claudeText(claude))
        assertEquals("2x Tej", openAiText(openai))
        assertTrue(errorText(401, "{}").startsWith("Hibás"))
    }
}

class PriceTest {
    @Test fun everyIngredientAndItsSubstitutesHaveAPrice() {
        val all = Diet.entries.toSet()
        (meals + meals.map { adapt(it, all) }).forEach { m ->
            scale(m, 2, 2).forEach { assertTrue("${m.name}: ${it.name}", priceOf(it.name, it.qty, it.unit) != null) }
        }
    }

    @Test fun unitsAndRounding() {
        assertEquals(700, priceOf("Tej", 2.0, "l"))
        assertEquals(833, priceOf("Tojás", 10.0, "x")!! + 3)
        assertEquals(1235, priceOf("Csirkemell", 500.0, "g"))
        assertEquals(700, priceOf("Sonka", 1.0, "x"))
        assertEquals("kb. 12 300 Ft", approx(12_345))
    }
}

class BackupTest {
    @Test fun backupRoundTripsAndRejectsOtherFiles() {
        val s = State(items = parseList("2x tej\n500g liszt"), pantry = setOf("Rizs"))
        val back = readBackup(backupText(s))!!
        assertEquals(s.items.map { it.line() }, back.items.map { it.line() })
        assertEquals(s.pantry, back.pantry)
        assertEquals(null, readBackup("{}"))
        assertEquals(null, readBackup("nem json"))
        assertEquals(null, readBackup("""{"app":"zoshop","items":[{"name":1}]}"""))
    }
}

class WishTest {
    @Test fun tickedWishesAndFreeTextAreJoined() {
        assertEquals("", wishText(emptySet(), "  "))
        assertEquals("Olcsó hét, Pénteken hal, leves is", wishText(setOf("Pénteken hal", "Olcsó hét"), " leves is "))
    }
}

class DemoTest {
    @Test fun sampleComesAndGoesWithoutTouchingOwnData() {
        val own = stamp(State(), State(items = listOf(Item("Tej", 1.0, "x", Section.DAIRY, id = 1)), pantry = setOf("Rizs")), 1)
        val loaded = stamp(own, loadDemo(own, 1_000_000_000L), 2)
        assertTrue(loaded.items.size > 5 && loaded.chosen.isNotEmpty() && loaded.trips.size == 1)
        assertEquals(1.0, loaded.items.single { it.name == "Tej" }.qty!!, 0.0)
        val removed = removeDemo(loaded)
        assertEquals(own.items, removed.items)
        assertEquals(own.pantry, removed.pantry)
        assertTrue(removed.chosen.isEmpty() && removed.trips.isEmpty() && removed.demo.isEmpty())
    }
}

class ItemKcalTest {
    @Test fun packagesAndWeights() {
        assertEquals(1200, itemKcal("Tej", 2.0, "l"))
        assertEquals(1200, itemKcal("Tej", 2.0, "x"))
        assertEquals(1250, itemKcal("Darált hús", 500.0, "g"))
        assertEquals(null, itemKcal("WC papír", 1.0, "x"))
        parseList(sampleList).filter { it.name !in listOf("Kávé", "WC papír", "Ásványvíz") }.map(::withQuantity).forEach { assertTrue(it.name, itemKcal(it.name, it.qty, it.unit) != null) }
    }
}

class UpdateTest {
    private val sha = "a".repeat(64)
    private fun json(code: Int, url: String = "https://x/ZoShop.apk") = """{"versionCode":$code,"versionName":"9","apk":"$url","sha256":"$sha"}"""

    @Test fun onlyNewerHttpsReleasesCount() {
        assertEquals(7, parseRelease(json(7), 6)!!.code)
        assertEquals(null, parseRelease(json(6), 6))
        assertEquals(null, parseRelease(json(7, "http://x/ZoShop.apk"), 6))
        assertEquals(null, parseRelease("<html>", 6))
    }
}

class LanguageTest {
    @org.junit.After fun hungarian() { Lang.en = false }

    @Test fun englishInputIsUnderstoodAndShownBack() {
        Lang.en = true
        val milk = parseLine("2x milk [Kids]")!!
        assertEquals("Tej", milk.name)
        assertEquals("Gyerek", milk.tag)
        assertEquals("2 pcs Milk [Kids]", milk.display())
        assertEquals("Gluténmentes spagetti", canonical("Gluten-free spaghetti"))
        assertTrue(!Diet.DAIRY_FREE.accepts("Cheddar cheese") && Diet.DAIRY_FREE.accepts("Plant milk"))
        meals.flatMap { it.ingredients }.forEach { assertTrue(it.name, shown(it.name) != it.name || it.name in listOf("Bulgur", "Tofu", "Mozzarella")) }
        meals.forEach { assertTrue(it.name, shown(it.name) != it.name) }
    }
}

/** A 7.1 átnézésében talált hibák, hogy ne jöjjenek vissza. */
class RegressionTest {
    @org.junit.After fun hungarian() { Lang.en = false }

    private fun item(line: String) = parseLine(line)!!

    @Test fun allergensAreNotCalledFree() {
        listOf("Egg", "Majonéz", "Nokedli").forEach { assertTrue(it, !Diet.EGG_FREE.accepts(item(it).name)) }
        listOf("Feta", "Cheddar", "Gouda", "Mascarpone", "Ricotta", "Camembert").forEach { assertTrue(it, !Diet.DAIRY_FREE.accepts(it)) }
        listOf("Nokedli", "Couscous", "Árpagyöngy", "Búzadara", "Noodles").forEach { assertTrue(it, !Diet.GLUTEN_FREE.accepts(it)) }
        assertEquals("Növényi sajt", substitute(Diet.DAIRY_FREE, "Feta").name)
        assertTrue(Diet.EGG_FREE.accepts("Növényi majonéz"))
    }

    @Test fun unknownIngredientGetsNoLabel() {
        val m = ownMeal("Teszt", 1.0, "1 valami ismeretlen")!!
        assertTrue(Diet.GLUTEN_FREE.allows(m) && !Diet.GLUTEN_FREE.certifies(m))
        // A beépített ételek és mentes változataik minden hozzávalója ismert.
        val all = Diet.entries.toSet()
        (meals + meals.map { adapt(it, all) } + Diet.entries.flatMap { d -> meals.map { adapt(it, setOf(d)) } }).forEach {
            assertEquals(it.name, emptyList<String>(), unknownIngredients(it))
        }
    }

    @Test fun meatAndFishAreNotVegetarian() {
        listOf("Tonhalkonzerv", "Tonhal konzerv", "Ham", "Bacon", "Chicken", "Halászlé kocka").forEach { assertTrue(it, !Diet.VEGETARIAN.accepts(it)) }
        listOf("Tofu", "Növényi kolbász", "Halloumi", "Halva", "Sajt").forEach { assertTrue(it, Diet.VEGETARIAN.accepts(it)) }
    }

    @Test fun oldDeletionsLeaveTheFamilyMessage() {
        val now = 100 * KEEP_DELETED
        val s = State(deleted = mapOf("regi" to now - KEEP_DELETED - 1, "uj" to now - 1))
        assertEquals(setOf("uj"), readFamily(familyMessage(s, now))!!.deleted.keys)
    }

    @Test fun unchangedEditKeepsThePortions() {
        val f = Family(2, 2)
        meals.forEach { m ->
            val text = scale(m, f.adults, f.kids).joinToString("\n") { it.display() }
            assertEquals(m, editedMeal(m, f, text))
        }
        Lang.en = true
        val m = meals.first()
        assertEquals(m, editedMeal(m, f, scale(m, 2, 2).joinToString("\n") { it.display() }))
    }

    @Test fun unitsArePricedSensibly() {
        assertEquals(175, priceOf("Tej", 50.0, "cl"))
        assertEquals(36, priceOf("Fokhagyma", 3.0, "gerezd"))
        assertEquals(null, priceOf("WC papír", 2.0, "tekercs"))
    }

    @Test fun englishStaplesAreSkipped() {
        val names = weekItems(listOf(meals.first { it.name == "Palacsinta" }), 2, 2, "flour, eggs, milk").map { it.name }
        assertEquals(listOf("Lekvár"), names)
    }

    @Test fun numbersInNamesStayNames() {
        assertEquals("7up", item("7up").name)
        assertEquals("100% narancslé", item("100% narancslé").name)
        assertEquals("0,5 kg Kenyér", item("1/2 kg kenyér").line())
        assertEquals("500g Liszt", item("500g liszt").line())
        assertEquals("2x Tej", item("2xtej".replace("x", "x ")).line())
        assertEquals("0,3 kg Hús", merge(emptyList(), listOf(item("0,1 kg hús"), item("0,2 kg hús"))).single().line())
    }

    @Test fun keysMustBeAscii() {
        assertTrue(validKey(" sk-ant-abc123_- "))
        listOf("", "két szó", "árvíz", "a\nb").forEach { assertTrue(it, !validKey(it)) }
    }
}

class ProductTest {
    private val milk = State(items = parseList("2x tej")).withProduct("Tej", Product("Mizo", "ab12.jpg"))

    @Test fun brandTravelsButPhotoStays() {
        val shared = readFamily(familyMessage(milk))!!
        assertEquals(Product("Mizo"), shared.brands["tej"])
        assertEquals(Product("Mizo"), mergeShared(State(), shared).product("Tej"))
        val mine = State().withProduct("Tej", Product("Saját", "cd34.jpg"))
        assertEquals(Product("Saját", "cd34.jpg"), mergeShared(mine, shared).product("tej"))
    }

    @Test fun backupKeepsThePhotoAndRefusesForeignNames() {
        val from = kotlin.io.path.createTempDirectory().toFile()
        val to = kotlin.io.path.createTempDirectory().toFile()
        java.io.File(from, "ab12.jpg").writeBytes(byteArrayOf(1, 2, 3))
        val text = backupText(milk, from)
        restorePhotos(text, to)
        assertEquals(3, java.io.File(to, "ab12.jpg").length().toInt())
        assertEquals(milk.products, readBackup(text)!!.products)
        assertEquals("", safePhotoName("../kosar.json"))
        restorePhotos("""{"photoData":{"../x.jpg":"AQID"}}""", to)
        assertTrue(!java.io.File(to.parentFile, "x.jpg").exists())
    }
}

class OwnRecipeOrderTest {
    @Test fun ownRecipesComeFirstAndChangedBuiltInsStayInPlace() {
        val changed = meals[1].copy(ingredients = meals[1].ingredients.drop(1))
        val state = State(own = listOf(meals[0].copy(name = "Első"), changed, meals[0].copy(name = "Második")))
        assertEquals(listOf("Második", "Első", meals[0].name, meals[1].name), state.allMeals.take(4).map { it.name })
        assertEquals(changed, state.allMeals[3])
        assertEquals(meals.size + 2, state.allMeals.size)
    }
}

class UnitsTest {
    @org.junit.After fun reset() { Units.apply(State()); Lang.en = false }

    private fun imperial() { Lang.en = true; Units.apply(State(imperial = true)) }

    @Test fun typedUsUnitsAreStoredMetric() {
        val items = parseList("2 lb potatoes\n8 oz cheese\n12 fl oz milk\n1 gal water")
        assertEquals(listOf("kg", "g", "ml", "l"), items.map { it.unit })
        assertEquals(listOf(0.907, 227.0, 355.0, 3.785), items.map { it.qty })
        imperial()
        assertEquals(listOf("2 lb", "8 oz", "12 fl oz", "4 qt"), items.map { it.shownQty })
    }

    @Test fun metricItemsAreShownInUsUnitsAndUnchangedOnesKeepTheirAmount() {
        val flour = Item("Liszt", 500.0, "g")
        imperial()
        assertEquals("1.1 lb", flour.shownQty)
        assertEquals(flour, keepQuantity(flour, parseLine(flour.display())!!.copy(section = flour.section)))
        assertEquals("1.6 lb", stepped(flour, 1).shownQty)
        assertEquals("500g Flour", Item("Liszt", 500.0, "g").let { Units.apply(State()); it.display() })
    }

    @Test fun unchangedRecipeSurvivesEditingInUsUnits() {
        imperial()
        val meal = meals.first()
        val text = scale(meal, 2, 2).joinToString("\n") { it.display() }
        assertEquals(meal, editedMeal(meal, Family(), text))
    }

    @Test fun pricesFollowTheCurrencyAndRate() {
        assertEquals("kb. 9 600 Ft", approx(9600))
        Units.apply(State(currency = Currency.EUR, rates = mapOf(Currency.EUR to 400.0)))
        assertEquals("kb. 24,00 €", approx(9600))
        Lang.en = true
        assertEquals("approx. €24.00", approx(9600))
    }

    @Test fun settingsSurviveSaving() {
        val state = State(imperial = true, currency = Currency.GBP, rates = mapOf(Currency.GBP to 440.0))
        val back = readBackup(backupText(state))!!
        assertEquals(state.imperial to state.rates, back.imperial to back.rates)
        assertEquals(Currency.GBP, back.currency)
    }
}

class IconTest {
    @Test fun knownProductsGetTheirOwnIcon() {
        val expected = mapOf(
            "Tej" to "🥛", "Tejföl" to "🥣", "Kenyér" to "🍞", "Banán" to "🍌", "Vöröshagyma" to "🧅", "Fokhagyma" to "🧄",
            "Paradicsom" to "🍅", "Tojás" to "🥚", "Sör" to "🍺", "Só" to "🧂", "Bor" to "🍷", "Ásványvíz" to "💧",
            "Csirkemell" to "🍗", "Zöldborsó" to "🫛", "Trappista sajt" to "🧀",
        )
        expected.forEach { (name, icon) -> assertEquals(name, icon, iconFor(name, guessSection(name))) }
    }

    @Test fun unknownProductsFallBackToTheAisle() {
        assertEquals("🛒", iconFor("Valami", Section.OTHER))
        assertEquals("🥤", iconFor("Izotóniás", Section.DRINKS))
    }
}

class SyncTest {
    private val config = """{"project_info":{"project_id":"csalad-teszt"},"client":[{"client_info":{"mobilesdk_app_id":"1:2:android:3","android_client_info":{"package_name":"app.zoshop"}},"api_key":[{"current_key":"teszt-kulcs"}]}]}"""
    private val cucumber = Item("Uborka", 1.0, "x", uid = "aaaa", updated = 10, id = 1)

    @Test fun inviteCarriesTheProjectAndTheSecret() {
        val link = FamilyLink.fromConfig(config)!!
        assertEquals(link, FamilyLink.fromInvite(link.invite()))
        assertEquals(link, FamilyLink.fromStored(link.stored()))
        assertTrue(FamilyLink.fromConfig(config.replace("app.zoshop", "other.app")) == null)
        assertTrue(FamilyLink.fromInvite("HKS1:nem-kod") == null)
        assertTrue(link.familyId != FamilyLink.fromConfig(config)!!.familyId)
    }

    @Test fun readingAloudSkipsTheBasketAndSaysPieces() {
        Lang.en = false
        val said = speechLines(listOf(Item("Tej", 2.0, "x"), Item("Vaj", 1.0, "x", done = true)))
        assertEquals(listOf("A bevásárlólistán 1 tétel van.", "Tej, 2 darab."), said)
        assertEquals(listOf("A bevásárlólista üres."), speechLines(emptyList()))
    }

    @Test fun brandAndPhotoTravelEncryptedAndTheNewerWins() {
        val key = FamilyLink.fromConfig(config)!!.key
        val old = State()
        val mine = stamp(old, old.withProduct("Tej", Product("Mizo", "abc123.jpg")), 50)
        val (id, change) = outgoingProducts(mine, emptyMap(), key).single()
        assertTrue(id.startsWith("p-") && "tej" !in id)
        val (got, bytes) = readProduct(50, productText(change, byteArrayOf(1, 2, 3)))!!
        assertEquals(change, got)
        assertEquals(3, bytes!!.size)
        assertEquals(mine.products, applyProducts(State(), listOf(got)).products)
        assertTrue(readChange("x", 50, productText(change, null)) == null)
        assertEquals(emptyList<Pair<String, ProductChange>>(), outgoingProducts(mine, mapOf(id to 50L), key))

        // Régi mentés visszaállítása nem törli a család adatait, és siető óra sem akasztja el a módosítást.
        assertEquals(mine.products, stamp(mine, State(), 55).products)
        assertEquals(51, stamp(mine, mine.withProduct("Tej", Product("Pöttyös", "abc123.jpg")), 10).product("Tej")!!.updated)
        assertTrue(State().withProduct("Tej", Product()).products.isEmpty())
        val removed = stamp(mine, mine.withProduct("Tej", Product()), 60)
        val gone = outgoingProducts(removed, mapOf(id to 50L), key).single().second
        assertTrue(gone.product.empty)
        assertTrue(applyProducts(mine, listOf(gone)).product("Tej")!!.empty)
        assertTrue(applyProducts(removed, listOf(got)).product("Tej")!!.empty)
        assertEquals(removed.products, stamp(removed, removed, 70).products)
        assertEquals(mine.products, stamp(mine, mine.withProduct("Tej", Product("Mizo", "abc123.jpg")), 70).products)
        assertTrue(readProduct(1, """{"product":"tej","photo":"../x.jpg","data":"AQID"}""")!!.second == null)
    }

    @Test fun everyBuiltInMealHasInstructionsInBothLanguages() {
        for (en in listOf(false, true)) {
            Lang.en = en
            meals.forEach { assertTrue(it.name, stepsOf(it).lines().size >= 3) }
        }
        Lang.en = false
    }

    @Test fun recipeTravelsWithoutOverwritingAnything() {
        val mine = ownMeal("Nagyi süti", 4.0, "400g liszt\n4 tojás")!!.copy(steps = "Összekeverjük.\nMegsütjük.")
        val got = readRecipe(recipeMessage(mine, Family()))!!
        assertEquals(mine, got)
        assertEquals(got, readRecipe(RECIPE_LINK + recipeCode(mine)))
        assertEquals(listOf(mine), addRecipe(State(), got).own)
        assertEquals(1, addRecipe(addRecipe(State(), got), got).own.size)
        val other = addRecipe(State(), got.copy(name = "Lecsó"))
        assertEquals("Lecsó (2)", other.own.single().name)
        assertTrue(addRecipe(State(), meals.first()).own.isEmpty())
        listOf("", "HKR1:", "HKR1:nem", "szia").forEach { assertTrue(it, readRecipe(it) == null) }
    }

    @Test fun dictationInOneBreathIsSplit() {
        fun said(text: String) = splitDictation(text).mapNotNull { parseLine(it) }.map { it.line() }
        assertEquals(listOf("2 kg Krumpli", "Tej", "10x Tojás"), said("két kiló krumpli tej és tíz tojás"))
        assertEquals(listOf("Tej", "Kenyér", "Vaj", "Sajt"), said("tej kenyér vaj sajt"))
        assertEquals(listOf("500g Darált hús", "1,5 l Tej", "Toast kenyér"), said("500 g darált hús másfél liter tej toast kenyér"))
        assertEquals(listOf("3 doboz Passzírozott paradicsom", "Görög joghurt"), said("három doboz passzírozott paradicsom görög joghurt"))
        assertEquals(listOf("2x Barna kenyér", "Alma"), said("2 darab barna kenyér, alma"))
    }

    @Test fun namedListsAreSeparateAndShared() {
        val main = State(items = parseList("2x tej\nalma").mapIndexed { i, it -> it.copy(id = i + 1L, uid = "m$i", updated = 1) })
        val s = copyList(main, "Hétvége")
        assertEquals(listOf("", "Hétvége"), s.listNames)
        assertEquals(4, s.items.map { it.id }.toSet().size)
        assertEquals(2, s.listItems.size)
        val weekend = addList(s, "Hétvége")
        assertEquals(listOf("4x Tej", "Alma"), loadList(weekend, "", false).listItems.map { it.line() })
        assertEquals(listOf("2x Tej", "Alma"), loadList(weekend, "", true).listItems.map { it.line() })
        assertEquals(listOf(""), deleteList(weekend, "Hétvége").listNames)
        assertEquals(weekend.lists, fromJson(toJson(weekend)).lists)
        // A családtag a tételekkel együtt a lista nevét is megkapja.
        val theirs = mergeShared(State(), readFamily(familyMessage(stamp(main, s, 5), 10))!!)
        assertEquals(listOf("", "Hétvége"), theirs.listNames)
    }

    @Test fun brandAndSizeAreSeparateAndShared() {
        val mine = stamp(State(), State().withProduct("Ásványvíz", Product("Szentkirályi", type = "1,5 l")), 5)
        val p = fromJson(toJson(mine)).product("Ásványvíz")!!
        assertEquals("Szentkirályi" to "1,5 l", p.brand to p.type)
        assertEquals("1,5 l", readProduct(5, productText(ProductChange("asvanyviz", p), null))!!.first.product.type)
    }

    @Test fun unitsCanBeChosen() {
        assertEquals("x", parseLine("2 db tej")!!.unit)
        assertEquals("2 db Tej", parseLine("2x tej")!!.display())
        val flour = parseLine("500 g liszt")!!
        assertEquals("0,5 kg Liszt", withUnit(flour, "kg").line())
        assertEquals("500 l Liszt", withUnit(flour, "l").line())
        unitChoices().forEach { assertEquals(it, parseLine(withUnit(flour, it).display())!!.unit) }
    }

    @Test fun aiAnswerIsReadWithoutMarkup() {
        assertEquals(listOf("Polcok", "tej: hűtő", "1,5 l víz"), spokenLines("## Polcok\n- **tej**: hűtő\n---\n\n* 1,5 l víz").map { it.replace(" :", ":") })
    }

    @Test fun veganNutFreeAndPorkFree() {
        listOf("Csirkemell", "Tej", "Tojás", "Méz", "Zselatin").forEach { assertTrue(it, !Diet.VEGAN.accepts(it)) }
        listOf("Tofu", "Növényi kolbász", "Tojáspótló", "Rizs").forEach { assertTrue(it, Diet.VEGAN.accepts(it)) }
        listOf("Dió", "Földimogyoró", "Mandulatej", "Pesto", "Hazelnuts").forEach { assertTrue(it, !Diet.NUT_FREE.accepts(it)) }
        listOf("Mogyoróhagyma", "Szerecsendió", "Coconut milk", "Nutmeg").forEach { assertTrue(it, Diet.NUT_FREE.accepts(it)) }
        listOf("Sertéshús", "Kolbász", "Darált hús", "Marha-sertés darált", "Bacon", "Ham").forEach { assertTrue(it, !Diet.PORK_FREE.accepts(it)) }
        listOf("Pulykasonka", "Csirkevirsli", "Darált marhahús", "Növényi kolbász", "Graham liszt").forEach { assertTrue(it, Diet.PORK_FREE.accepts(it)) }
        val diets = setOf(Diet.VEGAN, Diet.NUT_FREE, Diet.PORK_FREE)
        (listOf("Dió", "Pesto", "Müzli", "Mandulatej", "Méz", "Zselatin", "Sertéshús", "Darált hús", "Bacon", "Virsli", "Kolbász")).forEach { name ->
            diets.filter { !it.accepts(name) }.forEach { d ->
                val swap = substitute(d, name).name
                assertTrue("$name -> $swap", d.accepts(swap) && isKnownIngredient(swap))
            }
        }
        meals.forEach { m -> assertTrue(m.name, allowed(adapt(m, diets), diets)) }
    }

    @Test fun brandsFromBeforeSyncConvergeWithoutLosingData() {
        val cloud = ProductChange("tej", Product("Mizo"))
        val mine = State(products = mapOf("tej" to Product("Más", "ab12.jpg")))
        // A felhő márkája marad, a hiányzó fotót az enyém pótolja, és ez megy fel.
        val merged = applyProducts(mine, listOf(cloud))
        assertEquals(Product("Mizo", "ab12.jpg", 1), merged.products["tej"])
        assertEquals(merged.products, applyProducts(State(products = mapOf("tej" to Product("Mizo"))), listOf(ProductChange("tej", merged.products["tej"]!!))).products)
        assertEquals(Product("Mizo"), applyProducts(State(products = mapOf("tej" to Product("Más"))), listOf(cloud)).products["tej"])
    }

    @Test fun qrLinkReadsBackAsTheSameInvite() {
        val link = FamilyLink.fromConfig(config)!!
        assertTrue(link.link().startsWith("zoshop://join/HKS1:"))
        assertEquals(link, FamilyLink.fromInvite(link.link()))
        val m = com.google.zxing.qrcode.QRCodeWriter().encode(link.link(), com.google.zxing.BarcodeFormat.QR_CODE, 0, 0)
        val scale = 4
        val pixels = IntArray(m.width * scale * m.height * scale) { if (m.get(it % (m.width * scale) / scale, it / (m.width * scale) / scale)) 0 else 0xFFFFFF }
        val image = com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(com.google.zxing.RGBLuminanceSource(m.width * scale, m.height * scale, pixels)))
        assertEquals(link.link(), com.google.zxing.qrcode.QRCodeReader().decode(image).text)
    }

    @Test fun sealedItemsOpenOnlyWithTheSameKeyAndId() {
        val link = FamilyLink.fromConfig(config)!!
        val sealed = seal(link.key, "aaaa", changeText(Change("aaaa", 10, cucumber)))
        assertTrue("Uborka" !in sealed)
        assertEquals(cucumber.name, readChange("aaaa", 10, unseal(link.key, "aaaa", sealed)!!)!!.item!!.name)
        assertTrue(unseal(link.key, "bbbb", sealed) == null)
        assertTrue(unseal(FamilyLink.fromConfig(config)!!.key, "aaaa", sealed) == null)
    }

    @Test fun whatSomeoneElseBoughtIsTickedWithTheirName() {
        val mine = State(items = listOf(cucumber))
        val bought = cucumber.copy(done = true, by = "Anya", updated = 20, id = 7)
        val after = applyRemote(mine, listOf(Change("aaaa", 20, bought)), 100)
        assertEquals(listOf(bought.copy(id = 1)), after.items)
        assertEquals(emptyList<Change>(), outgoing(after, mapOf("aaaa" to 20L)))
        assertEquals(after, applyRemote(after, listOf(Change("aaaa", 10, cucumber)), 100))
    }

    @Test fun deletionsTravelButNeverBeatALaterChange() {
        val mine = State(items = listOf(cucumber))
        assertEquals(emptyList<Item>(), applyRemote(mine, listOf(Change("aaaa", 20, null)), 100).items)
        assertEquals(mine.items, applyRemote(mine, listOf(Change("aaaa", 5, null)), 100).items)
        val gone = State(deleted = mapOf("aaaa" to 30L))
        assertEquals(emptyList<Item>(), applyRemote(gone, listOf(Change("aaaa", 20, cucumber)), 100).items)
        assertEquals(listOf(Change("aaaa", 30, null)), outgoing(gone, mapOf("aaaa" to 20L)))
    }

    @Test fun twoPhonesAddingTheSameThingEndUpWithOne() {
        val a = cucumber
        val b = cucumber.copy(uid = "bbbb", updated = 12)
        val onA = applyRemote(State(items = listOf(a)), listOf(Change("bbbb", 12, b)), 100)
        val onB = applyRemote(State(items = listOf(b)), listOf(Change("aaaa", 10, a)), 100)
        assertEquals(listOf("aaaa"), onA.items.map { it.uid })
        assertEquals(listOf("aaaa"), onB.items.map { it.uid })
        assertEquals(onA.deleted.keys, onB.deleted.keys)
    }
}
