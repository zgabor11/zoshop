package app.zoshop.model

import kotlin.math.roundToInt

/**
 * Tájékoztató árak forintban. A K jelű sorok a KSH 1.2.1.8 táblájának 2026. novemberi országos átlagai,
 * a B jelűek saját becslések. A vaj, zsemle, spagetti, tojás és gyümölcsjoghurt kilóára a KSH darabárából számolt. Oszlopok: kulcsszó;kg vagy liter ára;egy darab vagy csomag ára;forrás.
 */
private class Price(val key: String, val kg: Int, val piece: Int)

private val prices: List<Price> = """
sertes;1620;1600;K;marha;5870;3000;K;csirkecomb;1060;1100;K;csirkemell;2470;1500;K;pulykamell;3310;2000;K;kolbasz;5760;1500;K;virsli;3190;900;K
tej;350;350;K;tejfol;1240;410;K;trappista;2680;1900;K;gyumolcsjoghurt;1100;151;K;vaj;4000;400;K;liszt;230;230;K;rizs;626;626;K;kenyer;900;900;K
zsemle;1300;70;K;spagetti;1300;590;K;cukor;339;340;K;olaj;853;850;K;sargarepa;510;60;K;voroshagyma;339;40;K;hagyma;339;40;K;kaposzta;376;600;K
paradicsom;1190;120;K;paprika;1060;130;K;uborka;1200;400;K;citrom;1140;100;K;alma;564;100;K;banan;751;120;K;narancs;960;190;K;vorosbab;1500;600;K;bab;1500;750;K;lekvar;2940;1100;K
tojas;1500;83;K;krumpli;412;50;K;burgonya;412;50;K
daralt hus;2600;1300;B;tokehal;4500;2200;B;lazac;9000;3600;B;turo;2400;600;B;joghurt;900;250;B;gorog joghurt;2000;400;B;parmezan;9000;900;B;mozzarella;3200;400;B;sajt;3200;900;B
tejszin;2000;400;B;szalonna;3500;400;B;margarin;1600;400;B;zsemlemorzsa;900;450;B;toast kenyer;1400;700;B;toast;1400;700;B;teszta;1000;500;B;penne;1100;550;B;bulgur;1400;700;B;koles;1400;700;B
passzirozott paradicsom;900;450;B;fokhagyma;3000;120;B;edesburgonya;1200;300;B;brokkoli;1600;600;B;karfiol;900;700;B;cukkini;900;300;B;gomba;1800;900;B;spenot;2000;700;B
kukorica;1300;450;B;zoldborso;1400;600;B;csicseriborso;1800;700;B;lencse;1600;700;B;so;250;200;B;bors;12000;400;B;kave;6000;2000;B;asvanyviz;80;120;B;wc papir;0;1500;B
novenyi tejital;800;800;B;novenyi tejfol;2600;600;B;novenyi sajt;6000;1200;B;novenyi margarin;2400;600;B;novenyi joghurt;2000;350;B;novenyi kolbasz;6000;1500;B;tofu;3600;900;B;tojaspotlo;5000;60;B;szojagranulatum;3000;600;B
lilahagyma;600;60;B;repa;500;60;B;rukkola;5000;500;B;csirkeszarny;1300;130;B;sonka;3500;700;B;tea;8000;900;B;jeges tea;300;450;B;savanyusag;1500;800;B;viz;80;120;B;mosogatoszer;0;900;B;mosogatoszivacs;0;400;B;papirtorlo;0;900;B;papirzsebkendo;0;400;B;sampon;0;1500;B;balzsam;0;1500;B;folia;0;600;B;mosopor;1500;4000;B;nasi;4000;700;B;sutopapir;0;600;B;toalett kacsa;0;900;B
""".trim().split('\n').flatMap { it.split(';').chunked(4) }
    .map { Price(it[0], it[1].toInt(), it[2].toInt()) }
    .sortedByDescending { it.key.length }

/** Becsült ár forintban; null, ha nem tudunk mit mondani. */
fun priceOf(name: String, qty: Double?, unit: String): Int? {
    val n = fold(name)
    val words = " $n "
    // A rövid kulcsszavak csak egész szóként számítanak („so” ne találjon a „sonka” szóra).
    val p = prices.firstOrNull { if (it.key.length <= 3) " ${it.key} " in words else " ${it.key}" in words } ?: return null
    val amount = qty ?: 1.0
    val base = when (unit) {
        "g", "ml" -> p.kg * amount / 1000
        "dkg" -> p.kg * amount / 100
        "dl" -> p.kg * amount / 10
        "cl" -> p.kg * amount / 100
        // Egy fej fokhagyma kb. tíz gerezd; szálra és tekercsre nincs értelmes árunk.
        "gerezd" -> if (p.key == "fokhagyma") p.piece * amount / 10 else return null
        "szál", "tekercs" -> return null
        "kg", "l" -> p.kg * amount
        else -> p.piece * amount
    }
    if (base <= 0) return null
    val free = when {
        "glutenmentes" in n -> 2.5
        "laktozmentes" in n -> 1.3
        else -> 1.0
    }
    return (base * free).roundToInt()
}

/** Kerekített, jelölten becsült összeg: a forintpontosság itt félrevezető lenne. */
fun approx(forint: Int): String {
    if (Units.currency != Currency.HUF) return t("kb. ", "approx. ") + money(forint)
    val rounded = if (forint < 1000) (forint + 5) / 10 * 10 else (forint + 50) / 100 * 100
    return t("kb. ", "approx. ") + "%,d".format(java.util.Locale.US, rounded).replace(',', ' ') + " Ft"
}

/** Több tétel együtt, és hányhoz volt árunk. */
fun totalPrice(items: List<Item>): Pair<Int, Int> {
    val known = items.mapNotNull { priceOf(it.name, it.qty, it.unit) }
    return known.sum() to known.size
}

fun priceNote(): String = t(
    "Az árak tájékoztatók: ahol van, KSH országos átlag (2026. november), a többi saját becslés. A bolti ár eltérhet.",
    "Prices are a rough guide: Hungarian statistics office national averages (November 2026) where available, otherwise our own estimates. Shop prices differ.",
) + if (Units.currency == Currency.HUF) "" else t(" Átváltva: 1 ${Units.currency.symbol} = ${Units.rate} Ft.", " Converted at 1 ${Units.currency.symbol} = ${Units.rate} Ft.")
