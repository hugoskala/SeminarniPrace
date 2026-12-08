package cz.vse.zachrana.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameStateTest {

    @Test
    void defaultValuesAreSetOnStart() {
        GameState state = new GameState();

        assertEquals(GameState.START_LOCATION_ID, state.getCurrentLocationId());
        assertEquals(GameState.INITIAL_FUEL, state.getFuel());
        assertEquals(3, state.getFuel());
        assertEquals(GameStatus.RUNNING, state.getStatus());
        assertFalse(state.isHasSandwalk());
        assertFalse(state.isDriveRepaired());
    }

    @Test
    void fuelConsumptionAndAddition() {
        GameState state = new GameState();

        state.consumeFuel(1);
        assertEquals(2, state.getFuel());

        state.addFuel(2);
        assertEquals(4, state.getFuel());

        assertThrows(IllegalStateException.class, () -> state.consumeFuel(10));
    }

    @Test
    void flagsAndItemsTracking() {
        GameState state = new GameState();

        state.addFlag("pyros_drone_diverted");
        assertTrue(state.hasFlag("pyros_drone_diverted"));
        state.removeFlag("pyros_drone_diverted");
        assertFalse(state.hasFlag("pyros_drone_diverted"));

        state.markItemCollected("kvantovy_kondenzator");
        assertTrue(state.isItemCollected("kvantovy_kondenzator"));
        state.markItemConsumed("ohnivy_odvar");
        assertTrue(state.isItemConsumed("ohnivy_odvar"));
    }
}
