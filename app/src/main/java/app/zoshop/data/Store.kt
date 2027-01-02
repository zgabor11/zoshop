package app.zoshop.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zoshop.model.Currency
import app.zoshop.model.Family
import app.zoshop.model.Item
import app.zoshop.model.Language
import app.zoshop.model.Meal
import app.zoshop.model.REMOVED_NOW
import app.zoshop.model.Section
import app.zoshop.model.fold
import app.zoshop.model.listItems
import app.zoshop.model.meals
import app.zoshop.model.merge
import app.zoshop.model.withQuantity
import app.zoshop.model.withUsualUnit
import app.zoshop.sync.Change
import app.zoshop.sync.ListChange
import app.zoshop.sync.ProductChange
import app.zoshop.sync.applyLists
import app.zoshop.sync.applyProducts
import app.zoshop.sync.applyRemote
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import org.json.JSONObject

/** Egy lezárt bevásárlás. */
data class Trip(val time: Long, val lines: List<String>, val name: String = "")

/** Az app fő színe. A WALLPAPER a telefon háttérképéhez igazodik (Android 12-től). */
enum class Accent(val label: String, val light: Long, val dark: Long) {
    GREEN("Zöld", 0xFF2E7D32, 0xFF86D989),
    BLUE("Kék", 0xFF1565C0, 0xFF9CCAFF),
    PURPLE("Lila", 0xFF6A3FB5, 0xFFD0BCFF),
    ORANGE("Narancs", 0xFFA84300, 0xFFFFB68C),
    PINK("Rózsa", 0xFFB0245F, 0xFFFFB0C9),
    TEAL("Türkiz", 0xFF00696E, 0xFF6FD8DF),
    WALLPAPER("Háttérkép", 0xFF5F6368, 0xFFC4C7CC),
}

enum class Theme(val label: String) { SYSTEM("Rendszer"), LIGHT("Világos"), DARK("Sötét") }

data class State(
    val items: List<Item> = emptyList(),
    val family: Family = Family(),
    val chosen: Set<String> = emptySet(),
    val history: Map<String, Int> = emptyMap(),
    val headers: Boolean = false,
    val theme: Theme = Theme.SYSTEM,
    val language: Language = Language.SYSTEM,
    /** Ezen a telefonon ki vásárol; a közös listán ez látszik a kipipált tételnél. */
    val me: String = "",
    val imperial: Boolean = false,
    val currency: Currency = Currency.HUF,
    /** A kézzel átírt árfolyamok, forintban. */
    val rates: Map<Currency, Double> = emptyMap(),
    val accent: Accent = Accent.GREEN,
    /** Polcsor -> a választott szín sorszáma a palettán. */
    val colors: Map<Section, Int> = emptyMap(),
    val own: List<Meal> = emptyList(),
    /** Termék (ékezet nélküli név) -> kedvelt márka és fotó. */
    val products: Map<String, Product> = emptyMap(),
    val trips: List<Trip> = emptyList(),
    /** A kiválasztott bevásárlólista és a helyben felvett listanevek. */
    val list: String = "",
    val lists: List<String> = emptyList(),
    /** A listanév utolsó változásának ideje a közös listához; negatív, ha törölték. */
    val listMarks: Map<String, Long> = emptyMap(),
    /** A „Mi van itthon?” ablakban bejelölt alapanyagok. */
    val pantry: Set<String> = emptySet(),
    /** Az AI tervezőben bepipált kérések. */
    val wishes: Set<String> = emptySet(),
    /** A bemutató minta elemei, hogy egy gombbal kivehetők legyenek. */
    val demo: Set<String> = emptySet(),
    /** Törölt tételek (uid -> mikor), hogy a családi összefésülés ne hozza vissza őket. */
    val deleted: Map<String, Long> = emptyMap(),
) {
    /** Elöl a saját receptek (a legújabb legfelül); az átírt beépített étel a helyén marad. */
    val allMeals: List<Meal>
        get() {
            val changed = own.associateBy { it.name }
            val builtIn = meals.map { it.name }.toSet()
            return own.filter { it.name !in builtIn }.asReversed() + meals.map { changed[it.name] ?: it }
        }
}

