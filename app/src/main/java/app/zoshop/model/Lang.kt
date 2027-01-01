package app.zoshop.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

enum class Language(val label: String) {
    SYSTEM("Auto"), HU("Magyar"), EN("English");

    val english: Boolean get() = this == EN || (this == SYSTEM && Locale.getDefault().language != "hu")
}

/** A megjelenítés nyelve; a tárolt ételek és alapanyagok neve mindig magyar marad. */
object Lang {
    var en by mutableStateOf(false)
}

fun t(hu: String, english: String): String = if (Lang.en) english else hu

/** Ismert étel-, alapanyag- vagy jelölésnév megjelenítése; amit a felhasználó írt, az változatlan. */
fun shown(name: String): String {
    if (!Lang.en) return name
    names[name]?.let { return it }
    for ((hu, en) in prefixes) if (name.startsWith("$hu ")) {
        val rest = name.removePrefix("$hu ").replaceFirstChar { it.uppercase() }
        return "$en ${shown(rest).replaceFirstChar { it.lowercase() }}"
    }
    return name
}

/** Angolul beírt ismert alapanyag magyar neve, hogy a polcsor, a tápérték és az étrendszűrő működjön. */
fun canonical(name: String): String {
    val n = name.lowercase().trim()
    for ((hu, en) in prefixes) if (n.startsWith("${en.lowercase()} ")) {
        val rest = canonical(n.removePrefix("${en.lowercase()} ").replaceFirstChar { it.uppercase() })
        return "$hu ${rest.replaceFirstChar { it.lowercase() }}"
    }
    return ingredients.entries.firstOrNull { it.value.lowercase() == n }?.key ?: singular[n] ?: name
}

private val singular = mapOf(
    "egg" to "Tojás", "tomato" to "Paradicsom", "potato" to "Krumpli", "carrot" to "Sárgarépa",
    "pepper" to "Paprika", "lemon" to "Citrom", "apple" to "Alma", "banana" to "Banán",
)

private val prefixes = listOf("Gluténmentes" to "Gluten-free", "Laktózmentes" to "Lactose-free")

private fun pairs(text: String): Map<String, String> =
    text.trim().lines().associate { line -> line.substringBefore('=').trim() to line.substringAfter('=').trim() }

private val ingredients = pairs(
    """
    Spagetti=Spaghetti
    Tészta=Pasta
    Darált hús=Minced meat
    Passzírozott paradicsom=Tomato passata
    Vöröshagyma=Onion
    Fokhagyma=Garlic
    Trappista sajt=Trappista cheese
    Parmezán=Parmesan
    Mozzarella=Mozzarella
    Csirkecomb=Chicken legs
    Csirkemell=Chicken breast
    Pulykamell=Turkey breast
    Marhahús=Beef
    Sertéshús=Pork
    Kolbász=Sausage
    Lazac=Salmon
    Tőkehal=Cod
    Tejföl=Sour cream
    Tej=Milk
    Vaj=Butter
    Túró=Cottage cheese
    Joghurt=Yogurt
    Görög joghurt=Greek yogurt
    Tojás=Eggs
    Liszt=Flour
    Zsemlemorzsa=Breadcrumbs
    Zsemle=Bread rolls
    Toast kenyér=Toast bread
    Kenyér=Bread
    Rizs=Rice
    Bulgur=Bulgur
    Köles=Millet
    Krumpli=Potatoes
    Édesburgonya=Sweet potatoes
    Sárgarépa=Carrots
    Paprika=Peppers
    Paradicsom=Tomatoes
    Brokkoli=Broccoli
    Karfiol=Cauliflower
    Cukkini=Zucchini
    Gomba=Mushrooms
    Spenót=Spinach
    Citrom=Lemon
    Kukorica=Sweetcorn
    Zöldborsó=Green peas
    Csicseriborsó=Chickpeas
    Vörösbab=Kidney beans
    Lencse=Lentils
    Lekvár=Jam
    Só=Salt
    Bors=Black pepper
    Olaj=Oil
    Cukor=Sugar
    Kávé=Coffee
    Banán=Bananas
    Alma=Apples
    WC papír=Toilet paper
    Ásványvíz=Mineral water
    Növényi tejital=Plant milk
    Növényi tejföl=Plant sour cream
    Növényi sajt=Plant cheese
    Növényi margarin=Plant margarine
    Növényi joghurt=Plant yogurt
    Növényi kolbász=Plant sausage
    Növényi majonéz=Plant mayonnaise
    Tofu=Tofu
    Tojáspótló=Egg replacer
    Szójagranulátum=Soy mince
    Káposzta=Cabbage
    Tejszín=Cream
    Szalonna=Bacon
    Darált marhahús=Minced beef
    Csirkevirsli=Chicken frankfurters
    Pulykakolbász=Turkey sausage
    Pulykasonka=Turkey ham
    Agar-agar=Agar-agar
    Juharszirup=Maple syrup
    Napraforgómag=Sunflower seeds
    Rizsital=Rice drink
    Diómentes müzli=Nut-free muesli
    """.trimIndent(),
)

