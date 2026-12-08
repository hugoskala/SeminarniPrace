package cz.vse.zachrana.io;

import cz.vse.zachrana.model.GameState;
import java.io.IOException;
import java.nio.file.Path;

/** Rozhraní pro ukládání a načítání hry. */
public interface GameStorage {

    // Uloží stav hry do souboru
    void save(GameState state, Path filePath) throws IOException;

    // Načte uložený stav hry ze souboru
    GameState load(Path filePath) throws IOException;
}
