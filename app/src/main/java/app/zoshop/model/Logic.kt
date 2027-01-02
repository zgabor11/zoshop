package app.zoshop.model

import java.text.Normalizer
import kotlin.math.ceil

/** A bolt polcsorai, bejárási sorrendben. */
enum class Section(val label: String) {
    PRODUCE("Zöldség, gyümölcs"),
    BAKERY("Pékáru"),
    DAIRY("Tejtermék, hűtött"),
    MEAT("Hús, hal"),
    PANTRY("Tartós élelmiszer"),
    FROZEN("Fagyasztott"),
    DRINKS("Italok"),
    HOUSEHOLD("Háztartás"),
    OTHER("Egyéb"),
}

data class Item(
    val name: String,
    val qty: Double? = null,
    val unit: String = "",
    val section: Section = Section.OTHER,
    val tag: String = "",
    val done: Boolean = false,
    val id: Long = 0,
    /** Telefonok között is azonosítja a tételt; az updated dönti el, melyik változat az újabb. */
    val uid: String = "",
    val updated: Long = 0,
    /** Kipipált tételnél: ki tette a kosárba; addig: ki írta fel. Üres, ha nincs név megadva. */
    val by: String = "",
    /** Melyik bevásárlólistán van; üres az alaplista. */
    val list: String = "",
    /** Rövid megjegyzés a vásárlónak, pl. „az érettebbből”. */
    val note: String = "",
) {
    val qtyText: String
        get() = qty?.let {
            val n = if (it % 1.0 == 0.0) it.toLong().toString() else it.toString().replace('.', ',')
            when (unit) { "x" -> "${n}x"; "g", "ml" -> "$n$unit"; else -> "$n $unit" }
        } ?: ""

    /** Ugyanez a választott nyelven. */
    fun display(): String = listOf(shownQty, shown(name), if (tag.isEmpty()) "" else "[${shown(tag)}]").filter { it.isNotEmpty() }.joinToString(" ")

    /** Egy sor a megosztott listában: mennyiség elöl, jelölés a végén. */
    fun line(): String = listOf(qtyText, name, if (tag.isEmpty()) "" else "[$tag]").filter { it.isNotEmpty() }.joinToString(" ")
}

