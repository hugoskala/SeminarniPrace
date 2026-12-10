package cz.vse.zachrana.engine;

import cz.vse.zachrana.io.WorldLoader;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanetItemCollectionTest {

    @Test
    void solvingPyrosPuzzleAutomaticallyAddsUnlockedItemsAndRefuels() throws IOException {
        GameState state = new GameState();
        state.setCurrentLocationId("pyros");
        GameEngine engine = engineFor(state);

        String out = engine.processLine("zadej 7652");

        assertTrue(out.contains("doplnil nádrž lodi o 1"));
        assertCollected(state, "jadro", "opravna_sada");
        assertEquals(GameState.INITIAL_FUEL + 1, state.getFuel());
        assertTrue(state.isItemCollected("palivo_pyros"));
        assertTrue(state.isItemConsumed("palivo_pyros"));
        assertFalse(state.getInventory().hasItem("palivo_pyros"));
    }

    @Test
    void openingCryonisTempleAutomaticallyAddsRegulator() throws IOException {
        GameState state = new GameState();
        state.setCurrentLocationId("cryonis");
        GameEngine engine = engineFor(state);

        for (String plate : List.of("mesic", "slunce", "hvezda", "kometa")) {
            engine.processLine("stiskni " + plate);
        }

        assertCollected(state, "tepelny_regulator");
    }

    @Test
    void reachingBrrakisWreckAutomaticallyAddsItsCargoAndRefuels() throws IOException {
        long[] now = {5_000L};
        BrrakisDesertPuzzle desertPuzzle = new BrrakisDesertPuzzle(List.of(), new Random(0), () -> now[0]);
        WorldDefinition world = new WorldLoader().load();
        PuzzleRegistry registry = PuzzleRegistry.createDefault(world);
        registry.register(desertPuzzle);

        GameState state = new GameState();
        state.setCurrentLocationId("brrakis");
        state.setHasSandwalk(true);
        GameEngine engine = new GameEngine(world, registry, state);

        engine.processLine("jdi vrak");
        engine.processLine("krok");
        while (!desertPuzzle.isSolved(state)) {
            if (desertPuzzle.isShaking()) {
                now[0] += 1_000L;
                engine.processLine("stuj");
            } else {
                now[0] += 2_000L;
                engine.processLine("krok");
            }
        }

        assertCollected(state, "fazovy_stabilizator");
        assertEquals(GameState.INITIAL_FUEL + 2, state.getFuel());
        for (String itemId : List.of("palivo_brrakis_1", "palivo_brrakis_2")) {
            assertTrue(state.isItemCollected(itemId), itemId + " should be marked as collected");
            assertTrue(state.isItemConsumed(itemId), itemId + " should be marked as consumed");
            assertFalse(state.getInventory().hasItem(itemId), itemId + " should not remain in the inventory");
        }

        engine.processLine("jdi vrak");
        assertEquals(GameState.INITIAL_FUEL + 2, state.getFuel());
    }

    @Test
    void atlantisAndAmazonStillAutomaticallyAddTheirItems() throws IOException {
        GameState atlantisState = new GameState();
        atlantisState.setCurrentLocationId("atlantis");
        atlantisState.addFlag("atlantis_schema_read");
        GameEngine atlantisEngine = engineFor(atlantisState);

        atlantisEngine.processLine("ponor");
        for (String direction : List.of("vlevo", "vpravo", "vpravo", "vlevo", "vpravo")) {
            atlantisEngine.processLine(direction);
        }
        assertCollected(atlantisState, "kvantovy_kondenzator");

        GameState amazonState = new GameState();
        amazonState.setCurrentLocationId("amazon");
        amazonState.addFlag("amazon_captured");
        GameEngine amazonEngine = engineFor(amazonState);

        amazonEngine.processLine("pouzij serum");

        assertCollected(amazonState, "termoizolacni_plast");
    }

    private GameEngine engineFor(GameState state) throws IOException {
        WorldDefinition world = new WorldLoader().load();
        return new GameEngine(world, PuzzleRegistry.createDefault(), state);
    }

    private void assertCollected(GameState state, String... itemIds) {
        for (String itemId : itemIds) {
            assertTrue(state.getInventory().hasItem(itemId), itemId + " should be in the inventory");
            assertTrue(state.isItemCollected(itemId), itemId + " should be marked as collected");
        }
    }
}