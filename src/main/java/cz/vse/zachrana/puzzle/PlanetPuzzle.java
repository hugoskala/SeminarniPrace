package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;

import java.util.Optional;

/** Rozhraní pro hádanky a překážky na jednotlivých planetách. */
public interface PlanetPuzzle {

    // ID planety, ke které hádanka patří
    String getPlanetId();

    // Vrací true, pokud je překážka vyřešená
    boolean isSolved(GameState state);

    // Vrátí nápovědu k aktuálnímu postupu
    String getHint(GameState state);

    // Zpracuje akci hráče na planetě
    String handleAction(String action, String target, GameState state);

    // Zpracuje volný textový vstup mimo standardní příkazy (např. odpověď na hádanku)
    default Optional<String> handleFreeInput(String input, GameState state) {
        return Optional.empty();
    }

    // Resetuje rozpracovaný běhový stav hádanky mimo GameState (např. po načtení uložené hry)
    default void resetRuntimeState() {
    }
}
