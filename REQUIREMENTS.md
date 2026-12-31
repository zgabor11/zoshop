# Követelmények · Requirements

## Magyar

**Rendszerkövetelmények**
- Android 10 (API 29) vagy újabb. iPhone-on nem fut.
- Kb. 4 MB letöltés.
- Internet csak a frissítés kereséséhez és az AI tervezőhöz kell.
- Diktáláshoz a telefon beszédfelismerője szükséges.
- AI tervezőhöz saját Claude vagy ChatGPT API-kulcs; a használatot a szolgáltató számlázza.

**Engedélyek:** internet; alkalmazás telepítése (a saját frissítéséhez, minden telepítést a felhasználó hagy jóvá).

**Funkcionális követelmények**
1. Tétel felvétele gépeléssel vagy diktálással, mennyiséggel; kipipálás, szerkesztés, törlés visszavonással.
2. Csoportosítás bolti polcsorok szerint; becsült ár és kalória.
3. Heti ételek kiválasztása, hozzávalók a listára; saját és átírt receptek.
4. Étrend szerinti átalakítás és cserejavaslatok.
5. Ételötlet az itthoni alapanyagokból.
6. Megosztás, mentés és visszaállítás.

**Adatok és biztonság:** az adatok a telefonon maradnak. Az API-kulcs titkosítva tárolódik, és nem kerül a mentésbe vagy a megosztott üzenetbe. A frissítés csak HTTPS-en, ellenőrzött ujjlenyomattal települ.

## English

**System requirements**
- Android 10 (API 29) or newer. Does not run on iPhone.
- About 4 MB download.
- Internet is only needed for update checks and the AI planner.
- Dictation needs a speech recogniser on the phone.
- The AI planner needs your own Claude or ChatGPT API key; the provider bills the usage.

**Permissions:** internet; install packages (for its own updates, every install is approved by you).

**Functional requirements**
1. Add items by typing or dictation, with quantities; tick off, edit, delete with undo.
2. Grouping by supermarket section; estimated price and calories.
3. Pick weekly meals and add ingredients to the list; own and edited recipes.
4. Diet adaptation and substitute suggestions.
5. Meal ideas from what you have at home.
6. Sharing, backup and restore.

**Data and security:** your data stays on the phone. The API key is stored encrypted and is never included in backups or shared messages. Updates are downloaded over HTTPS and checked against a fingerprint.
