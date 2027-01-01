# ZoShop – architecture and diagrams · architektúra és ábrák

[English](#english) · [Magyar](#magyar)

## English

### Architecture

```mermaid
flowchart LR
  subgraph phone["Android phone"]
    ui["Screens (Jetpack Compose)<br>Home, Meals, Shop, My lists, Settings"]
    widget["Home screen widget (Glance)"]
    logic["Rules<br>lists, quantities, diets, prices"]
    store["Store<br>the single state, saves every change"]
    file[("kosar.json and photos")]
    keys[("Secrets encrypted with<br>Android Keystore")]
    sync["Shared list sync"]
    ai["AI planner and help"]
    upd["Updater"]
    sys["Android services<br>speech, read aloud, QR scanner"]
  end
  fire[("Family's own Firebase<br>Firestore")]
  llm["Claude or ChatGPT<br>with your own key"]
  gh["GitHub Releases"]
  msg["Messenger or e-mail"]
  file2[("Backup file")]
  ui --> logic
  ui --> store
  widget --> store
  store --> logic
  store --> file
  store <--> sync
  sync <-- "encrypted items" --> fire
  sync --> keys
  ui --> ai
  ai --> keys
  ai -- "HTTPS" --> llm
  ui --> upd
  upd -- "HTTPS" --> gh
  ui --> sys
  ui <-- "list as a message" --> msg
  ui <--> file2
```

The app has no server of its own. Everything works on the phone; the outside connections are optional, apart from the update check.

### Flow: weekly shopping

```mermaid
flowchart TD
  a(["Open ZoShop"]) --> b{"Anything on the shopping list?"}
  b -- "No" --> c["Load a saved list"]
  b -- "Yes" --> e
  s[("Saved lists: Weekly, Monthly<br>never changed by shopping")] -- "copy, no doubling" --> c
  c --> e["Shopping list"]
  x["Type, dictate, or add<br>ingredients of meals"] --> e
  e --> f["Start shopping"]
  f --> g["Tap items into the basket"]
  g --> h{"Done?"}
  h -- "No" --> g
  h -- "Yes" --> i["Finish trip"]
  i --> j[("Past trips")]
  j -. "Add again" .-> e
```

### Flow: shared list sync

```mermaid
sequenceDiagram
  participant A as Phone A
  participant F as Family's Firebase
  participant B as Phone B
  A->>A: Tick, edit or delete an item
  A->>F: Encrypted item with a timestamp
  F-->>B: Change arrives
  B->>B: The newer version wins
  B->>F: Sends only what is newer here
  F-->>A: Change arrives
  Note over A,B: Without signal changes wait and are sent later
```

### Flow: app update

```mermaid
flowchart TD
  a["At start: read update.json"] --> b{"Newer version?"}
  b -- "No" --> z(["Keep using the app"])
  b -- "Yes" --> c{"Your choice"}
  c -- "Later" --> z
  c -- "In browser" --> br["Browser downloads the APK"]
  c -- "Update" --> p{"Allowed to install?"}
  p -- "No" --> set["Allow it in the phone settings"] --> c
  p -- "Yes" --> dl["Download the APK"]
  dl --> h{"SHA-256 matches?"}
  h -- "No" --> err["Show the error, install nothing"]
  h -- "Yes" --> ok["You approve the install"]
  ok --> z
  br --> ok
```

### Use cases

```mermaid
flowchart LR
  m(("Family member"))
  o(("List starter"))
  g(("Guest"))
  subgraph app["ZoShop"]
    u1(["Keep a shopping list"])
    u2(["Keep saved lists"])
    u3(["Dictate items"])
    u4(["Plan meals and diets"])
    u5(["See who bought what"])
    u6(["Back up and restore"])
    u7(["Set up the shared list and invite"])
    u8(["Pass on a recipe by QR code"])
    u9(["Scan and save a recipe"])
  end
  m --> u1
  m --> u2
  m --> u3
  m --> u4
  m --> u5
  m --> u6
  o --> u7
  m --> u8
  g --> u9
  g --> u1
```

### Code layout

| Package | Content |
|---|---|
| `app.zoshop` | Entry points: activity, widget, install receiver |
| `model/` | Rules and plain data logic: lists, quantities, diets, prices, language |
| `data/` | Saved state, backup and share formats, product data |
| `sync/` | The family's shared list |
| `ai/` | AI planner and questions |
| `ui/` | Screens and theme |
| `update/` | Update check and install |

---

## Magyar

### Architektúra

```mermaid
flowchart LR
  subgraph phone["Android telefon"]
    ui["Képernyők (Jetpack Compose)<br>Kezdőlap, Ételek, Bevásárlás, Listáim, Beállítások"]
    widget["Kezdőképernyős widget (Glance)"]
    logic["Szabályok<br>listák, mennyiségek, étrend, árak"]
    store["Store<br>egyetlen állapot, minden változást ment"]
    file[("kosar.json és fotók")]
    keys[("Titkok Android Keystore-ral<br>titkosítva")]
    sync["Közös lista szinkron"]
    ai["AI tervező és segítség"]
    upd["Frissítő"]
    sys["Android szolgáltatások<br>diktálás, felolvasás, QR-olvasó"]
  end
  fire[("A család saját Firebase-e<br>Firestore")]
  llm["Claude vagy ChatGPT<br>saját kulccsal"]
  gh["GitHub Releases"]
  msg["Üzenetküldő vagy e-mail"]
  file2[("Mentési fájl")]
  ui --> logic
  ui --> store
  widget --> store
  store --> logic
  store --> file
  store <--> sync
  sync <-- "titkosított tételek" --> fire
  sync --> keys
  ui --> ai
  ai --> keys
  ai -- "HTTPS" --> llm
  ui --> upd
  upd -- "HTTPS" --> gh
  ui --> sys
  ui <-- "lista üzenetben" --> msg
  ui <--> file2
```

Az appnak nincs saját szervere. Minden a telefonon működik; a külső kapcsolatok a frissítés keresésén kívül nem kötelezők.

### Folyamat: heti bevásárlás

```mermaid
flowchart TD
  a(["ZoShop megnyitása"]) --> b{"Van valami a bevásárlólistán?"}
  b -- "Nem" --> c["Mentett lista betöltése"]
  b -- "Igen" --> e
  s[("Mentett listák: Heti, Havi<br>a vásárlás nem módosítja")] -- "másolás, duplázás nélkül" --> c
  c --> e["Bevásárlólista"]
  x["Beírás, diktálás, vagy ételek<br>hozzávalói"] --> e
  e --> f["Indulok vásárolni"]
  f --> g["Koppintás: kosárba"]
  g --> h{"Megvan minden?"}
  h -- "Nem" --> g
  h -- "Igen" --> i["Vásárlás kész"]
  i --> j[("Korábbi vásárlások")]
  j -. "Újra a listára" .-> e
```

### Folyamat: közös lista szinkron

```mermaid
sequenceDiagram
  participant A as A telefon
  participant F as A család Firebase-e
  participant B as B telefon
  A->>A: Pipa, módosítás vagy törlés
  A->>F: Titkosított tétel időbélyeggel
  F-->>B: Megérkezik a változás
  B->>B: Az újabb változat nyer
  B->>F: Csak azt küldi, ami nála újabb
  F-->>A: Megérkezik a változás
  Note over A,B: Térerő nélkül a változás vár, és később megy el
```

### Folyamat: frissítés

```mermaid
flowchart TD
  a["Induláskor: update.json olvasása"] --> b{"Van újabb verzió?"}
  b -- "Nem" --> z(["Az app használható tovább"])
  b -- "Igen" --> c{"Mit választasz?"}
  c -- "Később" --> z
  c -- "Böngészőben" --> br["A böngésző letölti az APK-t"]
  c -- "Frissítés" --> p{"Telepíthet a ZoShop?"}
  p -- "Nem" --> set["Engedélyezés a telefon beállításaiban"] --> c
  p -- "Igen" --> dl["APK letöltése"]
  dl --> h{"Egyezik az SHA-256?"}
  h -- "Nem" --> err["Hibaüzenet, nem telepít"]
  h -- "Igen" --> ok["A telepítést jóváhagyod"]
  ok --> z
  br --> ok
```

### Használati esetek

```mermaid
flowchart LR
  m(("Családtag"))
  o(("Lista indítója"))
  g(("Vendég"))
  subgraph app["ZoShop"]
    u1(["Bevásárlólista vezetése"])
    u2(["Mentett listák"])
    u3(["Tételek bediktálása"])
    u4(["Ételek és étrend tervezése"])
    u5(["Látni, ki mit vett meg"])
    u6(["Mentés és visszaállítás"])
    u7(["Közös lista beállítása, meghívás"])
    u8(["Recept átadása QR-kóddal"])
    u9(["Recept beolvasása és mentése"])
  end
  m --> u1
  m --> u2
  m --> u3
  m --> u4
  m --> u5
  m --> u6
  o --> u7
  m --> u8
  g --> u9
  g --> u1
```

### A kód felépítése

| Csomag | Tartalom |
|---|---|
| `app.zoshop` | Belépési pontok: activity, widget, telepítés-figyelő |
| `model/` | Szabályok és tiszta adatlogika: listák, mennyiségek, étrend, árak, nyelv |
| `data/` | Mentett állapot, mentés és megosztás formátuma, termékadatok |
| `sync/` | A család közös listája |
| `ai/` | AI tervező és kérdések |
| `ui/` | Képernyők és téma |
| `update/` | Frissítés keresése és telepítése |
