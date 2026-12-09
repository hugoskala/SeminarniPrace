package cz.vse.zachrana.io;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.CryonisTemplePuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import cz.vse.zachrana.puzzle.PyrosDronePuzzle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonSaveManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAndLoadPreservesStateItemsAndSolvedPuzzles() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        GameStorage storage = new JsonSaveManager(world);

        GameState state = new GameState();
        state.setCurrentLocationId("pyros");
        state.setFuel(2);
        state.setOxygen(1);
        state.setHasSandwalk(true);
        state.setDriveRepaired(true);
        state.setStatus(GameStatus.RUNNING);

        state.addFlag(AtlantisDivePuzzle.FLAG_SOLVED);
        state.addFlag(AmazonVirusPuzzle.FLAG_CURED);
        state.addFlag(PyrosDronePuzzle.FLAG_DRONE_DIVERTED);
        state.addFlag(CryonisTemplePuzzle.FLAG_DOOR_OPEN);
        state.addFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED);

        Item capacitor = world.getItem("kvantovy_kondenzator").orElseThrow();
        Item cloak = world.getItem("termoizolacni_plast").orElseThrow();
        state.getInventory().addItem(capacitor);
        state.getInventory().addItem(cloak);
        state.markItemCollected("kvantovy_kondenzator");
        state.markItemCollected("termoizolacni_plast");
        state.markItemConsumed("palivo_pyros");

        Path saveFile = tempDir.resolve("nested/save.json");
        storage.save(state, saveFile);

        assertTrue(Files.exists(saveFile));

        // Ověří, že JSON ukládá jen změny (bez definic lokací/NPC)
        JsonNode json = new ObjectMapper().readTree(saveFile.toFile());
        assertEquals("pyros", json.get("currentLocationId").asText());
        assertFalse(json.has("locations"));
        assertFalse(json.has("npcs"));
        assertTrue(json.has("inventoryItemIds"));

        GameState loaded = storage.load(saveFile);

        assertEquals("pyros", loaded.getCurrentLocationId());
        assertEquals(2, loaded.getFuel());
        assertEquals(1, loaded.getOxygen());
        assertTrue(loaded.isHasSandwalk());
        assertTrue(loaded.isDriveRepaired());
        assertEquals(GameStatus.RUNNING, loaded.getStatus());

        assertTrue(loaded.getInventory().hasItem("kvantovy_kondenzator"));
        assertTrue(loaded.getInventory().hasItem("termoizolacni_plast"));
        assertEquals(2, loaded.getInventory().size());

        // Sebrané a spotřebované předměty se nesmí znovu objevit v lokalitách
        List<String> atlantisItems = world.getAvailableItemsAt("atlantis", loaded).stream()
                .map(Item::getId)
                .toList();
        assertFalse(atlantisItems.contains("kvantovy_kondenzator"));

        List<String> pyrosItems = world.getAvailableItemsAt("pyros", loaded).stream()
                .map(Item::getId)
                .toList();
        assertFalse(pyrosItems.contains("palivo_pyros"));
        assertTrue(pyrosItems.contains("jadro"));

        // Vyřešené překážky musí zůstat vyřešené
        PuzzleRegistry puzzles = PuzzleRegistry.createDefault();
        assertTrue(puzzles.find("atlantis").orElseThrow().isSolved(loaded));
        assertTrue(puzzles.find("amazon").orElseThrow().isSolved(loaded));
        assertTrue(puzzles.find("pyros").orElseThrow().isSolved(loaded));
        assertTrue(puzzles.find("cryonis").orElseThrow().isSolved(loaded));
        assertTrue(puzzles.find("brrakis").orElseThrow().isSolved(loaded));
    }

    @Test
    void defaultConstructorLoadsWorldForInventoryRestoration() throws IOException {
        GameStorage storage = new JsonSaveManager();
        WorldDefinition world = new WorldLoader().load();

        GameState state = new GameState();
        state.getInventory().addItem(world.getItem("jadro").orElseThrow());
        state.markItemCollected("jadro");

        Path saveFile = tempDir.resolve("default-save.json");
        storage.save(state, saveFile);
        GameState loaded = storage.load(saveFile);

        assertTrue(loaded.getInventory().hasItem("jadro"));
        assertTrue(loaded.isItemCollected("jadro"));
    }

    @Test
    void loadThrowsIOExceptionWhenFileMissingOrCorrupted() throws IOException {
        GameStorage storage = new JsonSaveManager(new WorldLoader().load());

        assertThrows(IOException.class, () -> storage.load(tempDir.resolve("missing.json")));

        Path brokenJson = tempDir.resolve("broken.json");
        Files.writeString(brokenJson, "{broken json");
        assertThrows(IOException.class, () -> storage.load(brokenJson));

        Path emptyJson = tempDir.resolve("empty.json");
        Files.writeString(emptyJson, "");
        assertThrows(IOException.class, () -> storage.load(emptyJson));

        Path invalidValues = tempDir.resolve("invalid-values.json");
        Files.writeString(invalidValues, "{\"currentLocationId\":\"pyros\",\"fuel\":-3,\"oxygen\":3,\"status\":\"RUNNING\"}");
        assertThrows(IOException.class, () -> storage.load(invalidValues));

        Path unknownItem = tempDir.resolve("unknown-item.json");
        Files.writeString(unknownItem, "{\"currentLocationId\":\"pyros\",\"fuel\":1,\"oxygen\":3,\"status\":\"RUNNING\",\"inventoryItemIds\":[\"neexistuje\"]}");
        assertThrows(IOException.class, () -> storage.load(unknownItem));
    }
}