private val knownNames by lazy { ingredients.keys.map(::fold).toSet() }

/** Benne van-e a saját alapanyag-szótárban (mentes előtaggal is). */
fun isKnownIngredient(name: String): Boolean = fold(name).removePrefix("glutenmentes ").removePrefix("laktozmentes ") in knownNames

private val names = ingredients + pairs(
    """
    Bolognai spagetti=Spaghetti bolognese
    Tejszínes-fokhagymás csirke rizzsel=Creamy garlic chicken with rice
    Csirkés zöldséges wok=Chicken vegetable stir-fry
    Paradicsomos-mozzarellás tészta=Tomato and mozzarella pasta
    Almás pite=Apple pie
    Banános palacsinta=Banana pancakes
    Sertéspörkölt galuskával=Pork stew with dumplings
    Fasírt krumplipürével=Meat patties with mashed potatoes
    Rakott káposzta=Layered cabbage casserole
    Káposztás tészta=Cabbage pasta
    Gombapörkölt galuskával=Mushroom stew with dumplings
    Zöldborsóleves=Green pea soup
    Csirkehúsleves=Chicken noodle soup
    Brokkolikrémleves=Cream of broccoli soup
    Rántott sajt rizzsel=Fried cheese with rice
    Szalonnás-tojásos spagetti=Bacon and egg spaghetti
    Gombás-tejszínes csirke tésztával=Creamy mushroom chicken pasta
    Rakott cukkini=Zucchini bake
    Bundáskenyér=French toast, Hungarian style
    Tejberizs=Rice pudding
    Zöldséges omlett=Vegetable omelette
    Spenótfőzelék tükörtojással=Creamed spinach with fried egg
    Tejszínes lazacos tészta=Creamy salmon pasta
    Édesburgonya-krémleves=Sweet potato soup
    Csirkepaprikás nokedlivel=Chicken paprikash with dumplings
    Rántott csirke, krumplipüré=Breaded chicken, mashed potatoes
    Gulyásleves=Goulash soup
    Sült lazac zöldséggel=Baked salmon with vegetables
    Lecsó=Lecsó (pepper and tomato stew)
    Túrós tészta=Pasta with cottage cheese
    Rakott krumpli=Layered potato bake
    Zöldséges rizottó=Vegetable risotto
    Lencsefőzelék=Lentil stew
    Palacsinta=Pancakes
    Paradicsomleves, melegszendvics=Tomato soup and grilled sandwich
    Paprikás krumpli kolbásszal=Paprika potatoes with sausage
    Rizses hús=Pork and rice
    Brassói aprópecsenye=Brasov pork and potatoes
    Sült csirkecomb, tepsis krumpli=Roast chicken legs and potatoes
    Babgulyás=Bean goulash
    Töltött paprika=Stuffed peppers
    Chili con carne rizzsel=Chili con carne with rice
    Csirkés zöldségragu rizzsel=Chicken vegetable ragout with rice
    Pulykapörkölt burgonyával=Turkey stew with potatoes
    Tepsis tőkehal zöldséggel=Tray-baked cod with vegetables
    Krumplipaprikás=Paprika potatoes
    Rizses lecsó tojással=Lecsó with rice and eggs
    Csicseriborsó-curry=Chickpea curry
    Vegetáriánus chili=Vegetarian chili
    Tepsis zöldségek csicseriborsóval=Roast vegetables with chickpeas
    Lencseragu rizzsel=Lentil ragout with rice
    Zöldség, gyümölcs=Fruit and vegetables
    Pékáru=Bakery
    Tejtermék, hűtött=Dairy and chilled
    Hús, hal=Meat and fish
    Tartós élelmiszer=Pantry
    Fagyasztott=Frozen
    Italok=Drinks
    Háztartás=Household
    Egyéb=Other
    Húsmentes=Vegetarian
    Tejmentes=Dairy-free
    Laktózmentes=Lactose-free
    Tojásmentes=Egg-free
    Gluténmentes=Gluten-free
    Vegán=Vegan
    Dió- és mogyorómentes=Nut-free
    Sertésmentes=Pork-free
    Apa=Dad
    Anya=Mum
    Gyerek=Kids
    Rendszer=System
    Világos=Light
    Sötét=Dark
    Zöld=Green
    Kék=Blue
    Lila=Purple
    Narancs=Orange
    Rózsa=Pink
    Türkiz=Teal
    Háttérkép=Wallpaper
    Piros=Red
    Barna=Brown
    Sárga=Yellow
    Rózsaszín=Rose
    Szürke=Grey
    Gyors hét=Quick week
    Magyaros hét=Hungarian week
    Glutén- és tejmentes hét=Gluten and dairy-free week
    Húsmentes hét=Vegetarian week
    """.trimIndent(),
)
