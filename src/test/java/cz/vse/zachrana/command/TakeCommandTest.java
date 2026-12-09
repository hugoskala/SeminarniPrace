package cz.vse.zachrana.command;

import cz.vse.zachrana.io.WorldLoader;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class TakeCommandTest {

    @Test
    void takingFuelOnBrrakisImmediatelyAddsFuelToGameState() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        TakeCommand takeCommand = new TakeCommand(world);
        GameState state = new GameState();
        state.setCurrentLocationId("brrakis");
        state.setFuel(1);

        String lockedMsg = takeCommand.execute(new String[]{"palivo"}, state);
        assertEquals(1, state.getFuel());
        assertTrue(lockedMsg.contains("vraku"));

        state.addFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED);

        String firstTake = takeCommand.execute(new String[]{"palivo"}, state);
        assertEquals(2, state.getFuel());
        assertTrue(firstTake.contains("Palivo z tankeru (1)"));
        assertTrue(state.isItemCollected("palivo_brrakis_1"));
        assertTrue(state.isItemConsumed("palivo_brrakis_1"));

        String secondTake = takeCommand.execute(new String[]{"palivo"}, state);
        assertEquals(3, state.getFuel());
        assertTrue(secondTake.contains("Palivo z tankeru (2)"));
        assertTrue(state.isItemCollected("palivo_brrakis_2"));
        assertTrue(state.isItemConsumed("palivo_brrakis_2"));

        // Neexistuje třetí palivo a sebrané už nejde vzít znovu
        takeCommand.execute(new String[]{"palivo"}, state);
        assertEquals(3, state.getFuel());
    }

    @Test
    void takingNonFuelItemOnBrrakisAddsItToInventory() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        TakeCommand takeCommand = new TakeCommand(world);
        GameState state = new GameState();
        state.setCurrentLocationId("brrakis");
        state.addFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED);
        int initialFuel = state.getFuel();

        takeCommand.execute(new String[]{"stabilizator"}, state);
        assertEquals(initialFuel, state.getFuel());
        assertTrue(state.getInventory().hasItem("fazovy_stabilizator"));
    }
}
