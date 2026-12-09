package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.io.GameStorage;
import cz.vse.zachrana.model.GameState;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Příkaz pro uložení aktuálního stavu hry do souboru přes GameStorage. */
public class SaveCommand implements Command {

    public static final Path DEFAULT_SAVE_PATH = Path.of("savegame.json");

    private final GameStorage storage;
    private final Path defaultSavePath;

    public SaveCommand(GameStorage storage) {
        this(storage, DEFAULT_SAVE_PATH);
    }

    public SaveCommand(GameStorage storage, Path defaultSavePath) {
        this.storage = Objects.requireNonNull(storage, "GameStorage nesmí být null.");
        this.defaultSavePath = Objects.requireNonNull(defaultSavePath, "Výchozí cesta nesmí být null.");
    }

    @Override
    public String getName() {
        return "uloz";
    }

    @Override
    public List<String> getAliases() {
        return List.of("save");
    }

    @Override
    public String getDescription() {
        return "Uloží aktuální stav hry do souboru (výchozí: " + defaultSavePath + ").";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (state == null) {
            return "Hru nelze uložit: chybí stav hry.";
        }
        try {
            Path targetPath = resolvePath(args);
            storage.save(state, targetPath);
            return "Hra byla uložena do souboru '" + targetPath + "'.";
        } catch (InvalidPathException e) {
            return "Nepodařilo se uložit hru: neplatná cesta k souboru '" + e.getInput() + "'.";
        } catch (IOException | IllegalArgumentException e) {
            return "Nepodařilo se uložit hru: " + e.getMessage();
        }
    }

    private Path resolvePath(String[] args) {
        String arg = CommandParser.joinArgs(args);
        return arg.isEmpty() ? defaultSavePath : Path.of(arg);
    }
}
