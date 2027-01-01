package app.zoshop.model

import app.zoshop.data.State
import app.zoshop.data.Trip
import java.util.UUID

/** A bemutató minta jelölői a State.demo-ban: i: tétel, m: étel, p: itthoni alapanyag, t: korábbi vásárlás. */
fun loadDemo(s: State, now: Long): State {
    if (s.demo.isNotEmpty()) return s
    // Meglévő tételhez nem adunk hozzá mennyiséget: a minta csak azt veszi fel, ami még nincs.
    val have = s.listItems.map { fold(it.name) }.toSet()
    var id = s.items.maxOfOrNull { it.id } ?: 0
    val items = parseList(sampleList).filter { fold(it.name) !in have }.map { withQuantity(it).copy(id = ++id, uid = UUID.randomUUID().toString()) }
    val chosen = sampleWeeks.first().second.filter { it !in s.chosen }
    val pantry = listOf("Paprika", "Paradicsom", "Vöröshagyma", "Tojás", "Rizs").filter { it !in s.pantry }
    val trip = Trip(now - 7 * 24 * 3600_000L, listOf("2x Tej", "1x Kenyér", "500g Csirkemell", "1 kg Alma"))
    return s.copy(
        items = s.items + items.map { it.copy(list = s.list) },
        chosen = s.chosen + chosen,
        pantry = s.pantry + pantry,
        trips = s.trips + trip,
        demo = (items.map { "i:${it.uid}" } + chosen.map { "m:$it" } + pantry.map { "p:$it" } + "t:${trip.time}").toSet(),
    )
}

/** Csak azt veszi ki, amit a minta tett be. */
fun removeDemo(s: State): State = s.copy(
    items = s.items.filter { "i:${it.uid}" !in s.demo },
    chosen = s.chosen.filter { "m:$it" !in s.demo }.toSet(),
    pantry = s.pantry.filter { "p:$it" !in s.demo }.toSet(),
    trips = s.trips.filter { "t:${it.time}" !in s.demo },
    demo = emptySet(),
)
