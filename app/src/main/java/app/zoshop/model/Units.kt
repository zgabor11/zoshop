package app.zoshop.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zoshop.data.State
import kotlin.math.roundToInt

/** A pénznem; a [rate] az alapértelmezett árfolyam forintban (MNB, 2026-12-30), a beállításokban átírható. */
enum class Currency(val symbol: String, val rate: Double) {
    HUF("Ft", 1.0), EUR("€", 363.62), USD("$", 342.75), GBP("£", 435.50)
}

/** A megjelenítés beállításai; az adatok mindig metrikusan és forintban tárolódnak. */
object Units {
    var imperial by mutableStateOf(false)
    var currency by mutableStateOf(Currency.HUF)
    var rate by mutableStateOf(1.0)

    fun apply(s: State) {
        imperial = s.imperial
        currency = s.currency
        rate = s.rate(s.currency)
    }
}

fun State.rate(c: Currency): Double = if (c == Currency.HUF) 1.0 else rates[c] ?: c.rate

private const val LB = 453.59237

private const val OZ = 28.349523

private const val FL_OZ = 29.57353

private const val QT = 946.352946

/** Beírt angolszász mértékegység -> (tárolt egység, szorzó). */
val imperialUnits: Map<String, Pair<String, Double>> = mapOf(
    "lb" to ("kg" to LB / 1000), "lbs" to ("kg" to LB / 1000), "oz" to ("g" to OZ),
    "floz" to ("ml" to FL_OZ), "cup" to ("ml" to 236.588), "cups" to ("ml" to 236.588), "pt" to ("ml" to 473.176),
    "qt" to ("l" to QT / 1000), "gal" to ("l" to 3.785412),
)

/** Egész gramm és milliliter; kilónál és liternél három tizedes. */
fun tidy(qty: Double, unit: String): Double = when (unit) {
    "g", "ml" -> qty.roundToInt().toDouble()
    else -> Math.round(qty * 1000) / 1000.0
}

/** Mennyi alapegység (g vagy ml) van egy tárolt egységben; a darabos egységeknél nincs átváltás. */
private fun base(unit: String): Pair<Double, Boolean>? = when (unit) {
    "g" -> 1.0 to true
    "dkg" -> 10.0 to true
    "kg" -> 1000.0 to true
    "ml" -> 1.0 to false
    "cl" -> 10.0 to false
    "dl" -> 100.0 to false
    "l" -> 1000.0 to false
    else -> null
}

/** Angolszász nézet: (érték, egység, egy egység alapegységben, léptetés). */
private data class Imperial(val value: Double, val unit: String, val size: Double, val step: Double)

private fun imperialView(qty: Double, unit: String): Imperial? {
    val (factor, weight) = base(unit) ?: return null
    val amount = qty * factor
    return when {
        weight && amount >= LB - 0.6 -> Imperial(amount / LB, "lb", LB, 0.5)
        weight -> Imperial(amount / OZ, "oz", OZ, 1.0)
        unit == "l" -> Imperial(amount / QT, "qt", QT, 1.0)
        else -> Imperial(amount / FL_OZ, "fl oz", FL_OZ, 1.0)
    }
}

/** A kiírt mennyiség a választott mértékrendszerben. */
val Item.shownQty: String
    get() {
        val v = if (Units.imperial) qty?.let { imperialView(it, unit) } else null
        if (v == null) {
            val number = qtyText.removeSuffix("x").substringBefore(' ')
            return when {
                qty == null -> ""
                unit == "x" || unit == "db" -> "$number ${t("db", "pcs")}"
                Lang.en && unit == "csomag" -> "$number pack"
                Lang.en && unit == "doboz" -> "$number box"
                Lang.en && unit == "üveg" -> "$number bottle"
                else -> qtyText
            }
        }
        val digits = if (v.unit == "lb" || v.unit == "qt") 100.0 else 10.0
        val rounded = Math.round(v.value * digits) / digits
        val n = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
        return "${if (Lang.en) n else n.replace('.', ',')} ${v.unit}"
    }

/** A szerkesztő − és + gombja: a látott egységben lép, a tárolt egységben ad vissza. */
fun stepped(item: Item, direction: Int): Item {
    val unit = item.unit.ifEmpty { "x" }
    val qty = item.qty ?: 0.0
    val v = if (Units.imperial) imperialView(qty, unit) else null
    if (v != null) {
        val value = (v.value + direction * v.step).coerceAtLeast(v.step)
        return item.copy(qty = tidy(value * v.size / base(unit)!!.first, unit), unit = unit)
    }
    val size = when (unit) { "g", "ml" -> 100.0; "kg", "l" -> 0.5; else -> 1.0 }
    return item.copy(qty = (qty + direction * size).coerceAtLeast(size), unit = unit)
}

/** A szerkesztőben választható egységek. */
fun unitChoices(): List<String> = if (Units.imperial) listOf("x", "lb", "oz", "fl oz", "qt", "csomag", "doboz", "üveg")
else listOf("x", "kg", "dkg", "g", "l", "dl", "ml", "csomag", "doboz", "üveg")

fun unitLabel(unit: String): String = when (unit) {
    "x" -> t("db", "pcs")
    "csomag" -> t("csomag", "pack")
    "doboz" -> t("doboz", "box")
    "üveg" -> t("üveg", "bottle")
    else -> unit
}

private val sizes = mapOf("g" to 1.0, "dkg" to 10.0, "kg" to 1000.0, "ml" to 1.0, "cl" to 10.0, "dl" to 100.0, "l" to 1000.0)

private val weights = setOf("g", "dkg", "kg")

/** Másik egység: tömegen és űrtartalmon belül átszámol (500 g = 0,5 kg), különben a szám marad. */
fun withUnit(item: Item, unit: String): Item {
    val qty = item.qty ?: 1.0
    val from = sizes[item.unit]
    val to = sizes[unit]
    val convert = from != null && to != null && (item.unit in weights) == (unit in weights)
    return item.copy(qty = if (convert) Math.round(qty * from!! / to!! * 1000) / 1000.0 else qty, unit = unit)
}

/** Ha a kiírt mennyiség nem változott, az eredeti marad: az átváltás kerekítése ne módosítsa. */
fun keepQuantity(old: Item, new: Item): Item = if (new.shownQty == old.shownQty) new.copy(qty = old.qty, unit = old.unit) else new

/** Forintból a választott pénznem, két tizedesre. */
fun money(forint: Int): String {
    val value = "%.2f".format(java.util.Locale.US, forint / Units.rate)
    return if (Lang.en) "${Units.currency.symbol}$value" else "${value.replace('.', ',')} ${Units.currency.symbol}"
}
