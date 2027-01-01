package app.zoshop.model

// ---- Egyben bediktált lista szétbontása: „két kiló krumpli tej és tíz tojás” három tétel. ----

private val numberWords = mapOf(
    "egy" to "1", "két" to "2", "kettő" to "2", "három" to "3", "négy" to "4", "öt" to "5", "hat" to "6", "hét" to "7",
    "nyolc" to "8", "kilenc" to "9", "tíz" to "10", "tizenkét" to "12", "húsz" to "20", "harminc" to "30", "ötven" to "50",
    "száz" to "100", "kétszáz" to "200", "háromszáz" to "300", "ötszáz" to "500", "fél" to "0,5", "másfél" to "1,5",
    "one" to "1", "two" to "2", "three" to "3", "four" to "4", "five" to "5", "six" to "6", "seven" to "7", "eight" to "8",
    "nine" to "9", "ten" to "10", "twelve" to "12", "twenty" to "20", "half" to "0,5",
)

private val unitWords = mapOf(
    "kiló" to "kg", "kilo" to "kg", "kilos" to "kg", "kilogramm" to "kg", "kg" to "kg",
    "deka" to "dkg", "dekagramm" to "dkg", "dkg" to "dkg", "gramm" to "g", "gram" to "g", "grams" to "g", "g" to "g",
    "liter" to "l", "litre" to "l", "liters" to "l", "litres" to "l", "l" to "l", "deci" to "dl", "deciliter" to "dl", "dl" to "dl",
    "milliliter" to "ml", "ml" to "ml", "darab" to "db", "db" to "db", "piece" to "db", "pieces" to "db",
    "csomag" to "csomag", "pack" to "csomag", "packs" to "csomag", "doboz" to "doboz", "box" to "doboz", "boxes" to "doboz",
    "üveg" to "üveg", "bottle" to "üveg", "bottles" to "üveg", "fej" to "fej", "gerezd" to "gerezd", "szál" to "szál", "tekercs" to "tekercs",
)

/** Jelzők: ezek a következő szóval együtt egy termék. */
private val modifiers = setOf("darált", "passzírozott", "sűrített", "fagyasztott", "mirelit", "friss", "toast", "trappista", "leveles", "görög", "vaníliás", "wc")

/** Utótagok: az előző termékhez tartoznak. */
private val suffixes = setOf("szósz", "püré", "lé", "konzerv", "krém", "leves", "por", "juice", "sauce")

private val filler = setOf("és", "meg", "valamint", "illetve", "még", "and", "plus")

private fun isProduct(word: String) =
    word !in modifiers && guessSection(canonical(word.replaceFirstChar { it.uppercase() })) != Section.OTHER

/** A diktált szövegből tételsorok; a mennyiség és az egység a saját tételéhez kerül. */
fun splitDictation(text: String): List<String> = text.split(Regex("[,;]\\s+|\\n|\\.\\s+")).flatMap { part ->
    val out = mutableListOf<String>()
    var qty = ""
    var unit = ""
    val name = mutableListOf<String>()
    var complete = false // a névben már van ismert termék
    fun flush() {
        if (name.isNotEmpty()) {
            out += listOf(qty, unit, name.joinToString(" ")).filter { it.isNotEmpty() }.joinToString(" ")
            qty = ""
            unit = ""
        }
        name.clear()
        complete = false
    }
    val words = part.trim().trimEnd('.', '!').split(Regex("\\s+")).filter { it.isNotEmpty() }
    var i = 0
    while (i < words.size) {
        val w = words[i]
        val lower = w.lowercase()
        val number = numberWords[lower] ?: w.takeIf { it.matches(Regex("\\d+([.,]\\d+)?")) }
        val glued = Regex("^(\\d+(?:[.,]\\d+)?)\\s*(\\p{L}+)$").find(lower)?.takeIf { it.groupValues[2] in unitWords }
        val known = words.getOrNull(i + 1)?.let { next -> "$w $next".takeIf { canonical(it.replaceFirstChar(Char::uppercase)) != it.replaceFirstChar(Char::uppercase) } }
        when {
            lower in filler -> flush()
            number != null -> { flush(); qty = number }
            glued != null -> { flush(); qty = glued.groupValues[1]; unit = unitWords.getValue(glued.groupValues[2]) }
            name.isEmpty() && qty.isNotEmpty() && unit.isEmpty() && lower in unitWords -> unit = unitWords.getValue(lower)
            // „tej két liter” helyett mindig mennyiség–egység–név a sorrend; az egyedül álló „liter” egy darabot jelent.
            name.isEmpty() && qty.isEmpty() && lower in unitWords -> { qty = "1"; unit = unitWords.getValue(lower) }
            lower in suffixes && name.isNotEmpty() -> name += w
            // Ismert kétszavas termék (pl. angol „toilet paper”).
            known != null -> { if (complete) flush(); name += known; complete = true; i++ }
            else -> {
                if (complete) flush()
                name += w
                complete = isProduct(lower)
            }
        }
        i++
    }
    flush()
    out
}
