# ZoShop

**Családi bevásárlólista és heti menütervező Androidra.** · **Family shopping list and weekly meal planner for Android.**

**[⬇ Letöltés / Download ZoShop.apk](https://github.com/zgabor11/zoshop/releases/latest/download/ZoShop.apk)** · Android 10+

[Magyar](#magyar) · [English](#english)

---

## Magyar

<p>
<img src="docs/images/hu/home.png" width="200" alt="Kezdőlap">
<img src="docs/images/hu/list.png" width="200" alt="Bevásárlólista">
<img src="docs/images/hu/meals.png" width="200" alt="Heti ételek">
<img src="docs/images/hu/dark.png" width="200" alt="Sötét téma">
</p>

*A képek mintaadatokkal készültek.*

### Mire való?

A ZoShop egy helyen kezeli azt, amit a család hetente átgondol: mit főzzünk, mit kell hozzá venni, ki mit kért, és nagyjából mennyibe kerül. Nincs hozzá fiók és szerver: az adatok a telefonon vannak, a lista internet nélkül is működik.

### Mit tud?

**Bevásárlólista**
- Tételek bolti polcsorok szerint, bejárási sorrendben, színes kártyákon
- Beírás szabadon („2x tej, 500g darált hús és kenyér”) vagy diktálással
- Jelölés, hogy ki kérte: Apa, Anya, Gyerek
- Koppintásra pipa, balra húzásra törlés, visszavonással
- Becsült ár és kalória tételenként, becsült végösszeg
- Termékenként saját márka és kis fotó, fotó híján alapikon
- Metrikus vagy angolszász mértékegység; forint, euró, dollár vagy font
- Vásárlási tanács, ahol van: közzétett Nébih-kóstolótesztek eredménye (évszámmal)
- Korábbi vásárlások, egy koppintással újra a listára

**Heti ételek**
- 28 beépített étel kalóriával, makrókkal és becsült árral
- A mennyiségek a család létszámára szólnak
- Saját receptek, a beépítettek átírása és hozzávalók cseréje
- „Mit főzzek abból, ami itthon van?”
- Húsmentes, tejmentes, laktózmentes, tojásmentes és gluténmentes átalakítás

**Család**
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

A későbbi verziókat az app maga ajánlja fel. iPhone-on nem fut.

### Öt lépés az első héthez

1. **Beállítások → Család:** felnőttek és gyerekek száma.
2. **Beállítások → Étrend:** ha valamit kerülni kell.
3. **Ételek:** jelöld ki a hét ételeit, majd **Hozzávalók a listára**.
4. **Lista:** írd hozzá, ami még kell; a boltban koppintással pipálj.
5. **Vásárlás kész.**

### Gyakori kérdések

**Kell hozzá internet?** A listához és az ételekhez nem. A frissítés kereséséhez és az AI tervezőhöz igen; a diktáláshoz a telefon beszédfelismerőjétől függ.

**Szinkronizál a két telefon magától?** Nem. A megosztás üzenettel történik.

**Mennyire pontosak az árak?** Tájékoztató becslések. Ahol van, a KSH 2026. novemberi országos átlagából indulnak.

**Megbízhatok a „mentes” jelölésben?** Allergiánál nem egyedül: a jelölés a hozzávalók nevéből készül, a csomagolást mindig olvasd el.

**Fizetős?** Az app nem. Az AI tervező hívásait a választott szolgáltató a saját kulcsodon számlázza.

### Változások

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

[Felhasználói kézikönyv](docs/FELHASZNALOI_KEZIKONYV.md) · [Követelmények](docs/REQUIREMENTS.md)

---

## English

<p>
<img src="docs/images/en/home.png" width="200" alt="Home">
<img src="docs/images/en/list.png" width="200" alt="Shopping list">
<img src="docs/images/en/meals.png" width="200" alt="Meals">
<img src="docs/images/en/details.png" width="200" alt="Meal details">
</p>

*Screenshots use sample data.*

### What is it for?

ZoShop keeps in one place what a family works out every week: what to cook, what to buy for it, who asked for what, and roughly what it costs. There is no account and no server: the data lives on the phone and the list works offline.

### Features

**Shopping list**
- Items grouped by supermarket section, in walking order, on coloured cards
- Free typing (“2x milk, 500g minced meat and bread”) or dictation
- Tags for who asked: Dad, Mum, Kids
- Tap to tick, swipe left to delete, with undo
- Estimated price and calories per item, estimated total
- Your own brand and a small photo per product, with a default icon otherwise
- Metric or US units; forints, euros, dollars or pounds
- Buying tips, where available: published Hungarian food authority taste tests (with the year)
- Past trips, added again with one tap

**Weekly meals**
- 28 built-in meals with calories, macros and estimated price
- Amounts scale to your family
- Own recipes, edit built-in ones, swap ingredients
- “What can I cook from what I have?”
- Vegetarian, dairy-, lactose-, egg- and gluten-free adaptation

**Family**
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

The app offers later versions itself. It does not run on iPhone.

### Five steps to your first week

1. **Settings → Family:** number of adults and children.
2. **Settings → Diet:** anything to avoid.
3. **Meals:** pick the week's meals, then **Add ingredients to list**.
4. **List:** add what else you need; tap items off in the shop.
5. **Finish trip.**

### FAQ

**Does it need the internet?** Not for the list and meals. Yes for update checks and the AI planner; dictation depends on your phone's speech recogniser.

**Do two phones sync by themselves?** No. Sharing is by message.

**How accurate are the prices?** Rough estimates, starting from Hungarian statistics office national averages of November 2026 where available. They are in forints, and can be shown in euros, dollars or pounds.

**Can I rely on the free-from labels?** Not on their own if you have an allergy: they come from ingredient names, so always read the packaging.

**Is it paid?** The app is not. The AI provider bills calls made with your key.

### What changed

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

[User manual](docs/USER_MANUAL.md) · [Requirements](docs/REQUIREMENTS.md)
