# ZoShop

**Family shopping list and weekly meal planner for Android.** · **Családi bevásárlólista és heti menütervező Androidra.**

**[⬇ Download / Letöltés ZoShop.apk](https://github.com/zgabor11/zoshop/releases/latest/download/ZoShop.apk)** · Android 10+

[English](#english) · [Magyar](#magyar)

---

## English

### Screenshots

**Shopping**

<table>
<tr><td align="center"><img src="docs/images/en/home.png" width="190" alt="Home"><br><sub>Home</sub></td><td align="center"><img src="docs/images/en/list.png" width="190" alt="Shopping list"><br><sub>Shopping list</sub></td><td align="center"><img src="docs/images/en/edit.png" width="190" alt="Edit item"><br><sub>Edit item</sub></td><td align="center"><img src="docs/images/en/trips.png" width="190" alt="Past trips"><br><sub>Past trips</sub></td></tr>
</table>

**Home and lists**

<table>
<tr><td align="center"><img src="docs/images/en/home-empty.png" width="190" alt="Home: empty list"><br><sub>Home: empty list</sub></td><td align="center"><img src="docs/images/en/home-shopping.png" width="190" alt="Home: shopping"><br><sub>Home: shopping</sub></td><td align="center"><img src="docs/images/en/lists.png" width="190" alt="My lists"><br><sub>My lists</sub></td><td align="center"><img src="docs/images/en/saved.png" width="190" alt="Saved list"><br><sub>Saved list</sub></td></tr>
<tr><td align="center"><img src="docs/images/en/qr.png" width="190" alt="Invite QR code"><br><sub>Invite QR code</sub></td><td align="center"><img src="docs/images/en/help-lists.png" width="190" alt="Help: My lists"><br><sub>Help: My lists</sub></td></tr>
</table>

**Shared family list**

<table>
<tr><td align="center"><img src="docs/images/en/bought.png" width="190" alt="Who bought it"><br><sub>Who bought it</sub></td><td align="center"><img src="docs/images/en/sync.png" width="190" alt="Shared list setup"><br><sub>Shared list setup</sub></td><td align="center"><img src="docs/images/en/join.png" width="190" alt="Joining by invite"><br><sub>Joining by invite</sub></td><td align="center"><img src="docs/images/en/received.png" width="190" alt="List by message"><br><sub>List by message</sub></td></tr>
</table>

**Meals**

<table>
<tr><td align="center"><img src="docs/images/en/meals.png" width="190" alt="Weekly meals"><br><sub>Weekly meals</sub></td><td align="center"><img src="docs/images/en/details.png" width="190" alt="Meal details"><br><sub>Meal details</sub></td><td align="center"><img src="docs/images/en/pantry.png" width="190" alt="What do you have?"><br><sub>What do you have?</sub></td><td align="center"><img src="docs/images/en/ai.png" width="190" alt="AI planner"><br><sub>AI planner</sub></td></tr>
</table>

**Settings and look**

<table>
<tr><td align="center"><img src="docs/images/en/settings.png" width="190" alt="Settings"><br><sub>Settings</sub></td><td align="center"><img src="docs/images/en/family.png" width="190" alt="Family"><br><sub>Family</sub></td><td align="center"><img src="docs/images/en/diet.png" width="190" alt="Diet"><br><sub>Diet</sub></td><td align="center"><img src="docs/images/en/look.png" width="190" alt="Appearance"><br><sub>Appearance</sub></td></tr>
<tr><td align="center"><img src="docs/images/en/units.png" width="190" alt="Units and currency"><br><sub>Units and currency</sub></td><td align="center"><img src="docs/images/en/backup.png" width="190" alt="Backup"><br><sub>Backup</sub></td><td align="center"><img src="docs/images/en/help.png" width="190" alt="Help"><br><sub>Help</sub></td><td align="center"><img src="docs/images/en/dark-home.png" width="190" alt="Dark home"><br><sub>Dark home</sub></td></tr>
<tr><td align="center"><img src="docs/images/en/dark-list.png" width="190" alt="Dark list"><br><sub>Dark list</sub></td></tr>
</table>

*Screenshots use sample data.* · [What makes ZoShop different](docs/MARKETING.md)

### What is it for?

ZoShop keeps in one place what a family works out every week: what to cook, what to buy for it, who asked for what, and roughly what it costs. No account or server of its own is needed: the data lives on the phone and the list works offline. A family that wants one live list can connect its own free Firebase project.

### Features

**Home and lists**
- The home screen shows the next step: load your weekly list, start shopping or continue
- Saved lists (Weekly, Monthly, Party) that shopping never changes; copy them to the shopping list without doubling

**Shopping list**
- Items grouped by supermarket section, in walking order, on coloured cards
- Free typing (“2x milk, 500g minced meat and bread”) or dictation
- Tags for who asked: Dad, Mum, Kids
- Tap to tick, swipe left to delete, with undo
- A short note on an item, e.g. “only if on offer”
- Estimated price and calories per item, estimated total
- Your own brand and a small photo per product, with a default icon otherwise
- Metric or US units; forints, euros, dollars or pounds
- Buying tips, where available: published Hungarian food authority taste tests (with the year)
- Past trips, added again with one tap

**Weekly meals**
- 51 built-in meals with cooking instructions, calories, macros and estimated price
- Amounts scale to your family
- Own recipes, edit built-in ones, swap ingredients
- “What can I cook from what I have?”
- Vegetarian, vegan, dairy-, lactose-, egg-, gluten-, nut- and pork-free adaptation

**Family**
- Live shared list (optional): updates by itself and shows who bought what
- While the app is open, a 🔔 card shows what the family has just added
- Send the list as a message and merge it on the other phone
- Back up to a file and restore
- Home-screen widget
- Hungarian and English interface, light and dark theme, choice of colours

**AI planner (optional)**
- With your own Claude or ChatGPT API key
- Tappable wishes, free text or dictation
- You review the list before it is added

### Install

1. On your Android phone open the [download link](https://github.com/zgabor11/zoshop/releases/latest/download/ZoShop.apk).
2. Open the downloaded `ZoShop.apk`.
3. If asked, allow installs from that source (browser or file manager).
4. Play Protect may warn you because the app is not from the Play Store.

The app offers later versions itself; the first time, allow ZoShop to install apps. If an update does not install, tap **In browser** in the update window (or use the download link again) and open the file; do not uninstall the app. It does not run on iPhone.

### Five steps to your first week

1. **Settings → Family:** number of adults and children.
2. **Settings → Diet:** anything to avoid.
3. **Meals:** pick the week's meals, then **Add ingredients to list**.
4. **Shop:** add what else you need, or copy a saved list; tap items off in the shop.
5. **Finish trip.**

### FAQ

**Does it need the internet?** Not for the list and meals. Yes for update checks and the AI planner; dictation depends on your phone's speech recogniser.

**Do two phones sync by themselves?** Yes, if one family member sets up the shared list (a free Firebase project). Without it, you share by message.

**How accurate are the prices?** Rough estimates, starting from Hungarian statistics office national averages of November 2026 where available. They are in forints, and can be shown in euros, dollars or pounds.

**Can I rely on the free-from labels?** Not on their own if you have an allergy: they come from ingredient names, so always read the packaging.

**Is it paid?** The app is not. The AI provider bills calls made with your key.

### What changed

- **8.0** – A note can be added to an item (e.g. only if on offer). While the app is open, a 🔔 card on the Shop tab shows what the family has just added, with the name if set. Code reorganised into packages, automatic checks on GitHub, architecture diagrams.
- **7.9** – Saved lists are templates: shopping never changes them, you copy from them into the shopping list. Empty lists reach the family too; lists can be renamed, copied and emptied, and past trips can be named, dated and deleted. Update every family phone: an older version can still consume a saved list.
  Separate Shop and My lists tabs, compact rows, usual units, a home screen that shows the next step with a dictation button, clearer selected settings, more detailed help, a sturdier updater with a browser fallback.
- **7.8** – Lists received before updating to 7.7 are sorted back into their own lists. No more sideways scrolling: lists, suggestions and units wrap onto new lines.
- **7.7** – Several lists shared with the family, AI help while shopping, dictate the whole list at once, units, separate brand and size.
- **7.6** – 23 more built-in meals; cooking instructions for every recipe; pass a recipe to a guest with a QR code.
- **7.5** – Invite with a QR code (scanned inside ZoShop), brands and photos on the shared list, past trips on Home, colourful Home with suggestions and read-aloud, “What can I cook” shows what you can make now, new vegan, nut-free and pork-free diets, keyboard hides after dictation.
- **7.4** – Shared family list in your own Firebase project: updates by itself and shows who bought what.
- **7.3** – Choice of units and currency, default product icons.
- **7.2** – Stricter free-from labels (none for unknown ingredients), fuller meat, dairy, egg and gluten word lists; fixed prices (cl, garlic cloves), English “always at home” field, shorter family message, safer undo; the AI answer survives rotation; brand and photo per product; detailed help.
- **7.1** – Help inside the app.
- **7.0** – Sample data, calories on the list, file backup, four tabs.

### Build from source

You need JDK 17 or newer and the Android SDK (point `ANDROID_HOME` or `local.properties` to it).

```sh
./gradlew testDebugUnitTest assembleRelease
```

The APK is signed with your own debug key, so it cannot update the official install.

Folders: `app/` the app and its tests, `docs/` manuals and images, `scripts/` release.

### License

[MIT](LICENSE)

### Documentation

[User manual](docs/USER_MANUAL.md) · [Requirements](docs/REQUIREMENTS.md) · [Architecture and diagrams](docs/ARCHITECTURE.md)

---

## Magyar

### Képernyőképek

**Vásárlás**

<table>
<tr><td align="center"><img src="docs/images/hu/home.png" width="190" alt="Kezdőlap"><br><sub>Kezdőlap</sub></td><td align="center"><img src="docs/images/hu/list.png" width="190" alt="Bevásárlólista"><br><sub>Bevásárlólista</sub></td><td align="center"><img src="docs/images/hu/edit.png" width="190" alt="Tétel szerkesztése"><br><sub>Tétel szerkesztése</sub></td><td align="center"><img src="docs/images/hu/trips.png" width="190" alt="Korábbi vásárlások"><br><sub>Korábbi vásárlások</sub></td></tr>
</table>

**Kezdőlap és listák**

<table>
<tr><td align="center"><img src="docs/images/hu/home-empty.png" width="190" alt="Kezdőlap: üres lista"><br><sub>Kezdőlap: üres lista</sub></td><td align="center"><img src="docs/images/hu/home-shopping.png" width="190" alt="Kezdőlap: vásárlás közben"><br><sub>Kezdőlap: vásárlás közben</sub></td><td align="center"><img src="docs/images/hu/lists.png" width="190" alt="Listáim"><br><sub>Listáim</sub></td><td align="center"><img src="docs/images/hu/saved.png" width="190" alt="Mentett lista"><br><sub>Mentett lista</sub></td></tr>
<tr><td align="center"><img src="docs/images/hu/qr.png" width="190" alt="Meghívó QR-kód"><br><sub>Meghívó QR-kód</sub></td><td align="center"><img src="docs/images/hu/help-lists.png" width="190" alt="Súgó: Listáim"><br><sub>Súgó: Listáim</sub></td></tr>
</table>

**Közös családi lista**

<table>
<tr><td align="center"><img src="docs/images/hu/bought.png" width="190" alt="Ki vette meg"><br><sub>Ki vette meg</sub></td><td align="center"><img src="docs/images/hu/sync.png" width="190" alt="Közös lista beállítása"><br><sub>Közös lista beállítása</sub></td><td align="center"><img src="docs/images/hu/join.png" width="190" alt="Csatlakozás meghívóval"><br><sub>Csatlakozás meghívóval</sub></td><td align="center"><img src="docs/images/hu/received.png" width="190" alt="Lista üzenetben"><br><sub>Lista üzenetben</sub></td></tr>
</table>

**Ételek**

<table>
<tr><td align="center"><img src="docs/images/hu/meals.png" width="190" alt="Heti ételek"><br><sub>Heti ételek</sub></td><td align="center"><img src="docs/images/hu/details.png" width="190" alt="Étel részletei"><br><sub>Étel részletei</sub></td><td align="center"><img src="docs/images/hu/pantry.png" width="190" alt="Mi van itthon?"><br><sub>Mi van itthon?</sub></td><td align="center"><img src="docs/images/hu/ai.png" width="190" alt="AI tervező"><br><sub>AI tervező</sub></td></tr>
</table>

**Beállítások és megjelenés**

<table>
<tr><td align="center"><img src="docs/images/hu/settings.png" width="190" alt="Beállítások"><br><sub>Beállítások</sub></td><td align="center"><img src="docs/images/hu/family.png" width="190" alt="Család"><br><sub>Család</sub></td><td align="center"><img src="docs/images/hu/diet.png" width="190" alt="Étrend"><br><sub>Étrend</sub></td><td align="center"><img src="docs/images/hu/look.png" width="190" alt="Megjelenés"><br><sub>Megjelenés</sub></td></tr>
<tr><td align="center"><img src="docs/images/hu/units.png" width="190" alt="Mértékegység és pénznem"><br><sub>Mértékegység és pénznem</sub></td><td align="center"><img src="docs/images/hu/backup.png" width="190" alt="Mentés"><br><sub>Mentés</sub></td><td align="center"><img src="docs/images/hu/help.png" width="190" alt="Súgó"><br><sub>Súgó</sub></td><td align="center"><img src="docs/images/hu/dark-home.png" width="190" alt="Sötét kezdőlap"><br><sub>Sötét kezdőlap</sub></td></tr>
<tr><td align="center"><img src="docs/images/hu/dark-list.png" width="190" alt="Sötét lista"><br><sub>Sötét lista</sub></td></tr>
</table>

*A képek mintaadatokkal készültek.* · [Miért jó a ZoShop?](docs/MARKETING.md#magyar)

### Mire való?

A ZoShop egy helyen kezeli azt, amit a család hetente átgondol: mit főzzünk, mit kell hozzá venni, ki mit kért, és nagyjából mennyibe kerül. Nem kell hozzá saját fiók vagy szerver: az adatok a telefonon vannak, a lista internet nélkül is működik. Ha a család egy élő, közös listát szeretne, a saját ingyenes Firebase projektjét kötheti be.

### Mit tud?

**Kezdőlap és listák**
- A kezdőlap a következő teendőt mutatja: heti lista betöltése, indulás vagy folytatás
- Mentett listák (Heti, Havi, Buli), amelyeket a vásárlás nem módosít; duplázás nélkül másolhatók a bevásárlólistára

**Bevásárlólista**
- Tételek bolti polcsorok szerint, bejárási sorrendben, színes kártyákon
- Beírás szabadon („2x tej, 500g darált hús és kenyér”) vagy diktálással
- Jelölés, hogy ki kérte: Apa, Anya, Gyerek
- Koppintásra pipa, balra húzásra törlés, visszavonással
- Rövid megjegyzés a tételhez, pl. „csak ha akciós”
- Becsült ár és kalória tételenként, becsült végösszeg
- Termékenként saját márka és kis fotó, fotó híján alapikon
- Metrikus vagy angolszász mértékegység; forint, euró, dollár vagy font
- Vásárlási tanács, ahol van: közzétett Nébih-kóstolótesztek eredménye (évszámmal)
- Korábbi vásárlások, egy koppintással újra a listára

**Heti ételek**
- 51 beépített étel elkészítéssel, kalóriával, makrókkal és becsült árral
- A mennyiségek a család létszámára szólnak
- Saját receptek, a beépítettek átírása és hozzávalók cseréje
- „Mit főzzek abból, ami itthon van?”
- Húsmentes, vegán, tejmentes, laktózmentes, tojásmentes, gluténmentes, dió- és mogyorómentes, sertésmentes átalakítás

**Család**
- Élő közös lista (választható): magától frissül, és látszik, ki mit vett meg
- Nyitott appnál 🔔 kártya mutatja, mit írt fel most a család
- Lista elküldése üzenetben, összefésülés a másik telefonon
- Mentés fájlba és visszaállítás
- Kezdőképernyős widget
- Magyar és angol felület, világos és sötét téma, választható színek

**AI tervező (nem kötelező)**
- Saját Claude vagy ChatGPT API-kulccsal
- Koppintható kérések, szabad szöveg vagy diktálás
- A kapott lista előbb ellenőrizhető

### Telepítés

1. Az Android telefonon nyisd meg a [letöltési linket](https://github.com/zgabor11/zoshop/releases/latest/download/ZoShop.apk).
2. Nyisd meg a letöltött `ZoShop.apk` fájlt.
3. Ha a telefon kéri, engedélyezd a telepítést ebből a forrásból (böngésző vagy fájlkezelő).
4. A Play Protect figyelmeztethet, mert az app nem a Play Áruházból származik.

A későbbi verziókat az app maga ajánlja fel; először engedélyezni kell, hogy a ZoShop telepíthessen. Ha a frissítés nem települ, a frissítés ablakában koppints a **Böngészőben** gombra (vagy használd újra a letöltési linket), és nyisd meg a fájlt; az appot ne távolítsd el. iPhone-on nem fut.

### Öt lépés az első héthez

1. **Beállítások → Család:** felnőttek és gyerekek száma.
2. **Beállítások → Étrend:** ha valamit kerülni kell.
3. **Ételek:** jelöld ki a hét ételeit, majd **Hozzávalók a listára**.
4. **Bevásárlás:** írd hozzá, ami még kell, vagy másolj egy mentett listából; a boltban koppintással pipálj.
5. **Vásárlás kész.**

### Gyakori kérdések

**Kell hozzá internet?** A listához és az ételekhez nem. A frissítés kereséséhez és az AI tervezőhöz igen; a diktáláshoz a telefon beszédfelismerőjétől függ.

**Szinkronizál a két telefon magától?** Igen, ha a család egy tagja beállítja a közös listát (ingyenes Firebase projekt). Enélkül üzenettel oszthatjátok meg.

**Mennyire pontosak az árak?** Tájékoztató becslések. Ahol van, a KSH 2026. novemberi országos átlagából indulnak.

**Megbízhatok a „mentes” jelölésben?** Allergiánál nem egyedül: a jelölés a hozzávalók nevéből készül, a csomagolást mindig olvasd el.

**Fizetős?** Az app nem. Az AI tervező hívásait a választott szolgáltató a saját kulcsodon számlázza.

### Változások

- **8.0** – A tételhez megjegyzés írható (pl. csak ha akciós). Nyitott appnál a Bevásárlás fülön 🔔 kártya mutatja, mit írt fel most a család, névvel, ha meg van adva. A kód csomagokra bontva, automatikus ellenőrzés a GitHubon, architektúra-ábrák.
- **7.9** – A mentett listák sablonok: a vásárlás nem módosítja őket, belőlük a Bevásárlólistára másolsz. Az üres listák neve is megjelenik a család telefonjain; a listák átnevezhetők, másolhatók, kiüríthetők, a korábbi vásárlások elnevezhetők, dátumozhatók, törölhetők. A család minden telefonját frissítsd: a régebbi verzió még fogyaszthat a mentett listából.
  Külön Bevásárlás és Listáim fül, kompakt sorok, szokásos mértékegységek, a következő teendőt mutató kezdőlap diktáló gombbal, jobban látható kiválasztás a beállításokban, részletesebb súgó, megbízhatóbb frissítés böngészős tartalékkal.
- **7.8** – A 7.7-re frissítés előtt megkapott tételek visszakerülnek a saját listájukra. Nem kell oldalra csúsztatni: a listák, javaslatok és egységek több sorba tördelődnek.
- **7.7** – Több, a családdal közös lista, AI-segítség vásárláskor, egyben diktálás, mértékegységek, külön márka és kiszerelés.
- **7.6** – 23 új beépített étel; elkészítési leírás minden recepthez; recept átadása a vendégnek QR-kóddal.
- **7.5** – Meghívó QR-kóddal (a ZoShopban olvasható be), márka és fotó a közös listán, korábbi vásárlások a Kezdőlapon, színes Kezdőlap javaslatokkal és felolvasással, a „Mit főzzek” a most megfőzhetőt mutatja, új vegán, dió- és mogyorómentes, sertésmentes étrend, diktálás után eltűnik a billentyűzet.
- **7.4** – Közös családi lista saját Firebase projekttel: magától frissül, és látszik, ki mit vett meg.
- **7.3** – Választható mértékegység és pénznem, alapikonok a termékekhez.
- **7.2** – Szigorúbb mentes jelölés (ismeretlen hozzávalónál nincs címke), teljesebb hús-, tej-, tojás- és gluténszólista; javított árak (cl, gerezd), angol „mindig itthon” mező, rövidebb családi üzenet, biztonságosabb visszavonás; az AI-válasz elforgatáskor sem vész el; márka és fotó a termékekhez; részletes súgó.
- **7.1** – Súgó az appban.
- **7.0** – Mintaadatok, kalória a listán, fájlba mentés, négy fül.

### Fordítás forrásból

JDK 17 vagy újabb és Android SDK kell (az `ANDROID_HOME` változó vagy a `local.properties` mutasson rá).

```sh
./gradlew testDebugUnitTest assembleRelease
```

A kész APK a gépen lévő debug kulccsal van aláírva, ezért a hivatalos telepítést nem tudja frissíteni.

Mappák: `app/` az alkalmazás és a tesztek, `docs/` leírások és képek, `scripts/` kiadás.

### Licenc

[MIT](LICENSE)

### Dokumentáció

[Felhasználói kézikönyv](docs/FELHASZNALOI_KEZIKONYV.md) · [Követelmények](docs/REQUIREMENTS.md) · [Architektúra és ábrák](docs/ARCHITECTURE.md#magyar)

