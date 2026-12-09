package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.GameEngine;
import cz.vse.zachrana.io.GameStorage;
import cz.vse.zachrana.io.JsonSaveManager;
import cz.vse.zachrana.io.WorldLoader;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SaveLoadCommandsTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAndLoadCommandsRestoreStateAndOverwriteDirtyChanges() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        GameStorage storage = new JsonSaveManager(world);
        Path defaultSave = tempDir.resolve("default-save.json");

        SaveCommand saveCommand = new SaveCommand(storage, defaultSave);
        LoadCommand loadCommand = new LoadCommand(storage, defaultSave);

        GameState state = new GameState();
        state.setCurrentLocationId("atlantis");
        state.setFuel(1);
        state.setOxygen(2);
        state.addFlag(AtlantisDivePuzzle.FLAG_SOLVED);
        state.getInventory().addItem(world.getItem("kvantovy_kondenzator").orElseThrow());
        state.markItemCollected("kvantovy_kondenzator");

        String saveResponse = saveCommand.execute(new String[0], state);
        assertTrue(Files.exists(defaultSave));
        assertTrue(saveResponse.toLowerCase().contains("uložena"));

        // Změna stavu před načtením musí být po načtení plně přepsána
        state.setCurrentLocationId("pyros");
        state.setFuel(0);
        state.setHasSandwalk(true);
        state.addFlag("extra_flag");
        state.getInventory().addItem(world.getItem("jadro").orElseThrow());
        state.markItemCollected("jadro");

        String loadResponse = loadCommand.execute(new String[0], state);
        assertTrue(loadResponse.toLowerCase().contains("načtena"));
        assertEquals("atlantis", state.getCurrentLocationId());
        assertEquals(1, state.getFuel());
        assertEquals(2, state.getOxygen());
        assertFalse(state.isHasSandwalk());
        assertTrue(state.hasFlag(AtlantisDivePuzzle.FLAG_SOLVED));
        assertFalse(state.hasFlag("extra_flag"));
        assertTrue(state.getInventory().hasItem("kvantovy_kondenzator"));
        assertFalse(state.getInventory().hasItem("jadro"));
        assertFalse(state.isItemCollected("jadro"));
    }

    @Test
    void loadCommandReportsMissingAndCorruptedFilesWithoutCrashing() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        GameStorage storage = new JsonSaveManager(world);
        LoadCommand loadCommand = new LoadCommand(storage);

        GameState state = new GameState();
        state.setCurrentLocationId("amazon");
        state.setFuel(2);

        String missingResponse = assertDoesNotThrow(
                () -> loadCommand.execute(new String[]{tempDir.resolve("missing.json").toString()}, state)
        );
        assertTrue(missingResponse.contains("Nepodařilo se načíst hru"));
        assertEquals("amazon", state.getCurrentLocationId());
        assertEquals(2, state.getFuel());

        Path brokenFile = tempDir.resolve("broken.json");
        Files.writeString(brokenFile, "{corrupted json");
        String brokenResponse = assertDoesNotThrow(
                () -> loadCommand.execute(new String[]{brokenFile.toString()}, state)
        );
        assertTrue(brokenResponse.contains("Nepodařilo se načíst hru"));
        assertEquals("amazon", state.getCurrentLocationId());
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }

    @Test
    void saveCommandReportsIOExceptionWithoutCrashing() {
        GameStorage failingStorage = new GameStorage() {
            @Override
            public void save(GameState state, Path filePath) throws IOException {
                throw new IOException("disk je plný");
            }

            @Override
            public GameState load(Path filePath) throws IOException {
                throw new IOException("nelze číst");
            }
        };

        SaveCommand saveCommand = new SaveCommand(failingStorage);
        String response = assertDoesNotThrow(() -> saveCommand.execute(new String[0], new GameState()));
        assertTrue(response.contains("Nepodařilo se uložit hru"));
        assertTrue(response.contains("disk je plný"));
    }

    @Test
    void engineProcessesUlozAndNactiCommands() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        GameState state = new GameState();
        GameEngine engine = new GameEngine(world, PuzzleRegistry.createDefault(), state);

        Path customSave = tempDir.resolve("engine-save.json");
        state.setCurrentLocationId("cryonis");
        state.setFuel(2);

        String saveOut = engine.processLine("uloz " + customSave);
        assertTrue(saveOut.toLowerCase().contains("uložena"));
        assertTrue(Files.exists(customSave));

        state.setCurrentLocationId("lodni_mustek");
        state.setFuel(3);

        String loadOut = engine.processLine("nacti " + customSave);
        assertTrue(loadOut.toLowerCase().contains("načtena"));
        assertEquals("cryonis", state.getCurrentLocationId());
        assertEquals(2, state.getFuel());

        String missingOut = engine.processLine("nacti " + tempDir.resolve("neexistuje.json"));
        assertTrue(missingOut.contains("Nepodařilo se načíst hru"));
    }

    @Test
    void loadResetsRuntimePuzzleStateAndPreservesFilenameDiacritics() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        GameState state = new GameState();
        PuzzleRegistry puzzles = PuzzleRegistry.createDefault();
        GameEngine engine = new GameEngine(world, puzzles, state);

        Path customSave = tempDir.resolve("MojePozice_Žluťoučký.json");
        state.setCurrentLocationId("pyros");
        state.setFuel(2);

        String saveOut = engine.processLine("uloz " + customSave);
        assertTrue(saveOut.toLowerCase().contains("uložena"));
        assertTrue(Files.exists(customSave));

        // 2 neplatné pokusy na Pyrosu
        engine.processLine("zadej 1111");
        engine.processLine("zadej 2222");

        // Po načtení musí být pokusy resetované zpět na 3
        String loadOut = engine.processLine("nacti " + customSave);
        assertTrue(loadOut.toLowerCase().contains("načtena"));

        engine.processLine("zadej 3333");
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }
}
