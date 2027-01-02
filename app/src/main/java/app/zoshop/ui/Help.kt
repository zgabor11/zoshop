package app.zoshop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.zoshop.data.Shared
import app.zoshop.data.product
import app.zoshop.model.Diet
import app.zoshop.model.Family
import app.zoshop.model.Language
import app.zoshop.model.Units
import app.zoshop.model.fold
import app.zoshop.model.meals
import app.zoshop.model.nutrition
import app.zoshop.model.rate
import app.zoshop.model.shown
import app.zoshop.model.t

private val helpTopics
    get() = listOf(
        t("Gyors kezdés", "Quick start") to t(
            "1. Beállítások → Család: add meg, hány felnőtt és gyerek eszik.\n2. Beállítások → Étrend: jelöld be, ha valamit kerülni kell.\n3. Listáim → + Új lista: írd össze, amit hetente veszel (pl. Heti).\n4. Kezdőlap → Heti lista betöltése, vagy a Bevásárlás fülön 📋 Hozzáadás listából.\n5. Ételek: jelöld ki a hét ételeit, majd Hozzávalók a listára.\n6. A boltban: Indulok vásárolni, és koppintással pipálj.\n7. A végén: Vásárlás kész.\n\nAz öt fül alul: Kezdőlap, Ételek, Bevásárlás, Listáim, Beállítások.\nKipróbálni a Kezdőlap → Minta betöltése gombbal lehet; a Minta törlése csak a mintát veszi ki.",
            "1. Settings → Family: say how many adults and children eat.\n2. Settings → Diet: tick anything to avoid.\n3. My lists → + New list: note what you buy every week (e.g. Weekly).\n4. Home → load the weekly list, or on the Shop tab 📋 Add from a list.\n5. Meals: pick the week's meals, then add the ingredients to the list.\n6. In the shop: Start shopping, and tap items off.\n7. At the end: Finish trip.\n\nThe five tabs at the bottom: Home, Meals, Shop, My lists, Settings.\nTry it with Home → Load sample; Remove sample takes out only the sample.",
        ),
        t("Bevásárlás fül", "The Shop tab") to t(
            "A tételek bolti polcsorok szerint, kártyákon vannak. A fejlécre koppintva a kártya összecsukható, a színes körrel átszínezhető.\nKoppintás vagy jobbra húzás: kosárba, illetve vissza.\nBalra húzás: törlés. Az alsó sávban rövid ideig visszavonható.\nMennyiség gombja (✎): mennyiség (− és +), név, kinek kell, polcsor, márka, fotó, megjegyzés és vásárlási tanács.\nHa a család közben felír valamit, a lista tetején 🔔 jelzi (nyitott appnál; háttérértesítés nincs).\nA márkát és a fotót a termék nevéhez jegyzi meg.\nAmíg nincs saját fotó, fajtánként egy egyszerű ikon látszik.\nVásárlás kész: a kipipált tételek a korábbi vásárlások közé kerülnek (az utolsó 30 marad meg); ott nevet és dátumot adhatsz nekik, vagy törölheted.\nMentett lista (pl. Heti): a vásárlás nem módosítja. A + a Bevásárlólistára másol, a pipa azt jelzi, hogy már rajta van.\n⋮ menü: korábbi vásárlások (Újra a listára), lista beillesztése, sima lista küldése.\nA Bevásárlás fülön a kijelző nem kapcsol le.",
            "Items sit on cards in supermarket order. Tap a card header to fold it, tap the coloured dot to recolour it.\nTap or swipe right: into the basket, or back.\nSwipe left: delete. The bar at the bottom offers Undo for a short time.\nQuantity button (✎): quantity (− and +), name, who it is for, aisle, brand, photo, a note and a buying tip.\nIf the family adds something meanwhile, 🔔 at the top of the list shows it (while the app is open; no background notifications).\nBrand and photo are remembered for that product name.\nUntil you add a photo, a simple icon for the kind of product is shown.\nFinish trip: ticked items move to past trips (the last 30 are kept); there you can name, date or delete them.\nSaved list (e.g. Weekly): shopping never changes it. + copies to the shopping list; a tick shows it is already there.\n⋮ menu: past trips (Add again), paste a list, send a plain list.\nThe screen stays on while the Shop tab is open.",
        ),
        t("Listáim (mentett listák)", "My lists (saved lists)") to t(
            "A mentett lista sablon (pl. Heti, Havi, Buli): a vásárlás nem módosítja.\n+ Új lista: adj nevet, majd írd be vagy diktáld a tételeket.\nKoppintás a listán: szerkesztés; bal felül a nyíllal vissza.\n🛒 Mindet a bevásárlásba: átmásolja; ami már rajta van, nem duplázódik.\nA szerkesztőben a sor + gombja egy tételt másol.\n⋮: hozzáadás, lecserélés, átnevezés, másolás, tartalom törlése, törlés.\nA család is látja a listákat; minden telefonon 7.9 vagy újabb legyen.",
            "A saved list is a template (e.g. Weekly, Monthly, Party): shopping never changes it.\n+ New list: name it, then type or dictate the items.\nTap a list to edit it; the arrow at the top takes you back.\n🛒 Add all to shopping copies it; what is already there is not doubled.\nIn the editor a row's + copies one item.\n⋮: add, replace, rename, copy, delete contents, delete.\nYour family sees the lists; every phone needs 7.9 or newer.",
        ),
        t("Beírás és diktálás", "Typing and dictation") to t(
            "Diktáláskor sorold fel egyben az egészet. Mentett listák: alul a Listáim fülön, a család is látja. ✨ AI: a lista tetején. Mennyiség gombja: egység, márka, típus/kiszerelés.\nPéldák: 2x tej · 500g darált hús · 1,5 l ásványvíz · 1/2 kg kenyér · 3 alma\nTöbb tétel egyszerre: vesszővel vagy „és” szóval.\nMennyiség nélkül a szokásos kiszerelés (pl. tej 1 l, krumpli 1 kg), különben 1 darab. Darabáruból nincs fél: felfelé kerekít.\nAz azonos tétel mennyisége összeadódik.\nBeíráskor választhatsz: Közös, Apa, Anya, Gyerek.\nÜres mezőnél a gomb mikrofon.\nGépelés közben a korábban vett dolgok gombként ajánlkoznak a mező fölött, és ott a névgombok is.",
            "Say the whole list in one go when dictating. Saved lists: the My lists tab; your family sees them. ✨ AI: at the top of a list. Quantity button: unit, brand, type/size.\nExamples: 2x milk · 500g minced meat · 1,5 l mineral water · 1/2 kg bread · 3 apples\nSeveral items at once: separate them with commas or “and”.\nNo quantity means the usual size (e.g. milk 1 l, potatoes 1 kg), otherwise one piece. Pieces are never halved: they round up.\nThe same item adds up.\nWhile typing you can pick Shared, Dad, Mum or Kids.\nWhen the field is empty the button is a microphone.\nWhile typing, things you bought before are offered as buttons above the field, with the name buttons.",
        ),
        t("Ételek és receptek", "Meals and recipes") to t(
            "Koppints egy ételre a kijelöléséhez. A Minta gombok kész heteket jelölnek ki.\nA mennyiségek a családra szólnak (1 gyerek = 0,6 felnőtt adag).\nRészletek: tápérték, ár; hozzávalóra koppintva csere; Hozzávalók átírása.\nA módosítás saját változat lesz; az eredeti visszaállítható.\n+ Saját recept (a lista tetején): név, adagszám, soronként egy hozzávaló. A saját receptek elöl állnak.\nHozzávalók a listára: a mindig itthon lévők kimaradnak.\nBeállítások → Mértékegység és pénznem: metrikus vagy angolszász, Ft, €, $ vagy £ (az árfolyam átírható).\nMit főzzek…: pipáld be, ami van; elöl az, ami ebből most megfőzhető, utána amihez 1–2 dolog hiányzik.\nRészletek: elkészítés, és Recept átadása QR-kóddal; a másik telefonon Ételek → Recept beolvasása.\nVendég: telepítse a ZoShopot, olvassa be; a recept a sajátjai közé kerül, és a saját bevásárlólistáját készíti belőle.",
            "Tap a meal to pick it. The Sample buttons pick a ready-made week.\nAmounts are for your family (1 child = 0.6 adult serving).\nDetails: nutrition and price; tap an ingredient to swap it; Edit ingredients.\nA change becomes your own version; the original can be restored.\n+ Own recipe (at the top): name, servings, one ingredient per line. Your own recipes come first.\nAdd ingredients to list: things always at home are skipped.\nSettings → Units and currency: metric or US units, Ft, €, $ or £ (the rate can be edited).\nWhat can I cook: tick what you have; first what you can cook now, then meals missing 1–2 things.\nDetails: how to make it, and Share recipe by QR code; on the other phone Meals → Scan a recipe.\nGuest: install ZoShop and scan; the recipe joins their own, and they make their own shopping list from it.",
        ),
        t("Étrend és mentes jelölés", "Diet and free-from labels") to t(
            "Étrendek: húsmentes, vegán, tejmentes, laktózmentes, tojásmentes, gluténmentes, dió- és mogyorómentes, sertésmentes.\nA bekapcsolt étrendhez az ételek átalakítva jelennek meg (pl. növényi tejföl).\nMentes címke csak akkor látszik, ha az app minden hozzávalót ismer. Ismeretlennél az „Ellenőrizd a hozzávalókat” figyelmeztetés jön.\nAllergiánál mindig olvasd el a csomagolást.",
            "Diets: vegetarian, vegan, dairy-free, lactose-free, egg-free, gluten-free, nut-free, pork-free.\nWith a diet on, meals are shown adapted (e.g. plant sour cream).\nA free-from label appears only when the app knows every ingredient. Otherwise you see “Check the ingredients”.\nWith an allergy, always read the packaging.",
        ),
        t("AI tervező", "AI planner") to t(
            "Beállítások → AI tervező: válassz Claude vagy ChatGPT szolgáltatót, írd be a saját kulcsodat, Kulcs mentése. A mező utána üres marad.\nÉtelek → Tervezze meg az AI: koppints a kérésekre, írj vagy diktálj, majd Kérem a listát.\nA válasz előbb megjelenik ellenőrzésre; csak a Hozzáadás után kerül a listára.\nKulcs nélkül: Küldés appnak, majd a választ a ⋮ → Lista beillesztése pontban add hozzá.\nA hívást a szolgáltató számlázza.",
            "Settings → AI planner: choose Claude or ChatGPT, enter your own key, Save key. The field stays empty afterwards.\nMeals → Let AI plan it: tap your wishes, type or dictate, then Get the list.\nThe answer is shown for review first; it reaches the list only after Add.\nWithout a key: Send to app, then paste the answer with ⋮ → Paste a list.\nThe provider bills the calls.",
        ),
        t("Családi megosztás", "Family sharing") to t(
            "Bevásárlás → megosztás ikon: küldd el az üzenetet. A másik telefonon oszd meg a ZoShoppal, vagy másold ki az egészet, és ⋮ → Lista beillesztése.\nTételenként az újabb változat marad; a pipa és a törlés is átmegy.\nA törlést az app 30 napig viszi tovább.\nKulcs és családi beállítás nincs az üzenetben.\nHa az üzenetküldő kettévágja a hosszú üzenetet, a kód sérült lesz: küldd e-mailben.",
            "Shop → share icon: send the message. On the other phone share it to ZoShop, or copy all of it and use ⋮ → Paste a list.\nThe newer version of each item wins; ticks and deletions carry over.\nDeletions are passed on for 30 days.\nNo keys or family settings are in the message.\nIf your messenger splits a long message the code breaks: send it by e-mail.",
        ),
        t("Kezdőlap és felolvasás", "Home and reading aloud") to t(
            "A felső kártya a következő teendőt mutatja:\n• üres a bevásárlólista: Heti lista betöltése vagy Másik listából;\n• van rajta tétel: Indulok vásárolni;\n• vásárlás közben: hány van a kosárban, és Folytatom.\n🔊 Lista felolvasása: a telefon saját hangján olvassa fel a még meg nem vett tételeket; újabb koppintás leállítja.\nKell még valami?: a gyakran vett tételek egy koppintással a listára kerülnek, vagy 🎤 Mondd, mi kell; az app kiírja, mit értett.\nMai ötlet: naponta más étel; az Ezt főzzük kijelöli.\nKorábbi vásárlások: az utolsó, és a régebbiek Újra a listára gombbal.",
            "The top card shows what to do next:\n• empty shopping list: load the weekly list, or From another list;\n• items on it: Start shopping;\n• while shopping: how many are in the basket, and Continue.\n🔊 Read the list aloud: the phone's own voice reads what is still to buy; tap again to stop.\nAnything else?: add frequent items with one tap, or 🎤 Say what you need; the app shows what it heard.\nIdea for today: a different meal each day; Let's cook it picks it.\nPast trips: the last one, and earlier ones with Add again.",
        ),
        t("Közös lista", "Shared list") to t(
            "A család egy listát lát: a kipipált tételnél látszik, ki vette meg.\nIndítás (egy ember, egyszer): Beállítások → Közös családi lista → Új közös lista indítása, és kövesd a lépéseket. Utána Meghívó küldése vagy Meghívó QR-kóddal (a másik ZoShopban: QR-kód beolvasása).\nCsatlakozás: oszd meg a meghívót a ZoShoppal, írd be a neved.\nA meghívót csak családtagnak küldd. Térerő nélkül is működik; a változás akkor látszik, amikor az app fut.\nA tétel mennyiség gombjánál megadott márka és fotó is átmegy a családnak, titkosítva.",
            "The family sees one list: a ticked item shows who bought it.\nStart (one person, once): Settings → Shared family list → Start a new shared list, and follow the steps. Then Send invite, or Invite with a QR code (on the other phone: Scan QR code in ZoShop).\nJoin: share the invite to ZoShop and type your name.\nSend the invite to family only. Works without signal; changes show while the app is running.\nThe brand and photo you set with an item’s quantity button are shared with the family too, encrypted.",
        ),
        t("Mentés és visszaállítás", "Backup and restore") to t(
            "Beállítások → Biztonsági mentés → Mentés fájlba. Válassz helyet (pl. felhőmappa).\nVisszaállítás fájlból: előtte megmutatja, mi van benne; utána visszavonható.\nAz API-kulcs nincs a mentésben.",
            "Settings → Backup → Back up to file. Choose a place (e.g. a cloud folder).\nRestore from file: it shows what is inside first, and can be undone afterwards.\nAPI keys are not in the backup.",
        ),
        t("Widget, megjelenés, nyelv", "Widget, look and language") to t(
            "Widget: hosszan nyomj a kezdőképernyőn → Widgetek → ZoShop. A tételre koppintva pipál, a címre koppintva megnyitja az appot.\nBeállítások → Megjelenés: világos, sötét vagy rendszer szerinti téma, fő szín.\nBeállítások → Nyelv: Auto, Magyar, English.",
            "Widget: long-press the home screen → Widgets → ZoShop. Tap an item to tick it, tap the title to open the app.\nSettings → Appearance: light, dark or system theme, accent colour.\nSettings → Nyelv / Language: Auto, Magyar, English.",
        ),
        t("Frissítés és hibák", "Updates and problems") to t(
            "Induláskor megnézi, van-e új verzió; Beállítások → Frissítés alatt kézzel is.\nElső alkalommal engedélyezd, hogy a ZoShop telepíthessen, majd koppints újra a Frissítés gombra.\nHa az appon belül nem sikerül: Böngészőben gomb, és a letöltött fájlt nyisd meg. Ne távolítsd el az appot, mert az adatok elvesznek.\nNincs diktálás: telepíts vagy engedélyezz beszédfelismerőt.\nAI-hiba: ellenőrizd az internetet, a kulcsot és a keretet.",
            "It checks for a new version at start; you can also check under Settings → Updates.\nThe first time, allow ZoShop to install apps, then tap Update again.\nIf it fails inside the app: tap In browser and open the downloaded file. Do not uninstall the app: its data would be lost.\nNo dictation: install or enable a speech recogniser.\nAI error: check your connection, key and quota.",
        ),
        t("Fontos", "Important") to t(
            "A mentes jelölés a hozzávalók nevéből készül: allergiánál olvasd el a csomagolást. Az ár és a tápérték becslés.",
            "Free-from labels come from ingredient names: with an allergy, read the packaging. Prices and nutrition are estimates.",
        ),
    )

/** Témakörök; koppintásra nyílnak, hogy a hosszabb leírás is áttekinthető maradjon. */
@Composable
fun HelpContent() {
    var open by rememberSaveable { mutableStateOf(0) }
    helpTopics.forEachIndexed { i, (title, text) ->
        Column(Modifier.fillMaxWidth()) {
            Text(
                (if (open == i) "▾ " else "▸ ") + title,
                Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i }.padding(vertical = 10.dp),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            )
            if (open == i) Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
