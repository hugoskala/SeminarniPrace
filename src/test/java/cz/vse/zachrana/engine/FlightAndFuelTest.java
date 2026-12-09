package cz.vse.zachrana.engine;

import cz.vse.zachrana.command.FlyCommand;
import cz.vse.zachrana.command.MapCommand;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FlightAndFuelTest {

    private WorldDefinition world;
    private FlyCommand flyCommand;
    private MapCommand mapCommand;
    private GameState state;
    private Item protectionCloak;

    @BeforeEach
    void setUp() {
        Location bridge = new Location(
                "lodni_mustek", "Lodní můstek", "Můstek lodi.", false, false,
                List.of(), List.of(), Map.of(), List.of("mustek")
        );
        Location atlantis = new Location(
                "atlantis", "Atlantis", "Vodní planeta.", true, false,
                List.of(), List.of(), Map.of(), List.of("atlantis")
        );
        Location amazon = new Location(
                "amazon", "Amazon", "Pralesní planeta.", true, false,
                List.of(), List.of(), Map.of(), List.of("amazon")
        );
        Location pyros = new Location(
                "pyros", "Pyros", "Vulkanická planeta.", true, true,
                List.of(), List.of(), Map.of(), List.of("pyros")
        );
        Location cryonis = new Location(
                "cryonis", "Cryonis", "Ledová planeta.", true, true,
                List.of(), List.of(), Map.of(), List.of("cryonis")
        );
        Location brrakis = new Location(
                "brrakis", "Brrakis", "Pouštní planeta.", true, true,
                List.of(), List.of(), Map.of(), List.of("brrakis")
        );

        protectionCloak = new Item(
                "termoizolacni_plast", "Termoizolační plášť", "Ochrana před extrémním klimatem.",
                ItemType.PROTECTION, 0, List.of("plast")
        );

        world = new WorldDefinition(
                List.of(bridge, atlantis, amazon, pyros, cryonis, brrakis),
                List.of(protectionCloak),
                List.of(),
                List.of()
        );
        flyCommand = new FlyCommand(world, PuzzleRegistry.createDefault());
        mapCommand = new MapCommand(world);
        state = new GameState();
    }

    @Test
    void flightToPlanetConsumesFuelAndReturnIsFree() {
        flyCommand.execute(new String[]{"atlantis"}, state);
        assertEquals("atlantis", state.getCurrentLocationId());
        assertEquals(2, state.getFuel());

        flyCommand.execute(new String[]{"mustek"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());
        assertEquals(2, state.getFuel());
    }

    @Test
    void directFlightBetweenPlanetsIsBlocked() {
        flyCommand.execute(new String[]{"atlantis"}, state);
        int fuelAfterArrival = state.getFuel();

        String response = flyCommand.execute(new String[]{"amazon"}, state);
        assertEquals("atlantis", state.getCurrentLocationId());
        assertEquals(fuelAfterArrival, state.getFuel());
        assertTrue(response.toLowerCase().contains("můstek"));
    }

    @Test
    void hazardousPlanetsRequireProtectionCloak() {
        String blocked = flyCommand.execute(new String[]{"pyros"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());
        assertEquals(GameState.INITIAL_FUEL, state.getFuel());
        assertTrue(blocked.toLowerCase().contains("pláš"));

        flyCommand.execute(new String[]{"cryonis"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());

        flyCommand.execute(new String[]{"brrakis"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());

        state.getInventory().addItem(protectionCloak);
        flyCommand.execute(new String[]{"pyros"}, state);
        assertEquals("pyros", state.getCurrentLocationId());
        assertEquals(GameState.INITIAL_FUEL - 1, state.getFuel());
    }

    @Test
    void flightFailsWhenOutOfFuel() {
        state.setFuel(0);

        String response = flyCommand.execute(new String[]{"atlantis"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());
        assertEquals(0, state.getFuel());
        assertTrue(response.toLowerCase().contains("paliv"));
    }

    @Test
    void mapFiltersAvailablePlanetsBasedOnProtection() {
        String withoutCloak = mapCommand.execute(new String[0], state);
        assertTrue(withoutCloak.contains("Atlantis"));
        assertTrue(withoutCloak.contains("Amazon"));
        assertTrue(withoutCloak.contains("Vyžadují Termoizolační plášť"));

        state.getInventory().addItem(protectionCloak);
        String withCloak = mapCommand.execute(new String[0], state);
        assertFalse(withCloak.contains("Vyžadují Termoizolační plášť"));
        assertTrue(withCloak.contains("Pyros"));
        assertTrue(withCloak.contains("Cryonis"));
        assertTrue(withCloak.contains("Brrakis"));
    }

    @Test
    void engineSetsStrandedWhenOutOfFuelWithoutRefuelOptions() {
        GameEngine engine = new GameEngine(world, PuzzleRegistry.createDefault(), state);
        state.setFuel(1);

        engine.processLine("let atlantis");
        assertEquals(0, state.getFuel());
        assertEquals(GameStatus.DEFEAT_STRANDED, state.getStatus());
    }

    @Test
    void lastFuelJumpBlocksPlanetWithoutFuelWhenFuelExistsElsewhere() {
        Location pyrosWithFuel = new Location(
                "pyros", "Pyros", "Vulkanická planeta.", true, true,
                List.of("palivo_pyros"), List.of(), Map.of(), List.of("pyros")
        );
        Location cryonisNoFuel = new Location(
                "cryonis", "Cryonis", "Ledová planeta.", true, true,
                List.of(), List.of(), Map.of(), List.of("cryonis")
        );
        Location bridge = world.getLocation("lodni_mustek").orElseThrow();
        Item fuelCanister = new Item(
                "palivo_pyros", "Palivo (Pyros)", "Kanystr.", ItemType.FUEL, 1, List.of("palivo")
        );

        WorldDefinition richWorld = new WorldDefinition(
                List.of(bridge, pyrosWithFuel, cryonisNoFuel),
                List.of(protectionCloak, fuelCanister),
                List.of(),
                List.of()
        );
        FlyCommand richFly = new FlyCommand(richWorld, PuzzleRegistry.createDefault());
        state.getInventory().addItem(protectionCloak);
        state.setFuel(1);

        String blocked = richFly.execute(new String[]{"cryonis"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());
        assertEquals(1, state.getFuel());
        assertTrue(blocked.contains("Pyros"));

        richFly.execute(new String[]{"na", "pyros"}, state);
        assertEquals("pyros", state.getCurrentLocationId());
        assertEquals(0, state.getFuel());
    }

    @Test
    void flightAutomaticallyRefuelsFromInventoryWhenTankIsEmpty() {
        Item canister = new Item(
                "palivo_1", "Kanystr paliva", "Doplní palivo.", ItemType.FUEL, 1, List.of("palivo")
        );
        state.setFuel(0);
        state.getInventory().addItem(canister);

        flyCommand.execute(new String[]{"na", "atlantis"}, state);
        assertEquals("atlantis", state.getCurrentLocationId());
        assertEquals(0, state.getFuel());
        assertTrue(state.isItemConsumed("palivo_1"));
    }

    @Test
    void blockedLastFuelJumpDoesNotConsumeInventoryFuel() {
        Location pyrosWithFuel = new Location(
                "pyros", "Pyros", "Vulkanická planeta.", true, true,
                List.of("palivo_pyros"), List.of(), Map.of(), List.of("pyros")
        );
        Location cryonisNoFuel = new Location(
                "cryonis", "Cryonis", "Ledová planeta.", true, true,
                List.of(), List.of(), Map.of(), List.of("cryonis")
        );
        Location bridge = world.getLocation("lodni_mustek").orElseThrow();
        Item fuelCanister = new Item(
                "palivo_pyros", "Palivo (Pyros)", "Kanystr.", ItemType.FUEL, 1, List.of("palivo")
        );
        Item invCanister = new Item(
                "palivo_inv", "Záložní palivo", "Kanystr.", ItemType.FUEL, 1, List.of("palivo")
        );

        WorldDefinition richWorld = new WorldDefinition(
                List.of(bridge, pyrosWithFuel, cryonisNoFuel),
                List.of(protectionCloak, fuelCanister, invCanister),
                List.of(),
                List.of()
        );
        FlyCommand richFly = new FlyCommand(richWorld, PuzzleRegistry.createDefault());
        state.getInventory().addItem(protectionCloak);
        state.getInventory().addItem(invCanister);
        state.setFuel(0);

        String blocked = richFly.execute(new String[]{"cryonis"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());
        assertTrue(blocked.contains("Pyros"));
        assertEquals(0, state.getFuel());
        assertTrue(state.getInventory().hasItem("palivo_inv"));
        assertFalse(state.isItemConsumed("palivo_inv"));
    }

    @Test
    void flightToCompletedPlanetIsBlocked() {
        Location bridge = world.getLocation("lodni_mustek").orElseThrow();
        Location atlantis = new Location(
                "atlantis", "Atlantis", "Vodní planeta.", true, false,
                List.of("kvantovy_kondenzator"), List.of(), Map.of(), List.of("atlantis")
        );
        Item condenser = new Item(
                "kvantovy_kondenzator", "Kvantový kondenzátor", "Součástka.", ItemType.DRIVE_PART, 0, List.of()
        );
        WorldDefinition customWorld = new WorldDefinition(
                List.of(bridge, atlantis),
                List.of(condenser),
                List.of(),
                List.of()
        );
        FlyCommand customFly = new FlyCommand(customWorld, PuzzleRegistry.createDefault());
        state.markItemCollected("kvantovy_kondenzator");

        String response = customFly.execute(new String[]{"atlantis"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());
        assertEquals(GameState.INITIAL_FUEL, state.getFuel());
        assertTrue(response.contains("všechno potřebné získal"));
    }
}
