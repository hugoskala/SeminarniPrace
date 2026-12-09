package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.io.GameStorage;
import cz.vse.zachrana.model.GameState;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Příkaz pro načtení uloženého stavu hry ze souboru přes GameStorage. */
public class LoadCommand implements Command {

    private final GameStorage storage;
    private final Path defaultSavePath;

    public LoadCommand(GameStorage storage) {
        this(storage, SaveCommand.DEFAULT_SAVE_PATH);
    }

    public LoadCommand(GameStorage storage, Path defaultSavePath) {
        this.storage = Objects.requireNonNull(storage, "GameStorage nesmí být null.");
        this.defaultSavePath = Objects.requireNonNull(defaultSavePath, "Výchozí cesta nesmí být null.");
    }

    @Override
    public String getName() {
        return "nacti";
    }

    @Override
    public List<String> getAliases() {
        return List.of("load");
    }

    @Override
    public String getDescription() {
        return "Načte uložený stav hry ze souboru (výchozí: " + defaultSavePath + ").";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (state == null) {
            return "Hru nelze načíst: chybí cílový stav hry.";
        }
        try {
            Path targetPath = resolvePath(args);
            GameState loaded = storage.load(targetPath);
            if (loaded == null) {
                return "Nepodařilo se načíst hru: uložený stav je prázdný.";
            }
            state.copyFrom(loaded);
            return "Hra byla načtena ze souboru '" + targetPath + "'.";
        } catch (InvalidPathException e) {
            return "Nepodařilo se načíst hru: neplatná cesta k souboru '" + e.getInput() + "'.";
        } catch (IOException | IllegalArgumentException e) {
            return "Nepodařilo se načíst hru: " + e.getMessage();
        }
    }

    private Path resolvePath(String[] args) {
        String arg = CommandParser.joinArgs(args);
        return arg.isEmpty() ? defaultSavePath : Path.of(arg);
    }
}
