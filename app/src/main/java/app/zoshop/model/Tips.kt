package app.zoshop.model

/** type: mit érdemes keresni (általános konyhai tanács). brand: csak ahol van közzétett Nébih-teszteredmény, évszámmal. */
data class Tip(val type: String, val brand: String? = null, val warning: String? = null)

private class Rule(val words: String, val hu: String, val en: String, val brand: String? = null) {
    val type get() = t(hu, en)
}

private val rules = listOf(
    Rule("spagetti,penne", "Durumbúzából készült; gluténmentesből kukorica- vagy rizsalapú.", "Made from durum wheat; gluten-free ones from corn or rice."),
    Rule("teszta", "Durum vagy tojásos, attól függően, mihez kell.", "Durum or egg pasta, depending on the dish."),
    Rule("trappista", "Tömbben olcsóbb és tovább eláll, mint szeletelve.", "A block is cheaper and keeps longer than slices.", "Mizo trappista, 6 hetes érlelésű (Nébih-teszt, 2017)"),
    Rule("tejfol", "Főzéshez a 20%-os kevésbé csapódik ki.", "20% fat curdles less in cooking."),
    Rule("tej", "Tartós 2,8%-os a kamrába, friss a hűtőbe.", "Long-life 2.8% for the cupboard, fresh for the fridge."),
    Rule("turo", "Félzsíros, rögös.", "Half-fat, curd-style."),
    Rule("tojas", "M vagy L méret; a kódban a 0 a bio, az 1 a szabadtartásos.", "Size M or L; code 0 is organic, 1 is free range."),
    Rule("vaj", "82%-os; a „margarinos” keverék nem vaj.", "82% fat; blends with margarine are not butter."),
    Rule("daralt hus", "Sertés vagy vegyes, frissen darálva, még aznap felhasználva.", "Pork or mixed, freshly minced, used the same day."),
    Rule("csirkemell", "Friss, hűtött; a fagyasztottnál nézd a hozzáadott vizet.", "Fresh, chilled; check added water if frozen."),
    Rule("virsli", "Magas hústartalmú; nézd meg az összetevőket.", "High meat content; read the ingredients.", "Pick mangalica virsli (Nébih-teszt, 2016)"),
    Rule("kolbasz", "Magas hústartalmú, rövid összetevőlistájú.", "High meat content, short ingredient list."),
    Rule("passzirozott paradicsom", "Csak paradicsom (és só) legyen az összetevők között.", "Only tomatoes (and salt) in the ingredients."),
    Rule("rizs", "Köretnek hosszúszemű „A” minőség, rizottóhoz kerekszemű vagy arborio.", "Long grain “A” as a side, round or arborio for risotto.", "Riceland hosszúszemű „A” (Nébih-teszt, 2014)"),
    Rule("krumpli,burgonya", "B típus sütni-főzni, C püréhez, A salátához.", "Type B to roast or boil, C to mash, A for salad."),
    Rule("liszt", "BL 55 süteményhez, rétesliszt nokedlihez és gyúrt tésztához.", "BL 55 for baking, strudel flour for dumplings."),
    Rule("kenyer", "Kovászos, rövid összetevőlistával.", "Sourdough with a short ingredient list."),
    Rule("joghurt", "Natúr, hozzáadott cukor nélkül.", "Plain, no added sugar."),
)

private fun brandText(brand: String?) = if (brand == null || !Lang.en) brand else brand
    .replace("trappista, 6 hetes érlelésű", "Trappista, aged 6 weeks").replace("virsli", "frankfurters").replace("hosszúszemű „A”", "long grain")
    .replace("laktózmentes tejföl", "lactose-free sour cream").replace("gluténmentes spagetti", "gluten-free spaghetti").replace("Nébih-teszt", "Hungarian food authority test")

private val lactoseFreeBrands = mapOf("tejfol" to "Milfina laktózmentes tejföl (Nébih-teszt, 2018)")

private val glutenFreeBrands = mapOf(
    "spagetti" to "Le Veneziane gluténmentes spagetti (Nébih-teszt, 2018)",
)

/** Étrend mellett csak arra ajánlunk márkát, amelyet az adott mentes változatban teszteltek. */
fun tipFor(name: String, diets: Set<Diet>): Tip? {
    val n = fold(name)
    fun has(word: String) = if (word.length <= 3) n.split(' ').any { it.startsWith(word) || it.endsWith(word) } else word in n
    val rule = if ("novenyi" in n) null else rules.firstOrNull { r -> r.words.split(',').any(::has) }
    // needs: a tétel még nem felel meg; marked: már a mentes nevét viseli.
    val needs = diets.filter { it != Diet.VEGETARIAN && !it.accepts(name) }
    val marked = listOf(Diet.LACTOSE_FREE to "laktozmentes", Diet.GLUTEN_FREE to "glutenmentes").filter { it.second in n }.map { it.first }
    if (needs.isEmpty() && marked.size == 1) {
        val brands = if (marked[0] == Diet.LACTOSE_FREE) lactoseFreeBrands else glutenFreeBrands
        return Tip(rule?.type ?: t("Nézd meg a címkén a mentes jelölést.", "Check the free-from claim on the label."), brandText(brands.entries.firstOrNull { has(it.key) }?.value))
    }
    if (needs.isEmpty()) return rule?.let { Tip(it.type, brandText(it.brand)) }
    val brand = needs.singleOrNull()?.takeIf { it == Diet.LACTOSE_FREE || it == Diet.GLUTEN_FREE }?.let { d ->
        val brands = if (d == Diet.LACTOSE_FREE) lactoseFreeBrands else glutenFreeBrands
        brands.entries.firstOrNull { has(it.key) }?.value
    }
    val kinds = needs.joinToString(t(" és ", " and ")) { shown(it.label).lowercase() }
    val warning = t("${kinds.replaceFirstChar { it.uppercase() }} változatot vegyél", "Buy the $kinds version")
    return Tip(listOfNotNull("$warning.", rule?.type).joinToString(" "), brandText(brand), warning)
}
