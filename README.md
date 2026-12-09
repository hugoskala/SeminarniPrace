# Záchrana z neznámé soustavy

**Autoři:**
- Jan Hugo Skála
- Matěj Havlík
- Michal Doubek
- Michal Horák

Seminární práce v jazyce Java. Textová adventura, ve které hráč jako pilot poškozené průzkumné lodi prozkoumává pět planet (Atlantis, Amazon, Pyros, Cryonis a Brrakis), řeší lokální překážky a hádanky, hospodaří s palivem a sbírá čtyři moduly superpohonu, aby mohl loď opravit a uniknout ze soustavy.

## Požadavky a spuštění

Projekt používá **Java 21+** a **Maven**.

```bash
# Spuštění jednotkových testů
mvn test

# Spuštění hry v terminálu
mvn compile exec:java
```

Aplikaci lze také spustit přímo přes hlavní třídu `cz.vse.zachrana.Main` v IDE (např. IntelliJ IDEA).

## Základní příkazy

Hra podporuje vstupy bez diakritiky, běžné předložky i alternativní tvary příkazů.

| Příkaz | Popis |
| --- | --- |
| `prozkoumat [cíl]` | Prozkoumá aktuální lokalitu nebo vybraný objekt, postavu či předmět |
| `mapa` | Zobrazí galaktickou mapu soustavy, sken zdrojů a stav paliva |
| `let <cíl>` | Přelet z Lodního můstku na planetu (-1 palivo) nebo návrat `let mustek` (0 paliva) |
| `mluv [postava]` | Zahájí rozhovor s postavou v aktuální lokalitě |
| `pouzij <předmět>` | Použije předmět z inventáře (např. palivo) nebo ampuli na Amazonu |
| `inventar` / `stav` / `ukoly` | Zobrazí inventář, stav lodi nebo palubní deník úkolů |
| `oprav` / `odlet` | Namontuje 4 moduly superpohonu a odletí ze soustavy |
| `uloz [soubor]` / `nacti [soubor]` | Uloží nebo načte rozehranou hru do JSON (výchozí `savegame.json`) |
| `napoveda [tip \| vse]` | Zobrazí kontextovou nápovědu, tip k aktuální situaci nebo všechny příkazy |
| `konec` | Ukončí hru |

Speciální akce na planetách: `ponor`, `vyplav`, `vlevo` / `vpravo` (Atlantis), `zadej <kód>` (Pyros), `stiskni <deska>` (Cryonis), `jdi <cíl>` (Brrakis, Atlantis).

## Struktura projektu (`cz.vse.zachrana`)

- `model/` – doménové entity (`Location`, `Item`, `Npc`, `Quest`, `WorldDefinition`) a běhový stav (`GameState`, `Inventory`)
- `command/` – rozhraní `Command` a jednotlivé textové příkazy (Command pattern)
- `puzzle/` – hádanky a překážky pěti planet (`AtlantisDivePuzzle`, `AmazonVirusPuzzle`, `PyrosShelterPuzzle`, `CryonisTemplePuzzle`, `BrrakisDesertPuzzle`)
- `io/` – načítání definice světa (`WorldLoader`) a ukládání/načítání změn stavu do JSON (`JsonSaveManager`, `SaveData`)
- `engine/` – parser příkazů (`CommandParser`), normalizace českého textu (`TextNormalizer`) a herní smyčka (`GameEngine`)
- `src/main/resources/data/` – vstupní JSON data světa (`locations.json`, `items.json`, `npcs.json`, `quests.json`)