/** Ennyi ideig őrizzük a törlések feljegyzését, különben a családi üzenet korlátlanul nőne. */
const val KEEP_DELETED = 30L * 24 * 3600_000

fun recent(deleted: Map<String, Long>, now: Long) = deleted.filterValues { it > now - KEEP_DELETED }

/** Új vagy módosult tétel időbélyeget kap, az eltűnt tételről feljegyzés marad. */
fun stamp(old: State, new: State, now: Long): State {
    val before = old.items.associateBy { it.uid }
    val items = new.items.map {
        when {
            it.uid.isEmpty() -> it.copy(uid = UUID.randomUUID().toString().replace("-", "").take(16), updated = now, by = it.by.ifEmpty { new.me.trim() })
            before[it.uid] != it -> it.copy(updated = now)
            else -> it
        }
    }
    val left = items.map { it.uid }.toSet()
    val gone = old.items.filter { it.uid !in left }.associate { it.uid to now }
    // A márka és a fotó is időbélyeget kap; a törölt adat üres bejegyzésként marad, hogy a törlés is átmenjen.
    val products = (old.products.keys + new.products.keys).associateWith { name ->
        val was = old.products[name]
        // A hiányzó bejegyzés (pl. régi mentés visszaállítása) nem törlés; törölni csak kiürítve lehet.
        val p = new.products[name] ?: was!!
        // Változatlan adatnál a régi időbélyeg marad, akkor is, ha a szerkesztő új példányt adott vissza.
        if (was != null && was.brand == p.brand && was.type == p.type && was.photo == p.photo) was else p.copy(updated = maxOf(now, (was?.updated ?: 0) + 1))
    }
    val marks = new.listMarks.mapValues { if (it.value == REMOVED_NOW) -now else it.value } + (new.lists - old.lists.toSet()).associateWith { now } + (old.lists - new.lists.toSet()).associateWith { -now }
    return new.copy(items = items, deleted = recent(new.deleted + gone, now), products = products, listMarks = marks)
}

/** A bevásárlólistára most érkezett tételek: ami eddig semmilyen formában nem volt rajta. */
fun arrivals(old: State, new: State): Set<String> {
    val known = old.items.map { it.uid }.toSet()
    // Ha ketten vették fel ugyanazt, az azonosító cserélődik, de a tétel nem új.
    val names = old.items.filter { it.list.isEmpty() && !it.done }.map { fold(it.name) }.toSet()
    return new.items.filter { it.list.isEmpty() && !it.done && it.uid !in known && fold(it.name) !in names }.map { it.uid }.toSet()
}

/** Az egész állapot egy JSON fájl a telefonon; nincs szerver, nincs fiók. */
class Store(context: Context) {
    private val file = File(context.filesDir, "kosar.json")
    var onSaved: () -> Unit = {}
    var state by mutableStateOf(load())
        private set

    /** A családtól most érkezett, még nem nyugtázott tételek azonosítói. */
    var incoming by mutableStateOf(emptySet<String>())
        private set

    fun seenIncoming() { incoming = emptySet() }

    init {
        // Egyszer: a korábban mindenre ráírt „1 db” helyett a termék szokásos egysége.
        val done = File(context.filesDir, "egysegek-1")
        if (!done.exists()) {
            // Időbélyeg nélkül mentünk: a frissítés nem írhatja felül, amit közben a családban módosítottak.
            if (state.items.isNotEmpty()) {
                state = state.copy(items = state.items.map(::withUsualUnit))
                save(state)
            }
            done.createNewFile()
        }
    }

