# ZoShop – követelmények · requirements (7.3)

[Magyar](#magyar) · [English](#english)

## Magyar

### Cél és felhasználók
Család (felnőttek és gyerekek) heti étkezésének és bevásárlásának tervezése egy vagy több Android telefonon, szerver nélkül.

### Rendszerkövetelmények
| | |
|---|---|
| Operációs rendszer | Android 10 (API 29) vagy újabb; iPhone-on nem fut |
| Letöltés | kb. 4 MB |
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
- F2. Mennyiség és mértékegység felismerése; mennyiség nélkül 1 darab; darabáru egészre kerekítve.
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
- F9. Beépített ételek és saját receptek, a család létszámára számolva.
- F10. Tápérték egy felnőtt adagra, hozzávalók becsült ára.
- F11. Hozzávaló cseréje és átírása, az eredeti visszaállítható; változatlan sor adagja nem módosul.
- F12. Kijelölt ételek hozzávalói a listára, az itthon lévők nélkül (magyarul vagy angolul megadva).
- F13. Ételötlet a bepipált alapanyagokból.

**Étrend**
- F14. Húsmentes, tejmentes, laktózmentes, tojásmentes, gluténmentes átalakítás.
- F15. Mentes címke csak akkor, ha minden hozzávaló ismert és megfelel; egyébként figyelmeztetés.

**Megosztás és adatok**
- F16. Lista, törlések és saját receptek küldése üzenetben, összefésülés.
- F17. Mentés fájlba és visszaállítás, visszavonási lehetőséggel.
- F18. Kezdőképernyős widget pipálással.

**AI tervező és frissítés**
- F19. Claude vagy ChatGPT saját kulccsal; a válasz csak jóváhagyás után kerül a listára.
- F20. A folyamatban lévő kérés a képernyő elforgatását is túléli.
- F21. Frissítés keresése induláskor és kézzel.

### Nem funkcionális követelmények
- **Offline:** a lista és az ételek internet nélkül működnek.
- **Nyelv:** magyar és angol.
- **Kezelhetőség:** nagy érintési felületek, egy kézzel elérhető beviteli sáv, világos és sötét téma.
- **Adatbiztonság:** a mentés egy lépésben történik, félbeszakadás nem rontja el a fájlt.
- **Titkok:** az API-kulcs Android Keystore-ral titkosítva, mentésből és üzenetből kihagyva; kulcsban csak látható ASCII karakter lehet.
- **Frissítés:** csak HTTPS, ellenőrzött SHA-256 ujjlenyomat, felhasználói jóváhagyás.
- **Adatvédelem:** nincs szerver, fiók, reklám és követés. Ha az Android biztonsági mentése be van kapcsolva, a lista és a beállítások abba is bekerülhetnek.

### Korlátok
- Nincs automatikus szinkron a telefonok között.
- Az árak és tápértékek becslések; az árak forintban értendők.
- A mentes jelölés a hozzávalók nevén alapul, nem helyettesíti a csomagolás elolvasását.
- A törlések 30 napig terjednek a családi üzenettel.
- A nagyon hosszú családi üzenetet egyes üzenetküldők szétvághatják.

## English

### Purpose and users
Planning a family's (adults and children) weekly meals and shopping on one or more Android phones, without a server.

### System requirements
| | |
|---|---|
| Operating system | Android 10 (API 29) or newer; does not run on iPhone |
| Download | about 4 MB |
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
- F2. Recognise quantity and unit; no quantity means one; pieces round up.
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
- F9. Built-in meals and own recipes, scaled to the family.
- F10. Nutrition per adult serving, estimated ingredient price.
- F11. Swap and edit ingredients, restore the original; untouched lines keep their serving size.
- F12. Add picked meals' ingredients to the list, skipping what is at home (named in Hungarian or English).
- F13. Meal ideas from ticked ingredients.

**Diets**
- F14. Vegetarian, dairy-, lactose-, egg- and gluten-free adaptation.
- F15. A free-from label only when every ingredient is known and fits; otherwise a warning.

**Sharing and data**
- F16. Send list, deletions and own recipes as a message; merge.
- F17. Back up to file and restore, with undo.
- F18. Home-screen widget with ticking.

**AI planner and updates**
- F19. Claude or ChatGPT with your own key; the answer is added only after approval.
- F20. A running request survives screen rotation.
- F21. Update check at start and on demand.

### Non-functional requirements
- **Offline:** list and meals work without internet.
- **Languages:** Hungarian and English.
- **Ergonomics:** large touch targets, input bar within thumb reach, light and dark theme.
- **Data safety:** saving is atomic, so an interruption does not corrupt the file.
- **Secrets:** API keys encrypted with Android Keystore, excluded from backups and messages; only visible ASCII is accepted.
- **Updates:** HTTPS only, verified SHA-256 fingerprint, user approval.
- **Privacy:** no server, account, ads or tracking. If Android backup is on, the list and settings may be included in it.

### Limitations
- No automatic sync between phones.
- Prices and nutrition are estimates; prices are in forints.
- Free-from labels are based on ingredient names and do not replace reading the packaging.
- Deletions travel with family messages for 30 days.
- Some messengers may split a very long family message.
