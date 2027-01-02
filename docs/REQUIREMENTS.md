# ZoShop – követelmények · requirements (8.0)

[Magyar](#magyar) · [English](#english)

## English

### Purpose and users
Planning a family's (adults and children) weekly meals and shopping on one or more Android phones, without a server of its own.

### System requirements
| | |
|---|---|
| Operating system | Android 10 (API 29) or newer; does not run on iPhone |
| Download | about 7 MB |
| Internet | only for updates and the AI planner |
| Dictation | the phone's speech recogniser |
| AI planner | your own Claude or ChatGPT API key |
| Installation | APK, outside the Play Store |

### Permissions
| Permission | Why |
|---|---|
| Internet | updates, AI planner |
| Install packages | own updates; you approve every install |
| Network state, wake lock, run at startup, foreground service | needed by the home-screen widget |

### Functional requirements
**List**
- F1. Add items by typing or dictation, several at once.
- F2. Recognise quantity and unit; without a quantity the product's usual unit (milk 1 l, potatoes 1 kg), otherwise one piece; pieces round up.
- F3. Add up identical items.
- F4. Family member tags (Dad, Mum, Kids).
- F5. Grouping by section on foldable cards with selectable colours.
- F6. Tick, edit, delete with undo; undo leaves items added meanwhile.
- F7. Estimated price and calories per item and estimated total.
- F8. Finish a trip; the last 30 trips can be looked up.
- F8a. Brand and small photo per product (camera or gallery), included in backups; family messages carry only the brand.

**Meals**
- F8b. Metric or US units and Ft, €, $, £ with an editable rate; stored data does not change.
- F8c. An icon for the kind of product when there is no photo.
- F8d. Optional shared list in the family’s own Firebase project: join by invite (message or QR code), items sync encrypted, a ticked item shows who bought it; product brands and photos are shared too.
- F9. Built-in meals and own recipes, scaled to the family.
- F10. Nutrition per adult serving, estimated ingredient price.
- F11. Swap and edit ingredients, restore the original; untouched lines keep their serving size.
- F12. Add picked meals' ingredients to the list, skipping what is at home (named in Hungarian or English).
- F13. Meal ideas from ticked ingredients.

**Diets**
- F14. Vegetarian, vegan, dairy-, lactose-, egg-, gluten-, nut- and pork-free adaptation.
- F14b. Dictation of several items in one go; several named shopping lists shared with the family; selectable units; separate brand and type/size; AI help on the list.
- F14a. Cooking instructions for every recipe (editable); a single recipe can be passed on by QR code or message, without the shopping list.
- F15. A free-from label only when every ingredient is known and fits; otherwise a warning.

**Sharing and data**
- F16. Send list, deletions and own recipes as a message; merge.
- F17. Back up to file and restore, with undo.
- F18. Home-screen widget with ticking.

**AI planner and updates**
- F19. Claude or ChatGPT with your own key; the answer is added only after approval.
- F20. A running request survives screen rotation.
- F21. Update check at start and on demand; the app asks for the install permission first, shows why an install failed and offers a browser download.
- F22. The home screen shows the next step (load the weekly list, start, continue), with one-tap and dictated additions.
- F23. Separate Shop and My lists tabs; in-app help by topic.
- Saved lists (7.9): named lists are templates that shopping never changes; their items are copied to the Shopping list without doubling; they can be renamed, copied, emptied and deleted; past trips can be named, dated and deleted.
- Item notes and new-item notice (8.0): an item can carry a short note that is shared with it; while the app is open, items the family has just added to the Shopping list are shown on the Shop tab until acknowledged. No chat and no background notifications.

### Non-functional requirements
- **Offline:** list and meals work without internet.
- **Languages:** Hungarian and English.
- **Ergonomics:** large touch targets, input bar within thumb reach, light and dark theme.
- **Data safety:** saving is atomic, so an interruption does not corrupt the file.
- **Secrets:** API keys encrypted with Android Keystore, excluded from backups and messages; only visible ASCII is accepted.
- **Updates:** HTTPS only, verified SHA-256 fingerprint, user approval.
- **Privacy:** no server of its own, no account, ads or tracking; the shared list (if enabled) is stored encrypted in the family’s own Firebase project. If Android backup is on, the list and settings may be included in it.

### Limitations
- Automatic sync needs the family's own Firebase project; changes show while the app is running.
- Prices and nutrition are estimates; prices are in forints.
- Free-from labels are based on ingredient names and do not replace reading the packaging.
- Deletions travel with family messages for 30 days.
- Some messengers may split a very long family message.

### Screenshots

<table>
<tr><td align="center"><img src="images/en/home.png" width="190" alt="Home"><br><sub>Home</sub></td><td align="center"><img src="images/en/lists.png" width="190" alt="My lists"><br><sub>My lists</sub></td><td align="center"><img src="images/en/home-shopping.png" width="190" alt="While shopping"><br><sub>While shopping</sub></td><td align="center"><img src="images/en/saved.png" width="190" alt="Saved list"><br><sub>Saved list</sub></td></tr>
<tr><td align="center"><img src="images/en/list.png" width="190" alt="Shopping list"><br><sub>Shopping list</sub></td><td align="center"><img src="images/en/bought.png" width="190" alt="Who bought it"><br><sub>Who bought it</sub></td><td align="center"><img src="images/en/meals.png" width="190" alt="Weekly meals"><br><sub>Weekly meals</sub></td><td align="center"><img src="images/en/details.png" width="190" alt="Meal details"><br><sub>Meal details</sub></td></tr>
<tr><td align="center"><img src="images/en/sync.png" width="190" alt="Shared list setup"><br><sub>Shared list setup</sub></td><td align="center"><img src="images/en/join.png" width="190" alt="Joining by invite"><br><sub>Joining by invite</sub></td><td align="center"><img src="images/en/units.png" width="190" alt="Units and currency"><br><sub>Units and currency</sub></td><td align="center"><img src="images/en/dark-list.png" width="190" alt="Dark list"><br><sub>Dark list</sub></td></tr>
</table>

---

## Magyar

### Cél és felhasználók
Család (felnőttek és gyerekek) heti étkezésének és bevásárlásának tervezése egy vagy több Android telefonon, saját szerver nélkül.

### Rendszerkövetelmények
| | |
|---|---|
| Operációs rendszer | Android 10 (API 29) vagy újabb; iPhone-on nem fut |
| Letöltés | kb. 7 MB |
| Internet | csak a frissítéshez és az AI tervezőhöz |
| Diktálás | a telefon beszédfelismerője |
| AI tervező | saját Claude vagy ChatGPT API-kulcs |
| Telepítés | APK, a Play Áruházon kívül |

### Engedélyek
| Engedély | Miért |
|---|---|
| Internet | frissítés, AI tervező |
| Alkalmazás telepítése | saját frissítés; minden telepítést a felhasználó hagy jóvá |
| Hálózat állapota, ébren tartás, indulás bekapcsoláskor, előtérszolgáltatás | a kezdőképernyős widget működéséhez |

### Funkcionális követelmények
**Lista**
- F1. Tétel felvétele gépeléssel vagy diktálással, több tétel egyszerre.
- F2. Mennyiség és mértékegység felismerése; mennyiség nélkül a termék szokásos egysége (tej 1 l, krumpli 1 kg), különben 1 darab; darabáru egészre kerekítve.
- F3. Azonos tételek összeadása.
- F4. Családtag-jelölés (Apa, Anya, Gyerek).
- F5. Csoportosítás polcsorok szerint, összecsukható, átszínezhető kártyákon.
- F6. Kipipálás, szerkesztés, törlés visszavonással; a visszavonás nem érinti a közben felvett tételeket.
- F7. Becsült ár és kalória tételenként, becsült végösszeg.
- F8. Vásárlás lezárása; az utolsó 30 vásárlás visszakereshető.
- F8a. Termékenként márka és kis fotó (kamera vagy galéria), a fájlba mentés része; a családi üzenet csak a márkát viszi.

**Ételek**
- F8b. Metrikus vagy angolszász mértékegység és Ft, €, $, £ pénznem, átírható árfolyammal; a tárolt adat nem változik.
- F8c. Saját fotó híján a termék fajtájára utaló ikon.
- F8d. Választható közös lista a család saját Firebase projektjével: meghívóval (üzenet vagy QR-kód) lehet csatlakozni, a tételek titkosítva szinkronizálnak, a kipipált tételnél látszik, ki vette meg; a termékek márkája és fotója is közös.
- F9. Beépített ételek és saját receptek, a család létszámára számolva.
- F10. Tápérték egy felnőtt adagra, hozzávalók becsült ára.
- F11. Hozzávaló cseréje és átírása, az eredeti visszaállítható; változatlan sor adagja nem módosul.
- F12. Kijelölt ételek hozzávalói a listára, az itthon lévők nélkül (magyarul vagy angolul megadva).
- F13. Ételötlet a bepipált alapanyagokból.

**Étrend**
- F14. Húsmentes, vegán, tejmentes, laktózmentes, tojásmentes, gluténmentes, dió- és mogyorómentes, sertésmentes átalakítás.
- F14b. Több tétel egyben diktálható; több, névvel ellátott, a családdal közös bevásárlólista; választható mértékegység; külön márka és típus/kiszerelés; AI-segítség a listánál.
- F14a. Minden recepthez elkészítési leírás (átírható); egy recept QR-kóddal vagy üzenetben átadható, a bevásárlólista nélkül.
- F15. Mentes címke csak akkor, ha minden hozzávaló ismert és megfelel; egyébként figyelmeztetés.

**Megosztás és adatok**
- F16. Lista, törlések és saját receptek küldése üzenetben, összefésülés.
- F17. Mentés fájlba és visszaállítás, visszavonási lehetőséggel.
- F18. Kezdőképernyős widget pipálással.

**AI tervező és frissítés**
- F19. Claude vagy ChatGPT saját kulccsal; a válasz csak jóváhagyás után kerül a listára.
- F20. A folyamatban lévő kérés a képernyő elforgatását is túléli.
- F21. Frissítés keresése induláskor és kézzel; az app előbb kéri a telepítési engedélyt, kiírja, miért nem sikerült a telepítés, és böngészős letöltést kínál.
- F22. A kezdőlap a következő teendőt mutatja (heti lista betöltése, indulás, folytatás), egykoppintásos és diktált felvétellel.
- F23. Külön Bevásárlás és Listáim fül; témakörös súgó az appban.
- Mentett listák (7.9): a névvel ellátott listák sablonok, a vásárlás nem módosítja őket; tételeik duplázás nélkül másolhatók a Bevásárlólistára; átnevezhetők, másolhatók, kiüríthetők, törölhetők; a korábbi vásárlások elnevezhetők, dátumozhatók, törölhetők.
- Megjegyzés és új tétel jelzése (8.0): a tételhez rövid megjegyzés írható, amely vele együtt szinkronizálódik; nyitott appnál a család által most felírt tételek a Bevásárlás fülön látszanak a nyugtázásig. Csevegés és háttérértesítés nincs.

### Nem funkcionális követelmények
- **Offline:** a lista és az ételek internet nélkül működnek.
- **Nyelv:** magyar és angol.
- **Kezelhetőség:** nagy érintési felületek, egy kézzel elérhető beviteli sáv, világos és sötét téma.
- **Adatbiztonság:** a mentés egy lépésben történik, félbeszakadás nem rontja el a fájlt.
- **Titkok:** az API-kulcs Android Keystore-ral titkosítva, mentésből és üzenetből kihagyva; kulcsban csak látható ASCII karakter lehet.
- **Frissítés:** csak HTTPS, ellenőrzött SHA-256 ujjlenyomat, felhasználói jóváhagyás.
- **Adatvédelem:** nincs saját szerver, fiók, reklám és követés; a közös lista (ha bekapcsolják) titkosítva a család saját Firebase projektjében van. Ha az Android biztonsági mentése be van kapcsolva, a lista és a beállítások abba is bekerülhetnek.

### Korlátok
- Az automatikus szinkronhoz a család saját Firebase projektje kell; a változás akkor látszik, amikor az app fut.
- Az árak és tápértékek becslések; az árak forintban értendők.
- A mentes jelölés a hozzávalók nevén alapul, nem helyettesíti a csomagolás elolvasását.
- A törlések 30 napig terjednek a családi üzenettel.
- A nagyon hosszú családi üzenetet egyes üzenetküldők szétvághatják.

### Képernyőképek

<table>
<tr><td align="center"><img src="images/hu/home.png" width="190" alt="Kezdőlap"><br><sub>Kezdőlap</sub></td><td align="center"><img src="images/hu/lists.png" width="190" alt="Listáim"><br><sub>Listáim</sub></td><td align="center"><img src="images/hu/home-shopping.png" width="190" alt="Vásárlás közben"><br><sub>Vásárlás közben</sub></td><td align="center"><img src="images/hu/saved.png" width="190" alt="Mentett lista"><br><sub>Mentett lista</sub></td></tr>
<tr><td align="center"><img src="images/hu/list.png" width="190" alt="Bevásárlólista"><br><sub>Bevásárlólista</sub></td><td align="center"><img src="images/hu/bought.png" width="190" alt="Ki vette meg"><br><sub>Ki vette meg</sub></td><td align="center"><img src="images/hu/meals.png" width="190" alt="Heti ételek"><br><sub>Heti ételek</sub></td><td align="center"><img src="images/hu/details.png" width="190" alt="Étel részletei"><br><sub>Étel részletei</sub></td></tr>
<tr><td align="center"><img src="images/hu/sync.png" width="190" alt="Közös lista beállítása"><br><sub>Közös lista beállítása</sub></td><td align="center"><img src="images/hu/join.png" width="190" alt="Csatlakozás meghívóval"><br><sub>Csatlakozás meghívóval</sub></td><td align="center"><img src="images/hu/units.png" width="190" alt="Mértékegység és pénznem"><br><sub>Mértékegység és pénznem</sub></td><td align="center"><img src="images/hu/dark-list.png" width="190" alt="Sötét lista"><br><sub>Sötét lista</sub></td></tr>
</table>