fun fold(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").trim()

private val keywords: List<Pair<String, Section>> = buildList {
    fun add(s: Section, words: String) = words.split(',').forEach { add(fold(it) to s) }
    add(Section.PRODUCE, "kukorica,alma,banán,körte,narancs,mandarin,citrom,szőlő,eper,málna,áfonya,barack,szilva,dinnye,kivi,avokádó,paradicsom,paprika,uborka,hagyma,fokhagyma,krumpli,burgonya,répa,petrezselyem,zeller,káposzta,karfiol,brokkoli,cukkini,padlizsán,saláta,spenót,gomba,retek,cékla,tök,kapor,bazsalikom,gyümölcs,zöldség")
    add(Section.BAKERY, "kenyér,zsemle,kifli,bagett,kalács,pékáru,pogácsa,croissant,tortilla,pita,toast")
    add(Section.DAIRY, "halloumi,tofu,tojáspótló,tej,tejföl,tejszín,joghurt,kefir,vaj,margarin,sajt,túró,tojás,mozzarella,parmezán,trappista,krémsajt,puding,leveles tészta,friss tészta,élesztő")
    add(Section.MEAT, "hús,csirke,csirkemell,csirkecomb,sertés,marha,pulyka,darált,kolbász,sonka,szalámi,virsli,szalonna,felvágott,hal,lazac,tonhal,tőkehal")
    add(Section.PANTRY, "halva,bulgur,köles,szójagranulátum,liszt,cukor,só,bors,olaj,ecet,rizs,tészta,spagetti,penne,lencse,bab,csicseriborsó,konzerv,tonhalkonzerv,paradicsompüré,sűrített paradicsom,passzírozott paradicsom,pirospaprika,fűszer,méz,lekvár,müzli,zabpehely,kakaó,kávé,tea,csokoládé,csoki,keksz,chips,mustár,ketchup,majonéz,zsemlemorzsa,leveskocka,mák,dió,mogyoró,sütőpor,vaníliás cukor,savanyúság")
    add(Section.FROZEN, "fagyasztott,mirelit,jégkrém,fagyi,pizza,halrudacska,zöldborsó,borsó")
    add(Section.DRINKS, "víz,ásványvíz,üdítő,szörp,gyümölcslé,almalé,narancslé,sör,bor,pezsgő,kóla,ital")
    add(Section.HOUSEHOLD, "wc papír,toalettpapír,papírtörlő,szalvéta,mosószer,öblítő,mosogató,szivacs,szemeteszsák,szappan,tusfürdő,sampon,fogkrém,fogkefe,pelenka,törlőkendő,alufólia,sütőpapír,elem,izzó,tisztító,macskaalom,kutyatáp,macskaeledel")
}.sortedByDescending { it.first.length }

/** A leghosszabb illeszkedő kulcsszó dönt; a rövid szavak (só, tej, bor) csak szó elején számítanak. */
fun guessSection(name: String): Section {
    val n = fold(name)
    val words = n.split(Regex("[^a-z0-9]+"))
    return keywords.firstOrNull { (k, _) ->
        if (k.length <= 2) k in words else if (k.length == 3) words.any { it.startsWith(k) || it.endsWith(k) } else k in n
    }?.second ?: Section.OTHER
}

/** A darab egységesen „x”, hogy a „2 db tej” és a „2x tej” összeadódjon. */
private val unitAliases = mapOf(
    "" to "x", "×" to "x", "db" to "x", "pcs" to "x", "pc" to "x", "csom" to "csomag", "pack" to "csomag", "packs" to "csomag",
    "box" to "doboz", "boxes" to "doboz", "bottle" to "üveg", "bottles" to "üveg",
)

private val tagRegex = Regex("\\[([^\\]]{1,20})\\]")

private val qtyRegex = Regex(
    // A szám után mértékegység vagy szóköz kell, így a „7up” és a „100% narancslé” név marad.
    "^(\\d+/[1-9]\\d*|\\d+(?:[.,]\\d+)?)(?:\\s*(x|×|fl ?oz|lbs|lb|oz|cups|cup|pt|qt|gal|kg|dkg|g|ml|cl|dl|l|db|pcs|pc|packs|pack|boxes|box|bottles|bottle|csomag|csom|doboz|üveg|fej|gerezd|szál|tekercs)(?![\\p{L}])\\s*|\\s+(?!%))(?=\\S)",
    RegexOption.IGNORE_CASE,
)

/** "2x tej [Anya]", "500g darált hús", "- [ ] **Kenyér**" alakú sorból tétel. */
fun parseLine(raw: String, fallback: Section? = null): Item? {
    var s = raw.replace("**", "").replace("`", "").trim()
    s = s.replace(Regex("^(?:[-*•☐☑]\\s*)?(?:\\[[ xX]?\\]\\s*)?"), "").replace(Regex("^\\d{1,2}[.)]\\s+"), "").trim()
    val tag = tagRegex.find(s)?.groupValues?.get(1)?.trim().orEmpty()
        .let { mapOf("Dad" to "Apa", "Mum" to "Anya", "Mom" to "Anya", "Kids" to "Gyerek")[it] ?: it }
    s = tagRegex.replace(s, "").trim()
    var qty: Double? = null
    var unit = ""
    qtyRegex.find(s)?.let { m ->
        val parts = m.groupValues[1].replace(',', '.').split('/')
        qty = if (parts.size == 2) parts[0].toDouble() / parts[1].toDouble() else parts[0].toDouble()
        unit = m.groupValues[2].lowercase().let { unitAliases[it] ?: it }
        imperialUnits[unit.replace(" ", "")]?.let { (metric, factor) ->
            qty = tidy(qty!! * factor, metric)
            unit = metric
        }
        s = s.substring(m.value.length).trim()
    }
    if (s.isEmpty()) return null
    val name = canonical(s.replaceFirstChar { it.uppercase() })
    val guessed = guessSection(name)
    return Item(name, qty, unit, if (guessed == Section.OTHER && fallback != null) fallback else guessed, tag)
}

private fun headerSection(line: String): Section? {
    val t = fold(line.replace("#", "").replace("*", "").trim().removeSuffix(":"))
    val english = mapOf("fruit and vegetables" to Section.PRODUCE, "bakery" to Section.BAKERY, "dairy and chilled" to Section.DAIRY, "meat and fish" to Section.MEAT, "pantry" to Section.PANTRY, "frozen" to Section.FROZEN, "drinks" to Section.DRINKS, "household" to Section.HOUSEHOLD, "other" to Section.OTHER)
    return Section.entries.firstOrNull { fold(it.label) == t }
        ?: english[t]
        ?: mapOf("zoldseg-gyumolcs" to Section.PRODUCE, "tejtermek" to Section.DAIRY, "hus" to Section.MEAT, "kamra" to Section.PANTRY)[t]
}

/** Beillesztett (pl. AI-tól kapott) lista soronként; a polcsor-fejlécekből nem lesz tétel. */
fun parseList(text: String): List<Item> {
    var current: Section? = null
    return text.lines().mapNotNull { line ->
        val t = line.trim()
        if (t.isEmpty()) return@mapNotNull null
        headerSection(t)?.let { current = it; return@mapNotNull null }
        if (t.endsWith(":") || t.startsWith("#")) return@mapNotNull null
        parseLine(t, current)
    }
}

/** Azonos név, egység és jelölés esetén összeadja a mennyiséget a meglévő, még ki nem pipált tétellel. */
fun merge(list: List<Item>, add: List<Item>): List<Item> {
    val out = list.toMutableList()
    var nextId = (out.maxOfOrNull { it.id } ?: 0) + 1
    for (item in add) {
        val i = out.indexOfFirst { !it.done && it.list == item.list && fold(it.name) == fold(item.name) && it.unit == item.unit && it.tag == item.tag }
        if (i < 0) out += item.copy(id = nextId++)
        else if (item.qty != null) out[i] = out[i].copy(qty = Math.round(((out[i].qty ?: 0.0) + item.qty) * 1000) / 1000.0)
    }
    return out
}

/** Mennyiség nélkül beírt termék szokásos kiszerelése; ami nincs itt, az egy darab. */
private val usual: Map<String, Pair<Double, String>> = buildMap {
    fun add(qty: Double, unit: String, names: String) = names.split(',').forEach { put(fold(it), qty to unit) }
    add(1.0, "l", "tej,laktózmentes tej,zabtej,zabital,rizsital,mandulatej,szójatej,növényi tejital,ásványvíz,víz,üdítő,gyümölcslé,almalé,narancslé,olaj,étolaj,napraforgóolaj,olívaolaj,ecet,bor,fehérbor,vörösbor")
    add(1.0, "kg", "liszt,finomliszt,rétesliszt,cukor,kristálycukor,rizs,só,krumpli,burgonya,édesburgonya,hagyma,vöröshagyma,lilahagyma,sárgarépa,répa,alma,körte,banán,narancs,mandarin,paradicsom,paprika,uborka,cukkini,szőlő,barack,szilva,káposzta,csirkemell,csirkecomb,pulykamell,sertéshús,sertéskaraj,sertéscomb,marhahús")
    add(500.0, "g", "darált hús,darált sertés,darált sertéshús,darált marha,darált marhahús,spagetti,penne,tészta,száraztészta,lencse,bab,túró,savanyú káposzta")
    add(300.0, "g", "sajt,trappista,trappista sajt,gomba,csiperkegomba,eper")
    add(200.0, "g", "sonka,szalonna,szalámi,felvágott,kolbász,parmezán,spenót,méz")
    add(250.0, "g", "kávé,vaj,margarin")
    add(20.0, "dkg", "csemegeszalámi")
    add(10.0, "x", "tojás")
    add(1.0, "doboz", "konzerv,tonhalkonzerv,kukorica konzerv,paradicsompüré,sűrített paradicsom,passzírozott paradicsom,tejföl,tejszín,joghurt,kefir")
    add(1.0, "csomag", "wc papír,toalettpapír,papírtörlő,szalvéta,zsebkendő,sütőpapír,szemeteszsák,pelenka,törlőkendő,tortilla,élesztő,sütőpor,vaníliás cukor,keksz,chips,zsemlemorzsa,tea,leveskocka")
    add(1.0, "üveg", "ketchup,majonéz,mustár,lekvár,szörp")
}

fun usualQuantity(name: String): Pair<Double, String> = usual[fold(name)] ?: (1.0 to "x")

/** A régi „1 db” tételek a szokásos egységükre váltanak; a több darabos és a kézzel mértezett marad. */
fun withUsualUnit(i: Item): Item =
    if ((i.unit == "x" || i.unit == "db") && i.qty == 1.0) usualQuantity(i.name).let { (q, u) -> if (u == "x") i else i.copy(qty = q, unit = u) } else i

/** A listán minden tételnek van mennyisége; ha nem írtak, a szokásos kiszerelés. */
fun withQuantity(i: Item): Item = when {
    i.qty == null -> usualQuantity(i.name).let { (q, u) -> i.copy(qty = q, unit = u) }
    // Fél tojást nem lehet venni: a darabos mennyiség felfelé kerekül.
    i.unit == "x" || i.unit == "db" -> i.copy(qty = ceil(i.qty - 1e-9))
    else -> i
}

fun export(items: List<Item>, headers: Boolean): String =
    items.filter { !it.done }.groupBy { it.section }.toSortedMap().entries.joinToString("\n") { (s, list) ->
        (if (headers) "${shown(s.label)}:\n" else "") + list.joinToString("\n") { it.display() }
    }

// ---- Heti menü ----

/** Mennyiség egy felnőtt adagra. */
data class Ingredient(val qty: Double, val unit: String, val name: String)

data class Meal(val name: String, val vegetarian: Boolean, val ingredients: List<Ingredient>, val steps: String = "")

private fun meal(name: String, vegetarian: Boolean, vararg lines: String) = Meal(
    name, vegetarian,
    lines.map { val (q, u, n) = it.split(' ', limit = 3); Ingredient(q.toDouble(), u, n) },
)

val meals = listOf(
    meal("Bolognai spagetti", false, "100 g Spagetti", "120 g Darált hús", "150 g Passzírozott paradicsom", "0.25 x Vöröshagyma", "20 g Trappista sajt"),
    meal("Csirkepaprikás nokedlivel", false, "200 g Csirkecomb", "50 g Tejföl", "0.5 x Vöröshagyma", "100 g Liszt", "0.5 x Tojás"),
    meal("Rántott csirke, krumplipüré", false, "150 g Csirkemell", "250 g Krumpli", "0.5 x Tojás", "30 g Zsemlemorzsa", "50 ml Tej", "15 g Vaj"),
    meal("Gulyásleves", false, "120 g Marhahús", "150 g Krumpli", "80 g Sárgarépa", "0.5 x Vöröshagyma", "0.25 x Paprika"),
    meal("Sült lazac zöldséggel", false, "150 g Lazac", "200 g Brokkoli", "80 g Rizs", "0.25 x Citrom"),
    meal("Lecsó", true, "250 g Paprika", "200 g Paradicsom", "0.5 x Vöröshagyma", "2 x Tojás", "1 x Zsemle"),
    meal("Túrós tészta", true, "100 g Tészta", "125 g Túró", "50 g Tejföl"),
    meal("Rakott krumpli", false, "300 g Krumpli", "1.5 x Tojás", "60 g Kolbász", "100 g Tejföl"),
    meal("Zöldséges rizottó", true, "90 g Rizs", "100 g Cukkini", "80 g Gomba", "20 g Parmezán", "0.25 x Vöröshagyma"),
    meal("Lencsefőzelék", true, "90 g Lencse", "50 g Tejföl", "0.25 x Vöröshagyma", "1 x Tojás"),
    meal("Palacsinta", true, "80 g Liszt", "1 x Tojás", "200 ml Tej", "40 g Lekvár"),
    meal("Paradicsomleves, melegszendvics", true, "200 g Passzírozott paradicsom", "2 x Toast kenyér", "40 g Trappista sajt"),
    meal("Sertéspörkölt galuskával", false, "180 g Sertéshús", "0.5 x Vöröshagyma", "0.25 x Paprika", "100 g Liszt", "0.5 x Tojás"),
    meal("Fasírt krumplipürével", false, "130 g Darált hús", "0.5 x Zsemle", "0.5 x Tojás", "0.25 x Vöröshagyma", "300 g Krumpli", "50 ml Tej", "15 g Vaj"),
    meal("Rakott káposzta", false, "250 g Káposzta", "100 g Darált hús", "30 g Rizs", "80 g Tejföl", "0.25 x Vöröshagyma"),
    meal("Káposztás tészta", true, "110 g Tészta", "200 g Káposzta"),
    meal("Gombapörkölt galuskával", true, "250 g Gomba", "0.5 x Vöröshagyma", "0.25 x Paprika", "100 g Liszt", "0.5 x Tojás"),
    meal("Zöldborsóleves", true, "150 g Zöldborsó", "80 g Sárgarépa", "20 g Vaj", "20 g Liszt"),
    meal("Csirkehúsleves", false, "200 g Csirkecomb", "120 g Sárgarépa", "0.5 x Vöröshagyma", "40 g Tészta"),
    meal("Brokkolikrémleves", true, "200 g Brokkoli", "100 g Krumpli", "0.25 x Vöröshagyma", "50 ml Tejszín"),
    meal("Rántott sajt rizzsel", true, "120 g Trappista sajt", "20 g Liszt", "0.5 x Tojás", "30 g Zsemlemorzsa", "80 g Rizs"),
    meal("Szalonnás-tojásos spagetti", false, "100 g Spagetti", "50 g Szalonna", "1 x Tojás", "20 g Parmezán"),
    meal("Gombás-tejszínes csirke tésztával", false, "130 g Csirkemell", "100 g Gomba", "70 ml Tejszín", "90 g Tészta"),
    meal("Rakott cukkini", false, "250 g Cukkini", "100 g Darált hús", "60 g Tejföl", "30 g Trappista sajt"),
    meal("Bundáskenyér", true, "3 x Toast kenyér", "1.5 x Tojás", "50 ml Tej"),
    meal("Tejberizs", true, "80 g Rizs", "350 ml Tej", "30 g Cukor"),
    meal("Zöldséges omlett", true, "3 x Tojás", "80 g Gomba", "0.5 x Paprika", "30 g Trappista sajt", "1 x Zsemle"),
    meal("Spenótfőzelék tükörtojással", true, "200 g Spenót", "100 ml Tej", "15 g Liszt", "0.25 x Fokhagyma", "2 x Tojás"),
    meal("Tejszínes lazacos tészta", false, "100 g Tészta", "100 g Lazac", "60 ml Tejszín", "0.25 x Citrom"),
    meal("Édesburgonya-krémleves", true, "250 g Édesburgonya", "80 g Sárgarépa", "0.25 x Vöröshagyma"),
    meal("Tejszínes-fokhagymás csirke rizzsel", false, "150 g Csirkemell", "80 ml Tejszín", "0.25 x Fokhagyma", "80 g Rizs"),
    meal("Csirkés zöldséges wok", false, "140 g Csirkemell", "100 g Brokkoli", "80 g Sárgarépa", "0.5 x Paprika", "80 g Rizs"),
    meal("Paradicsomos-mozzarellás tészta", true, "110 g Tészta", "150 g Passzírozott paradicsom", "0.25 x Fokhagyma", "60 g Mozzarella"),
    meal("Almás pite", true, "60 g Liszt", "30 g Vaj", "25 g Cukor", "150 g Alma"),
    meal("Banános palacsinta", true, "1 x Banán", "1 x Tojás", "50 g Liszt", "80 ml Tej"),
    // Glutén- és tejmentes fogások.
    meal("Paprikás krumpli kolbásszal", false, "300 g Krumpli", "70 g Kolbász", "0.5 x Vöröshagyma", "0.25 x Paprika", "0.25 x Paradicsom"),
    meal("Rizses hús", false, "150 g Sertéshús", "80 g Rizs", "0.5 x Vöröshagyma", "0.25 x Paprika", "50 g Zöldborsó"),
    meal("Brassói aprópecsenye", false, "180 g Sertéshús", "300 g Krumpli", "0.5 x Vöröshagyma", "0.25 x Fokhagyma"),
    meal("Sült csirkecomb, tepsis krumpli", false, "250 g Csirkecomb", "300 g Krumpli", "0.25 x Fokhagyma"),
    meal("Babgulyás", false, "100 g Marhahús", "80 g Vörösbab", "100 g Sárgarépa", "100 g Krumpli", "0.5 x Vöröshagyma"),
    meal("Töltött paprika", false, "2 x Paprika", "120 g Darált hús", "30 g Rizs", "200 g Passzírozott paradicsom", "200 g Krumpli"),
    meal("Chili con carne rizzsel", false, "120 g Darált hús", "80 g Vörösbab", "150 g Passzírozott paradicsom", "70 g Rizs", "50 g Kukorica"),
    meal("Csirkés zöldségragu rizzsel", false, "150 g Csirkemell", "100 g Cukkini", "80 g Sárgarépa", "0.25 x Paprika", "80 g Rizs"),
    meal("Pulykapörkölt burgonyával", false, "180 g Pulykamell", "0.5 x Vöröshagyma", "0.25 x Paradicsom", "300 g Krumpli"),
    meal("Tepsis tőkehal zöldséggel", false, "180 g Tőkehal", "150 g Cukkini", "200 g Krumpli", "0.25 x Citrom"),
    meal("Krumplipaprikás", true, "350 g Krumpli", "0.5 x Vöröshagyma", "0.25 x Paprika", "0.25 x Paradicsom"),
    meal("Rizses lecsó tojással", true, "200 g Paprika", "150 g Paradicsom", "0.5 x Vöröshagyma", "60 g Rizs", "1.5 x Tojás"),
    meal("Csicseriborsó-curry", true, "100 g Csicseriborsó", "100 g Spenót", "150 g Passzírozott paradicsom", "0.5 x Vöröshagyma", "80 g Rizs"),
    meal("Vegetáriánus chili", true, "100 g Vörösbab", "150 g Passzírozott paradicsom", "0.5 x Paprika", "60 g Kukorica", "70 g Rizs"),
    meal("Tepsis zöldségek csicseriborsóval", true, "200 g Édesburgonya", "150 g Karfiol", "100 g Sárgarépa", "80 g Csicseriborsó"),
    meal("Lencseragu rizzsel", true, "90 g Lencse", "80 g Sárgarépa", "150 g Passzírozott paradicsom", "0.5 x Vöröshagyma", "70 g Rizs"),
)

/** Egy gyerek 0,6 felnőtt adagnak számít; felfelé kerekítünk a boltban kapható lépésekre. */
fun scale(meal: Meal, adults: Int, kids: Int): List<Item> {
    val portions = adults + 0.6 * kids
    return meal.ingredients.map {
        val raw = it.qty * portions
        val step = when (it.unit) { "g", "ml" -> 50.0; "kg", "l" -> 0.1; else -> 1.0 }
        val qty = if (raw <= 0) null else Math.round(ceil(raw / step - 1e-9) * step * 100) / 100.0
        Item(it.name, qty, if (qty == null) "" else it.unit, guessSection(it.name))
    }
}

private const val DAIRY_WORDS = "tej,sajt,turo,vaj,parmezan,parmesan,joghurt,kefir,mozzarella,trappista,feta,cheddar,gouda,edami,ementali,emmental,mascarpone,ricotta,camembert,brie,gorgonzola,halloumi,provolone,ghee,milk,cheese,butter,yog,cream,whey"

// Hús- és halszavak: a polcsor nem elég, mert pl. a tonhalkonzerv tartós élelmiszer.
private val meatParts = "csirke,sertes,marha,pulyka,kacsa,barany,borju,kolbasz,sonka,szalami,virsli,szalonna,felvagott,teperto,majkrem,pastetom,lazac,tonhal,tokehal,szardinia,harcsa,pisztrang,garnela,kagylo,zselatin,bacon,chicken,beef,pork,turkey,sausage,salmon,shrimp,prawn,anchov,gelatin".split(',')

private val meatWords = "hal,halfile,halrudacska,halaszle,hus,ham,cod,meat,fish,tuna,liba".split(',')

private const val NUT_WORDS = "dio,mogyoro,mandula,pisztacia,kesu,pekan,makadamia,walnut,hazelnut,peanut,almond,cashew,pistachio,pecan,macadamia,nut,marcipan,marzipan,praline,pesto,muzli,muesli,granola,amaretto"

private val porkWords = "sertes,diszno,pork,kolbasz,sonka,szalami,virsli,szalonna,teperto,felvagott,majkrem,pastetom,zselatin,bacon,sausage,salami,tarja,karaj,csulok,oldalas,daralt hus,ground meat,minced meat,gelatin".split(',')

private fun isPork(folded: String): Boolean {
    val plant = listOf("novenyi", "vegan", "plant").any { it in folded }
    if (plant) return false
    if (listOf("sertes", "diszno", "pork").any { it in folded }) return true
    // Más állatból készült felvágott vagy kolbász nem sertés.
    if (listOf("pulyka", "csirke", "marha", "baromfi", "turkey", "chicken", "beef").any { it in folded }) return false
    return porkWords.any { it in folded } || "ham" in folded.split(' ')
}

private fun isMeat(folded: String): Boolean {
    val words = folded.split(Regex("[^a-z0-9]+"))
    return meatParts.any { it in folded } || words.any { it in meatWords || it.endsWith("hus") || it.endsWith("hal") }
}

enum class Diet(val label: String, private val words: String, private val exempt: String) {
    VEGETARIAN("Húsmentes", "", "novenyi,vegan"),
    DAIRY_FREE("Tejmentes", DAIRY_WORDS, "novenyi,plant,vegan"),
    LACTOSE_FREE("Laktózmentes", DAIRY_WORDS, "novenyi,plant,vegan,laktozmentes,lactose-free"),
    EGG_FREE("Tojásmentes", "tojas,egg,majonez,mayo,nokedli,galuska,tarhonya", "potlo,replacer,novenyi,plant,vegan,eggplant"),
    GLUTEN_FREE(
        "Gluténmentes",
        "liszt,teszta,spagetti,penne,zsemle,kenyer,toast,kifli,tortilla,bagett,bulgur,kuszkusz,nokedli,galuska,tarhonya,couscous,arpa,buzadara,buzaliszt,buzakorpa,rozs,zabpehely,griz,kalacs,pogacsa,pita,croissant,keksz,szejtan,seitan," +
            "flour,bread,pasta,spaghetti,wheat,noodle,barley,semolina,oats,biscuit",
        "glutenmentes,gluten-free",
    ),
    VEGAN("Vegán", "", ""),
    NUT_FREE("Dió- és mogyorómentes", NUT_WORDS, "mogyorohagyma,szerecsendio,nutmeg,coconut,butternut,diomentes,nut-free"),
    PORK_FREE("Sertésmentes", "", "");

    /** A hozzávaló neve alapján dönt, ezért allergiánál a címkét így is ellenőrizni kell. */
    fun accepts(name: String): Boolean {
        val n = fold(name)
        if (exempt.split(',').any { it.isNotEmpty() && it in n }) return true
        return when (this) {
            VEGETARIAN -> !isMeat(n) && guessSection(name) != Section.MEAT
            VEGAN -> VEGETARIAN.accepts(name) && DAIRY_FREE.accepts(name) && EGG_FREE.accepts(name) &&
                n.split(' ').none { it == "mez" || it == "mezes" || it == "honey" }
            PORK_FREE -> !isPork(n)
            else -> words.split(',').none { it in n }
        }
    }

    fun allows(meal: Meal): Boolean = meal.ingredients.all { accepts(it.name) }

    /** Címke csak akkor írható ki, ha minden hozzávalót ismerünk: ismeretlennél nem állítunk mentességet. */
    fun certifies(meal: Meal): Boolean = allows(meal) && unknownIngredients(meal).isEmpty()
}

fun unknownIngredients(meal: Meal): List<String> = meal.ingredients.map { it.name }.filterNot(::isKnownIngredient)

fun allowed(meal: Meal, diets: Set<Diet>): Boolean = diets.all { it.allows(meal) }

/** Saját recept: a sorok a megadott adagszámra szólnak, egy felnőtt adagra osztva tároljuk. */
fun ownMeal(name: String, portions: Double, lines: String): Meal? {
    val ingredients = lines.lines().mapNotNull { parseLine(it) }
        .map { Ingredient((it.qty ?: 0.0) / portions.coerceAtLeast(1.0), it.unit, it.name) }
    if (name.isBlank() || ingredients.isEmpty()) return null
    return Meal(name.trim(), ingredients.all { Diet.VEGETARIAN.accepts(it.name) }, ingredients)
}

val sampleWeeks = listOf(
    "Gyors hét" to listOf("Bolognai spagetti", "Lecsó", "Túrós tészta", "Palacsinta"),
    "Magyaros hét" to listOf("Csirkepaprikás nokedlivel", "Gulyásleves", "Rakott krumpli", "Lencsefőzelék"),
    "Glutén- és tejmentes hét" to listOf("Rizses hús", "Sült csirkecomb, tepsis krumpli", "Csicseriborsó-curry", "Chili con carne rizzsel", "Tepsis tőkehal zöldséggel"),
    "Húsmentes hét" to listOf("Zöldséges rizottó", "Lecsó", "Lencsefőzelék", "Paradicsomleves, melegszendvics"),
)

val sampleList = """2x Tej
10x Tojás
500g Darált hús
1x Kenyér
6x Banán [Gyerek]
1 kg Krumpli
2x Joghurt [Anya]
1x Kávé [Apa]
1x WC papír
6x Ásványvíz"""

/** A „mindig van itthon” mező nevei a tárolt (magyar) alakban, angol beírásnál is. */
fun homeNames(atHome: String): List<String> = atHome.split(',').map { canonical(it.trim()) }.filter { it.isNotEmpty() }

/** A kiválasztott ételek hozzávalói, az otthon lévő alapanyagok nélkül. */
fun weekItems(chosen: List<Meal>, adults: Int, kids: Int, atHome: String): List<Item> {
    val home = homeNames(atHome).map(::fold).toSet()
    return merge(emptyList(), chosen.flatMap { scale(it, adults, kids) }.filter { fold(it.name) !in home })
}

data class Family(
    val adults: Int = 2,
    val kids: Int = 2,
    val diet: String = "",
    val atHome: String = "só, bors, olaj, liszt, cukor",
    val diets: Set<Diet> = emptySet(),
)

/** Bepipálható AI-kérések, hogy ne kelljen gépelni. A magyar szöveg a mentett azonosító is. */
val wishOptions = listOf(
    "Gyors, 30 perces ételek" to "Quick meals, 30 minutes",
    "Olcsó hét" to "A budget week",
    "Gyerekbarát ételek" to "Kid-friendly meals",
    "Kevesebb hús" to "Less meat",
    "Sok zöldség" to "Plenty of vegetables",
    "Több fehérje" to "More protein",
    "Magyaros ételek" to "Hungarian dishes",
    "Pénteken hal" to "Fish on Friday",
    "Egytálételek" to "One-pot meals",
    "Két napra főzünk" to "Cook for two days",
    "Hétvégén süti" to "A dessert at the weekend",
    "Iskolai tízórai" to "School snacks",
)

/** A bepipált pontok és a szabad szöveg egy kérésbe fűzve; üres, ha nincs egyik sem. */
fun wishText(chosen: Set<String>, free: String): String =
    (wishOptions.filter { it.first in chosen }.map { t(it.first, it.second) } + listOf(free.trim()).filter { it.isNotEmpty() }).joinToString(", ")

fun aiPrompt(f: Family, chosen: List<String>): String = buildString {
    val notes = f.diets.map { shown(it.label).lowercase() } + listOf(f.diet.trim()).filter { it.isNotEmpty() }
    val sections = Section.entries.joinToString("; ") { shown(it.label) }
    append(t("Készíts heti családi bevásárlólistát ${f.adults} felnőttre és ${f.kids} gyerekre. ", "Create a weekly family grocery list for ${f.adults} adults and ${f.kids} kids. "))
    append(t("Az ételek legyenek egyszerűek", "Keep meals simple"))
    if (notes.isNotEmpty()) append(t(", erre figyelj: ", ", taking care of: ") + notes.joinToString(", "))
    append(". ")
    if (chosen.isNotEmpty()) append(t("Ezek az ételek legyenek benne: ", "Include these meals: ") + chosen.joinToString(", ") { shown(it) } + ". ")
    if (f.atHome.isNotBlank()) append(t("Ezek vannak itthon, hagyd ki: ", "We already have these, skip them: ") + f.atHome.trim() + ". ")
    append(t("Csoportosítsd bolti polcsorok szerint ($sections), a csoport neve külön sorban, kettősponttal. ", "Group by supermarket section ($sections), with the section name on its own line followed by a colon. "))
    append(t("Minden tétel külön sor, a mennyiség elöl (pl. 2x, 500g), a személyes kérés végén [Apa], [Anya] vagy [Gyerek]. ", "One item per line, quantity first (e.g. 2x, 500g), personal requests tagged [Dad], [Mum] or [Kids] at the end. "))
    append(t("Csak a listát add vissza, felsorolásjelek és félkövér szöveg nélkül.", "Output only the list, with no bullet symbols or bold text."))
}
