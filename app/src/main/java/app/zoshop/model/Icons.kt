package app.zoshop.model

/**
 * Alapkép egy termékhez, amíg nincs saját fotó: a telefon saját emojija, márka nélkül.
 * A kulcsszavak ékezet nélküliek; a sorrend számít, a szűkebb szó előrébb áll.
 */
private val icons: List<Pair<String, String>> = listOf(
    "tejfol" to "🥣", "tejszin" to "🥛", "joghurt" to "🥣", "kefir" to "🥛", "turo" to "🧀", "sajt" to "🧀",
    "mozzarella" to "🧀", "parmezan" to "🧀", "tojaspotlo" to "🥚", "tojas" to "🥚", "vaj" to "🧈", "margarin" to "🧈",
    "tejital" to "🥛", "gyumolcsle" to "🧃", "almale" to "🧃", "narancsle" to "🧃", "udito" to "🥤", "kola" to "🥤",
    "asvanyviz" to "💧", "viz" to "💧", "sor" to "🍺", "pezsgo" to "🍾", "bor" to "🍷", "kave" to "☕", "tea" to "🍵",
    "banan" to "🍌", "alma" to "🍎", "korte" to "🍐", "narancs" to "🍊", "mandarin" to "🍊", "citrom" to "🍋",
    "szolo" to "🍇", "eper" to "🍓", "dinnye" to "🍉", "kivi" to "🥝", "barack" to "🍑", "avokado" to "🥑",
    "pirospaprika" to "🧂", "paradicsompure" to "🥫", "passzirozott" to "🥫", "surtett" to "🥫", "paradicsom" to "🍅",
    "paprika" to "🫑", "uborka" to "🥒", "cukkini" to "🥒", "fokhagyma" to "🧄", "hagyma" to "🧅",
    "edesburgonya" to "🍠", "krumpli" to "🥔", "burgonya" to "🥔", "repa" to "🥕", "brokkoli" to "🥦", "karfiol" to "🥦",
    "salata" to "🥬", "spenot" to "🥬", "kaposzta" to "🥬", "gomba" to "🍄", "padlizsan" to "🍆", "kukorica" to "🌽",
    "zsemlemorzsa" to "🍞", "zsemle" to "🥯", "kifli" to "🥐", "croissant" to "🥐", "bagett" to "🥖",
    "kenyer" to "🍞", "toast" to "🍞", "tortilla" to "🫓", "pita" to "🫓", "kalacs" to "🍞",
    "halrudacska" to "🐟", "tonhalkonzerv" to "🥫", "lazac" to "🐟", "tonhal" to "🐟", "tokehal" to "🐟",
    "csirke" to "🍗", "pulyka" to "🍗", "szalonna" to "🥓", "kolbasz" to "🌭", "virsli" to "🌭", "sonka" to "🍖",
    "szalami" to "🍖", "daralt" to "🥩", "sertes" to "🥩", "marha" to "🥩",
    "spagetti" to "🍝", "teszta" to "🍝", "penne" to "🍝", "rizs" to "🍚", "liszt" to "🌾", "zabpehely" to "🥣",
    "muzli" to "🥣", "cukor" to "🍬", "olaj" to "🫙", "ecet" to "🫙", "mez" to "🍯", "lekvar" to "🍓",
    "csokolade" to "🍫", "csoki" to "🍫", "kakao" to "🍫", "keksz" to "🍪", "chips" to "🍟",
    "lencse" to "🫘", "bab" to "🫘", "csicseriborso" to "🫘", "borso" to "🫛", "tofu" to "🧊", "pizza" to "🍕",
    "jegkrem" to "🍨", "fagyi" to "🍨", "konzerv" to "🥫", "leveskocka" to "🍲",
    "wc papir" to "🧻", "toalettpapir" to "🧻", "papirtorlo" to "🧻", "mososzer" to "🧺", "mosogato" to "🧽",
    "szivacs" to "🧽", "szappan" to "🧼", "tusfurdo" to "🧴", "sampon" to "🧴", "fogkrem" to "🪥", "fogkefe" to "🪥",
    "pelenka" to "🧷", "elem" to "🔋", "izzo" to "💡", "szemeteszsak" to "🗑️", "macska" to "🐈", "kutya" to "🐕",
    "tej" to "🥛", "hal" to "🐟", "hus" to "🥩", "so" to "🧂", "bors" to "🧂", "fuszer" to "🧂",
)

fun iconFor(name: String, section: Section): String {
    val n = fold(name)
    val words = n.split(Regex("[^a-z0-9]+"))
    // A rövid szavak (só, sör, bor, hal) csak teljes szóként vagy összetétel végén számítanak.
    icons.firstOrNull { (k, _) ->
        if (k.length <= 3 && k != "tej" && k != "vaj") words.any { it == k || (k == "viz" && it.endsWith(k)) || (k == "hal" && it.endsWith(k)) } else k in n
    }?.let { return it.second }
    return when (section) {
        Section.PRODUCE -> "🥗"
        Section.BAKERY -> "🍞"
        Section.DAIRY -> "🥛"
        Section.MEAT -> "🥩"
        Section.PANTRY -> "🥫"
        Section.FROZEN -> "❄️"
        Section.DRINKS -> "🥤"
        Section.HOUSEHOLD -> "🧽"
        Section.OTHER -> "🛒"
    }
}
