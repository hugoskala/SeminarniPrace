# Záchrana z neznámé soustavy

Seminární práce v jazyce Java. Textová adventura, kde hráč jako pilot poškozené průzkumné lodi prozkoumává pět planet, sbírá součástky pohonu a snaží se opravit loď a uniknout ze soustavy.

## Požadavky a spuštění

Projekt používá Java 21+ a Maven.

```bash
# Spuštění testů
mvn test

# Spuštění aplikace
mvn compile exec:java
```

## Struktura projektu (`cz.vse.zachrana`)

- `model/` - herní entity, stavy a běhový stav hry
- `command/` - rozhraní a třídy pro textové příkazy
- `puzzle/` - hádanky a překážky jednotlivých planet
- `io/` - načítání JSON dat a ukládání/načítání rozehrané hry
- `engine/` - parser příkazů, normalizace textu a herní smyčka
- `src/main/resources/data/` - vstupní JSON soubory se světem hry

## Rozdělení větví v týmu

- `feature/domain-model` - doménové třídy (`model/`) a JSON data
- `feature/engine-commands` - herní smyčka (`engine/`) a příkazy (`command/`)
- `feature/planet-puzzles` - hádanky pro Atlantlis, Amazon, Pyros, Cryonis a Brrakis (`puzzle/`)
- `feature/persistence-io` - načítání světa a ukládání/načítání pozice (`io/`)