    // A widget háttérszálról ír: a módosítás és a mentés egyben történjen.
    @Synchronized
    fun update(change: (State) -> State) {
        state = stamp(state, change(state), System.currentTimeMillis())
        save(state)
    }

    /** Alapból a Bevásárlólistára; mentett listába csak az ott beírt tétel kerül. */
    fun add(added: List<Item>, into: String = "") {
        if (added.isEmpty()) return
        val items = added.map(::withQuantity)
        update { s ->
            val history = s.history.toMutableMap()
            items.forEach { history[it.name] = (history[it.name] ?: 0) + 1 }
            s.copy(items = merge(s.items, items.map { it.copy(list = into) }), history = history, list = into)
        }
    }

    fun toggle(id: Long) = update { s -> s.copy(items = s.items.map { if (it.id == id && it.list.isEmpty()) it.copy(done = !it.done, by = if (it.done) "" else s.me.trim()) else it }) }

    /** A közös listáról érkező változások: időbélyeg nélkül, hogy ne menjenek vissza. */
    @Synchronized
    fun receive(changes: List<Change>, products: List<ProductChange> = emptyList(), lists: List<ListChange> = emptyList()) {
        val next = applyLists(applyProducts(applyRemote(state, changes, System.currentTimeMillis()), products), lists)
        if (next == state) return
        incoming = incoming + arrivals(state, next)
        state = next
        save(state)
    }

    /** A kosárba tett tételek lekerülnek a listáról, és bekerülnek a korábbi vásárlások közé. */
    fun delete(id: Long) = update { s -> s.copy(items = s.items.filter { it.id != id }) }

    /** Törlés vagy lezárás visszavonása: a tételek és a korábbi vásárlások az előző állapotra állnak. */
    fun restore(before: State) = update { now ->
        // Csak az eltűnt tételek jönnek vissza; a közben felvettek és kipipáltak maradnak.
        val present = now.items.map { it.uid }.toSet()
        val items = now.items.toMutableList()
        var nextId = ((now.items + before.items).maxOfOrNull { it.id } ?: 0) + 1
        before.items.forEachIndexed { i, old ->
            if (old.uid !in present) items.add(minOf(i, items.size), if (items.any { it.id == old.id }) old.copy(id = nextId++) else old)
        }
        now.copy(items = items, trips = before.trips, deleted = now.deleted - before.items.map { it.uid }.toSet())
    }

    fun finishTrip() {
        val done = state.listItems.filter { it.done }
        if (done.isEmpty()) return
        update { s ->
            s.copy(items = s.items.filter { !it.done || it.list != s.list }, trips = (listOf(Trip(System.currentTimeMillis(), done.map { it.line() })) + s.trips).take(30))
        }
    }

    @Synchronized
    fun mergeFamily(other: Shared) {
        state = mergeShared(state, other)
        save(state)
    }

    /** A leggyakrabban vett, most nem a listán lévő dolgok. */
    fun suggestions(typed: String): List<String> {
        val onList = state.listItems.filter { !it.done }.map { fold(it.name) }.toSet()
        val q = fold(typed)
        return state.history.entries.sortedByDescending { it.value }.map { it.key }
            .filter { fold(it) !in onList && fold(it).contains(q) }.take(8)
    }

    private fun save(s: State) {
        // Előbb ideiglenes fájlba írunk, aztán egy lépésben cserélünk, így félbeszakadt mentés nem ront el semmit.
        val tmp = File(file.path + ".tmp")
        tmp.writeText(toJson(s).toString())
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        onSaved()
    }

    private fun load(): State {
        if (!file.exists()) return State()
        return try {
            fromJson(JSONObject(file.readText())).let { s -> s.copy(items = s.items.map(::withQuantity)) }
        } catch (e: Exception) {
            // Sérült fájlt félreteszünk, hogy ne vesszen el nyomtalanul.
            file.renameTo(File(file.path + ".hibas"))
            State()
        }
    }
}
